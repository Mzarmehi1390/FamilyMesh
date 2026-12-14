package com.familymesh.core.messaging

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The relay record's contract: a sealed envelope rides a middle device
 * unchanged, the hop count bounds the journey, and anything that is not
 * exactly one record is refused (ADR 0041).
 */
class MeshRelayFrameTest {

    @Test
    fun aRecordRoundTrips() {
        val payload = "FMM1.sealed-envelope".toByteArray(Charsets.UTF_8)
        val record = MeshRelayFrame.encode(ttl = 3, payload = payload)
        assertTrue(MeshRelayFrame.isRelayRecord(record))
        val decoded = MeshRelayFrame.decode(record)
        assertEquals(3, decoded?.ttl)
        assertArrayEquals(payload, decoded?.payloadBytes)
    }

    @Test
    fun aDirectSendIsNeverMistakenForARelayRecord() {
        val payload = "FMM1.direct-sealed-envelope".toByteArray(Charsets.UTF_8)
        assertFalse(MeshRelayFrame.isRelayRecord(payload))
        assertNull(MeshRelayFrame.decode(payload))
    }

    @Test
    fun anythingMalformedIsRefused() {
        assertNull(MeshRelayFrame.decode(byteArrayOf(0x46, 0x4D, 0x46)))
        assertNull(MeshRelayFrame.decode(MeshRelayFrame.encode(1, byteArrayOf(1)).copyOfRange(0, 4)))
        // A hop count of zero means the record's journey is over.
        val zero = MeshRelayFrame.encode(1, byteArrayOf(1))
        zero[4] = 0
        assertNull(MeshRelayFrame.decode(zero))
        // An impossible hop count is refused.
        val huge = MeshRelayFrame.encode(1, byteArrayOf(1))
        huge[4] = 0x7F
        assertNull(MeshRelayFrame.decode(huge))
    }
}
