package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nested y-coordinates encoded as
 * indefinite-length byte strings, unprotected headers encoded as the simple
 * value false, algorithms encoded as indefinite-length integers, signatures
 * encoded as the simple value null, outcomes encoded as indefinite-length
 * integers, and family identifiers encoded as indefinite-length maps.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NestedYAsIndefiniteBstrUnprotectedAsFalseAndAlgorithmAsIndefiniteIntegerSelfCheckTest {

    @Test
    fun nestedYCoordinateAsIndefiniteBstrIsDifferentEncoding() {
        // Preferred nested y-coordinate is a definite-length bstr of exact length 32.
        // Encoding it as an indefinite-length byte string is a different type.
        // Closed schema must require definite-length byte-string coordinates of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("582000000000", "5f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("5f"))
        // Future closed schema must reject indefinite-length coordinate encodings
    }

    @Test
    fun coseSign1UnprotectedAsFalseIsDifferentEncoding() {
        // Preferred unprotected header is an empty map.
        // Encoding it as the simple value false is a different type.
        // Closed schema must require an empty map for unprotected headers.
        val preferred = ENROLLMENT_PROOF_COSE
        val asFalse = preferred.replace("a0", "f4")
        assertTrue(asFalse != preferred)
        assertTrue(asFalse.contains("f4"))
        // Future closed schema must reject non-map unprotected headers
    }

    @Test
    fun coseSign1AlgorithmAsIndefiniteIntegerIsDifferentEncoding() {
        // Preferred algorithm is a small definite integer (ESP256 = -7).
        // Encoding it as an indefinite-length integer is a different type.
        // Closed schema must require definite integer algorithms from the allowed set.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("0128", "011f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("011f"))
        // Future closed schema must reject indefinite-length integer algorithms
    }

    @Test
    fun coseSign1SignatureAsNullIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr.
        // Encoding it as the simple value null is a different type.
        // Closed schema must require a definite-length byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asNull = preferred.replace("5840320386e2", "f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject null signatures
    }

    @Test
    fun enrollmentProofOutcomeAsIndefiniteIntegerIsDifferentEncoding() {
        // Preferred outcome is a small definite integer from the allowed set.
        // Encoding it as an indefinite-length integer is a different type.
        // Closed schema must require definite integer outcomes from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0701", "071f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("071f"))
        // Future closed schema must reject indefinite-length integer outcomes
    }

    @Test
    fun enrollmentProofFamilyIdAsIndefiniteMapIsDifferentEncoding() {
        // Preferred family-id is a definite-length text string.
        // Encoding it as an indefinite-length map is a different type.
        // Closed schema must require definite-length text family identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0463666d31", "04bf")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("04bf"))
        // Future closed schema must reject non-text family identifiers
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
