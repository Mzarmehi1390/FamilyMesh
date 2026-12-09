package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nested x-coordinates encoded as
 * indefinite-length byte strings, unprotected headers encoded as the simple
 * value null, content-types encoded as indefinite-length text strings,
 * signatures encoded as the simple value false, protocol versions encoded as
 * indefinite-length text strings, and request identifiers encoded as
 * indefinite-length byte strings.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NestedXAsIndefiniteBstrUnprotectedAsNullAndContentTypeAsIndefiniteTextSelfCheckTest {

    @Test
    fun nestedXCoordinateAsIndefiniteBstrIsDifferentEncoding() {
        // Preferred nested x-coordinate is a definite-length bstr of exact length 32.
        // Encoding it as an indefinite-length byte string is a different type.
        // Closed schema must require definite-length byte-string coordinates of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("5820aa3ea3d2", "5f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("5f"))
        // Future closed schema must reject indefinite-length coordinate encodings
    }

    @Test
    fun coseSign1UnprotectedAsNullIsDifferentEncoding() {
        // Preferred unprotected header is an empty map.
        // Encoding it as the simple value null is a different type.
        // Closed schema must require an empty map for unprotected headers.
        val preferred = ENROLLMENT_PROOF_COSE
        val asNull = preferred.replace("a0", "f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject null unprotected headers
    }

    @Test
    fun coseSign1ContentTypeAsIndefiniteTextIsDifferentEncoding() {
        // Preferred content-type is a definite-length text string.
        // Encoding it as an indefinite-length text string is a different type.
        // Closed schema must require definite-length text content-type values.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("7830", "7f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("7f"))
        // Future closed schema must reject indefinite-length text content-types
    }

    @Test
    fun coseSign1SignatureAsFalseIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr.
        // Encoding it as the simple value false is a different type.
        // Closed schema must require a definite-length byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asFalse = preferred.replace("5840320386e2", "f4")
        assertTrue(asFalse != preferred)
        assertTrue(asFalse.contains("f4"))
        // Future closed schema must reject non-bstr signatures
    }

    @Test
    fun enrollmentProofVersionAsIndefiniteTextIsDifferentEncoding() {
        // Preferred protocol version is a definite integer.
        // Encoding it as an indefinite-length text string is a different type.
        // Closed schema must require definite integer versions.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0102", "017f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("017f"))
        // Future closed schema must reject non-integer versions
    }

    @Test
    fun enrollmentProofRequestIdAsIndefiniteBstrIsDifferentEncoding() {
        // Preferred request-id is a definite-length text string.
        // Encoding it as an indefinite-length byte string is a different type.
        // Closed schema must require definite-length text request identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0363727131", "035f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("035f"))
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
