package com.familymesh.core.transport

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MeshLinkCodecTest {

    private val transferId = ByteArray(MeshFrameCodec.TRANSFER_ID_LENGTH_BYTES) { index -> index.toByte() }

    @Test
    fun roundTripsThePeerIdentityAndTheChunk() {
        val frame = MeshFrame(
            transferId = transferId,
            index = 1,
            totalChunks = 3,
            payload = ByteArray(64) { index -> index.toByte() },
        )

        val decoded = MeshLinkCodec.decode(
            MeshLinkCodec.encode(MeshLinkFrame("device-a", frame))
        )

        assertEquals("device-a", decoded.peerDeviceKeyId)
        assertEquals(frame.index, decoded.frame.index)
        assertEquals(frame.totalChunks, decoded.frame.totalChunks)
        assertArrayEquals(frame.payload, decoded.frame.payload)
        assertArrayEquals(transferId, decoded.frame.transferId)
    }

    @Test
    fun roundTripsAPersianPeerIdentity() {
        val frame = MeshFrame(transferId, index = 0, totalChunks = 1, payload = ByteArray(8))

        val decoded = MeshLinkCodec.decode(
            MeshLinkCodec.encode(MeshLinkFrame("دستگاه-دیگری", frame))
        )

        assertEquals("دستگاه-دیگری", decoded.peerDeviceKeyId)
    }

    @Test
    fun rejectsAnotherVersion() {
        val encoded = MeshLinkCodec.encode(
            MeshLinkFrame("device-a", MeshFrame(transferId, 0, 1, ByteArray(8)))
        )
        encoded[3] = 0x02.toByte()

        assertThrows(IllegalArgumentException::class.java) {
            MeshLinkCodec.decode(encoded)
        }
    }

    @Test
    fun rejectsTruncatedOrTrailingBytes() {
        val encoded = MeshLinkCodec.encode(
            MeshLinkFrame("device-a", MeshFrame(transferId, 0, 1, ByteArray(8)))
        )

        assertThrows(Exception::class.java) {
            MeshLinkCodec.decode(encoded.copyOf(encoded.size - 4))
        }
        assertThrows(IllegalArgumentException::class.java) {
            MeshLinkCodec.decode(encoded + byteArrayOf(0x01))
        }
    }

    @Test
    fun rejectsAnInvalidPeerIdentityLength() {
        val encoded = MeshLinkCodec.encode(
            MeshLinkFrame("device-a", MeshFrame(transferId, 0, 1, ByteArray(8)))
        )
        encoded[7] = 0x00.toByte()

        assertThrows(IllegalArgumentException::class.java) {
            MeshLinkCodec.decode(encoded)
        }
    }
}
