package com.familymesh.core.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SealedMessageTextCodecTest {

    private val message = SealedMessage(
        familySpaceId = "family-1",
        senderDeviceKeyId = "device-a",
        recipientDeviceKeyId = "device-b",
        messageId = "message-1",
        sentAtEpochMillis = 1_760_000_000_000L,
        nonce = ByteArray(AesGcmContentCipher.NONCE_LENGTH_BYTES) { it.toByte() },
        ciphertext = ByteArray(AesGcmContentCipher.TAG_LENGTH_BYTES + 8) { 0x5a.toByte() },
    )

    @Test
    fun roundTripsEveryEnvelopeField() {
        val decoded = SealedMessageTextCodec.decode(SealedMessageTextCodec.encode(message))

        assertEquals(message.familySpaceId, decoded.familySpaceId)
        assertEquals(message.senderDeviceKeyId, decoded.senderDeviceKeyId)
        assertEquals(message.recipientDeviceKeyId, decoded.recipientDeviceKeyId)
        assertEquals(message.messageId, decoded.messageId)
        assertEquals(message.sentAtEpochMillis, decoded.sentAtEpochMillis)
        assertEquals(message.contentType, decoded.contentType)
        assertEquals(message.ratchetCounter, decoded.ratchetCounter)
        assertArrayEquals(message.nonce, decoded.nonce)
        assertArrayEquals(message.ciphertext, decoded.ciphertext)
    }

    @Test
    fun envelopeUsesTheFmm1Prefix() {
        val encoded = SealedMessageTextCodec.encode(message)

        assertEquals(true, encoded.startsWith("FMM1."))
    }

    @Test
    fun rejectsPaddedBase64Url() {
        val encoded = SealedMessageTextCodec.encode(message) + "="

        assertThrows(IllegalArgumentException::class.java) {
            SealedMessageTextCodec.decode(encoded)
        }
    }

    @Test
    fun rejectsAnotherPrefix() {
        assertThrows(IllegalArgumentException::class.java) {
            SealedMessageTextCodec.decode("FMM2.AAAA")
        }
    }

    @Test
    fun rejectsTruncatedPayload() {
        val encoded = SealedMessageTextCodec.encode(message)
        val truncated = encoded.substring(0, encoded.length - 8)

        // Truncation can surface as an unusable length field or as a short read.
        assertThrows(Exception::class.java) {
            SealedMessageTextCodec.decode(truncated)
        }
    }

    @Test
    fun rejectsTrailingData() {
        val payload = java.util.Base64.getUrlDecoder()
            .decode(SealedMessageTextCodec.encode(message).removePrefix("FMM1."))
        val withTrailer = java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString(payload + byteArrayOf(0x00.toByte()))

        assertThrows(IllegalArgumentException::class.java) {
            SealedMessageTextCodec.decode("FMM1.$withTrailer")
        }
    }

    @Test
    fun rejectsInvalidNonceLength() {
        assertThrows(IllegalArgumentException::class.java) {
            SealedMessage(
                familySpaceId = "family-1",
                senderDeviceKeyId = "device-a",
                recipientDeviceKeyId = "device-b",
                messageId = "message-1",
                sentAtEpochMillis = 1L,
                nonce = ByteArray(16),
                ciphertext = ByteArray(AesGcmContentCipher.TAG_LENGTH_BYTES + 1),
            )
        }
    }
}
