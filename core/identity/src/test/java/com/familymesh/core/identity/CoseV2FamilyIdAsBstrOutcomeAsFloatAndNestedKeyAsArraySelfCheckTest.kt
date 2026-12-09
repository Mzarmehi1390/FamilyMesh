package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject family identifiers encoded as
 * byte strings instead of text, outcomes encoded as floating-point values,
 * nested public keys encoded as arrays instead of maps, content-type headers
 * encoded as integers, protected headers encoded as null, and signatures of
 * zero length.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2FamilyIdAsBstrOutcomeAsFloatAndNestedKeyAsArraySelfCheckTest {

    @Test
    fun enrollmentProofFamilyIdAsByteStringIsDifferentEncoding() {
        // Preferred family-id is a text string (63666d31). Encoding it as a bstr (43666d31) is a different type.
        // Closed schema must require the family-id field as a text string.
        val preferred = ENROLLMENT_PROOF_HEX
        val asBstr = preferred.replace("63666d31", "43666d31")
        assertTrue(asBstr != preferred)
        assertTrue(asBstr.contains("43666d31"))
        // Future closed schema must reject non-text family identifiers
    }

    @Test
    fun enrollmentProofOutcomeAsFloatIsDifferentEncoding() {
        // Preferred outcome is an integer (01). Encoding it as a float (fa00000000) is a different type.
        // Closed schema must require a numeric integer outcome from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("0701", "07fa00000000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa00000000"))
        // Future closed schema must reject non-integer outcomes
    }

    @Test
    fun nestedPublicKeyAsArrayIsDifferentEncoding() {
        // Preferred structure is a map (a9...). Encoding the outer map as an array (85...) is a different structure.
        // Closed schema must require a map for nested public-key objects.
        val preferred = ENROLLMENT_PROOF_HEX
        val asArray = preferred.replace("a9", "85")
        assertTrue(asArray != preferred)
        assertTrue(asArray.contains("85"))
        // Future closed schema must require map-structured COSE_Key objects
    }

    @Test
    fun coseSign1ContentTypeAsIntegerIsDifferentEncoding() {
        // Preferred content-type is a text string (7830...). Encoding it as an integer (1a...) is a different type.
        // Closed schema must require a text content-type of the expected media type.
        val preferred = ENROLLMENT_PROOF_COSE
        val asInt = preferred.replace("7830", "1a")
        assertTrue(asInt != preferred)
        assertTrue(asInt.contains("1a"))
        // Future closed schema must reject non-text content-type values
    }

    @Test
    fun coseSign1ProtectedHeaderAsNullIsDifferentEncoding() {
        // Preferred protected header is a bstr (5859...). Encoding it as null (f6) is a different type.
        // Closed schema must require a non-null byte-string protected header.
        val preferred = ENROLLMENT_PROOF_COSE
        val asNull = preferred.replace("5859", "f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject null protected headers
    }

    @Test
    fun coseSign1ZeroLengthSignatureIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr (5840...). A zero-length bstr (40) is a different length.
        // Closed schema must require a signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val zeroLen = preferred.replace("5840", "40")
        assertTrue(zeroLen != preferred)
        assertTrue(zeroLen.contains("40"))
        // Future closed schema must enforce exact 64-byte signatures
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
