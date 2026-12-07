package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject timestamps encoded as floating-point
 * values, roles encoded as arrays, outcomes encoded as text strings, nested
 * public keys encoded as text strings, nonces encoded as text strings, and
 * algorithms encoded as text strings.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2TimestampAsFloatRoleAsArrayAndNestedKeyAsTextSelfCheckTest {

    @Test
    fun enrollmentProofTimestampAsFloatIsDifferentEncoding() {
        // Preferred created-at is a definite integer (1a00000001).
        // Encoding it as a float is a different type.
        // Closed schema must require integer timestamps.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("1a00000001", "fa3f800000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa3f800000"))
        // Future closed schema must reject non-integer timestamps
    }

    @Test
    fun enrollmentProofRoleAsArrayIsDifferentEncoding() {
        // Preferred role is a definite-length text string.
        // Encoding it as an array is a different type.
        // Closed schema must require text roles from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asArray = preferred.replace("664d454d424552", "81664d454d424552")
        assertTrue(asArray != preferred)
        assertTrue(asArray.contains("81664d454d424552"))
        // Future closed schema must reject non-text roles
    }

    @Test
    fun enrollmentProofOutcomeAsTextIsDifferentEncoding() {
        // Preferred outcome is a small integer from the allowed set.
        // Encoding it as a text string is a different type.
        // Closed schema must require integer outcomes from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asText = preferred.replace("0701", "07616f6b")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("07616f6b"))
        // Future closed schema must reject non-integer outcomes
    }

    @Test
    fun nestedKeyAsTextIsDifferentEncoding() {
        // Preferred nested public key is a definite-length map.
        // Encoding it as a text string is a different type.
        // Closed schema must require a COSE_Key map with exact structure.
        val preferred = ENROLLMENT_PROOF_HEX
        val asText = preferred.replace("a90102", "616b6579")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("616b6579"))
        // Future closed schema must reject non-map nested keys
    }

    @Test
    fun enrollmentProofNonceAsTextIsDifferentEncoding() {
        // Preferred nonce is a definite-length bstr of exact length 32.
        // Encoding it as a text string is a different type.
        // Closed schema must require byte-string nonces of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asText = preferred.replace("5820aa3ea3d2", "686e6f6e6365")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("686e6f6e6365"))
        // Future closed schema must reject non-bstr nonces
    }

    @Test
    fun coseSign1AlgorithmAsTextIsDifferentEncoding() {
        // Preferred alg is the integer -7.
        // Encoding it as a text string is a different type.
        // Closed schema must require the exact integer algorithm identifier.
        val preferred = ENROLLMENT_PROOF_COSE
        val asText = preferred.replace("a30128", "a361616c67")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("61616c67"))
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
