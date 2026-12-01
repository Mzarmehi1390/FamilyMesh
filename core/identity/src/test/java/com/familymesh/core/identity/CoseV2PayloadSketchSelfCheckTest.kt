package com.familymesh.core.identity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Self-check for the review-only complete-payload CBOR sketches.
 *
 * These are not signed vectors and do not freeze schemas. The test only
 * confirms that the published hex strings decode to the documented map
 * structure under preferred deterministic CBOR rules. A second independent
 * implementation can use the same bytes as a starting payload.
 *
 * Nested COSE_Key maps use standard labels: 1=kty, -1=crv, -2=x, -3=y.
 *
 * Small integer values (timestamps) now use shortest preferred encodings
 * (single byte) so the strict preferred-CBOR decoder accepts them.
 */
class CoseV2PayloadSketchSelfCheckTest {

    @Test
    fun enrollmentProofSketchHasExpectedStructure() {
        val bytes = hexToBytes(ENROLLMENT_PROOF_HEX)
        val map = decodeMap(bytes)
        assertEquals(9, map.size)
        assertEquals(2, map[1])
        assertEquals(1, map[2])
        assertEquals("rq1", map[3])
        assertEquals("fm1", map[4])
        assertTrue((map[5] as ByteArray).size == 32)
        assertEquals("MEMBER", map[6])
        assertEquals(1, map[7])
        assertEquals(2, map[8])
        assertTrue((map[9] as ByteArray).size == 32)
    }

    @Test
    fun initialOwnerTrustSketchHasExpectedStructure() {
        val bytes = hexToBytes(INITIAL_OWNER_TRUST_HEX)
        val map = decodeMap(bytes)
        assertEquals(7, map.size)
        assertEquals(2, map[1])
        assertEquals(2, map[2])
        assertEquals("fm1", map[3])
        assertEquals("ow1", map[4])
        assertTrue((map[5] as ByteArray).size == 32)
        assertEquals(1, map[6])
        val nested = map[7] as Map<*, *>
        assertEquals(2, nested[1])
        assertEquals(1, nested[-1])
        assertTrue((nested[-2] as ByteArray).size == 32)
        assertTrue((nested[-3] as ByteArray).size == 32)
    }

    @Test
    fun ownerDecisionSketchHasExpectedStructure() {
        val bytes = hexToBytes(OWNER_DECISION_HEX)
        val map = decodeMap(bytes)
        assertEquals(8, map.size)
        assertEquals(2, map[1])
        assertEquals(3, map[2])
        assertEquals("fm1", map[3])
        assertEquals("rq1", map[4])
        assertTrue((map[5] as ByteArray).size == 32)
        assertTrue((map[6] as ByteArray).size == 32)
        assertEquals("APPROVED", map[7])
        assertEquals(3, map[8])
    }

    @Test
    fun applicantAcceptanceSketchHasExpectedStructure() {
        val bytes = hexToBytes(APPLICANT_ACCEPTANCE_HEX)
        val map = decodeMap(bytes)
        assertEquals(6, map.size)
        assertEquals(2, map[1])
        assertEquals(4, map[2])
        assertTrue((map[3] as ByteArray).size == 32)
        assertTrue((map[4] as ByteArray).size == 32)
        val nested = map[5] as Map<*, *>
        assertEquals(2, nested[1])
        assertEquals(1, nested[-1])
        assertTrue((nested[-2] as ByteArray).size == 32)
        assertTrue((nested[-3] as ByteArray).size == 32)
        assertEquals(4, map[6])
    }

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0)
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    /** Minimal preferred-CBOR map decoder sufficient for the review sketches. */
    private fun decodeMap(bytes: ByteArray): Map<Int, Any> {
        val reader = CborReader(bytes)
        val result = reader.readValue()
        require(reader.exhausted()) { "Trailing bytes in sketch" }
        @Suppress("UNCHECKED_CAST")
        return result as Map<Int, Any>
    }

    private class CborReader(private val data: ByteArray) {
        private var pos = 0

        fun exhausted() = pos == data.size

        fun readValue(): Any {
            val b = next().toInt() and 0xFF
            val major = b shr 5
            val info = b and 0x1F
            return when (major) {
                0 -> readUnsigned(info) // unsigned int
                1 -> -1 - readUnsigned(info) // negative int (COSE_Key labels)
                2 -> readBytes(info)    // bstr
                3 -> String(readBytes(info), Charsets.UTF_8) // tstr
                5 -> readMap(info)      // map
                else -> error("Unsupported major type $major in sketch self-check")
            }
        }

        private fun readUnsigned(info: Int): Int {
            val v = when {
                info < 24 -> info
                info == 24 -> next().toInt() and 0xff
                info == 25 -> (next().toInt() and 0xff shl 8) or (next().toInt() and 0xff)
                info == 26 -> {
                    val raw = (next().toInt() and 0xff shl 24) or
                        (next().toInt() and 0xff shl 16) or
                        (next().toInt() and 0xff shl 8) or
                        (next().toInt() and 0xff)
                    // Sketches use small values; keep within Int for the self-check.
                    if (raw < 0) error("Unsigned value exceeds self-check range")
                    raw
                }
                else -> error("Unsupported additional info $info")
            }
            // Reject overlong preferred-CBOR encodings (RFC 8949 §4.2.1).
            when {
                info == 24 && v < 24 -> error("Overlong integer encoding")
                info == 25 && v < 256 -> error("Overlong integer encoding")
                info == 26 && v < 65536 -> error("Overlong integer encoding")
            }
            return v
        }

        private fun readBytes(info: Int): ByteArray {
            val len = readUnsigned(info)
            val out = ByteArray(len)
            for (i in 0 until len) out[i] = next()
            return out
        }

        private fun readMap(info: Int): Map<Int, Any> {
            val size = readUnsigned(info)
            val map = LinkedHashMap<Int, Any>(size)
            repeat(size) {
                val key = readValue() as Int
                val value = readValue()
                map[key] = value
            }
            return map
        }

        private fun next(): Byte {
            require(pos < data.size) { "Unexpected end of CBOR" }
            return data[pos++]
        }
    }

    companion object {
        // Exact concatenated hex from cose-v2-complete-payload-sketches.md (preferred encodings)
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val INITIAL_OWNER_TRUST_HEX =
            "a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "060107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296" +
                "2258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5"

        private const val OWNER_DECISION_HEX =
            "a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "0768415050524f5645440803"

        private const val APPLICANT_ACCEPTANCE_HEX =
            "a6010202040358200000000000000000000000000000000000000000000000000000000000000001" +
                "045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "05a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296" +
                "2258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5" +
                "0604"
    }
}
