package com.familymesh.core.crypto

import java.security.GeneralSecurityException
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * AES-256-GCM content encryption for one sealed message.
 *
 * ADR 0015 fixes the profile: 256-bit key, 96-bit nonce supplied by the
 * envelope, 128-bit tag, and associated data that binds the ciphertext to the
 * envelope header. The cipher never derives a key and never authenticates a
 * device; it only proves that the exact header and ciphertext belong together.
 */
class AesGcmContentCipher {
    fun seal(
        key: ByteArray,
        nonce: ByteArray,
        plaintext: ByteArray,
        associatedData: ByteArray,
    ): ByteArray {
        requireKey(key)
        requireNonce(nonce)
        require(plaintext.isNotEmpty() && plaintext.size <= MAX_PLAINTEXT_BYTES) {
            "Plaintext is empty or too large."
        }
        return try {
            Cipher.getInstance(TRANSFORMATION).run {
                init(
                    Cipher.ENCRYPT_MODE,
                    SecretKeySpec(key, KEY_ALGORITHM),
                    GCMParameterSpec(TAG_LENGTH_BITS, nonce),
                )
                updateAAD(associatedData)
                doFinal(plaintext)
            }
        } catch (failure: GeneralSecurityException) {
            throw MessageContentException.CipherUnavailable(failure)
        }
    }

    fun open(
        key: ByteArray,
        nonce: ByteArray,
        ciphertext: ByteArray,
        associatedData: ByteArray,
    ): ByteArray {
        requireKey(key)
        requireNonce(nonce)
        require(ciphertext.size in MIN_CIPHERTEXT_BYTES..MAX_CIPHERTEXT_BYTES) {
            "Ciphertext is outside the supported range."
        }
        return try {
            Cipher.getInstance(TRANSFORMATION).run {
                init(
                    Cipher.DECRYPT_MODE,
                    SecretKeySpec(key, KEY_ALGORITHM),
                    GCMParameterSpec(TAG_LENGTH_BITS, nonce),
                )
                updateAAD(associatedData)
                doFinal(ciphertext)
            }
        } catch (failure: AEADBadTagException) {
            throw MessageContentException.AuthenticationFailed(failure)
        } catch (failure: GeneralSecurityException) {
            throw MessageContentException.CipherUnavailable(failure)
        }
    }

    private fun requireKey(key: ByteArray) {
        require(key.size == KEY_LENGTH_BYTES) { "Content key must be 256 bits." }
    }

    private fun requireNonce(nonce: ByteArray) {
        require(nonce.size == NONCE_LENGTH_BYTES) { "Nonce must be 96 bits." }
    }

    companion object {
        const val KEY_LENGTH_BYTES = 32
        const val NONCE_LENGTH_BYTES = 12
        const val TAG_LENGTH_BITS = 128
        const val TAG_LENGTH_BYTES = TAG_LENGTH_BITS / 8
        const val MAX_PLAINTEXT_BYTES = 65536
        const val MAX_CIPHERTEXT_BYTES = MAX_PLAINTEXT_BYTES + TAG_LENGTH_BYTES
        private const val MIN_CIPHERTEXT_BYTES = TAG_LENGTH_BYTES + 1
        private const val KEY_ALGORITHM = "AES"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
