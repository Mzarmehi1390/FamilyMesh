package com.familymesh.core.common.domain

import kotlinx.coroutines.flow.Flow

/**
 * The device-local app lock (ADR 0033).
 *
 * It keeps the screen shut until a PIN is typed. It is not authentication to
 * another device, it encrypts nothing by itself, and the PIN cannot be recovered:
 * only a salted PBKDF2 hash is stored, so a forgotten PIN has no reset.
 */
object AppLockPinPolicy {
    const val MIN_PIN_LENGTH = 6
    const val MAX_PIN_LENGTH = 12
    const val SALT_LENGTH = 16

    /**
     * OWASP's 2023 floor for PBKDF2-HMAC-SHA256. Only newly set PINs pay the
     * higher cost: the stored iteration count travels with each hash, so an
     * existing PIN keeps verifying at the count it was stretched with.
     */
    const val DEFAULT_ITERATIONS = 600_000
    const val KEY_LENGTH_BITS = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"

    /** A PIN is digits only, between six and twelve of them. */
    fun isValidPin(pin: String): Boolean =
        pin.length in MIN_PIN_LENGTH..MAX_PIN_LENGTH && pin.all { it in '0'..'9' }

    fun newSalt(): ByteArray = ByteArray(SALT_LENGTH).also {
        java.security.SecureRandom().nextBytes(it)
    }

    fun derive(pin: String, salt: ByteArray, iterations: Int = DEFAULT_ITERATIONS): ByteArray {
        require(isValidPin(pin)) { "A PIN must be $MIN_PIN_LENGTH to $MAX_PIN_LENGTH digits." }
        require(salt.size == SALT_LENGTH) { "Salt must be $SALT_LENGTH bytes." }
        require(iterations >= 1) { "Iterations must be positive." }
        val spec = javax.crypto.spec.PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        return javax.crypto.SecretKeyFactory.getInstance(ALGORITHM)
            .generateSecret(spec)
            .encoded
    }

    /** Compares in constant time, so a wrong PIN reveals nothing about the hash. */
    fun verify(
        pin: String,
        salt: ByteArray,
        expectedHash: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS,
    ): Boolean {
        if (!isValidPin(pin) || salt.size != SALT_LENGTH || expectedHash.isEmpty()) return false
        val derived = runCatching { derive(pin, salt, iterations) }.getOrNull() ?: return false
        return java.security.MessageDigest.isEqual(derived, expectedHash)
    }
}

/** Stored lock state, and the operations the lock needs. */
interface AppLockRepository {
    fun observeEnabled(): Flow<Boolean>

    /** Unlocks the gate with the device's biometrics when the user turned it on. */
    fun observeBiometricEnabled(): Flow<Boolean>

    suspend fun setBiometricEnabled(enabled: Boolean)

    /** Returns false when the PIN is refused by [AppLockPinPolicy]. */
    suspend fun setPin(pin: String): Boolean

    suspend fun verifyPin(pin: String): Boolean

    suspend fun clearPin()
}
