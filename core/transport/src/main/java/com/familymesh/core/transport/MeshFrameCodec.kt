package com.familymesh.core.transport

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

/**
 * One bounded transport chunk.
 *
 * A single message envelope is larger than one link-layer packet, so it is
 * split into ordered chunks that carry a random transfer ID. The chunk payload
 * is opaque to the transport; message confidentiality and authenticity come
 * from the sealed envelope inside it, never from the transport.
 */
class MeshFrame(
    transferId: ByteArray,
    val index: Int,
    val totalChunks: Int,
    payload: ByteArray,
) {
    private val transferIdValue = transferId.copyOf()
    private val payloadValue = payload.copyOf()

    val transferId: ByteArray get() = transferIdValue.copyOf()
    val payload: ByteArray get() = payloadValue.copyOf()

    init {
        require(transferIdValue.size == MeshFrameCodec.TRANSFER_ID_LENGTH_BYTES) {
            "Transfer ID has an unsupported length."
        }
        require(totalChunks in 1..MeshFrameCodec.MAX_CHUNKS) { "Chunk count is outside the supported range." }
        require(index in 0 until totalChunks) { "Chunk index is outside its transfer." }
        require(payloadValue.isNotEmpty() && payloadValue.size <= MeshFrameCodec.MAX_CHUNK_BYTES) {
            "Chunk payload is empty or too large."
        }
    }
}

/**
 * Bounded binary framing for one mesh transport link.
 *
 * The frame is deliberately small so it fits a negotiated BLE MTU or a
 * Wi-Fi Direct stream. A transport that changes the bytes of a frame makes
 * reassembly fail; it cannot change decrypted content, because the message
 * envelope is authenticated end to end.
 */
object MeshFrameCodec {
    const val VERSION = 1
    const val TRANSFER_ID_LENGTH_BYTES = 16
    const val MAX_CHUNK_BYTES = 512
    const val MAX_CHUNKS = 256
    const val MAX_PAYLOAD_BYTES = MAX_CHUNK_BYTES * MAX_CHUNKS
    private const val HEADER_BYTES = 4 + TRANSFER_ID_LENGTH_BYTES + 4 + 4 + 4
    private const val MIN_FRAME_BYTES = HEADER_BYTES + 1
    private const val MAX_FRAME_BYTES = HEADER_BYTES + MAX_CHUNK_BYTES

    fun encode(frame: MeshFrame): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { data ->
            data.writeInt(VERSION)
            data.write(frame.transferId)
            data.writeInt(frame.index)
            data.writeInt(frame.totalChunks)
            data.writeInt(frame.payload.size)
            data.write(frame.payload)
        }
        return output.toByteArray()
    }

    fun decode(encoded: ByteArray): MeshFrame {
        require(encoded.size in MIN_FRAME_BYTES..MAX_FRAME_BYTES) {
            "Mesh frame is outside the supported size."
        }
        val input = DataInputStream(ByteArrayInputStream(encoded))
        require(input.readInt() == VERSION) { "Unsupported mesh frame version." }
        val transferId = ByteArray(TRANSFER_ID_LENGTH_BYTES)
        input.readFully(transferId)
        val index = input.readInt()
        val totalChunks = input.readInt()
        val payloadLength = input.readInt()
        require(payloadLength in 1..MAX_CHUNK_BYTES) { "Invalid mesh frame payload length." }
        val payload = ByteArray(payloadLength)
        input.readFully(payload)
        require(input.available() == 0) { "Mesh frame contains trailing data." }
        return MeshFrame(transferId, index, totalChunks, payload)
    }

    /**
     * Splits one envelope payload into ordered chunks.
     *
     * [chunkSize] is the largest payload a caller wants on its link; it must
     * stay within [MAX_CHUNK_BYTES].
     */
    fun fragment(
        payload: ByteArray,
        transferId: ByteArray,
        chunkSize: Int = MAX_CHUNK_BYTES,
    ): List<MeshFrame> {
        require(payload.isNotEmpty() && payload.size <= MAX_PAYLOAD_BYTES) {
            "Payload is empty or too large."
        }
        require(transferId.size == TRANSFER_ID_LENGTH_BYTES) {
            "Transfer ID has an unsupported length."
        }
        require(chunkSize in 1..MAX_CHUNK_BYTES) { "Chunk size is outside the supported range." }
        val totalChunks = (payload.size + chunkSize - 1) / chunkSize
        require(totalChunks <= MAX_CHUNKS) { "Payload needs too many chunks." }
        return (0 until totalChunks).map { index ->
            val start = index * chunkSize
            val end = minOf(start + chunkSize, payload.size)
            MeshFrame(
                transferId = transferId,
                index = index,
                totalChunks = totalChunks,
                payload = payload.copyOfRange(start, end),
            )
        }
    }
}

/**
 * Reassembles the chunks of exactly one transfer.
 *
 * Duplicate chunks, a changed chunk count, an out-of-range index, and a total
 * size above [MeshFrameCodec.MAX_PAYLOAD_BYTES] are rejected. The assembler
 * does not authenticate the payload; it only restores its byte order.
 */
class MeshFrameAssembler(transferId: ByteArray) {
    private val expectedTransferId = transferId.copyOf()
    private val chunks = mutableMapOf<Int, ByteArray>()
    private var expectedChunks: Int? = null
    private var receivedBytes = 0

    init {
        require(expectedTransferId.size == MeshFrameCodec.TRANSFER_ID_LENGTH_BYTES) {
            "Transfer ID has an unsupported length."
        }
    }

    val isComplete: Boolean
        get() = expectedChunks?.let { chunks.size == it } ?: false

    /** Returns the complete payload once every chunk has arrived, otherwise null. */
    fun accept(frame: MeshFrame): ByteArray? {
        require(frame.transferId.contentEquals(expectedTransferId)) {
            "Frame belongs to another transfer."
        }
        val total = expectedChunks ?: frame.totalChunks.also { expectedChunks = it }
        require(frame.totalChunks == total) { "Chunk count changed during reassembly." }
        require(frame.index < total) { "Chunk index is outside the transfer." }
        require(chunks.put(frame.index, frame.payload) == null) { "Chunk was received twice." }
        receivedBytes += frame.payload.size
        require(receivedBytes <= MeshFrameCodec.MAX_PAYLOAD_BYTES) {
            "Reassembled payload is too large."
        }
        if (chunks.size != total) return null

        val output = ByteArray(receivedBytes)
        var offset = 0
        for (index in 0 until total) {
            val chunk = chunks[index] ?: return null
            chunk.copyInto(output, offset)
            offset += chunk.size
        }
        return output
    }
}
