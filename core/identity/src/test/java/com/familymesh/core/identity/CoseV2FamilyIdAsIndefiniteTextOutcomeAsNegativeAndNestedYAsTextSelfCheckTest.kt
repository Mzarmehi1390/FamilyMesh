package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type, length, and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject family identifiers encoded as
 * indefinite-length text, outcomes encoded as negative integers, nested
 * public-key y-coordinates encoded as text strings, extra top-level labels
 * in the payload map, signatures encoded as floating-point values, and
 * algorithms encoded as floating-point values.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2FamilyIdAsIndefiniteTextOutcomeAsNegativeAndNestedYAsTextSelfCheckTest {

    @Test
    fun enrollmentProofFamilyIdAsIndefiniteTextIsDifferentEncoding() {
        // Preferred family-id is a definite-length text string (63666d31).
        // An indefinite-length text (7f ... ff) is a different encoding.
        // Closed schema must require definite-length text family identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val indefinite = preferred.replace("0463666d31", "047f63666d31ff")
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("7f63666d31ff"))
        // Future closed schema must reject indefinite-length family identifiers
    }

    @Test
    fun enrollmentProofOutcomeAsNegativeIntegerIsDifferentEncoding() {
        // Preferred outcome is a small positive integer or text from the allowed set.
        // Encoding it as a negative integer is a different type/value.
        // Closed schema must require outcomes from the allowed set only.
        val preferred = ENROLLMENT_PROOF_HEX
        val asNegative = preferred.replace("0701", "0720")
        assertTrue(asNegative != preferred)
        assertTrue(asNegative.contains("0720"))
        // Future closed schema must reject negative or out-of-range outcomes
    }

    @Test
    fun nestedKeyYCoordinateAsTextIsDifferentEncoding() {
        // Preferred y-coordinate is a definite-length bstr of exact length 32.
        // Encoding it as a text string is a different type.
        // Closed schema must require byte-string coordinates of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asText = preferred.replace("5820aa3ea3d2", "6861616161616161")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("6861616161616161"))
        // Future closed schema must reject non-bstr coordinates
    }

    @Test
    fun enrollmentProofExtraTopLevelLabelIsDifferentStructure() {
        // Preferred payload is a closed map with the expected labels only.
        // An extra label is a different structure that must be rejected.
        // Closed schema must reject unknown top-level labels.
        val preferred = ENROLLMENT_PROOF_HEX
        val withExtra = preferred.replace("a90102", "aa0102")
        assertTrue(withExtra != preferred)
        assertTrue(withExtra.contains("aa0102"))
        // Future closed schema must reject maps with unexpected labels
    }

    @Test
    fun coseSign1SignatureAsFloatIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr.
        // Encoding the signature as a float is a different type.
        // Closed schema must require a definite-length byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asFloat = preferred.replace("5840320386e2", "fa3f800000320386e2")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa3f800000"))
        // Future closed schema must reject non-bstr signatures
    }

    @Test
    fun coseSign1AlgorithmAsFloatIsDifferentEncoding() {
        // Preferred alg is the integer -7 (ES256).
        // Encoding it as a float is a different type.
        // Closed schema must require the exact integer algorithm identifier.
        val preferred = ENROLLMENT_PROOF_COSE
        val asFloat = preferred.replace("a30128", "a3fa3f800000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa3f800000"))
        // Future closed schema must reject non-integer algorithm identifiers
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
