package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type mismatches on family identifiers,
 * nonces, and algorithm labels in the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject family identifiers encoded as
 * byte strings instead of text, nonces encoded as floating-point values,
 * and algorithm identifiers encoded as floats instead of negative integers.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2FamilyIdAsBstrNonceAsFloatAndAlgorithmAsFloatSelfCheckTest {

    @Test
    fun enrollmentProofFamilyIdAsByteStringIsDifferentEncoding() {
        // Preferred family-id is a text string (e.g. 63666d31). Encoding it as a bstr (43666d31) is a different type.
        // Closed schema must require the family-id field as a text string of the expected form.
        val preferred = ENROLLMENT_PROOF_HEX
        val asBstr = preferred.replace("63666d31", "43666d31")
        assertTrue(asBstr != preferred)
        assertTrue(asBstr.contains("43666d31"))
        // Future closed schema must reject non-text family identifiers
    }

    @Test
    fun enrollmentProofNonceAsFloatIsDifferentEncoding() {
        // Preferred nonce is a 32-byte bstr (5820...). Encoding it as a float (fa...) is a different type.
        // Closed schema must require a fixed-length byte-string nonce.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("5820", "fa")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa"))
        // Future closed schema must reject non-bstr nonces
    }

    @Test
    fun coseSign1AlgorithmAsFloatIsDifferentEncoding() {
        // Preferred algorithm is a negative integer (e.g. 3861 for ESP256). Encoding it as a float is a different type.
        // Closed schema must require the algorithm label to be the exact integer value.
        val preferred = ENROLLMENT_PROOF_COSE
        val asFloat = preferred.replace("3861", "fa00000000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa00000000"))
        // Future closed schema must reject non-integer algorithm identifiers
    }

    @Test
    fun enrollmentProofVersionAsBooleanIsDifferentEncoding() {
        // Preferred protocol version is a small unsigned integer. Encoding it as true (f5) is a different type.
        // Closed schema must require a positive integer version within the allowed range.
        val preferred = ENROLLMENT_PROOF_HEX
        val asBool = preferred.replace("0102", "01f5")
        assertTrue(asBool != preferred)
        assertTrue(asBool.contains("01f5"))
        // Future closed schema must reject non-integer version values
    }

    @Test
    fun nestedKeyTypeAsNegativeIsDifferentEncoding() {
        // Preferred kty is a positive integer (e.g. 02 for EC2). A negative integer is a different value.
        // Closed schema must require the exact positive key-type integer.
        val preferred = ENROLLMENT_PROOF_HEX
        val asNeg = preferred.replace("0102", "0120")
        assertTrue(asNeg != preferred)
        assertTrue(asNeg.contains("0120"))
        // Future closed schema must enforce the exact kty value
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
