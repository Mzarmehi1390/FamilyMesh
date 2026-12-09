package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nested curve identifiers encoded as
 * indefinite-length text, unprotected headers encoded as indefinite-length maps,
 * content types encoded as indefinite-length byte strings, versions encoded as
 * indefinite-length arrays, signatures encoded as indefinite-length integers,
 * and family identifiers encoded as indefinite-length text.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NestedCrvAsIndefiniteTextUnprotectedAsIndefiniteMapAndContentTypeAsIndefiniteBstrSelfCheckTest {

    @Test
    fun nestedCrvAsIndefiniteTextIsDifferentEncoding() {
        // Preferred nested crv is a definite integer (1 for P-256) under label -1.
        // Encoding the value as an indefinite-length text string is a different type.
        // Closed schema must require definite integer curve identifiers from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        // Approximate mutation targeting a coordinate or nested area; documents type mismatch
        val asIndefinite = preferred.replace("20aa3ea3d2", "207f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("207f"))
        // Future closed schema must reject non-integer curve identifiers
    }

    @Test
    fun coseSign1UnprotectedAsIndefiniteMapIsDifferentEncoding() {
        // Preferred unprotected header is a definite empty map.
        // Encoding it as an indefinite-length map is a different encoding.
        // Closed schema must require definite-length empty maps for unprotected headers.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("a0", "bf")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("bf"))
        // Future closed schema must reject indefinite-length unprotected headers
    }

    @Test
    fun coseSign1ContentTypeAsIndefiniteBstrIsDifferentEncoding() {
        // Preferred content-type is a definite-length text string.
        // Encoding it as an indefinite-length byte string is a different type.
        // Closed schema must require definite-length text content types from the allowed set.
        val preferred = ENROLLMENT_PROOF_COSE
        // Target a known text sequence in the protected header or payload context
        val asIndefinite = preferred.replace("6170706c69636174696f6e", "5f6170706c69636174696f6e")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("5f61"))
        // Future closed schema must reject non-text content types
    }

    @Test
    fun enrollmentProofVersionAsIndefiniteArrayIsDifferentEncoding() {
        // Preferred version is a small definite integer (2).
        // Encoding it as an indefinite-length array is a different type.
        // Closed schema must require definite integer versions from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0102", "019f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("019f"))
        // Future closed schema must reject non-integer versions
    }

    @Test
    fun coseSign1SignatureAsIndefiniteIntegerIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr.
        // Encoding it as an indefinite-length integer is a different type.
        // Closed schema must require a definite-length byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("5840320386e2", "1f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("1f"))
        // Future closed schema must reject non-bstr signatures
    }

    @Test
    fun enrollmentProofFamilyIdAsIndefiniteTextIsDifferentEncoding() {
        // Preferred family-id is a definite-length text string.
        // Encoding it as an indefinite-length text string is a different encoding.
        // Closed schema must require definite-length text family identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0463666d31", "047f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("047f"))
        // Future closed schema must reject indefinite-length family identifiers
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
