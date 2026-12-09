package com.familymesh.core.transport

import kotlinx.coroutines.flow.Flow

/** Observable state of one mesh transport. */
enum class MeshTransportState {
    STOPPED,
    RUNNING,
    FAILED,
}

/**
 * A peer the transport can currently reach.
 *
 * The device key ID identifies the peer device identity; it is not a display
 * name and it is not proof of family membership. Callers must still resolve
 * the peer from a verified authenticated-device record.
 */
class MeshPeer(
    val deviceKeyId: String,
    val lastSeenEpochMillis: Long,
) {
    init {
        require(deviceKeyId.isNotBlank() && deviceKeyId.length <= MAX_ID_LENGTH) {
            "Peer device key ID is empty or too long."
        }
        require(lastSeenEpochMillis >= 0L) { "Last-seen time must not be negative." }
    }

    override fun equals(other: Any?): Boolean =
        other is MeshPeer &&
            deviceKeyId == other.deviceKeyId &&
            lastSeenEpochMillis == other.lastSeenEpochMillis

    override fun hashCode(): Int =
        31 * deviceKeyId.hashCode() + lastSeenEpochMillis.hashCode()

    companion object {
        const val MAX_ID_LENGTH = 128
    }
}

/** One complete transfer payload received from one peer link. */
class MeshInboundPayload(
    val peerDeviceKeyId: String,
    payload: ByteArray,
) {
    private val bytes = payload.copyOf()

    val payload: ByteArray get() = bytes.copyOf()

    init {
        require(peerDeviceKeyId.isNotBlank()) { "Peer device key ID must not be blank." }
        require(bytes.isNotEmpty() && bytes.size <= MeshFrameCodec.MAX_PAYLOAD_BYTES) {
            "Inbound payload is empty or too large."
        }
    }

    override fun equals(other: Any?): Boolean =
        other is MeshInboundPayload &&
            peerDeviceKeyId == other.peerDeviceKeyId &&
            bytes.contentEquals(other.bytes)

    override fun hashCode(): Int =
        31 * peerDeviceKeyId.hashCode() + bytes.contentHashCode()
}

/** Result of handing one payload to a transport. */
sealed interface MeshSendResult {
    /** The payload left this device; delivery is not guaranteed by the transport. */
    data object Sent : MeshSendResult

    /** The peer is not currently reachable on this transport. */
    data object PeerUnavailable : MeshSendResult

    /** The transport refused the payload because of its size or state. */
    data object PayloadRejected : MeshSendResult
}

/**
 * Peer-to-peer transport boundary for sealed message envelopes.
 *
 * Implementations carry opaque bytes over one serverless link (BLE or Wi-Fi
 * Direct), fragment and reassemble them, and never see plaintext.
 * [observeInbound] emits one complete payload per transfer, never a chunk. A
 * transport may drop, delay, replay, or reorder transfers; the message layer
 * must treat every byte it delivers as untrusted input.
 */
interface MeshTransport {
    val state: Flow<MeshTransportState>

    fun observePeers(): Flow<List<MeshPeer>>

    fun observeInbound(): Flow<MeshInboundPayload>

    suspend fun start()

    suspend fun stop()

    suspend fun send(peerDeviceKeyId: String, payload: ByteArray): MeshSendResult
}
