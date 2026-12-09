package com.familymesh.core.transport

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoopbackMeshTransportTest {

    @Test
    fun deliversAFragmentedPayloadBetweenEndpoints() = runBlocking {
        val (sender, receiver) = LoopbackMeshTransport.createPair("device-a", "device-b")
        sender.start()
        receiver.start()
        val payload = ByteArray(1200) { index -> (index % 251).toByte() }

        assertEquals(MeshSendResult.Sent, sender.send("device-b", payload))

        val inbound = withTimeout(5_000) { receiver.observeInbound().first() }

        assertEquals("device-a", inbound.peerDeviceKeyId)
        assertArrayEquals(payload, inbound.payload)
    }

    @Test
    fun reportsThePeerOnlyWhileRunning() = runBlocking {
        val (first, second) = LoopbackMeshTransport.createPair("device-a", "device-b")

        first.start()
        second.start()
        assertEquals(listOf("device-b"), first.observePeers().first().map { it.deviceKeyId })

        first.stop()
        second.stop()
        assertTrue(first.observePeers().first().isEmpty())
    }

    @Test
    fun refusesToSendToAnUnknownPeer() = runBlocking {
        val (first, second) = LoopbackMeshTransport.createPair("device-a", "device-b")
        first.start()
        second.start()

        assertEquals(MeshSendResult.PeerUnavailable, first.send("device-c", byteArrayOf(1)))
    }

    @Test
    fun refusesToSendWhileStopped() = runBlocking {
        val (first, second) = LoopbackMeshTransport.createPair("device-a", "device-b")

        assertEquals(MeshSendResult.PeerUnavailable, first.send("device-b", byteArrayOf(1)))
    }

    @Test
    fun rejectsAnOversizedPayload() = runBlocking {
        val (first, second) = LoopbackMeshTransport.createPair("device-a", "device-b")
        first.start()
        second.start()

        assertEquals(
            MeshSendResult.PayloadRejected,
            first.send("device-b", ByteArray(MeshFrameCodec.MAX_PAYLOAD_BYTES + 1)),
        )
    }
}
