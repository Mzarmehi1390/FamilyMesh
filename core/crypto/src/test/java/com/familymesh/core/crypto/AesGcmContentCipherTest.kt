package com.familymesh.core.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AesGcmContentCipherTest {

    private val cipher = AesGcmContentCipher()
    private val key = ByteArray(AesGcmContentCipher.KEY_LENGTH_BYTES) { it.toByte() }
    private val nonce = ByteArray(AesGcmContentCipher.NONCE_LENGTH_BYTES) { 0x11.toByte() }
    private val associatedData = "FamilyMesh:test-header".toByteArray(Charsets.UTF_8)
    private val plaintext = "سلام خانواده".toByteArray(Charsets.UTF_8)

    @Test
    fun sealsAndOpensPlaintext() {
        val ciphertext = cipher.seal(key, nonce, plaintext, associatedData)

        assertArrayEquals(plaintext, cipher.open(key, nonce, ciphertext, associatedData))
    }

    @Test
    fun changingAssociatedDataFailsAuthentication() {
        val ciphertext = cipher.seal(key, nonce, plaintext, associatedData)

        assertThrows(MessageContentException.AuthenticationFailed::class.java) {
            cipher.open(key, nonce, ciphertext, "FamilyMesh:other-header".toByteArray(Charsets.UTF_8))
        }
    }

    @Test
    fun changingCiphertextFailsAuthentication() {
        val ciphertext = cipher.seal(key, nonce, plaintext, associatedData)
        ciphertext[0] = (ciphertext[0].toInt() xor 0x01).toByte()

        assertThrows(MessageContentException.AuthenticationFailed::class.java) {
            cipher.open(key, nonce, ciphertext, associatedData)
        }
    }

    @Test
    fun anotherKeyFailsAuthentication() {
        val ciphertext = cipher.seal(key, nonce, plaintext, associatedData)
        val otherKey = ByteArray(AesGcmContentCipher.KEY_LENGTH_BYTES) { 0x5a.toByte() }

        assertThrows(MessageContentException.AuthenticationFailed::class.java) {
            cipher.open(otherKey, nonce, ciphertext, associatedData)
        }
    }

    @Test
    fun rejectsInvalidKeyAndNonceSizes() {
        assertThrows(IllegalArgumentException::class.java) {
            cipher.seal(ByteArray(16), nonce, plaintext, associatedData)
        }
        assertThrows(IllegalArgumentException::class.java) {
            cipher.seal(key, ByteArray(16), plaintext, associatedData)
        }
        assertThrows(IllegalArgumentException::class.java) {
            cipher.seal(key, nonce, ByteArray(0), associatedData)
        }
    }

    @Test
    fun rejectsTruncatedCiphertext() {
        assertThrows(IllegalArgumentException::class.java) {
            cipher.open(key, nonce, ByteArray(AesGcmContentCipher.TAG_LENGTH_BYTES), associatedData)
        }
    }
}
