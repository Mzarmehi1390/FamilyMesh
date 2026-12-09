package com.familymesh.core.transport

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MeshFrameCodecTest {

    private val transferId = ByteArray(MeshFrameCodec.TRANSFER_ID_LENGTH_BYTES) { index -> index.toByte() }
    private val payload = ByteArray(1200) { index -> (index % 251).toByte() }

    @Test
    fun fragmentsEncodesAndReassemblesOnePayload() {
        val frames = MeshFrameCodec.fragment(payload, transferId)

        assertEquals(3, frames.size)
        val assembler = MeshFrameAssembler(transferId)
        var assembled: ByteArray? = null
        frames.forEach { frame ->
            val decoded = MeshFrameCodec.decode(MeshFrameCodec.encode(frame))
            assertEquals(frame.index, decoded.index)
            assertEquals(frame.totalChunks, decoded.totalChunks)
            assertArrayEquals(frame.payload, decoded.payload)
            assembled = assembler.accept(decoded) ?: assembled
        }

        assertTrue(assembler.isComplete)
        assertArrayEquals(payload, requireNotNull(assembled))
    }

    @Test
    fun fragmentsToACallerChosenChunkSize() {
        val frames = MeshFrameCodec.fragment(payload, transferId, chunkSize = 20)

        assertEquals(60, frames.size)
        assertTrue(frames.all { it.totalChunks == 60 })
        assertArrayEquals(payload, frames.flatMap { it.payload.toList() }.toByteArray())
    }

    @Test
    fun assemblerWaitsForEveryChunk() {
        val frames = MeshFrameCodec.fragment(payload, transferId)
        val assembler = MeshFrameAssembler(transferId)

        assertNull(assembler.accept(frames[1]))
        assertFalse(assembler.isComplete)
        assertNull(assembler.accept(frames[0]))
        assertArrayEquals(payload, requireNotNull(assembler.accept(frames[2])))
    }

    @Test
    fun assemblerRejectsARepeatedChunk() {
        val frames = MeshFrameCodec.fragment(payload, transferId)
        val assembler = MeshFrameAssembler(transferId)
        assembler.accept(frames[0])

        assertThrows(IllegalArgumentException::class.java) {
            assembler.accept(frames[0])
        }
    }

    @Test
    fun assemblerRejectsAnotherTransfer() {
        val assembler = MeshFrameAssembler(transferId)
        val otherTransfer = ByteArray(MeshFrameCodec.TRANSFER_ID_LENGTH_BYTES) { 0x7f.toByte() }

        assertThrows(IllegalArgumentException::class.java) {
            assembler.accept(
                MeshFrame(otherTransfer, index = 0, totalChunks = 1, payload = payload)
            )
        }
    }

    @Test
    fun assemblerRejectsAChangedChunkCount() {
        val assembler = MeshFrameAssembler(transferId)
        assembler.accept(MeshFrameCodec.fragment(payload, transferId)[0])

        assertThrows(IllegalArgumentException::class.java) {
            assembler.accept(
                MeshFrame(transferId, index = 1, totalChunks = 2, payload = payload.copyOf(10))
            )
        }
    }

    @Test
    fun decodeRejectsUnknownVersion() {
        val encoded = MeshFrameCodec.encode(MeshFrameCodec.fragment(payload, transferId).first())
        encoded[3] = 0x02.toByte()

        assertThrows(IllegalArgumentException::class.java) {
            MeshFrameCodec.decode(encoded)
        }
    }

    @Test
    fun decodeRejectsTrailingData() {
        val encoded = MeshFrameCodec.encode(MeshFrameCodec.fragment(payload, transferId).first())

        assertThrows(IllegalArgumentException::class.java) {
            MeshFrameCodec.decode(encoded + byteArrayOf(0x00.toByte()))
        }
    }

    @Test
    fun rejectsAnOversizedPayload() {
        assertThrows(IllegalArgumentException::class.java) {
            MeshFrameCodec.fragment(ByteArray(MeshFrameCodec.MAX_PAYLOAD_BYTES + 1), transferId)
        }
    }

    @Test
    fun rejectsAnInvalidTransferIdOrChunkSize() {
        assertThrows(IllegalArgumentException::class.java) {
            MeshFrameCodec.fragment(payload, ByteArray(8))
        }
        assertThrows(IllegalArgumentException::class.java) {
            MeshFrameCodec.fragment(payload, transferId, chunkSize = MeshFrameCodec.MAX_CHUNK_BYTES + 1)
        }
    }
}
