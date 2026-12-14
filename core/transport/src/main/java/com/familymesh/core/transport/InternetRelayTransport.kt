package com.familymesh.core.transport

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString

/**
 * The internet relay transport (ADR 0038): one WebSocket to a relay endpoint,
 * carrying the same opaque payloads every other transport carries. The relay is
 * an untrusted byte pipe: it routes frames between devices and never decrypts
 * anything, so confidentiality and authenticity still come from the sealed
 * envelope and the signed artifacts alone.
 *
 * Wire format (binary WebSocket messages):
 *
 * ```
 * [1 byte version][2 bytes sender-ID length][sender ID]
 * [2 bytes target-ID length][target ID][payload]
 * ```
 *
 * The sender and the target both ride the frame: the relay routes by the
 * target, and the recipient reads the sender from the frame itself. The
 * message layer compares that claim with the envelope
 * sender exactly as it does for BLE and Wi-Fi Direct. A relay that strips the
 * header or substitutes bytes produces a refusal, not a readable message.
 *
 * The endpoint must be configured before start(); without one the transport
 * fails closed (`FAILED`, every send `PeerUnavailable`) and the app falls back
 * to the radio links or the queued retry.
 */
class InternetRelayTransport(
    private val endpoint: String,
    private val localDeviceKeyId: String,
    private val connectTimeoutMillis: Long = DEFAULT_CONNECT_TIMEOUT_MILLIS,
) : MeshTransport {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateFlow = MutableStateFlow(MeshTransportState.STOPPED)
    private val peersFlow = MutableStateFlow<List<MeshPeer>>(emptyList())
    private val inboundFlow = MutableSharedFlow<MeshInboundPayload>(extraBufferCapacity = 64)
    private val lastSeen = ConcurrentHashMap<String, Long>()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(connectTimeoutMillis, TimeUnit.MILLISECONDS)
        .pingInterval(PING_INTERVAL_SECONDS, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null

    override val state: StateFlow<MeshTransportState> = stateFlow.asStateFlow()
    override fun observePeers(): Flow<List<MeshPeer>> = peersFlow.asStateFlow()
    override fun observeInbound(): Flow<MeshInboundPayload> = inboundFlow.asSharedFlow()

    override suspend fun start() {
        if (stateFlow.value == MeshTransportState.RUNNING) return
        stateFlow.value = MeshTransportState.STOPPED
        // A refused or dead relay surfaces as an exception inside the opening;
        // the contract is fail-closed, not a crash.
        val opened = withTimeoutOrNull(connectTimeoutMillis) {
            runCatching { openWebSocket() }.getOrNull()
        } ?: run {
            stateFlow.value = MeshTransportState.FAILED
            return
        }
        webSocket = opened
        stateFlow.value = MeshTransportState.RUNNING
    }

    private suspend fun openWebSocket(): WebSocket =
        suspendCancellableCoroutine { continuation ->
            val request = Request.Builder()
                .url(endpoint)
                .build()
            val socket = client.newWebSocket(
                request,
                object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        // The hello frame claims this device's identity, so the
                        // relay can route frames to it; the claim stays untrusted.
                        val hello = frame(localDeviceKeyId, localDeviceKeyId, ByteArray(0))
                        if (webSocket.send(hello)) {
                            if (continuation.isActive) continuation.resumeWith(Result.success(webSocket))
                        } else {
                            if (continuation.isActive) continuation.resumeWith(Result.failure(IllegalStateException("Relay closed the hello frame")))
                        }
                    }

                    override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                        val parsed = parseFrame(bytes.toByteArray()) ?: return
                        if (parsed.senderId == localDeviceKeyId) return
                        lastSeen[parsed.senderId] = System.currentTimeMillis()
                        publishPeers()
                        inboundFlow.tryEmit(
                            MeshInboundPayload(
                                peerDeviceKeyId = parsed.senderId,
                                payload = parsed.payload,
                            ),
                        )
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        stateFlow.value = MeshTransportState.FAILED
                        if (continuation.isActive) {
                            continuation.resumeWith(Result.failure(t))
                        }
                    }

                    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                        stateFlow.value = MeshTransportState.STOPPED
                    }
                },
            )
            continuation.invokeOnCancellation { socket.cancel() }
        }

    override suspend fun stop() {
        webSocket?.close(CLOSE_NORMAL, "stop")
        webSocket = null
        stateFlow.value = MeshTransportState.STOPPED
        scope.cancel()
    }

    override suspend fun send(peerDeviceKeyId: String, payload: ByteArray): MeshSendResult {
        if (stateFlow.value != MeshTransportState.RUNNING) return MeshSendResult.PeerUnavailable
        val socket = webSocket ?: return MeshSendResult.PeerUnavailable
        val frame = frame(senderId = localDeviceKeyId, targetId = peerDeviceKeyId, payload = payload)
        return if (socket.send(frame)) {
            MeshSendResult.Sent
        } else {
            MeshSendResult.PeerUnavailable
        }
    }

    private fun publishPeers() {
        peersFlow.value = lastSeen.entries
            .map { (id, seen) -> MeshPeer(deviceKeyId = id, lastSeenEpochMillis = seen) }
            .sortedBy { it.deviceKeyId }
    }

    private data class ParsedFrame(val senderId: String, val payload: ByteArray)

    private fun parseFrame(bytes: ByteArray): ParsedFrame? {
        if (bytes.size < 3) return null
        if (bytes[0] != FRAME_VERSION.toByte()) return null
        val senderLength = ((bytes[1].toInt() and 0xFF) shl 8) or (bytes[2].toInt() and 0xFF)
        if (senderLength <= 0 || bytes.size < 3 + senderLength + 2) return null
        val senderId = String(bytes, 3, senderLength, Charsets.UTF_8)
        if (senderId.isBlank() || senderId.length > MeshPeer.MAX_ID_LENGTH) return null
        var offset = 3 + senderLength
        // The target rides the frame too; this device already knows it is the
        // recipient, so it is skipped, not trusted.
        val targetLength = ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
        offset += 2
        if (targetLength <= 0 || bytes.size < offset + targetLength) return null
        offset += targetLength
        val payload = bytes.copyOfRange(offset, bytes.size)
        return ParsedFrame(senderId, payload)
    }

    private fun frame(senderId: String, targetId: String, payload: ByteArray): ByteString {
        val senderBytes = senderId.toByteArray(Charsets.UTF_8)
        require(senderBytes.isNotEmpty() && senderBytes.size <= MAX_ID_BYTES) {
            "Relay frame sender ID is empty or too long."
        }
        val targetBytes = targetId.toByteArray(Charsets.UTF_8)
        require(targetBytes.isNotEmpty() && targetBytes.size <= MAX_ID_BYTES) {
            "Relay frame target ID is empty or too long."
        }
        require(payload.size in 0..MeshFrameCodec.MAX_PAYLOAD_BYTES) {
            "Relay payload is empty or too large."
        }
        val out = ByteArray(1 + 2 + senderBytes.size + 2 + targetBytes.size + payload.size)
        var offset = 0
        out[offset++] = FRAME_VERSION.toByte()
        out[offset++] = (senderBytes.size shr 8).toByte()
        out[offset++] = senderBytes.size.toByte()
        senderBytes.copyInto(out, offset); offset += senderBytes.size
        out[offset++] = (targetBytes.size shr 8).toByte()
        out[offset++] = targetBytes.size.toByte()
        targetBytes.copyInto(out, offset); offset += targetBytes.size
        payload.copyInto(out, offset)
        return out.toByteString()
    }

    companion object {
        const val DEFAULT_CONNECT_TIMEOUT_MILLIS = 8_000L
        const val PING_INTERVAL_SECONDS = 20L
        const val CLOSE_NORMAL = 1000
        const val FRAME_VERSION = 1
        const val MAX_ID_BYTES = 256
    }
}
