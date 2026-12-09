package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nested key types encoded as the false
 * simple value, nested curves encoded as the false simple value, and family identifiers
 * encoded as the false simple value.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NestedKtyAsFalseNestedCrvAsFalseAndFamilyIdAsFalseSelfCheckTest {

    @Test
    fun nestedKtyAsFalseIsDifferentEncoding() {
        // Preferred nested kty is a definite integer (typically 2 for EC2).
        // Encoding it as the false simple value is a different type.
        // Closed schema must require definite integer key types from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFalse = preferred.replace("0102", "01f4")
        assertTrue(asFalse != preferred)
        assertTrue(asFalse.contains("01f4"))
        // Future closed schema must reject non-integer nested key types
    }

    @Test
    fun nestedCrvAsFalseIsDifferentEncoding() {
        // Preferred nested crv is a definite integer (typically 1 for P-256).
        // Encoding it as the false simple value is a different type.
        // Closed schema must require definite integer curves from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFalse = preferred.replace("0201", "02f4")
        assertTrue(asFalse != preferred)
        assertTrue(asFalse.contains("02f4"))
        // Future closed schema must reject non-integer nested curves
    }

    @Test
    fun familyIdAsFalseIsDifferentEncoding() {
        // Preferred family-id is a definite-length bstr of exact length 32.
        // Encoding it as the false simple value is a different type.
        // Closed schema must require definite-length byte-string family identifiers of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFalse = preferred.replace("045820aa3ea3d2", "04f4")
        assertTrue(asFalse != preferred)
        assertTrue(asFalse.contains("04f4"))
        // Future closed schema must reject non-bstr family identifiers
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
