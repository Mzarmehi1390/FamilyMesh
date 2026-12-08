package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nested y-coordinates encoded as
 * indefinite-length maps, unprotected headers encoded as indefinite-length
 * byte strings, algorithms encoded as indefinite-length byte strings,
 * signatures encoded as indefinite-length text, outcomes encoded as
 * indefinite-length byte strings, and request identifiers encoded as
 * indefinite-length arrays.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NestedYAsIndefiniteMapUnprotectedAsIndefiniteBstrAndAlgorithmAsIndefiniteBstrSelfCheckTest {

    @Test
    fun nestedYAsIndefiniteMapIsDifferentEncoding() {
        // Preferred nested y-coordinate is a definite-length bstr under label -3.
        // Encoding the value as an indefinite-length map is a different type.
        // Closed schema must require definite-length byte-string coordinates of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("582000000000", "bf")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("bf"))
        // Future closed schema must reject non-bstr coordinates
    }

    @Test
    fun coseSign1UnprotectedAsIndefiniteBstrIsDifferentEncoding() {
        // Preferred unprotected header is an empty map.
        // Encoding it as an indefinite-length byte string is a different type.
        // Closed schema must require an empty map for unprotected headers.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("a0", "5f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("5f"))
        // Future closed schema must reject non-map unprotected headers
    }

    @Test
    fun coseSign1AlgorithmAsIndefiniteBstrIsDifferentEncoding() {
        // Preferred algorithm is a small definite integer (ESP256 = -7).
        // Encoding it as an indefinite-length byte string is a different type.
        // Closed schema must require definite integer algorithms from the allowed set.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("0128", "015f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("015f"))
        // Future closed schema must reject non-integer algorithms
    }

    @Test
    fun coseSign1SignatureAsIndefiniteTextIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr.
        // Encoding it as an indefinite-length text string is a different type.
        // Closed schema must require a definite-length byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("5840320386e2", "7f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("7f"))
        // Future closed schema must reject non-bstr signatures
    }

    @Test
    fun enrollmentProofOutcomeAsIndefiniteBstrIsDifferentEncoding() {
        // Preferred outcome is a small definite integer from the allowed set.
        // Encoding it as an indefinite-length byte string is a different type.
        // Closed schema must require definite integer outcomes from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0701", "075f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("075f"))
        // Future closed schema must reject non-integer outcomes
    }

    @Test
    fun enrollmentProofRequestIdAsIndefiniteArrayIsDifferentEncoding() {
        // Preferred request-id is a definite-length text string.
        // Encoding it as an indefinite-length array is a different type.
        // Closed schema must require definite-length text request identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0363727131", "039f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("039f"))
        // Future closed schema must reject non-text request identifiers
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
