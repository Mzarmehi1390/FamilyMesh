package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nonces encoded as maps, roles
 * encoded as indefinite-length byte strings, algorithms encoded as the simple
 * value null, key identifiers encoded as indefinite-length text strings,
 * content-types encoded as the simple value false, and protocol versions
 * encoded as indefinite-length integers.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NonceAsMapRoleAsIndefiniteBstrAndAlgorithmAsNullSelfCheckTest {

    @Test
    fun enrollmentProofNonceAsMapIsDifferentEncoding() {
        // Preferred nonce is a definite-length bstr of exact length 32.
        // Encoding it as a map is a different type.
        // Closed schema must require byte-string nonces of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asMap = preferred.replace("0958200000", "09a0")
        assertTrue(asMap != preferred)
        assertTrue(asMap.contains("09a0"))
        // Future closed schema must reject non-bstr nonces
    }

    @Test
    fun enrollmentProofRoleAsIndefiniteBstrIsDifferentEncoding() {
        // Preferred role is a definite-length text string.
        // Encoding it as an indefinite-length byte string is a different type.
        // Closed schema must require definite-length text roles.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("06664d454d424552", "065f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("065f"))
        // Future closed schema must reject non-text roles
    }

    @Test
    fun coseSign1AlgorithmAsNullIsDifferentEncoding() {
        // Preferred algorithm is a small integer (ESP256 = -7).
        // Encoding it as the simple value null is a different type.
        // Closed schema must require integer algorithms from the allowed set.
        val preferred = ENROLLMENT_PROOF_COSE
        val asNull = preferred.replace("a30128", "a301f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("a301f6"))
        // Future closed schema must reject null algorithms
    }

    @Test
    fun enrollmentProofKeyIdAsIndefiniteTextIsDifferentEncoding() {
        // Preferred applicant key ID is a definite-length bstr of exact length 32.
        // Encoding it as an indefinite-length text string is a different type.
        // Closed schema must require definite-length byte-string key identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("055820aa3e", "057f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("057f"))
        // Future closed schema must reject non-bstr key identifiers
    }

    @Test
    fun coseSign1ContentTypeAsFalseIsDifferentEncoding() {
        // Preferred content-type is a text string.
        // Encoding it as the simple value false is a different type.
        // Closed schema must require text content-type values.
        val preferred = ENROLLMENT_PROOF_COSE
        val asFalse = preferred.replace("78306170706c69636174696f6e", "f4")
        assertTrue(asFalse != preferred)
        assertTrue(asFalse.contains("f4"))
        // Future closed schema must reject non-text content-types
    }

    @Test
    fun enrollmentProofVersionAsIndefiniteIntegerIsDifferentEncoding() {
        // Preferred protocol version is a definite integer.
        // Encoding it as an indefinite-length integer is a different type.
        // Closed schema must require definite integer versions.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0102", "011f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("011f"))
        // Future closed schema must reject non-definite integer versions
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
