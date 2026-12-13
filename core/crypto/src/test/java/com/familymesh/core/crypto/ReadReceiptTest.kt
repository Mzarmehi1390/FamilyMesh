package com.familymesh.core.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * The read receipt's wire format: the peer's report must survive encoding and
 * decoding exactly, and refuse tampering with the domain or the size.
 */
class ReadReceiptTest {
    @Test
    fun encodeDecodeRoundTripsTheReport() {
        val read = ReadReceipt(
            familySpaceId = "family-1",
            readUpToEpochMillis = 1_234_567_890L,
        )

        val decoded = ReadReceipt.decode(read.encode())

        assertEquals("family-1", decoded.familySpaceId)
        assertEquals(1_234_567_890L, decoded.readUpToEpochMillis)
    }

    @Test
    fun trailingDataIsRefused() {
        val bytes = ReadReceipt("family-1", 5_000L).encode()

        assertThrows(IllegalArgumentException::class.java) {
            ReadReceipt.decode(bytes + 0x00)
        }
    }

    @Test
    fun anOversizedReportIsRefused() {
        assertThrows(IllegalArgumentException::class.java) {
            ReadReceipt.decode(ByteArray(ReadReceipt.MAX_READ_BYTES + 1))
        }
    }
}
