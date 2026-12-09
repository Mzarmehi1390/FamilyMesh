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
import kotlinx.coroutines.withContext

/**
 * Android Keystore implementation of the P-256 ECDH agreement key selected by
 * ADR 0015.
 *
 * The private key is created with the agreement purpose only, is never
 * returned, and is never reused for signing. Device-level ECDH behaviour on
 * API 31+ still requires instrumentation coverage; this class fails closed
 * with typed errors when the provider refuses the operation.
 */
class AndroidKeystoreAgreementKeyManager(
    context: Context,
) : DeviceAgreementKeyManager {

    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override suspend fun getAgreementPublicKey(): DeviceAgreementPublicKey? =
        withContext(Dispatchers.IO) {
            readPublicKey(loadKeyStore())
        }

    override suspend fun createAgreementKey(): DeviceAgreementPublicKey =
        withContext(Dispatchers.IO) {
            val keyStore = loadKeyStore()
            if (keyStore.containsAlias(KEY_ALIAS) ||
                preferences.getString(PREFERENCE_KEY_ID, null) != null
            ) {
                throw DeviceAgreementKeyException.AgreementKeyAlreadyExists()
            }
            try {
                val now = System.currentTimeMillis().coerceAtLeast(1L)
                val generator = KeyPairGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_EC,
                    ANDROID_KEYSTORE,
                )
                generator.initialize(
                    KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_AGREE_KEY)
                        .setAlgorithmParameterSpec(ECGenParameterSpec(CURVE))
                        .setCertificateSubject(X500Principal(CERTIFICATE_SUBJECT))
                        .setCertificateSerialNumber(BigInteger.valueOf(now))
                        .setCertificateNotBefore(Date(now))
                        .setCertificateNotAfter(Date(CERTIFICATE_NOT_AFTER))
                        .build()
                )
                generator.generateKeyPair()

                val publicKey = readPublicKey(keyStore)
                    ?: throw DeviceAgreementKeyException.KeyMaterialMissing()
                val saved = preferences.edit()
                    .putString(PREFERENCE_KEY_ID, publicKey.keyId)
                    .commit()
                if (!saved) {
                    runCatching { keyStore.deleteEntry(KEY_ALIAS) }
                    throw DeviceAgreementKeyException.KeyStoreUnavailable()
                }
                publicKey
            } catch (failure: DeviceAgreementKeyException) {
                throw failure
            } catch (failure: GeneralSecurityException) {
                runCatching { keyStore.deleteEntry(KEY_ALIAS) }
                throw DeviceAgreementKeyException.UnsupportedKeyConfiguration(failure)
            } catch (failure: Exception) {
                runCatching { keyStore.deleteEntry(KEY_ALIAS) }
                throw DeviceAgreementKeyException.KeyStoreUnavailable(failure)
            }
        }

    override suspend fun agreeWith(
        remoteAgreementPublicKeyBytes: ByteArray,
    ): ByteArray = withContext(Dispatchers.IO) {
        require(remoteAgreementPublicKeyBytes.isNotEmpty()) {
            "Remote agreement key must not be empty."
        }
        val keyStore = loadKeyStore()
        readPublicKey(keyStore) ?: throw DeviceAgreementKeyException.KeyMaterialMissing()
        val remotePublicKey = P256PublicKeyParser.decode(remoteAgreementPublicKeyBytes)
            ?: throw DeviceAgreementKeyException.InvalidRemoteAgreementKey()
        val privateKey = getPrivateKey(keyStore)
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

    private fun readPublicKey(keyStore: KeyStore): DeviceAgreementPublicKey? {
        val marker = preferences.getString(PREFERENCE_KEY_ID, null)
        val aliasExists = keyStore.containsAlias(KEY_ALIAS)

        if (!aliasExists) {
            if (marker != null) throw DeviceAgreementKeyException.KeyMaterialMissing()
            return null
        }

        val certificate = keyStore.getCertificate(KEY_ALIAS) as? X509Certificate
            ?: throw DeviceAgreementKeyException.KeyMaterialMissing()
        val publicKey = certificate.publicKey
        if (!publicKey.algorithm.equals(KeyProperties.KEY_ALGORITHM_EC, ignoreCase = true)) {
            throw DeviceAgreementKeyException.CorruptKeyMaterial()
        }

        val keyId = AgreementKeyFingerprint.fromEncodedAgreementKey(publicKey.encoded)
        if (marker != null && marker != keyId) {
            throw DeviceAgreementKeyException.CorruptKeyMaterial()
        }

        val privateKey = getPrivateKey(keyStore)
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

    private fun getPrivateKey(keyStore: KeyStore): PrivateKey {
        return try {
            keyStore.getKey(KEY_ALIAS, null) as? PrivateKey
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
        const val KEY_ALIAS = "familymesh.device.agreement.v1"
        const val PREFERENCES_NAME = "familymesh_device_agreement"
        const val PREFERENCE_KEY_ID = "agreement_key_id_v1"
        const val CURVE = "secp256r1"
        const val KEY_AGREEMENT_ALGORITHM = "ECDH"
        const val KEY_SIZE_BITS = 256
        const val CERTIFICATE_SUBJECT = "CN=FamilyMesh Device Agreement Key"
        const val CERTIFICATE_NOT_AFTER = 4_102_444_800_000L // 2100-01-01 UTC
    }
}
