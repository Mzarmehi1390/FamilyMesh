package com.familymesh.app.mesh

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The P2P wire line's contract: one device key ID and one payload round-trip
 * exactly, and anything that is not one line is refused — the same way every
 * other wire codec in the app refuses noise.
 */
class P2pWireCodecTest {

    @Test
    fun aWireLineRoundTrips() {
        val payload = "FMM1.test-envelope".toByteArray(Charsets.UTF_8)
        val wire = Libp2pMeshTransport.P2pWire.encode("device-owner", payload)
        val decoded = Libp2pMeshTransport.P2pWire.decode(wire)
        assertEquals("device-owner", decoded?.first)
        assertArrayEquals(payload, decoded?.second)
    }

    @Test
    fun anEmptyPayloadIsTheAnnounce() {
        val wire = Libp2pMeshTransport.P2pWire.encode("device-owner", ByteArray(0))
        val decoded = Libp2pMeshTransport.P2pWire.decode(wire)
        assertEquals("device-owner", decoded?.first)
        assertEquals(0, decoded?.second?.size)
    }

    @Test
    fun anythingElseIsRefused() {
        assertNull(Libp2pMeshTransport.P2pWire.decode("not a wire line"))
        assertNull(Libp2pMeshTransport.P2pWire.decode("FMW2|key|AA=="))
        assertNull(Libp2pMeshTransport.P2pWire.decode("FMW1||AA=="))
        assertNull(Libp2pMeshTransport.P2pWire.decode("FMW1|key|%%%"))
        assertNull(
            Libp2pMeshTransport.P2pWire.decode(
                "FMW1|" + "x".repeat(200) + "|AA==",
            ),
        )
    }
}
