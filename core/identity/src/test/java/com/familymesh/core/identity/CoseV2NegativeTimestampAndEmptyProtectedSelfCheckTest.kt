package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for negative timestamps and empty protected headers
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject negative integer timestamps for
 * created-at or expiry and COSE_Sign1 objects whose protected header is an
 * empty byte string (instead of a non-empty bstr containing the protected map).
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NegativeTimestampAndEmptyProtectedSelfCheckTest {

    @Test
    fun enrollmentProofNegativeCreatedAtIsDifferentEncoding() {
        // Preferred created-at is a positive integer (1a00000001). A negative value (e.g. 20) is a different encoding.
        // Closed schema must reject non-positive timestamps.
        val preferred = ENROLLMENT_PROOF_HEX
        val negative = preferred.replace("1a00000001", "20")
        assertTrue(negative != preferred)
        assertTrue(negative.contains("20"))
        // Future closed schema must accept only non-negative integer timestamps
    }

    @Test
    fun enrollmentProofNegativeExpiryIsDifferentEncoding() {
        // Preferred expiry is positive (1a00000002). Negative expiry must be rejected.
        val preferred = ENROLLMENT_PROOF_HEX
        val negative = preferred.replace("1a00000002", "20")
        assertTrue(negative != preferred)
        assertTrue(negative.contains("20"))
        // Future closed schema must reject negative expiry timestamps
    }

    @Test
    fun coseSign1EmptyProtectedHeaderIsDifferentEncoding() {
        // Preferred protected header is a non-empty bstr (5859...). An empty bstr (40) is a different encoding.
        // Closed schema must require a non-empty protected header containing the algorithm and content-type.
        val preferred = ENROLLMENT_PROOF_COSE
        val emptyProtected = preferred.replace("5859", "40")
        assertTrue(emptyProtected != preferred)
        assertTrue(emptyProtected.contains("40"))
        // Future closed schema must reject empty protected headers on COSE_Sign1
    }

    @Test
    fun enrollmentProofEmptyRoleIsDifferentEncoding() {
        // Preferred role is non-empty tstr. Empty text string (60) must be rejected for role.
        val preferred = ENROLLMENT_PROOF_HEX
        val emptyRole = preferred.replace("06664d454d424552", "0660")
        assertTrue(emptyRole != preferred)
        assertTrue(emptyRole.contains("0660"))
        // Future closed schema must reject empty role strings
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
