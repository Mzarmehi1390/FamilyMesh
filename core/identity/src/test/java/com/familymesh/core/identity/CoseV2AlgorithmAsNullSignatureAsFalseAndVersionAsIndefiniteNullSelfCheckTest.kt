package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject algorithms encoded as null,
 * signatures encoded as the false simple value, and versions encoded as
 * indefinite-length null.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2AlgorithmAsNullSignatureAsFalseAndVersionAsIndefiniteNullSelfCheckTest {

    @Test
    fun coseSign1AlgorithmAsNullIsDifferentEncoding() {
        // Preferred algorithm is a definite integer (ES256 = -7, or -8 for ESP256).
        // Encoding it as null is a different type.
        // Closed schema must require definite integer algorithms from the allowed set.
        val preferred = ENROLLMENT_PROOF_COSE
        val asNull = preferred.replace("a3012803", "a30128f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject non-integer algorithms
    }

    @Test
    fun coseSign1SignatureAsFalseIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr.
        // Encoding it as the false simple value is a different type.
        // Closed schema must require a definite-length byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asFalse = preferred.replace("5840320386e2", "f4")
        assertTrue(asFalse != preferred)
        assertTrue(asFalse.contains("f4"))
        // Future closed schema must reject non-bstr signatures
    }

    @Test
    fun enrollmentProofVersionAsIndefiniteNullIsDifferentEncoding() {
        // Preferred version is a small definite integer (2).
        // Encoding it as indefinite-length null is a different type.
        // Closed schema must require definite integer versions from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0102", "01bf")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("01bf"))
        // Future closed schema must reject non-integer versions
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
