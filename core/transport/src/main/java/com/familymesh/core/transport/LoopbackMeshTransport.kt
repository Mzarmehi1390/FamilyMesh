package com.familymesh.core.transport

import java.security.SecureRandom
import java.util.Locale
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * In-process transport used for unit tests and for validating the framing
 * layer without a radio.
 *
 * It preserves the real boundary: chunks are encoded, delivered, and
 * reassembled before they reach the inbound flow, exactly as a BLE or Wi-Fi
 * Direct link must behave. It performs no discovery, no encryption, and no
 * network I/O, and it is not a shipping transport.
 */
class LoopbackMeshTransport private constructor(
    private val localDeviceKeyId: String,
    private val peerDeviceKeyId: String,
) : MeshTransport {

    private val stateFlow = MutableStateFlow(MeshTransportState.STOPPED)
    private val peersFlow = MutableStateFlow<List<MeshPeer>>(emptyList())
    private val inboundChannel = Channel<MeshInboundPayload>(capacity = INBOUND_CAPACITY)
    private val assemblers = mutableMapOf<String, MeshFrameAssembler>()
    private var remote: LoopbackMeshTransport? = null

    override val state: Flow<MeshTransportState> = stateFlow.asStateFlow()

    override fun observePeers(): Flow<List<MeshPeer>> = peersFlow.asStateFlow()

    override fun observeInbound(): Flow<MeshInboundPayload> = inboundChannel.receiveAsFlow()

    override suspend fun start() {
        if (stateFlow.value == MeshTransportState.RUNNING) return
        stateFlow.value = MeshTransportState.RUNNING
        peersFlow.value = listOf(MeshPeer(peerDeviceKeyId, System.currentTimeMillis()))
    }

    override suspend fun stop() {
        stateFlow.value = MeshTransportState.STOPPED
        peersFlow.value = emptyList()
    }

    override suspend fun send(peerDeviceKeyId: String, payload: ByteArray): MeshSendResult {
        if (peerDeviceKeyId != this.peerDeviceKeyId) return MeshSendResult.PeerUnavailable
        if (stateFlow.value != MeshTransportState.RUNNING) return MeshSendResult.PeerUnavailable
        if (payload.isEmpty() || payload.size > MeshFrameCodec.MAX_PAYLOAD_BYTES) {
            return MeshSendResult.PayloadRejected
        }
        val peerTransport = remote ?: return MeshSendResult.PeerUnavailable
        if (peerTransport.stateFlow.value != MeshTransportState.RUNNING) {
            return MeshSendResult.PeerUnavailable
        }

        val transferId = ByteArray(MeshFrameCodec.TRANSFER_ID_LENGTH_BYTES)
        SecureRandom().nextBytes(transferId)
        MeshFrameCodec.fragment(payload, transferId).forEach { frame ->
            peerTransport.acceptFrame(localDeviceKeyId, frame)
        }
        return MeshSendResult.Sent
    }

    /**
     * Reassembles frames before they reach [observeInbound], so callers never
     * see a chunk of a payload.
     */
    private suspend fun acceptFrame(peerDeviceKeyId: String, frame: MeshFrame) {
        val key = frame.transferId.toHexKey()
        val assembler = assemblers.getOrPut(key) { MeshFrameAssembler(frame.transferId) }
        val payload = assembler.accept(frame) ?: return
        assemblers.remove(key)
        inboundChannel.send(
            MeshInboundPayload(peerDeviceKeyId = peerDeviceKeyId, payload = payload)
        )
    }

    private fun linkTo(other: LoopbackMeshTransport) {
        remote = other
    }

    companion object {
        private const val INBOUND_CAPACITY = 256

        /** Creates two connected endpoints identified by their device key IDs. */
        fun createPair(
            firstDeviceKeyId: String,
            secondDeviceKeyId: String,
        ): Pair<LoopbackMeshTransport, LoopbackMeshTransport> {
            require(firstDeviceKeyId != secondDeviceKeyId) {
                "Loopback peers must use distinct device key IDs."
            }
            val first = LoopbackMeshTransport(firstDeviceKeyId, secondDeviceKeyId)
            val second = LoopbackMeshTransport(secondDeviceKeyId, firstDeviceKeyId)
            first.linkTo(second)
            second.linkTo(first)
            return first to second
        }
    }
}

private fun ByteArray.toHexKey(): String =
    joinToString(separator = "") { String.format(Locale.ROOT, "%02x", it.toInt() and 0xff) }

