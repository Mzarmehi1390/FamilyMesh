package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject key identifiers encoded as
 * floating-point values, content types encoded as floating-point values,
 * protocol versions encoded as the simple value null, request identifiers
 * encoded as floating-point values, family identifiers encoded as
 * floating-point values, and signatures encoded as indefinite-length maps.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2KeyIdAsFloatContentTypeAsFloatAndVersionAsNullSelfCheckTest {

    @Test
    fun enrollmentProofKeyIdAsFloatIsDifferentEncoding() {
        // Preferred key-id is a definite-length bstr of exact length 32.
        // Encoding it as a float is a different type.
        // Closed schema must require byte-string key identifiers of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("5820aa3ea3d2", "fa3f800000aa3ea3d2")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa3f800000aa3ea3d2"))
        // Future closed schema must reject non-bstr key identifiers
    }

    @Test
    fun coseSign1ContentTypeAsFloatIsDifferentEncoding() {
        // Preferred content-type is a text string.
        // Encoding it as a float is a different type.
        // Closed schema must require the exact text content type.
        val preferred = ENROLLMENT_PROOF_COSE
        val asFloat = preferred.replace("7830", "fa3f800000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa3f800000"))
        // Future closed schema must reject non-text content types
    }

    @Test
    fun enrollmentProofVersionAsNullIsDifferentEncoding() {
        // Preferred protocol version is a small unsigned integer.
        // Encoding it as the simple value null is a different type.
        // Closed schema must require an integer version from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asNull = preferred.replace("a90102", "a9f602")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("a9f602"))
        // Future closed schema must reject non-integer protocol versions
    }

    @Test
    fun enrollmentProofRequestIdAsFloatIsDifferentEncoding() {
        // Preferred request-id is a text or bstr.
        // Encoding it as a float is a different type.
        // Closed schema must require the expected type for request identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("0363727131", "03fa3f800000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("03fa3f800000"))
        // Future closed schema must reject non-text/bstr request identifiers
    }

    @Test
    fun enrollmentProofFamilyIdAsFloatIsDifferentEncoding() {
        // Preferred family-id is a definite-length text string.
        // Encoding it as a float is a different type.
        // Closed schema must require definite-length text family identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("0463666d31", "04fa3f800000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("04fa3f800000"))
        // Future closed schema must reject non-text family identifiers
    }

    @Test
    fun coseSign1SignatureAsIndefiniteMapIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr.
        // Encoding it as an indefinite-length map is a different type.
        // Closed schema must require a definite-length byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asMap = preferred.replace("5840320386e2", "bfff5840320386e2")
        assertTrue(asMap != preferred)
        assertTrue(asMap.contains("bfff"))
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
