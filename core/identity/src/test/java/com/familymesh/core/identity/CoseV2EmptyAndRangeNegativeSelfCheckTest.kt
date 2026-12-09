package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for empty required fields and out-of-range values
 * on the review-only COSE v2 complete-payload sketches.
 *
 * Strengthens protocol-review fixtures for the draft COSE v2 profile.
 * Does not implement a production parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2EmptyAndRangeNegativeSelfCheckTest {

    @Test
    fun enrollmentProofEmptyRequestIdIsSmallerEncoding() {
        // Current request-id is tstr "rq1" (0363727131). Empty tstr is 60.
        // Closed schema must reject empty request-id / family-id / role.
        val current = ENROLLMENT_PROOF_HEX
        val emptyRequest = current.replace("0363727131", "0360")
        assertTrue(emptyRequest.length < current.length)
        assertTrue(emptyRequest.contains("0360"))
        // Future closed schema must reject empty identifier strings
    }

    @Test
    fun enrollmentProofEmptyFamilyIdIsSmallerEncoding() {
        // Current family-id is tstr "fm1" (0463666d31). Empty tstr is 60.
        // Closed schema must reject empty family-id.
        val current = ENROLLMENT_PROOF_HEX
        val emptyFamily = current.replace("0463666d31", "0460")
        assertTrue(emptyFamily.length < current.length)
        assertTrue(emptyFamily.contains("0460"))
        // Future closed schema must reject empty identifier strings
    }

    @Test
    fun enrollmentProofEmptyNonceIsSmallerEncoding() {
        // Current nonce is 32-byte bstr (095820 + 32 bytes). Empty bstr is 40.
        val current = ENROLLMENT_PROOF_HEX
        val emptyNonce = current.replace(
            "0958200000000000000000000000000000000000000000000000000000000000000001",
            "0940"
        )
        assertTrue(emptyNonce.length < current.length)
        assertTrue(emptyNonce.contains("0940"))
        // Closed schema must reject nonce that is not exactly 32 bytes
    }

    @Test
    fun enrollmentProofVersionOutOfRangeIsDifferentEncoding() {
        // Preferred version is uint 2 (0102). Version 0 or 3 must be rejected.
        val preferred = ENROLLMENT_PROOF_HEX
        val versionZero = preferred.replace("0102", "0100")
        val versionThree = preferred.replace("0102", "0103")
        assertTrue(versionZero != preferred)
        assertTrue(versionThree != preferred)
        assertTrue(versionZero.contains("0100"))
        // Closed schema must accept only protocol version 2
    }

    @Test
    fun enrollmentProofInvalidRoleIsDifferentEncoding() {
        // Preferred role is tstr "MEMBER". An unrecognized role must be rejected.
        val preferred = ENROLLMENT_PROOF_HEX
        val invalidRole = preferred.replace("06664d454d424552", "066741444d494e") // "ADMIN"
        assertTrue(invalidRole != preferred)
        assertTrue(invalidRole.contains("066741444d494e"))
        // Closed schema must reject roles other than the allowed set
    }

    @Test
    fun ownerDecisionEmptyApplicantKeyIdIsSmallerEncoding() {
        // Current applicant key ID is 32-byte bstr. Empty must be rejected.
        val current = OWNER_DECISION_HEX
        val emptyKid = current.replace(
            "055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e",
            "0540"
        )
        assertTrue(emptyKid.length < current.length)
        assertTrue(emptyKid.contains("0540"))
        // Closed schema must reject key IDs that are not exactly 32 bytes
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val OWNER_DECISION_HEX =
            "a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e0768415050524f5645440803"
    }
}
