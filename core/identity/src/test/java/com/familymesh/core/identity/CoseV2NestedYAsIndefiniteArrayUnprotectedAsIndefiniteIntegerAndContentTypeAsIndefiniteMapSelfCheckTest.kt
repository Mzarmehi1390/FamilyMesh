package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nested y-coordinates encoded as
 * indefinite-length arrays, unprotected headers encoded as indefinite-length
 * integers, content types encoded as indefinite-length maps, versions encoded as
 * indefinite-length text, signatures encoded as indefinite-length maps,
 * and request identifiers encoded as indefinite-length text.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NestedYAsIndefiniteArrayUnprotectedAsIndefiniteIntegerAndContentTypeAsIndefiniteMapSelfCheckTest {

    @Test
    fun nestedYAsIndefiniteArrayIsDifferentEncoding() {
        // Preferred nested y-coordinate is a definite-length bstr under label -3.
        // Encoding the value as an indefinite-length array is a different type.
        // Closed schema must require definite-length byte-string coordinates of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("582000000000", "9f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("9f"))
        // Future closed schema must reject non-bstr coordinates
    }

    @Test
    fun coseSign1UnprotectedAsIndefiniteIntegerIsDifferentEncoding() {
        // Preferred unprotected header is a definite empty map.
        // Encoding it as an indefinite-length integer is a different type.
        // Closed schema must require definite-length empty maps for unprotected headers.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("a0", "1f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("1f"))
        // Future closed schema must reject indefinite-length unprotected headers
    }

    @Test
    fun coseSign1ContentTypeAsIndefiniteMapIsDifferentEncoding() {
        // Preferred content-type is a definite-length text string.
        // Encoding it as an indefinite-length map is a different type.
        // Closed schema must require definite-length text content types from the allowed set.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("7830", "bf")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("bf"))
        // Future closed schema must reject non-text content types
    }

    @Test
    fun enrollmentProofVersionAsIndefiniteTextIsDifferentEncoding() {
        // Preferred version is a small definite integer (2).
        // Encoding it as an indefinite-length text string is a different type.
        // Closed schema must require definite integer versions from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("0102", "017f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("017f"))
        // Future closed schema must reject non-integer versions
    }

    @Test
    fun coseSign1SignatureAsIndefiniteMapIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr.
        // Encoding it as an indefinite-length map is a different type.
        // Closed schema must require a definite-length byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asIndefinite = preferred.replace("5840320386e2", "bf")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("bf"))
        // Future closed schema must reject non-bstr signatures
    }

    @Test
    fun enrollmentProofRequestIdAsIndefiniteTextIsDifferentEncoding() {
        // Preferred request-id is a definite-length byte string of exact length 32.
        // Encoding it as an indefinite-length text string is a different type.
        // Closed schema must require definite-length byte-string request identifiers of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asIndefinite = preferred.replace("5820aa3ea3d2", "7f")
        assertTrue(asIndefinite != preferred)
        assertTrue(asIndefinite.contains("7f"))
        // Future closed schema must reject non-bstr request identifiers
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
