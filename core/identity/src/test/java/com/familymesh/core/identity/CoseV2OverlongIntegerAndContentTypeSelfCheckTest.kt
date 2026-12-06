package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for overlong integer encodings and content-type
 * mismatches on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject non-preferred (overlong) CBOR
 * integer encodings for protocol version and timestamps, payloads encoded as
 * text strings instead of maps, and protected-header content-types that do
 * not match the expected enrollment artifact context.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2OverlongIntegerAndContentTypeSelfCheckTest {

    @Test
    fun enrollmentProofOverlongProtocolVersionIsDifferentEncoding() {
        // Preferred protocol version is small uint 2 (0102). Overlong form uses two-byte integer 190002.
        // Closed schema / preferred CBOR must reject non-shortest integer encodings.
        val preferred = ENROLLMENT_PROOF_HEX
        val overlong = preferred.replace("0102", "01190002")
        assertTrue(overlong != preferred)
        assertTrue(overlong.contains("01190002"))
        assertTrue(overlong.length > preferred.length)
        // Future closed schema must accept only preferred short integer encodings for protocol version
    }

    @Test
    fun enrollmentProofOverlongCreatedAtIsDifferentEncoding() {
        // Preferred created-at uses 4-byte uint (1a00000001). An 8-byte form is overlong and must be rejected.
        val preferred = ENROLLMENT_PROOF_HEX
        val overlong = preferred.replace("1a00000001", "1b0000000000000001")
        assertTrue(overlong != preferred)
        assertTrue(overlong.contains("1b0000000000000001"))
        assertTrue(overlong.length > preferred.length)
        // Future closed schema must require preferred-length integer timestamps
    }

    @Test
    fun enrollmentProofPayloadAsTextStringIsDifferentEncoding() {
        // Preferred payload is a definite map (a9...). A text string must be rejected.
        // Closed schema must accept only maps for enrollment payloads.
        val preferred = ENROLLMENT_PROOF_HEX
        val asText = preferred.replaceFirst("a9", "69") // major type 3, length 9 would not match but differs
        assertTrue(asText != preferred)
        assertTrue(asText.startsWith("69"))
        // Future closed schema must reject non-map payloads
    }

    @Test
    fun coseSign1WrongContentTypeIsDifferentEncoding() {
        // Preferred content-type is application/vnd.familymesh.enrollment-proof+cbor.
        // Substituting the owner-decision media type produces a different protected header.
        // Closed schema must bind content-type to the exact artifact context.
        val preferred = ENROLLMENT_PROOF_COSE
        val proofType = "6170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72"
        val decisionType = "6170706c69636174696f6e2f766e642e66616d696c796d6573682e6f776e65722d6465636973696f6e2b63626f72"
        val mismatched = preferred.replace(proofType, decisionType)
        assertTrue(mismatched != preferred)
        assertTrue(mismatched.contains(decisionType))
        assertTrue(!mismatched.contains(proofType))
        // Future closed schema must require the content-type that matches the signed artifact kind
    }

    @Test
    fun coseSign1UntaggedArrayIsDifferentEncoding() {
        // Preferred begins with d284 (tag 18 + 4-element array). Untagged form drops the tag.
        // Closed schema must require the COSE_Sign1 tag.
        val preferred = ENROLLMENT_PROOF_COSE
        val untagged = preferred.substring(2) // drop "d2"
        assertTrue(untagged != preferred)
        assertTrue(untagged.startsWith("84"))
        assertTrue(untagged.length < preferred.length)
        // Future closed schema must accept only tagged COSE_Sign1 objects
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
