package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject request identifiers encoded as
 * floating-point values, family identifiers encoded as indefinite-length byte
 * strings, nested x-coordinates encoded as the simple value null, protected
 * headers encoded as the simple value true, outcomes encoded as arrays, and
 * timestamps encoded as indefinite-length maps.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2RequestIdAsFloatFamilyIdAsIndefiniteBstrAndNestedXAsNullSelfCheckTest {

    @Test
    fun enrollmentProofRequestIdAsFloatIsDifferentEncoding() {
        // Preferred request-id is a definite-length text string.
        // Encoding it as a floating-point value is a different type.
        // Closed schema must require text request identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("0363727131", "03fa3f800000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa3f800000"))
        // Future closed schema must reject non-text request identifiers
    }

    @Test
    fun enrollmentProofFamilyIdAsIndefiniteBstrIsDifferentEncoding() {
        // Preferred family-id is a definite-length text string.
        // Encoding it as an indefinite-length byte string is a different type.
        // Closed schema must require definite-length text family identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0463666d31", "045fff")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("5fff"))
        // Future closed schema must reject non-text family identifiers
    }

    @Test
    fun nestedXCoordinateAsNullIsDifferentEncoding() {
        // Preferred nested x-coordinate is a definite-length bstr of exact length 32.
        // Encoding it as the simple value null is a different type.
        // Closed schema must require byte-string coordinates of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asNull = preferred.replace("5820aa3ea3d2", "f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject null coordinates
    }

    @Test
    fun coseSign1ProtectedAsTrueIsDifferentEncoding() {
        // Preferred protected header is a bstr containing a map.
        // Encoding it as the simple value true is a different type.
        // Closed schema must require a bstr-encoded protected header map.
        val preferred = ENROLLMENT_PROOF_COSE
        val asTrue = preferred.replace("5859a30128", "f5")
        assertTrue(asTrue != preferred)
        assertTrue(asTrue.contains("f5"))
        // Future closed schema must reject non-bstr protected headers
    }

    @Test
    fun enrollmentProofOutcomeAsArrayIsDifferentEncoding() {
        // Preferred outcome is a small integer from the allowed set.
        // Encoding it as an array is a different type.
        // Closed schema must require integer outcomes from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asArray = preferred.replace("0701", "078101")
        assertTrue(asArray != preferred)
        assertTrue(asArray.contains("078101"))
        // Future closed schema must reject non-integer outcomes
    }

    @Test
    fun enrollmentProofTimestampAsIndefiniteMapIsDifferentEncoding() {
        // Preferred created-at is a definite integer.
        // Encoding it as an indefinite-length map is a different type.
        // Closed schema must require integer timestamps.
        val preferred = ENROLLMENT_PROOF_HEX
        val asMap = preferred.replace("1a00000001", "bfff")
        assertTrue(asMap != preferred)
        assertTrue(asMap.contains("bfff"))
        // Future closed schema must reject non-integer timestamps
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
