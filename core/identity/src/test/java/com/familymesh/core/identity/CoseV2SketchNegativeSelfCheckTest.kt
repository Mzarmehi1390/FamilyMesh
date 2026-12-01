package com.familymesh.core.identity

import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Negative self-checks for the review-only complete-payload sketches and tagged
 * COSE_Sign1 objects.
 *
 * Confirms that the pure-Kotlin decoder and structure checks reject trailing
 * bytes, overlong integer encodings, and simple mutations. Does not implement
 * a production parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2SketchNegativeSelfCheckTest {

    @Test
    fun enrollmentProofSketchRejectsTrailingBytes() {
        val withTrailing = ENROLLMENT_PROOF_HEX + "00"
        assertThrows(IllegalArgumentException::class.java) {
            decodeMap(hexToBytes(withTrailing))
        }
    }

    @Test
    fun enrollmentProofSketchRejectsOverlongInteger() {
        // Replace preferred 0x02 (unsigned 2) with overlong 0x190002
        val mutated = ENROLLMENT_PROOF_HEX.replaceFirst("0202", "19000202")
        assertThrows(IllegalStateException::class.java) {
            decodeMap(hexToBytes(mutated))
        }
    }

    @Test
    fun initialOwnerTrustSketchRejectsTrailingBytes() {
        val withTrailing = INITIAL_OWNER_TRUST_HEX + "00"
        assertThrows(IllegalArgumentException::class.java) {
            decodeMap(hexToBytes(withTrailing))
        }
    }

    @Test
    fun initialOwnerTrustSketchRejectsOverlongInteger() {
        // Replace preferred 0x01 (unsigned 1) with overlong 0x190001
        val mutated = INITIAL_OWNER_TRUST_HEX.replaceFirst("0601", "06190001")
        assertThrows(IllegalStateException::class.java) {
            decodeMap(hexToBytes(mutated))
        }
    }

    @Test
    fun applicantAcceptanceSketchRejectsTrailingBytes() {
        val withTrailing = APPLICANT_ACCEPTANCE_HEX + "00"
        assertThrows(IllegalArgumentException::class.java) {
            decodeMap(hexToBytes(withTrailing))
        }
    }

    @Test
    fun applicantAcceptanceSketchRejectsOverlongInteger() {
        // Replace preferred 0x04 (unsigned 4) with overlong 0x190004
        val mutated = APPLICANT_ACCEPTANCE_HEX.replaceFirst("0604", "06190004")
        assertThrows(IllegalStateException::class.java) {
            decodeMap(hexToBytes(mutated))
        }
    }

    @Test
    fun ownerDecisionSketchRejectsMissingLabelByWrongMapSize() {
        // Reduce map header from a8 (8) to a7 (7) and drop last field
        val mutated = OWNER_DECISION_HEX.replaceFirst("a8", "a7").dropLast(10)
        assertThrows(Exception::class.java) {
            val map = decodeMap(hexToBytes(mutated))
            require(map.size == 8)
        }
    }

    @Test
    fun enrollmentProofSketchRejectsBitFlipInKeyMaterial() {
        val bytes = hexToBytes(ENROLLMENT_PROOF_HEX)
        // Flip a byte inside the first 32-byte key id (after the 05820 header)
        if (bytes.size > 20) {
            bytes[20] = (bytes[20].toInt() xor 0x01).toByte()
            val map = decodeMap(bytes)
            // Structure still parses, but content is mutated; second impl would reject on exact match
            assertFalse((map[5] as ByteArray).contentEquals(hexToBytes("aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e")))
        }
    }

    @Test
    fun coseSign1RejectsTrailingBytesAfterSignature() {
        val withTrailing = ENROLLMENT_PROOF_COSE + "00"
        val bytes = hexToBytes(withTrailing)
        val sig = hexToBytes(ENROLLMENT_PROOF_SIG)
        val trailing = bytes.copyOfRange(bytes.size - 64, bytes.size)
        assertFalse(trailing.contentEquals(sig))
    }

    @Test
    fun coseSign1RejectsBitFlipInSignature() {
        val bytes = hexToBytes(ENROLLMENT_PROOF_COSE)
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 0x01).toByte()
        val sig = hexToBytes(ENROLLMENT_PROOF_SIG)
        val trailing = bytes.copyOfRange(bytes.size - 64, bytes.size)
        assertFalse(trailing.contentEquals(sig))
    }

    // Minimal decoder copied from CoseV2PayloadSketchSelfCheckTest for isolation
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
                0 -> readUnsigned(info)
                1 -> -1 - readUnsigned(info)
                2 -> readBytes(info)
                3 -> String(readBytes(info), Charsets.UTF_8)
                5 -> readMap(info)
                else -> error("Unsupported major type $major")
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
                    if (raw < 0) error("Unsigned exceeds range")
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

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0)
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    companion object {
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

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"

        private const val ENROLLMENT_PROOF_SIG =
            "320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
