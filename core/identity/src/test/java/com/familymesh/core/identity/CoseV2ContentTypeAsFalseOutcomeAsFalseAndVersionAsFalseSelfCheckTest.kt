package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject content types encoded as the false
 * simple value, outcomes encoded as the false simple value, and versions encoded
 * as the false simple value.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2ContentTypeAsFalseOutcomeAsFalseAndVersionAsFalseSelfCheckTest {

    @Test
    fun coseSign1ContentTypeAsFalseIsDifferentEncoding() {
        // Preferred content-type is a definite-length text string.
        // Encoding it as the false simple value is a different type.
        // Closed schema must require definite-length text content types from the allowed set.
        val preferred = ENROLLMENT_PROOF_COSE
        val asFalse = preferred.replace("7830", "f4")
        assertTrue(asFalse != preferred)
        assertTrue(asFalse.contains("f4"))
        // Future closed schema must reject non-text content types
    }

    @Test
    fun outcomeAsFalseIsDifferentEncoding() {
        // Preferred outcome is a definite-length text string (e.g. "APPROVED").
        // Encoding it as the false simple value is a different type.
        // Closed schema must require definite-length text outcomes from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFalse = preferred.replace("06664d454d424552", "06f4")
        assertTrue(asFalse != preferred)
        assertTrue(asFalse.contains("06f4"))
        // Future closed schema must reject non-text outcomes
    }

    @Test
    fun versionAsFalseIsDifferentEncoding() {
        // Preferred version is a definite integer (typically 1).
        // Encoding it as the false simple value is a different type.
        // Closed schema must require definite integer versions from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFalse = preferred.replace("0701", "07f4")
        assertTrue(asFalse != preferred)
        assertTrue(asFalse.contains("07f4"))
        // Future closed schema must reject non-integer versions
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
