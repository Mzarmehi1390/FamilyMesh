package com.familymesh.core.transport

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class LinkFrameStreamTest {

    private val transferId = ByteArray(MeshFrameCodec.TRANSFER_ID_LENGTH_BYTES) { index -> index.toByte() }

    @Test
    fun roundTripsTwoFramesBackToBack() {
        val output = ByteArrayOutputStream()
        val first = MeshLinkFrame(
            "device-a",
            MeshFrame(transferId, index = 0, totalChunks = 2, payload = ByteArray(16) { 0x11 }),
        )
        val second = MeshLinkFrame(
            "device-b",
            MeshFrame(transferId, index = 1, totalChunks = 2, payload = ByteArray(16) { 0x22 }),
        )

        LinkFrameStream.write(output, first)
        LinkFrameStream.write(output, second)

        val input = ByteArrayInputStream(output.toByteArray())
        val readFirst = LinkFrameStream.read(input)
        val readSecond = LinkFrameStream.read(input)

        assertEquals("device-a", readFirst?.peerDeviceKeyId)
        assertEquals(0, readFirst?.frame?.index)
        assertArrayEquals(first.frame.payload, readFirst?.frame?.payload)
        assertEquals("device-b", readSecond?.peerDeviceKeyId)
        assertEquals(1, readSecond?.frame?.index)
        assertArrayEquals(second.frame.payload, readSecond?.frame?.payload)
        assertNull(LinkFrameStream.read(input))
    }

    @Test
    fun anEmptyStreamEndsCleanly() {
        assertNull(LinkFrameStream.read(ByteArrayInputStream(ByteArray(0))))
    }

    @Test
    fun aFrameCutInHalfIsAnError() {
        val output = ByteArrayOutputStream()
        LinkFrameStream.write(
            output,
            MeshLinkFrame("device-a", MeshFrame(transferId, 0, 1, ByteArray(32) { 0x33 })),
        )
        val written = output.toByteArray()

        assertThrows(Exception::class.java) {
            LinkFrameStream.read(ByteArrayInputStream(written.copyOf(written.size - 8)))
        }
    }

    @Test
    fun anOversizedLengthIsRefused() {
        val header = ByteArray(4)
        header[0] = 0x7f.toByte()

        assertThrows(IllegalArgumentException::class.java) {
            LinkFrameStream.read(ByteArrayInputStream(header))
        }
    }
}
