package com.familymesh.core.transport

import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.ByteString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Two relay transports over one fake relay: the frame one device sends must
 * arrive at the other with the exact bytes and the claimed sender ID, which is
 * the whole contract this transport adds on top of any byte pipe.
 */
class InternetRelayTransportTest {
    private val server = MockWebServer()

    /** A minimal relay: registers sockets by their hello sender and forwards. */
    private fun startRelay(connections: Int = 2) {
        val sockets = ConcurrentHashMap<String, WebSocket>()
        repeat(connections) {
            server.enqueue(
                MockResponse().withWebSocketUpgrade(object : WebSocketListener() {
                    override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                        val parsed = parse(bytes.toByteArray()) ?: return
                        // The hello frame is empty-payload with target == sender.
                        if (parsed.targetId == parsed.senderId && parsed.payload.isEmpty()) {
                            sockets[parsed.senderId] = webSocket
                            return
                        }
                        sockets[parsed.senderId] = webSocket
                        sockets[parsed.targetId]?.send(bytes)
                    }
                }),
            )
        }
        server.start()
    }

    private data class Parsed(val senderId: String, val targetId: String, val payload: ByteArray)

    private fun parse(bytes: ByteArray): Parsed? {
        if (bytes.size < 3 || bytes[0] != 1.toByte()) return null
        val senderLen = ((bytes[1].toInt() and 0xFF) shl 8) or (bytes[2].toInt() and 0xFF)
        var offset = 3
        if (bytes.size < offset + senderLen) return null
        val sender = String(bytes, offset, senderLen, Charsets.UTF_8)
        offset += senderLen
        if (bytes.size < offset + 2) return null
        val targetLen = ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
        offset += 2
        if (bytes.size < offset + targetLen) return null
        val target = String(bytes, offset, targetLen, Charsets.UTF_8)
        offset += targetLen
        return Parsed(sender, target, bytes.copyOfRange(offset, bytes.size))
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    @Test
    fun aFrameSentByOneDeviceArrivesAtTheOtherUnchanged() {
        startRelay()
        val url = server.url("/v1/relay").toString()
        val payload = "FMM1.test-envelope".toByteArray(Charsets.UTF_8)
        val client = OkHttpClient()

        runBlocking {
            val guest = InternetRelayTransport(url, "device-guest")
            val owner = InternetRelayTransport(url, "device-owner")
            try {
                guest.start()
                owner.start()
                assertEquals(
                    "guest state",
                    MeshTransportState.RUNNING,
                    guest.state.first(),
                )
                assertEquals(
                    "owner state",
                    MeshTransportState.RUNNING,
                    owner.state.first(),
                )

                val received = CompletableDeferred<MeshInboundPayload>()
                val collectJob = launch {
                    // The hello frames echo back as self-frames and are dropped
                    // by the transport itself; only the guest's data frame is
                    // emitted to the owner.
                    owner.observeInbound().collect { received.complete(it) }
                }

                // The relay registers each socket when its hello arrives; the
                // registration races this device's first send, so the send is
                // retried until the peer's socket is on file.
                var result: MeshSendResult = MeshSendResult.PeerUnavailable
                val deadline = System.currentTimeMillis() + 10_000L
                while (result != MeshSendResult.Sent && System.currentTimeMillis() < deadline) {
                    result = guest.send("device-owner", payload)
                    if (result != MeshSendResult.Sent) delay(100)
                }
                assertEquals("send result; guest state ${guest.state.value}", MeshSendResult.Sent, result)

                val inbound = withTimeout(10_000L) { received.await() }
                assertEquals("device-guest", inbound.peerDeviceKeyId)
                assertTrue(payload.contentEquals(inbound.payload))
                collectJob.cancel()
            } finally {
                guest.stop()
                owner.stop()
            }
        }
        client.dispatcher.executorService.shutdown()
    }
}
