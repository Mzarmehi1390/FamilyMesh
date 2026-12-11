package com.familymesh.core.crypto

import java.security.MessageDigest
import java.util.Locale

/**
 * Versioned, domain-separated identifier for one device agreement key.
 *
 * The agreement key is deliberately separate from the P-256 device signing key:
 * a key used for key agreement must never also sign application artifacts.
 */
object AgreementKeyFingerprint {
    private val domain = "FamilyMesh:agreement-key:v1\u0000".toByteArray(Charsets.UTF_8)

    fun fromEncodedAgreementKey(encodedAgreementKey: ByteArray): String {
        require(encodedAgreementKey.isNotEmpty()) { "Agreement key must not be empty." }
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(domain)
        val fingerprint = digest.digest(encodedAgreementKey)
        return fingerprint.joinToString(separator = "") { byte ->
            String.format(Locale.ROOT, "%02x", byte.toInt() and 0xff)
        }
    }
}

/**
 * Public half of the local P-256 ECDH agreement key.
 *
 * Private key material never crosses this boundary. Verification of the
 * fingerprint is still required before the bytes are trusted for any peer.
 */
class DeviceAgreementPublicKey(
    val keyId: String,
    agreementPublicKeyBytes: ByteArray,
    val createdAtEpochMillis: Long,
) {
    private val bytes = agreementPublicKeyBytes.copyOf()

    val agreementPublicKeyBytes: ByteArray get() = bytes.copyOf()

    init {
        require(keyId.isNotBlank() && keyId.length <= MAX_KEY_ID_LENGTH) {
            "Agreement key ID is empty or too long."
        }
        require(bytes.isNotEmpty() && bytes.size <= MAX_AGREEMENT_KEY_BYTES) {
            "Agreement public key is empty or too large."
        }
        require(createdAtEpochMillis >= 0L) { "Creation timestamp must not be negative." }
    }

    override fun equals(other: Any?): Boolean =
        other is DeviceAgreementPublicKey &&
            keyId == other.keyId &&
            bytes.contentEquals(other.bytes) &&
            createdAtEpochMillis == other.createdAtEpochMillis

    override fun hashCode(): Int {
        var result = keyId.hashCode()
        result = 31 * result + bytes.contentHashCode()
        result = 31 * result + createdAtEpochMillis.hashCode()
        return result
    }

    companion object {
        const val MAX_KEY_ID_LENGTH = 128
        const val MAX_AGREEMENT_KEY_BYTES = 512
    }
}

/**
 * Boundary for the platform-backed P-256 ECDH agreement key.
 *
 * Implementations must keep the private key inside the platform key boundary,
 * must not silently replace a lost key, and must fail with a typed error rather
 * than degrading to an unauthenticated exchange.
 */
interface DeviceAgreementKeyManager {
    /** Returns null only when no agreement key has ever been provisioned here. */
    suspend fun getAgreementPublicKey(): DeviceAgreementPublicKey?

    /** Provisions the one agreement key of this installation; never overwrites one. */
    suspend fun createAgreementKey(): DeviceAgreementPublicKey

    /**
     * Generates a new agreement key without switching to it (ADR 0035).
     *
     * A key announced while it is already active could not be announced at
     * all: the announcement is sealed with the old key pair, so the new key
     * must stay inactive until every peer has acknowledged it. Providers that
     * cannot prepare a key may inherit this refusal; the Keystore
     * implementation prepares a real one.
     */
    suspend fun prepareAgreementKey(): DeviceAgreementPublicKey =
        throw UnsupportedOperationException("This agreement key provider cannot prepare a key.")

    /** Switches the active key to the prepared one. */
    suspend fun commitAgreementKey(): Unit =
        throw UnsupportedOperationException("This agreement key provider cannot commit a key.")

    /** Drops the prepared key and keeps the active one unchanged. */
    suspend fun discardPreparedAgreementKey(): Unit =
        throw UnsupportedOperationException("This agreement key provider cannot discard a key.")

    /** Derives the raw ECDH shared secret with one already-trusted peer key. */
    suspend fun agreeWith(remoteAgreementPublicKeyBytes: ByteArray): ByteArray
}

/** Expected failures from the agreement-key provider. */
sealed class DeviceAgreementKeyException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {

    class KeyStoreUnavailable(cause: Throwable? = null) :
        DeviceAgreementKeyException("Android Keystore is unavailable", cause)

    class KeyMaterialMissing(cause: Throwable? = null) :
        DeviceAgreementKeyException("Expected agreement key material is missing", cause)

    class AgreementKeyAlreadyExists(cause: Throwable? = null) :
        DeviceAgreementKeyException("An agreement key is already provisioned", cause)

    class CorruptKeyMaterial(cause: Throwable? = null) :
        DeviceAgreementKeyException("Stored agreement key metadata is invalid", cause)

    class UnsupportedKeyConfiguration(cause: Throwable? = null) :
        DeviceAgreementKeyException("The reviewed agreement key configuration is unsupported", cause)

    class InvalidRemoteAgreementKey(cause: Throwable? = null) :
        DeviceAgreementKeyException("The remote agreement key is not a P-256 key", cause)

    class KeyAgreementUnavailable(cause: Throwable? = null) :
        DeviceAgreementKeyException("ECDH key agreement is unavailable", cause)
}
