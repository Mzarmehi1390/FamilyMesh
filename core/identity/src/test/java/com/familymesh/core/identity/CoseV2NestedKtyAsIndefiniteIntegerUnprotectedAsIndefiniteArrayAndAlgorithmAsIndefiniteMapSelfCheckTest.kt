package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nested key types encoded as
 * indefinite-length integers, unprotected headers encoded as indefinite-length
 * arrays, algorithms encoded as indefinite-length maps, signatures encoded as
 * indefinite-length arrays, outcomes encoded as indefinite-length text strings,
 * and family identifiers encoded as indefinite-length arrays.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NestedKtyAsIndefiniteIntegerUnprotectedAsIndefiniteArrayAndAlgorithmAsIndefiniteMapSelfCheckTest {

    @Test
    fun nestedKtyAsIndefiniteIntegerIsDifferentEncoding() {
        // Preferred nested kty is a small definite integer (EC2 = 2) under label 1.
        // Encoding the value as an indefinite-length integer marker is a different type.
        // Closed schema must require definite integer key types from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0102", "011f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("011f"))
        // Future closed schema must reject indefinite-length integer key types
    }

    @Test
    fun coseSign1UnprotectedAsIndefiniteArrayIsDifferentEncoding() {
        // Preferred unprotected header is an empty map.
        // Encoding it as an indefinite-length array is a different type.
        // Closed schema must require an empty map for unprotected headers.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("a0", "9f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("9f"))
        // Future closed schema must reject non-map unprotected headers
    }

    @Test
    fun coseSign1AlgorithmAsIndefiniteMapIsDifferentEncoding() {
        // Preferred algorithm is a small definite integer (ESP256 = -7).
        // Encoding it as an indefinite-length map is a different type.
        // Closed schema must require definite integer algorithms from the allowed set.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("0128", "01bf")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("01bf"))
        // Future closed schema must reject non-integer algorithms
    }

    @Test
    fun coseSign1SignatureAsIndefiniteArrayIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr.
        // Encoding it as an indefinite-length array is a different type.
        // Closed schema must require a definite-length byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("5840320386e2", "9f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("9f"))
        // Future closed schema must reject non-bstr signatures
    }

    @Test
    fun enrollmentProofOutcomeAsIndefiniteTextIsDifferentEncoding() {
        // Preferred outcome is a small definite integer from the allowed set.
        // Encoding it as an indefinite-length text string is a different type.
        // Closed schema must require definite integer outcomes from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0701", "077f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("077f"))
        // Future closed schema must reject non-integer outcomes
    }

    @Test
    fun enrollmentProofFamilyIdAsIndefiniteArrayIsDifferentEncoding() {
        // Preferred family-id is a definite-length text string.
        // Encoding it as an indefinite-length array is a different type.
        // Closed schema must require definite-length text family identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0463666d31", "049f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("049f"))
        // Future closed schema must reject non-text family identifiers
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
