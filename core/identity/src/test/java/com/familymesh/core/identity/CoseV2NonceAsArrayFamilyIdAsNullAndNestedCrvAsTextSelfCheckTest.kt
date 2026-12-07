package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nonces encoded as arrays,
 * family identifiers encoded as the simple value null, nested curve
 * identifiers encoded as text strings, content types encoded as null,
 * timestamps encoded as null, and signatures encoded as the simple value true.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NonceAsArrayFamilyIdAsNullAndNestedCrvAsTextSelfCheckTest {

    @Test
    fun enrollmentProofNonceAsArrayIsDifferentEncoding() {
        // Preferred nonce is a definite-length bstr of exact length 32.
        // Encoding it as an array is a different type.
        // Closed schema must require byte-string nonces of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asArray = preferred.replace("5820aa3ea3d2", "815820aa3ea3d2")
        assertTrue(asArray != preferred)
        assertTrue(asArray.contains("815820aa3ea3d2"))
        // Future closed schema must reject non-bstr nonces
    }

    @Test
    fun enrollmentProofFamilyIdAsNullIsDifferentEncoding() {
        // Preferred family-id is a definite-length text string.
        // Encoding it as the simple value null is a different type.
        // Closed schema must require definite-length text family identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asNull = preferred.replace("0463666d31", "04f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("04f6"))
        // Future closed schema must reject null family identifiers
    }

    @Test
    fun nestedCrvAsTextIsDifferentEncoding() {
        // Preferred nested curve is a small integer (P-256 = 1).
        // Encoding it as a text string is a different type.
        // Closed schema must require the exact integer curve identifier.
        val preferred = ENROLLMENT_PROOF_HEX
        val asText = preferred.replace("a90102", "a961637276")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("61637276"))
        // Future closed schema must reject non-integer curve identifiers
    }

    @Test
    fun coseSign1ContentTypeAsNullIsDifferentEncoding() {
        // Preferred content-type is a text string.
        // Encoding it as the simple value null is a different type.
        // Closed schema must require the exact text content type.
        val preferred = ENROLLMENT_PROOF_COSE
        val asNull = preferred.replace("7830", "f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject null content types
    }

    @Test
    fun enrollmentProofTimestampAsNullIsDifferentEncoding() {
        // Preferred created-at is a definite integer.
        // Encoding it as the simple value null is a different type.
        // Closed schema must require integer timestamps.
        val preferred = ENROLLMENT_PROOF_HEX
        val asNull = preferred.replace("1a00000001", "f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject null timestamps
    }

    @Test
    fun coseSign1SignatureAsTrueIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr.
        // Encoding it as the simple value true is a different type.
        // Closed schema must require a definite-length byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asTrue = preferred.replace("5840320386e2", "f5")
        assertTrue(asTrue != preferred)
        assertTrue(asTrue.contains("f5"))
        // Future closed schema must reject non-bstr signatures
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
