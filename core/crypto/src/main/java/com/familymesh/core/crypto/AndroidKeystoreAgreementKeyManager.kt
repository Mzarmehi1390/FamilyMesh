package com.familymesh.core.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import com.familymesh.core.identity.P256PublicKeyParser
import java.math.BigInteger
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.UnrecoverableKeyException
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.util.Date
import javax.crypto.KeyAgreement
import javax.security.auth.x500.X500Principal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Android Keystore implementation of the P-256 ECDH agreement key selected by
 * ADR 0015.
 *
 * The private key is created with the agreement purpose only, is never
 * returned, and is never reused for signing. Rotation (ADR 0035) is
 * two-phase: a prepared key lives under its own alias until
 * [commitAgreementKey] switches the active alias, so an announcement sealed
 * with the old pair stays decryptable while the new key already exists.
 * Device-level ECDH behaviour on API 31+ still requires instrumentation
 * coverage; this class fails closed with typed errors when the provider
 * refuses the operation.
 */
class AndroidKeystoreAgreementKeyManager(
    context: Context,
) : DeviceAgreementKeyManager {

    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val keyLock = Mutex()

    private suspend fun <T> withKeyStore(block: () -> T): T =
        withContext(Dispatchers.IO) { keyLock.withLock { block() } }

    override suspend fun getAgreementPublicKey(): DeviceAgreementPublicKey? =
        withKeyStore { readActivePublicKey(loadKeyStore()) }

    override suspend fun createAgreementKey(): DeviceAgreementPublicKey =
        withKeyStore {
            val keyStore = loadKeyStore()
            if (keyStore.containsAlias(activeAlias()) ||
                preferences.getString(PREFERENCE_KEY_ID, null) != null
            ) {
                throw DeviceAgreementKeyException.AgreementKeyAlreadyExists()
            }
            val alias = activeAlias()
            try {
                generateInto(keyStore, alias)
                val publicKey = readPublicKeyFor(keyStore, alias)
                    ?: throw DeviceAgreementKeyException.KeyMaterialMissing()
                val saved = preferences.edit()
                    .putString(PREFERENCE_ACTIVE_ALIAS, alias)
                    .putString(PREFERENCE_KEY_ID, publicKey.keyId)
                    .commit()
                if (!saved) {
                    runCatching { keyStore.deleteEntry(alias) }
                    throw DeviceAgreementKeyException.KeyStoreUnavailable()
                }
                publicKey
            } catch (failure: DeviceAgreementKeyException) {
                throw failure
            } catch (failure: GeneralSecurityException) {
                runCatching { keyStore.deleteEntry(alias) }
                throw DeviceAgreementKeyException.UnsupportedKeyConfiguration(failure)
            } catch (failure: Exception) {
                runCatching { keyStore.deleteEntry(alias) }
                throw DeviceAgreementKeyException.KeyStoreUnavailable(failure)
            }
        }

    override suspend fun prepareAgreementKey(): DeviceAgreementPublicKey =
        withKeyStore {
            val keyStore = loadKeyStore()
            readActivePublicKey(keyStore) ?: throw DeviceAgreementKeyException.KeyMaterialMissing()
            val pendingAlias = AgreementKeySlots.inactive(activeAlias())
            // An abandoned candidate can be replaced, but never the active key.
            if (!preferences.edit().remove(PREFERENCE_PENDING_KEY_ID).commit()) {
                throw DeviceAgreementKeyException.KeyStoreUnavailable()
            }
            try {
                keyStore.deleteEntry(pendingAlias)
                generateInto(keyStore, pendingAlias)
                val pending = readPublicKeyFor(keyStore, pendingAlias)
                    ?: throw DeviceAgreementKeyException.KeyMaterialMissing()
                val saved = preferences.edit()
                    .putString(PREFERENCE_PENDING_KEY_ID, pending.keyId)
                    .commit()
                if (!saved) {
                    throw DeviceAgreementKeyException.KeyStoreUnavailable()
                }
                pending
            } catch (failure: DeviceAgreementKeyException) {
                runCatching { keyStore.deleteEntry(pendingAlias) }
                throw failure
            } catch (failure: GeneralSecurityException) {
                runCatching { keyStore.deleteEntry(pendingAlias) }
                throw DeviceAgreementKeyException.UnsupportedKeyConfiguration(failure)
            } catch (failure: Exception) {
                runCatching { keyStore.deleteEntry(pendingAlias) }
                throw DeviceAgreementKeyException.KeyStoreUnavailable(failure)
            }
        }

    override suspend fun commitAgreementKey() = withKeyStore {
        val keyStore = loadKeyStore()
        val previousAlias = activeAlias()
        val previous = readActivePublicKey(keyStore)
            ?: throw DeviceAgreementKeyException.KeyMaterialMissing()
        val pendingAlias = AgreementKeySlots.inactive(previousAlias)
        val pendingKeyId = preferences.getString(PREFERENCE_PENDING_KEY_ID, null)
            ?: throw DeviceAgreementKeyException.KeyMaterialMissing()
        val pending = readPublicKeyFor(keyStore, pendingAlias)
            ?: throw DeviceAgreementKeyException.KeyMaterialMissing()
        if (pending.keyId != pendingKeyId) {
            throw DeviceAgreementKeyException.CorruptKeyMaterial()
        }
        val saved = preferences.edit()
            .putString(PREFERENCE_ACTIVE_ALIAS, pendingAlias)
            .putString(PREFERENCE_KEY_ID, pending.keyId)
            .remove(PREFERENCE_PENDING_KEY_ID)
            .commit()
        if (!saved) {
            // commit() also updates the in-memory preferences; restore the old
            // selection and leave both keys intact when the disk write fails.
            preferences.edit()
                .putString(PREFERENCE_ACTIVE_ALIAS, previousAlias)
                .putString(PREFERENCE_KEY_ID, previous.keyId)
                .putString(PREFERENCE_PENDING_KEY_ID, pendingKeyId)
                .commit()
            throw DeviceAgreementKeyException.KeyStoreUnavailable()
        }
        runCatching { keyStore.deleteEntry(previousAlias) }
        Unit
    }

    override suspend fun discardPreparedAgreementKey() = withKeyStore {
        val pendingAlias = AgreementKeySlots.inactive(activeAlias())
        if (preferences.getString(PREFERENCE_PENDING_KEY_ID, null) != null) {
            if (!preferences.edit().remove(PREFERENCE_PENDING_KEY_ID).commit()) {
                throw DeviceAgreementKeyException.KeyStoreUnavailable()
            }
            loadKeyStore().deleteEntry(pendingAlias)
        }
    }

    override suspend fun agreeWith(
        remoteAgreementPublicKeyBytes: ByteArray,
    ): ByteArray = withKeyStore {
        require(remoteAgreementPublicKeyBytes.isNotEmpty()) {
            "Remote agreement key must not be empty."
        }
        val keyStore = loadKeyStore()
        val alias = activeAlias()
        readActivePublicKey(keyStore) ?: throw DeviceAgreementKeyException.KeyMaterialMissing()
        val remotePublicKey = P256PublicKeyParser.decode(remoteAgreementPublicKeyBytes)
            ?: throw DeviceAgreementKeyException.InvalidRemoteAgreementKey()
        val privateKey = getPrivateKey(keyStore, alias)
        try {
            KeyAgreement.getInstance(KEY_AGREEMENT_ALGORITHM).run {
                init(privateKey)
                doPhase(remotePublicKey, true)
                generateSecret()
            }
        } catch (failure: GeneralSecurityException) {
            throw DeviceAgreementKeyException.KeyAgreementUnavailable(failure)
        }
    }

    private fun generateInto(keyStore: KeyStore, alias: String) {
        val now = System.currentTimeMillis().coerceAtLeast(1L)
        val generator = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_EC,
            ANDROID_KEYSTORE,
        )
        generator.initialize(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_AGREE_KEY)
                .setAlgorithmParameterSpec(ECGenParameterSpec(CURVE))
                .setCertificateSubject(X500Principal(CERTIFICATE_SUBJECT))
                .setCertificateSerialNumber(BigInteger.valueOf(now))
                .setCertificateNotBefore(Date(now))
                .setCertificateNotAfter(Date(CERTIFICATE_NOT_AFTER))
                .build()
        )
        generator.generateKeyPair()
    }

    private fun activeAlias(): String {
        val alias = preferences.getString(PREFERENCE_ACTIVE_ALIAS, null) ?: AgreementKeySlots.INITIAL
        // Validate persisted aliases before any Keystore operation.
        AgreementKeySlots.inactive(alias)
        return alias
    }

    private fun readActivePublicKey(keyStore: KeyStore): DeviceAgreementPublicKey? {
        val marker = preferences.getString(PREFERENCE_KEY_ID, null)
        val key = readPublicKeyFor(keyStore, activeAlias())
        if (marker != null) {
            if (key == null) throw DeviceAgreementKeyException.KeyMaterialMissing()
            if (marker != key.keyId) throw DeviceAgreementKeyException.CorruptKeyMaterial()
        }
        return key
    }

    private fun readPublicKeyFor(keyStore: KeyStore, alias: String): DeviceAgreementPublicKey? {
        if (!keyStore.containsAlias(alias)) return null

        val certificate = keyStore.getCertificate(alias) as? X509Certificate
            ?: throw DeviceAgreementKeyException.KeyMaterialMissing()
        val publicKey = certificate.publicKey
        if (!publicKey.algorithm.equals(KeyProperties.KEY_ALGORITHM_EC, ignoreCase = true)) {
            throw DeviceAgreementKeyException.CorruptKeyMaterial()
        }

        val keyId = AgreementKeyFingerprint.fromEncodedAgreementKey(publicKey.encoded)

        val privateKey = getPrivateKey(keyStore, alias)
        try {
            val keyInfo = KeyFactory.getInstance(privateKey.algorithm, ANDROID_KEYSTORE)
                .getKeySpec(privateKey, KeyInfo::class.java)
            if (keyInfo.keySize != KEY_SIZE_BITS ||
                (keyInfo.purposes and KeyProperties.PURPOSE_AGREE_KEY) == 0
            ) {
                throw DeviceAgreementKeyException.CorruptKeyMaterial()
            }
        } catch (failure: DeviceAgreementKeyException) {
            throw failure
        } catch (failure: GeneralSecurityException) {
            throw DeviceAgreementKeyException.KeyStoreUnavailable(failure)
        }

        return DeviceAgreementPublicKey(
            keyId = keyId,
            agreementPublicKeyBytes = publicKey.encoded,
            createdAtEpochMillis = certificate.notBefore.time.coerceAtLeast(0L),
        )
    }

    private fun getPrivateKey(keyStore: KeyStore, alias: String): PrivateKey {
        return try {
            keyStore.getKey(alias, null) as? PrivateKey
                ?: throw DeviceAgreementKeyException.KeyMaterialMissing()
        } catch (failure: UnrecoverableKeyException) {
            throw DeviceAgreementKeyException.KeyMaterialMissing(failure)
        } catch (failure: DeviceAgreementKeyException) {
            throw failure
        } catch (failure: Exception) {
            throw DeviceAgreementKeyException.KeyStoreUnavailable(failure)
        }
    }

    private fun loadKeyStore(): KeyStore = try {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    } catch (failure: Exception) {
        throw DeviceAgreementKeyException.KeyStoreUnavailable(failure)
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val PREFERENCES_NAME = "familymesh_device_agreement"
        const val PREFERENCE_KEY_ID = "agreement_key_id_v1"
        const val PREFERENCE_ACTIVE_ALIAS = "agreement_active_alias"
        const val PREFERENCE_PENDING_KEY_ID = "agreement_pending_key_id"
        const val CURVE = "secp256r1"
        const val KEY_AGREEMENT_ALGORITHM = "ECDH"
        const val KEY_SIZE_BITS = 256
        const val CERTIFICATE_SUBJECT = "CN=FamilyMesh Device Agreement Key"
        const val CERTIFICATE_NOT_AFTER = 4_102_444_800_000L // 2100-01-01 UTC
    }
}
