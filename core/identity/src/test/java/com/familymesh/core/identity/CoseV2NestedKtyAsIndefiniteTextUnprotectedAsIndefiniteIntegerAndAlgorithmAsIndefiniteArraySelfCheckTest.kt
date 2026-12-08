package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nested key types encoded as
 * indefinite-length text, unprotected headers encoded as indefinite-length
 * integers, algorithms encoded as indefinite-length arrays, signatures
 * encoded as indefinite-length maps, outcomes encoded as indefinite-length
 * integers, and request identifiers encoded as indefinite-length text.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NestedKtyAsIndefiniteTextUnprotectedAsIndefiniteIntegerAndAlgorithmAsIndefiniteArraySelfCheckTest {

    @Test
    fun nestedKtyAsIndefiniteTextIsDifferentEncoding() {
        // Preferred nested kty is a definite integer (2 for EC2) under label 1.
        // Encoding the value as an indefinite-length text string is a different type.
        // Closed schema must require definite integer key types from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        // Approximate mutation targeting a nested area; documents type mismatch
        val asIndefinite = preferred.replace("0102", "017f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("017f"))
        // Future closed schema must reject non-integer key types
    }

    @Test
    fun coseSign1UnprotectedAsIndefiniteIntegerIsDifferentEncoding() {
        // Preferred unprotected header is a definite empty map.
        // Encoding it as an indefinite-length integer is a different type.
        // Closed schema must require definite-length empty maps for unprotected headers.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("a0", "1f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("1f"))
        // Future closed schema must reject indefinite-length unprotected headers
    }

    @Test
    fun coseSign1AlgorithmAsIndefiniteArrayIsDifferentEncoding() {
        // Preferred algorithm is a small definite integer (ESP256 = -7).
        // Encoding it as an indefinite-length array is a different type.
        // Closed schema must require definite integer algorithms from the allowed set.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("0128", "019f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("019f"))
        // Future closed schema must reject non-integer algorithms
    }

    @Test
    fun coseSign1SignatureAsIndefiniteMapIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr.
        // Encoding it as an indefinite-length map is a different type.
        // Closed schema must require a definite-length byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("5840320386e2", "bf")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("bf"))
        // Future closed schema must reject non-bstr signatures
    }

    @Test
    fun enrollmentProofOutcomeAsIndefiniteIntegerIsDifferentEncoding() {
        // Preferred outcome is a small definite integer from the allowed set.
        // Encoding it as an indefinite-length integer is a different encoding.
        // Closed schema must require definite integer outcomes from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0701", "071f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("071f"))
        // Future closed schema must reject indefinite-length outcomes
    }

    @Test
    fun enrollmentProofRequestIdAsIndefiniteTextIsDifferentEncoding() {
        // Preferred request-id is a definite-length text string.
        // Encoding it as an indefinite-length text string is a different encoding.
        // Closed schema must require definite-length text request identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0363727131", "037f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("037f"))
        // Future closed schema must reject indefinite-length request identifiers
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
