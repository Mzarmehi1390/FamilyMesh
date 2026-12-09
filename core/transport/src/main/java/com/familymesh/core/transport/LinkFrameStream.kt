package com.familymesh.core.transport

import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer

/**
 * Length-prefixed framing over one byte stream.
 *
 * A stream transport, unlike a GATT write, has no message boundaries: two
 * frames written back to back arrive as one byte run. Each frame is therefore
 * written as a four-byte big-endian length followed by that many bytes, and is
 * read back only when the whole body has arrived.
 *
 * The framing is bounded by [MAX_FRAME_BYTES], so a peer cannot make this
 * device allocate an arbitrary buffer. The frame content is not authenticated
 * here; the sealed envelope inside it is.
 */
object LinkFrameStream {
    const val MAX_FRAME_BYTES = MeshLinkCodec.MAX_LINK_FRAME_BYTES
    private const val LENGTH_BYTES = 4

    fun write(output: OutputStream, linkFrame: MeshLinkFrame) {
        val bytes = MeshLinkCodec.encode(linkFrame)
        output.write(ByteBuffer.allocate(LENGTH_BYTES).putInt(bytes.size).array())
        output.write(bytes)
        output.flush()
    }

    /** Returns null when the peer closed the stream cleanly between frames. */
    fun read(input: InputStream): MeshLinkFrame? {
        val header = ByteArray(LENGTH_BYTES)
        if (!readFully(input, header)) return null
        val length = ByteBuffer.wrap(header).int
        require(length in 1..MAX_FRAME_BYTES) {
            "Link frame length is outside the supported range."
        }
        val body = ByteArray(length)
        if (!readFully(input, body)) {
            throw EOFException("Stream ended inside a link frame.")
        }
        return MeshLinkCodec.decode(body)
    }

    private fun readFully(input: InputStream, buffer: ByteArray): Boolean {
        var offset = 0
        while (offset < buffer.size) {
            val count = input.read(buffer, offset, buffer.size - offset)
            if (count < 0) {
                if (offset == 0) return false
                throw EOFException("Stream ended inside a link frame.")
            }
            offset += count
        }
        return true
    }
}
