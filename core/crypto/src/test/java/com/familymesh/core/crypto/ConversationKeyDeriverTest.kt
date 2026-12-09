package com.familymesh.core.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ConversationKeyDeriverTest {

    private val deriver = ConversationKeyDeriver()
    private val sharedSecret = ByteArray(32) { it.toByte() }

    @Test
    fun bothDirectionsDeriveTheSameKey() {
        val senderSide = deriver.derive(sharedSecret, "family-1", "device-a", "device-b")
        val recipientSide = deriver.derive(sharedSecret, "family-1", "device-b", "device-a")

        assertArrayEquals(senderSide.contentKeyBytes(), recipientSide.contentKeyBytes())
        assertEquals(senderSide, recipientSide)
    }

    @Test
    fun anotherFamilyDerivesAnotherKey() {
        val first = deriver.derive(sharedSecret, "family-1", "device-a", "device-b")
        val second = deriver.derive(sharedSecret, "family-2", "device-a", "device-b")

        assertNotEquals(first, second)
    }

    @Test
    fun anotherPeerDerivesAnotherKey() {
        val first = deriver.derive(sharedSecret, "family-1", "device-a", "device-b")
        val second = deriver.derive(sharedSecret, "family-1", "device-a", "device-c")

        assertNotEquals(first, second)
    }

    @Test
    fun anotherSharedSecretDerivesAnotherKey() {
        val first = deriver.derive(sharedSecret, "family-1", "device-a", "device-b")
        val second = deriver.derive(ByteArray(32) { 0x7f.toByte() }, "family-1", "device-a", "device-b")

        assertNotEquals(first, second)
    }

    @Test
    fun keyLengthMatchesTheAeadKeySize() {
        val key = deriver.derive(sharedSecret, "family-1", "device-a", "device-b")

        assertEquals(AesGcmContentCipher.KEY_LENGTH_BYTES, key.contentKeyBytes().size)
    }

    @Test
    fun keyBytesAreCopies() {
        val key = deriver.derive(sharedSecret, "family-1", "device-a", "device-b")

        key.contentKeyBytes()[0] = 0

        assertEquals(
            deriver.derive(sharedSecret, "family-1", "device-a", "device-b"),
            key,
        )
    }

    @Test
    fun rejectsInvalidInputs() {
        assertThrows(IllegalArgumentException::class.java) {
            deriver.derive(ByteArray(0), "family-1", "device-a", "device-b")
        }
        assertThrows(IllegalArgumentException::class.java) {
            deriver.derive(sharedSecret, "", "device-a", "device-b")
        }
        assertThrows(IllegalArgumentException::class.java) {
            deriver.derive(sharedSecret, "family-1", "device-a", "device-a")
        }
    }
}
