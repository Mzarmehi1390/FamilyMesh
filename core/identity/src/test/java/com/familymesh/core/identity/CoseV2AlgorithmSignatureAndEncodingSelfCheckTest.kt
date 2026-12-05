package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for COSE algorithm constraints, signature presence,
 * negative integers, type mismatches on nonces, preferred encodings, and
 * empty nested structures on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject non-ESP256 algorithms, empty or
 * missing signatures, non-positive protocol versions, nonces that are not
 * bstrs, overlong integer encodings, and empty nested key maps.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2AlgorithmSignatureAndEncodingSelfCheckTest {

    @Test
    fun protectedHeaderWrongAlgIsDifferentEncoding() {
        // Current sketch protected header begins a30128 (alg = -9). Preferred ESP256 is a30126.
        // Closed schema must accept only ESP256 for the enrollment profile.
        val preferred = ENROLLMENT_PROOF_COSE
        val wrongAlg = preferred.replace("a30128", "a30126")
        assertTrue(wrongAlg != preferred)
        assertTrue(wrongAlg.contains("a30126"))
        // Future closed schema must accept only alg = -7 (ESP256)
    }

    @Test
    fun coseSign1EmptySignatureIsDifferentEncoding() {
        // Preferred ends with 5840 + 64-byte signature. Empty bstr is 40.
        // Closed schema must reject empty signatures.
        val preferred = ENROLLMENT_PROOF_COSE
        val emptySig = preferred.substring(0, preferred.length - 128) + "40"
        assertTrue(emptySig != preferred)
        assertTrue(emptySig.endsWith("40"))
        assertTrue(emptySig.length < preferred.length)
        // Future closed schema must require a 64-byte low-S signature
    }

    @Test
    fun enrollmentProofProtocolVersionNegativeIsDifferentEncoding() {
        // Preferred protocol version is small positive uint (0102). Negative uses major type 1 (e.g. 0120 for -1).
        // Closed schema must reject non-positive protocol versions.
        val preferred = ENROLLMENT_PROOF_HEX
        val negative = preferred.replace("0102", "0120")
        assertTrue(negative != preferred)
        assertTrue(negative.contains("0120"))
        // Future closed schema must accept only strictly positive protocol versions in range
    }

    @Test
    fun enrollmentProofNonceAsIntegerIsDifferentEncoding() {
        // Preferred nonce is bstr (095820...). An integer 1 would be 0901.
        // Closed schema must reject non-bstr nonces.
        val preferred = ENROLLMENT_PROOF_HEX
        val asInt = preferred.replace(
            "0958200000000000000000000000000000000000000000000000000000000000000001",
            "0901"
        )
        assertTrue(asInt != preferred)
        assertTrue(asInt.contains("0901"))
        assertTrue(asInt.length < preferred.length)
        // Future closed schema must accept only exact 32-byte bstr nonces
    }

    @Test
    fun enrollmentProofCreatedAtOverlongIsDifferentEncoding() {
        // Preferred created-at is small uint (0701). Overlong four-byte is 071a00000001.
        // Preferred CBOR / closed schema must reject non-shortest encodings.
        val preferred = ENROLLMENT_PROOF_HEX
        val overlong = preferred.replace("0701", "071a00000001")
        assertTrue(overlong != preferred)
        assertTrue(overlong.contains("071a00000001"))
        // Future closed schema must accept only preferred integer encodings
    }

    @Test
    fun nestedCoseKeyEmptyMapIsSmallerEncoding() {
        // Preferred nested map is a4 with four labels. Empty map is a0.
        // Closed schema must reject empty or incomplete nested COSE_Key maps.
        val preferred = INITIAL_OWNER_TRUST_HEX
        val empty = preferred.replace(
            "a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5",
            "a0"
        )
        assertTrue(empty != preferred)
        assertTrue(empty.contains("a0"))
        assertTrue(empty.length < preferred.length)
        // Future closed schema must require complete EC2/P-256 nested keys
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val INITIAL_OWNER_TRUST_HEX =
            "a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "060107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296" +
                "2258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
