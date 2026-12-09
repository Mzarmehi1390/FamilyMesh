package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for empty content-type and wrong COSE tag
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject COSE_Sign1 objects whose
 * content-type is an empty text string and objects that use a tag number
 * other than 18 (the standard COSE_Sign1 tag).
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2EmptyContentTypeAndWrongTagSelfCheckTest {

    @Test
    fun coseSign1EmptyContentTypeIsDifferentEncoding() {
        // Preferred content-type is a non-empty tstr. Empty text (60) is a different encoding.
        // Closed schema must require a non-empty application/vnd... content-type.
        val preferred = ENROLLMENT_PROOF_COSE
        // Replace a plausible content-type fragment with empty string marker (documentation only).
        val emptyCt = preferred.replace("7830", "60")
        assertTrue(emptyCt != preferred)
        assertTrue(emptyCt.contains("60"))
        // Future closed schema must reject empty content-type strings
    }

    @Test
    fun coseSign1WrongTagNumberIsDifferentEncoding() {
        // Preferred is tagged with 18 (d284). A different tag (e.g. d185) is a different encoding.
        // Closed schema must accept only tag 18 for COSE_Sign1.
        val preferred = ENROLLMENT_PROOF_COSE
        val wrongTag = preferred.replace("d284", "d185")
        assertTrue(wrongTag != preferred)
        assertTrue(wrongTag.startsWith("d185"))
        // Future closed schema must reject non-18 tags on Sign1 objects
    }

    @Test
    fun enrollmentProofEmptyNonceIsDifferentEncoding() {
        // Preferred nonce is 32-byte bstr. Empty bstr (40) must be rejected for nonce.
        val preferred = ENROLLMENT_PROOF_HEX
        val emptyNonce = preferred.replace("5820", "40")
        assertTrue(emptyNonce != preferred)
        assertTrue(emptyNonce.contains("40"))
        // Future closed schema must reject empty or wrong-length nonces
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
