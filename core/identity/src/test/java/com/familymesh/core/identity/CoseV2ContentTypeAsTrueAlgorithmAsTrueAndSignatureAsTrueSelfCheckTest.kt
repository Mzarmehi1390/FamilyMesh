package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject content types encoded as the true
 * simple value, algorithms encoded as the true simple value, and signatures
 * encoded as the true simple value.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2ContentTypeAsTrueAlgorithmAsTrueAndSignatureAsTrueSelfCheckTest {

    @Test
    fun coseSign1ContentTypeAsTrueIsDifferentEncoding() {
        // Preferred content-type is a definite-length text string.
        // Encoding it as the true simple value is a different type.
        // Closed schema must require definite-length text content types from the allowed set.
        val preferred = ENROLLMENT_PROOF_COSE
        val asTrue = preferred.replace("7830", "f5")
        assertTrue(asTrue != preferred)
        assertTrue(asTrue.contains("f5"))
        // Future closed schema must reject non-text content types
    }

    @Test
    fun algorithmAsTrueIsDifferentEncoding() {
        // Preferred algorithm is a definite integer (typically -7 for ES256).
        // Encoding it as the true simple value is a different type.
        // Closed schema must require definite integer algorithms from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asTrue = preferred.replace("0701", "07f5")
        assertTrue(asTrue != preferred)
        assertTrue(asTrue.contains("07f5"))
        // Future closed schema must reject non-integer algorithms
    }

    @Test
    fun signatureAsTrueIsDifferentEncoding() {
        // Preferred signature is a definite-length bstr of exact length 64.
        // Encoding it as the true simple value is a different type.
        // Closed schema must require definite-length byte-string signatures of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asTrue = preferred.replace("5840", "f5")
        assertTrue(asTrue != preferred)
        assertTrue(asTrue.contains("f5"))
        // Future closed schema must reject non-bstr signatures
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
