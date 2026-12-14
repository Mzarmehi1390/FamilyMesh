package com.familymesh.core.messaging

import com.familymesh.core.transport.MeshFrameCodec

/**
 * One relay record: a sealed envelope riding through a device that is not its
 * recipient (ADR 0041).
 *
 * Direct sends stay exactly as they were — the sealed envelope is the whole
 * payload. Only a device that forwards an envelope for someone else wraps it
 * in this record, so the middle device can tell "carrying" from "receiving"
 * without any wire change and without decrypting anything.
 *
 * The record is untrusted like every wire artifact: a middle device cannot
 * read the envelope, and it cannot forge one, because the envelope's own
 * authentication covers its sender, recipient, and body. The hop count only
 * bounds how far a relayed copy may travel.
 */
object MeshRelayFrame {
    const val VERSION = 1
    const val MAX_TTL = 7

    /** The largest sealed envelope a relay record may carry. */
    const val MAX_RELAY_PAYLOAD_BYTES = MeshFrameCodec.MAX_PAYLOAD_BYTES

    private const val MAGIC_LENGTH = 4
    private const val TTL_LENGTH = 1
    private val MAGIC = byteArrayOf(
        'F'.code.toByte(),
        'M'.code.toByte(),
        'F'.code.toByte(),
        VERSION.toByte(),
    )

    class RelayRecord(val ttl: Int, val payload: ByteArray) {
        private val payloadValue = payload.copyOf()
        val payloadBytes: ByteArray get() = payloadValue.copyOf()
    }

    fun isRelayRecord(bytes: ByteArray): Boolean {
        if (bytes.size < MAGIC_LENGTH + TTL_LENGTH + 1) return false
        for (index in MAGIC.indices) {
            if (bytes[index] != MAGIC[index]) return false
        }
        return true
    }

    fun encode(ttl: Int, payload: ByteArray): ByteArray {
        require(ttl in 1..MAX_TTL) { "Relay hop count is outside the supported range." }
        require(payload.isNotEmpty() && payload.size <= MAX_RELAY_PAYLOAD_BYTES) {
            "Relay payload is empty or too large."
        }
        val out = ByteArray(MAGIC_LENGTH + TTL_LENGTH + payload.size)
        MAGIC.copyInto(out, 0)
        out[MAGIC_LENGTH] = ttl.toByte()
        payload.copyInto(out, MAGIC_LENGTH + TTL_LENGTH)
        return out
    }

    /** Returns null for any byte array that is not exactly one relay record. */
    fun decode(bytes: ByteArray): RelayRecord? {
        if (!isRelayRecord(bytes)) return null
        val ttl = bytes[MAGIC_LENGTH].toInt() and 0xFF
        if (ttl !in 1..MAX_TTL) return null
        val payload = bytes.copyOfRange(MAGIC_LENGTH + TTL_LENGTH, bytes.size)
        if (payload.isEmpty()) return null
        return RelayRecord(ttl, payload)
    }
}
