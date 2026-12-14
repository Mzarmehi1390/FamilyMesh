package com.familymesh.core.transport

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The relay transport's contract on top of any byte pipe: a routed frame
 * arrives with the exact payload and the claimed sender ID, and a start
 * without a reachable relay fails closed.
 */
class InternetRelayTransportTest {
    private val server = MockWebServer()

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    private fun frame(senderId: String, targetId: String, payload: ByteArray): ByteString {
        val senderBytes = senderId.toByteArray(Charsets.UTF_8)
        val targetBytes = targetId.toByteArray(Charsets.UTF_8)
        val out = ByteArray(1 + 2 + senderBytes.size + 2 + targetBytes.size + payload.size)
        var offset = 0
        out[offset++] = 1
        out[offset++] = (senderBytes.size shr 8).toByte()
        out[offset++] = senderBytes.size.toByte()
        senderBytes.copyInto(out, offset); offset += senderBytes.size
        out[offset++] = (targetBytes.size shr 8).toByte()
        out[offset++] = targetBytes.size.toByte()
        targetBytes.copyInto(out, offset); offset += targetBytes.size
        payload.copyInto(out, offset)
        return out.toByteString()
    }

    @Test
    fun aRoutedFrameArrivesWithTheExactPayloadAndSender() {
        val knownPayload = "FMM1.test-envelope".toByteArray(Charsets.UTF_8)
        // The fake relay answers the device's hello with one routed frame that
        // claims to come from the peer — the claim the transport must surface,
        // not trust.
        server.enqueue(
            MockResponse().withWebSocketUpgrade(object : WebSocketListener() {
                override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                    webSocket.send(
                        frame(
                            senderId = "device-owner",
                            targetId = "device-guest",
                            payload = knownPayload,
                        ),
                    )
                }
            }),
        )
        server.start()
        val transport = InternetRelayTransport(
            endpoint = server.url("/v1/relay").toString(),
            localDeviceKeyId = "device-guest",
        )

        runBlocking {
            // Subscribe before start(): the relay answers the hello within
            // milliseconds, and a SharedFlow without replay drops a frame that
            // no collector is on yet. UNDISPATCHED guarantees the collect has
            // subscribed before start() can emit anything.
            val received = CompletableDeferred<MeshInboundPayload>()
            val collectJob = launch(start = CoroutineStart.UNDISPATCHED) {
                transport.observeInbound().collect { received.complete(it) }
            }
            try {
                transport.start()
                assertEquals(MeshTransportState.RUNNING, transport.state.first())

                val inbound = withTimeout(10_000L) { received.await() }
                // Short, prefixed messages so the CI annotation extraction
                // shows exactly which expectation broke and with what.
                if (inbound.peerDeviceKeyId != "device-owner") {
                    throw AssertionError("S:${inbound.peerDeviceKeyId}")
                }
                if (!knownPayload.contentEquals(inbound.payload)) {
                    throw AssertionError(
                        "P:${inbound.payload.size}:${inbound.payload.decodeToString().take(40)}",
                    )
                }
            } finally {
                transport.stop()
                collectJob.cancel()
            }
        }
    }

    @Test
    fun aStartWithoutReachableRelayFailsClosed() {
        // Port 1 on localhost: nothing listens there.
        val transport = InternetRelayTransport(
            endpoint = "ws://127.0.0.1:1/v1/relay",
            localDeviceKeyId = "device-guest",
            connectTimeoutMillis = 2_000L,
        )

        runBlocking {
            try {
                transport.start()
                assertEquals(MeshTransportState.FAILED, transport.state.first())
            } finally {
                transport.stop()
            }
        }
    }
}
