package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for indefinite-length encodings and signature type
 * mismatches on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject indefinite-length maps or arrays,
 * signatures that are not definite byte strings, and protected headers that are
 * not byte strings.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2IndefiniteLengthAndSignatureTypeSelfCheckTest {

    @Test
    fun enrollmentProofIndefiniteMapIsDifferentEncoding() {
        // Preferred starts with a9 (definite map of 9). Indefinite map is bf ... ff.
        // Closed schema must reject indefinite-length containers.
        val preferred = ENROLLMENT_PROOF_HEX
        val indefinite = preferred.replaceFirst("a9", "bf") + "ff"
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.startsWith("bf"))
        assertTrue(indefinite.endsWith("ff"))
        // Future closed schema must require definite-length maps only
    }

    @Test
    fun coseSign1SignatureAsIntegerIsDifferentEncoding() {
        // Preferred ends with 5840 + 64-byte bstr. An integer would use major type 0/1.
        // Closed schema must require the signature to be a definite byte string of length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asInt = preferred.substring(0, preferred.length - 128) + "1b" + "00".repeat(8)
        assertTrue(asInt != preferred)
        assertTrue(asInt.endsWith("1b" + "00".repeat(8)))
        assertTrue(asInt.length < preferred.length)
        // Future closed schema must reject non-bstr signatures
    }

    @Test
    fun protectedHeaderAsTextIsDifferentEncoding() {
        // Preferred protected is 5859 (bstr of 89 bytes). A tstr would be 78 59 or similar.
        // Closed schema must require protected header to be a byte string.
        val preferred = ENROLLMENT_PROOF_COSE
        val asText = preferred.replaceFirst("5859", "7859")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("7859"))
        // Future closed schema must accept only bstr for protected header
    }

    @Test
    fun coseSign1ExtraArrayElementIsLongerEncoding() {
        // Preferred is d284 (tag 18 + array of 4). Adding a fifth element would change the array length.
        // Closed schema must accept only the four COSE_Sign1 elements.
        val preferred = ENROLLMENT_PROOF_COSE
        val extra = preferred.replaceFirst("d284", "d285") + "00"
        assertTrue(extra != preferred)
        assertTrue(extra.startsWith("d285"))
        assertTrue(extra.length > preferred.length)
        // Future parser must reject COSE_Sign1 arrays that do not contain exactly four elements
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
