package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and length mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject protocol versions encoded as
 * byte strings instead of integers, request identifiers encoded as arrays
 * instead of text or byte strings, nonces encoded as indefinite-length byte
 * strings, timestamps using indefinite-length integer encodings, protected
 * headers encoded as arrays, and signatures encoded as indefinite-length
 * byte strings.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2VersionAsBstrRequestIdAsArrayAndNonceAsIndefiniteSelfCheckTest {

    @Test
    fun enrollmentProofVersionAsBstrIsDifferentEncoding() {
        // Preferred protocol version is a small unsigned integer (01).
        // Encoding it as a byte string (4101) is a different type.
        // Closed schema must require an integer version from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asBstr = preferred.replace("a90102", "a941410102")
        assertTrue(asBstr != preferred)
        assertTrue(asBstr.contains("a941410102"))
        // Future closed schema must reject non-integer protocol versions
    }

    @Test
    fun enrollmentProofRequestIdAsArrayIsDifferentEncoding() {
        // Preferred request-id is a text or bstr. Encoding the following field as an array is a different structure.
        // Closed schema must require the request-id field as the expected type.
        val preferred = ENROLLMENT_PROOF_HEX
        val asArray = preferred.replace("0363727131", "038163727131")
        assertTrue(asArray != preferred)
        assertTrue(asArray.contains("038163727131"))
        // Future closed schema must reject non-scalar request identifiers
    }

    @Test
    fun enrollmentProofNonceAsIndefiniteBstrIsDifferentEncoding() {
        // Preferred nonce is a definite-length 32-byte bstr (5820...).
        // An indefinite-length bstr (5f ... ff) is a different encoding.
        // Closed schema must require definite-length byte-string nonces of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val indefinite = preferred.replace("5820", "5f5820ff")
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("5f5820ff"))
        // Future closed schema must reject indefinite-length nonces
    }

    @Test
    fun enrollmentProofTimestampAsIndefiniteIntegerIsDifferentEncoding() {
        // Preferred created-at is a definite integer (1a00000001).
        // An indefinite-length integer encoding is non-canonical / different.
        // Closed schema must require definite shortest integer encodings.
        val preferred = ENROLLMENT_PROOF_HEX
        val indefinite = preferred.replace("1a00000001", "9f1a00000001ff")
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("9f1a00000001ff"))
        // Future closed schema must reject indefinite-length integer timestamps
    }

    @Test
    fun coseSign1ProtectedHeaderAsArrayIsDifferentEncoding() {
        // Preferred protected header is a bstr (5859...).
        // Encoding it as an array (81...) is a different structure.
        // Closed schema must require a byte-string protected header.
        val preferred = ENROLLMENT_PROOF_COSE
        val asArray = preferred.replace("5859", "815859")
        assertTrue(asArray != preferred)
        assertTrue(asArray.contains("815859"))
        // Future closed schema must reject non-bstr protected headers
    }

    @Test
    fun coseSign1SignatureAsIndefiniteBstrIsDifferentEncoding() {
        // Preferred signature is a definite-length 64-byte bstr (5840...).
        // An indefinite-length bstr is a different encoding.
        // Closed schema must require definite-length byte-string signatures of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val indefinite = preferred.replace("5840", "5f5840ff")
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("5f5840ff"))
        // Future closed schema must reject indefinite-length signatures
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
