package com.familymesh.core.transport

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The LAN tunnel's contract: two transports on loopback find one link, and an
 * envelope crosses it with the exact bytes and the claimed sender — the same
 * way the BLE and Wi-Fi Direct tests hold their links to account. Discovery
 * itself is UDP broadcast on real hardware; here the transports join through
 * the direct dial the discovery loop drives.
 */
class LanTcpMeshTransportTest {

    private val transports = mutableListOf<LanTcpMeshTransport>()

    @After
    fun tearDown() {
        transports.forEach { transport ->
            runCatching { kotlinx.coroutines.runBlocking { transport.stop() } }
        }
    }

    @Test
    fun anAnnounceRoundTripsAndRejectsGarbage() {
        val encoded = LanTcpMeshTransport.LanTcpAnnounce.encode("device-owner", 8992)
        val announce = LanTcpMeshTransport.LanTcpAnnounce.decode(encoded)
        assertEquals("device-owner", announce?.deviceKeyId)
        assertEquals(8992, announce?.tcpPort)
        // Anything else — a truncated, oversized, or foreign packet — is
        // refused, because it may be noise from another app's broadcast.
        assertNull(LanTcpMeshTransport.LanTcpAnnounce.decode(byteArrayOf(0x46, 0x4D, 0x4C)))
        assertNull(
            LanTcpMeshTransport.LanTcpAnnounce.decode(
                ByteArray(LanTcpMeshTransport.LanTcpAnnounce.MAX_ANNOUNCE_BYTES + 1),
            ),
        )
        val foreign = encoded.copyOf()
        foreign[0] = 0x00
        assertNull(LanTcpMeshTransport.LanTcpAnnounce.decode(foreign))
    }

    @Test
    fun twoTransportsExchangeExactBytesThroughOneDirectTunnel() {
        val knownPayload = "FMM1.test-envelope".toByteArray(Charsets.UTF_8)
        val owner = LanTcpMeshTransport(
            localDeviceKeyId = "device-owner",
            tcpPort = 0,
            discoveryPort = 0,
        )
        val guest = LanTcpMeshTransport(
            localDeviceKeyId = "device-guest",
            tcpPort = 0,
            discoveryPort = 0,
        )
        transports += owner
        transports += guest

        runBlocking {
            val toOwner = CompletableDeferred<MeshInboundPayload>()
            val toGuest = CompletableDeferred<MeshInboundPayload>()
            // Subscribe before the link can carry anything, the same way the
            // relay test does: a channel emits to a collector only once one
            // is subscribed.
            val ownerCollect = launch(start = CoroutineStart.UNDISPATCHED) {
                owner.observeInbound().collect { toOwner.complete(it) }
            }
            val guestCollect = launch(start = CoroutineStart.UNDISPATCHED) {
                guest.observeInbound().collect { toGuest.complete(it) }
            }
            try {
                owner.start()
                guest.start()
                assertEquals(MeshTransportState.RUNNING, owner.state.first())
                assertEquals(MeshTransportState.RUNNING, guest.state.first())

                // The dial the discovery loop would make: the guest joins the
                // owner's announced port.
                guest.connectPeer("127.0.0.1", owner.localTcpPort())
                withTimeout(15_000L) {
                    while (owner.observePeers().first().none { it.deviceKeyId == "device-guest" }) {
                        delay(50)
                    }
                    while (guest.observePeers().first().none { it.deviceKeyId == "device-owner" }) {
                        delay(50)
                    }
                }

                assertEquals(
                    MeshSendResult.Sent,
                    guest.send("device-owner", knownPayload),
                )
                val inbound = withTimeout(10_000L) { toOwner.await() }
                if (inbound.peerDeviceKeyId != "device-guest") {
                    throw AssertionError("S:${inbound.peerDeviceKeyId}")
                }
                if (!knownPayload.contentEquals(inbound.payload)) {
                    throw AssertionError(
                        "P:${inbound.payload.size}:${inbound.payload.decodeToString().take(40)}",
                    )
                }

                // The tunnel is bidirectional: the owner answers through the
                // same link the guest opened.
                assertEquals(
                    MeshSendResult.Sent,
                    owner.send("device-guest", "FMM1.test-reply".toByteArray(Charsets.UTF_8)),
                )
                val reply = withTimeout(10_000L) { toGuest.await() }
                assertEquals("device-owner", reply.peerDeviceKeyId)
                assertEquals("FMM1.test-reply", reply.payload.decodeToString())
            } finally {
                ownerCollect.cancel()
                guestCollect.cancel()
                owner.stop()
                guest.stop()
            }
        }
    }
}
