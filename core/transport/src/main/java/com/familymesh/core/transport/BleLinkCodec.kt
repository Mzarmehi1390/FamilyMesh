package com.familymesh.core.transport

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/**
 * One BLE link frame: the claimed sender device key ID plus one transport
 * chunk.
 *
 * The BLE link carries the sender identity because a GATT write does not carry
 * an authenticated peer identity. That claim is untrusted: the message layer
 * compares it with the envelope sender and authenticates the content, so a
 * forged claim cannot produce a readable message.
 */
class BleLinkFrame(
    val peerDeviceKeyId: String,
    val frame: MeshFrame,
) {
    init {
        require(peerDeviceKeyId.isNotBlank() &&
            peerDeviceKeyId.length <= BleLinkCodec.MAX_PEER_ID_LENGTH
        ) { "Peer device key ID is empty or too long." }
    }
}

/** Bounded encoding for one BLE link frame. */
object BleLinkCodec {
    const val VERSION = 1
    const val MAX_PEER_ID_LENGTH = 128
    const val MAX_PEER_ID_BYTES = MAX_PEER_ID_LENGTH
    const val MAX_LINK_FRAME_BYTES = MAX_PEER_ID_BYTES + 4 + 4 + 1024

    fun encode(linkFrame: BleLinkFrame): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { data ->
            data.writeInt(VERSION)
            val peerIdBytes = linkFrame.peerDeviceKeyId.toByteArray(Charsets.UTF_8)
            require(peerIdBytes.isNotEmpty() && peerIdBytes.size <= MAX_PEER_ID_BYTES) {
                "Peer device key ID is empty or too large."
            }
            data.writeInt(peerIdBytes.size)
            data.write(peerIdBytes)
            data.write(MeshFrameCodec.encode(linkFrame.frame))
        }
        val bytes = output.toByteArray()
        require(bytes.size <= MAX_LINK_FRAME_BYTES) { "Link frame is too large." }
        return bytes
    }

    fun decode(bytes: ByteArray): BleLinkFrame {
        require(bytes.isNotEmpty() && bytes.size <= MAX_LINK_FRAME_BYTES) {
            "Link frame is empty or too large."
        }
        val input = DataInputStream(ByteArrayInputStream(bytes))
        require(input.readInt() == VERSION) { "Unsupported link frame version." }
        val peerIdLength = input.readInt()
        require(peerIdLength in 1..MAX_PEER_ID_BYTES) { "Invalid peer identity length." }
        val peerIdBytes = ByteArray(peerIdLength)
        input.readFully(peerIdBytes)
        val peerId = Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(peerIdBytes))
            .toString()
        val remaining = ByteArray(input.available())
        input.readFully(remaining)
        return BleLinkFrame(peerId, MeshFrameCodec.decode(remaining))
    }
}
