package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nested key types encoded as
 * floating-point values, unprotected headers encoded as the simple value true,
 * roles encoded as indefinite-length maps, nonces encoded as null, outcomes
 * encoded as null, and algorithms encoded as arrays.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NestedKtyAsFloatUnprotectedAsTrueAndRoleAsIndefiniteMapSelfCheckTest {

    @Test
    fun nestedKtyAsFloatIsDifferentEncoding() {
        // Preferred nested kty is a small integer (EC2 = 2).
        // Encoding it as a float is a different type.
        // Closed schema must require the exact integer key type.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("a90102", "a9fa3f800000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa3f800000"))
        // Future closed schema must reject non-integer key types
    }

    @Test
    fun coseSign1UnprotectedAsTrueIsDifferentEncoding() {
        // Preferred unprotected header is an empty map.
        // Encoding it as the simple value true is a different type.
        // Closed schema must require a map (empty or with only allowed labels).
        val preferred = ENROLLMENT_PROOF_COSE
        val asTrue = preferred.replace("a0", "f5")
        assertTrue(asTrue != preferred)
        assertTrue(asTrue.contains("f5"))
        // Future closed schema must reject non-map unprotected headers
    }

    @Test
    fun enrollmentProofRoleAsIndefiniteMapIsDifferentEncoding() {
        // Preferred role is a definite-length text string.
        // Encoding it as an indefinite-length map is a different type.
        // Closed schema must require text roles from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asMap = preferred.replace("664d454d424552", "bfff")
        assertTrue(asMap != preferred)
        assertTrue(asMap.contains("bfff"))
        // Future closed schema must reject non-text roles
    }

    @Test
    fun enrollmentProofNonceAsNullIsDifferentEncoding() {
        // Preferred nonce is a definite-length bstr of exact length 32.
        // Encoding it as the simple value null is a different type.
        // Closed schema must require byte-string nonces of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asNull = preferred.replace("5820aa3ea3d2", "f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject null nonces
    }

    @Test
    fun enrollmentProofOutcomeAsNullIsDifferentEncoding() {
        // Preferred outcome is a small integer from the allowed set.
        // Encoding it as the simple value null is a different type.
        // Closed schema must require integer outcomes from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asNull = preferred.replace("0701", "07f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("07f6"))
        // Future closed schema must reject null outcomes
    }

    @Test
    fun coseSign1AlgorithmAsArrayIsDifferentEncoding() {
        // Preferred alg is the integer -7.
        // Encoding it as an array is a different type.
        // Closed schema must require the exact integer algorithm identifier.
        val preferred = ENROLLMENT_PROOF_COSE
        val asArray = preferred.replace("a30128", "a3810128")
        assertTrue(asArray != preferred)
        assertTrue(asArray.contains("810128"))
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
