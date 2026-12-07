package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and length mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject protocol versions encoded as
 * floating-point values, request identifiers encoded as integers, roles
 * encoded as indefinite-length text strings, nested public-key x-coordinates
 * encoded as floating-point values, unprotected headers encoded as
 * indefinite-length maps, and signature components encoded as negative
 * integers.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2VersionAsFloatRequestIdAsIntegerAndRoleAsIndefiniteTextSelfCheckTest {

    @Test
    fun enrollmentProofVersionAsFloatIsDifferentEncoding() {
        // Preferred protocol version is a small unsigned integer (01).
        // Encoding it as a float (fa...) is a different type.
        // Closed schema must require an integer version from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("a90102", "a9fa3f80000002")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("a9fa3f80000002"))
        // Future closed schema must reject non-integer protocol versions
    }

    @Test
    fun enrollmentProofRequestIdAsIntegerIsDifferentEncoding() {
        // Preferred request-id is a text or bstr. Encoding the following field as an integer is a different type.
        // Closed schema must require the request-id field as the expected type.
        val preferred = ENROLLMENT_PROOF_HEX
        val asInteger = preferred.replace("0363727131", "030172")
        assertTrue(asInteger != preferred)
        assertTrue(asInteger.contains("030172"))
        // Future closed schema must reject non-text/bstr request identifiers
    }

    @Test
    fun enrollmentProofRoleAsIndefiniteTextIsDifferentEncoding() {
        // Preferred role is a definite-length text string (664d454d424552).
        // An indefinite-length text (7f ... ff) is a different encoding.
        // Closed schema must require definite-length text roles from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val indefinite = preferred.replace("664d454d424552", "7f664d454d424552ff")
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("7f664d454d424552ff"))
        // Future closed schema must reject indefinite-length roles
    }

    @Test
    fun nestedKeyXCoordinateAsFloatIsDifferentEncoding() {
        // Preferred x-coordinate is a definite-length bstr of exact length 32.
        // Encoding it as a float is a different type.
        // Closed schema must require byte-string coordinates of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("5820aa3ea3d2", "fa3f800000aa3ea3d2")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa3f800000aa3ea3d2"))
        // Future closed schema must reject non-bstr coordinates
    }

    @Test
    fun coseSign1UnprotectedHeaderAsIndefiniteMapIsDifferentEncoding() {
        // Preferred unprotected header is a definite empty map (a0).
        // An indefinite-length map (bf ... ff) is a different encoding.
        // Closed schema must require a definite empty unprotected header.
        val preferred = ENROLLMENT_PROOF_COSE
        val indefinite = preferred.replace("a0", "bfff")
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("bfff"))
        // Future closed schema must reject indefinite-length unprotected headers
    }

    @Test
    fun coseSign1SignatureComponentAsNegativeIntegerIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr. Treating a component as a negative integer is a different type.
        // Closed schema must require a definite-length byte-string signature of exact length 64 with low-S policy.
        val preferred = ENROLLMENT_PROOF_COSE
        val asNegative = preferred.replace("5840320386e2", "3bffffffffffffffff5840320386e2")
        assertTrue(asNegative != preferred)
        assertTrue(asNegative.contains("3bffffffffffffffff"))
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
