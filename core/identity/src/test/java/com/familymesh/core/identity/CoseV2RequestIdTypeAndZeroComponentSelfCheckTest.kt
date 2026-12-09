package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for request-id type mismatches and zero signature
 * components on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject request-id encoded as a byte
 * string (instead of text), family-id or role encoded as integers, and
 * ECDSA signatures whose R or S component is the zero value.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2RequestIdTypeAndZeroComponentSelfCheckTest {

    @Test
    fun enrollmentProofRequestIdAsBstrIsDifferentEncoding() {
        // Preferred request-id is definite tstr "rq1" (0363727131).
        // A bstr of the same bytes would be 0343727131. Closed schema must reject non-text identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asBstr = preferred.replace("0363727131", "0343727131")
        assertTrue(asBstr != preferred)
        assertTrue(asBstr.contains("0343727131"))
        // Future closed schema must accept only text strings for request-id and family-id
    }

    @Test
    fun enrollmentProofFamilyIdAsIntegerIsDifferentEncoding() {
        // Preferred family-id is tstr "fm1" (0463666d31). An integer (e.g. 0401) is a different type.
        // Closed schema must reject non-text family identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asInt = preferred.replace("0463666d31", "0401")
        assertTrue(asInt != preferred)
        assertTrue(asInt.contains("0401"))
        // Future closed schema must accept only text strings for family-id
    }

    @Test
    fun enrollmentProofRoleAsIntegerIsDifferentEncoding() {
        // Preferred role is tstr "MEMBER" (06664d454d424552). An integer role must be rejected.
        val preferred = ENROLLMENT_PROOF_HEX
        val asInt = preferred.replace("06664d454d424552", "0601")
        assertTrue(asInt != preferred)
        assertTrue(asInt.contains("0601"))
        // Future closed schema must accept only the allowed text role values
    }

    @Test
    fun coseSign1ZeroRComponentIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr. A signature with R = 0 (first 32 bytes zero) is invalid
        // under ECDSA and must be rejected by a closed verifier.
        val preferred = ENROLLMENT_PROOF_COSE
        // Illustrative: replace the start of the signature bytes with zeros (documentation only).
        val zeroR = preferred.replace(
            "320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438",
            "0000000000000000000000000000000000000000000000000000000000000000"
        )
        assertTrue(zeroR != preferred)
        assertTrue(zeroR.contains("0000000000000000000000000000000000000000000000000000000000000000"))
        // Future closed schema / verifier must reject signatures with zero R or S components
    }

    @Test
    fun coseSign1ZeroSComponentIsDifferentEncoding() {
        // Preferred signature ends with a non-zero S. Zero S is invalid under ECDSA.
        val preferred = ENROLLMENT_PROOF_COSE
        val zeroS = preferred.replace(
            "d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a",
            "0000000000000000000000000000000000000000000000000000000000000000"
        )
        assertTrue(zeroS != preferred)
        assertTrue(zeroS.endsWith("0000000000000000000000000000000000000000000000000000000000000000"))
        // Future closed schema / verifier must reject signatures with zero R or S components
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
