package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject request identifiers encoded as
 * indefinite-length text strings, family identifiers encoded as maps, nested
 * y-coordinates encoded as the simple value null, protected headers encoded as
 * the simple value false, outcomes encoded as maps, and timestamps encoded as
 * byte strings.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2RequestIdAsIndefiniteTextFamilyIdAsMapAndNestedYAsNullSelfCheckTest {

    @Test
    fun enrollmentProofRequestIdAsIndefiniteTextIsDifferentEncoding() {
        // Preferred request-id is a definite-length text string.
        // Encoding it as an indefinite-length text string is a different type.
        // Closed schema must require definite-length text request identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0363727131", "037f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("037f"))
        // Future closed schema must reject non-definite-length text request identifiers
    }

    @Test
    fun enrollmentProofFamilyIdAsMapIsDifferentEncoding() {
        // Preferred family-id is a definite-length text string.
        // Encoding it as a map is a different type.
        // Closed schema must require text family identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asMap = preferred.replace("0463666d31", "04a0")
        assertTrue(asMap != preferred)
        assertTrue(asMap.contains("04a0"))
        // Future closed schema must reject non-text family identifiers
    }

    @Test
    fun nestedYCoordinateAsNullIsDifferentEncoding() {
        // Preferred nested y-coordinate is a definite-length bstr of exact length 32.
        // Encoding it as the simple value null is a different type.
        // Closed schema must require byte-string coordinates of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asNull = preferred.replace("582000000000", "f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject null coordinates
    }

    @Test
    fun coseSign1ProtectedAsFalseIsDifferentEncoding() {
        // Preferred protected header is a bstr containing a map.
        // Encoding it as the simple value false is a different type.
        // Closed schema must require a bstr-encoded protected header map.
        val preferred = ENROLLMENT_PROOF_COSE
        val asFalse = preferred.replace("5859a30128", "f4")
        assertTrue(asFalse != preferred)
        assertTrue(asFalse.contains("f4"))
        // Future closed schema must reject non-bstr protected headers
    }

    @Test
    fun enrollmentProofOutcomeAsMapIsDifferentEncoding() {
        // Preferred outcome is a small integer from the allowed set.
        // Encoding it as a map is a different type.
        // Closed schema must require integer outcomes from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asMap = preferred.replace("0701", "07a0")
        assertTrue(asMap != preferred)
        assertTrue(asMap.contains("07a0"))
        // Future closed schema must reject non-integer outcomes
    }

    @Test
    fun enrollmentProofTimestampAsBstrIsDifferentEncoding() {
        // Preferred created-at is a definite integer.
        // Encoding it as a byte string is a different type.
        // Closed schema must require integer timestamps.
        val preferred = ENROLLMENT_PROOF_HEX
        val asBstr = preferred.replace("1a00000001", "4101")
        assertTrue(asBstr != preferred)
        assertTrue(asBstr.contains("4101"))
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
