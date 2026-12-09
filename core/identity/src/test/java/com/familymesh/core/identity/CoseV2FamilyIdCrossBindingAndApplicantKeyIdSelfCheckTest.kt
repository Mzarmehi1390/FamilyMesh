package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for family-id cross-binding and applicant key ID
 * constraints on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject family identifiers that do not
 * match across nested artifacts and applicant key IDs that are not the expected
 * length or do not match the signed public key.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2FamilyIdCrossBindingAndApplicantKeyIdSelfCheckTest {

    @Test
    fun ownerDecisionFamilyIdMismatchIsDifferentEncoding() {
        // Preferred family-id is "fm1" (63666d31). A different family-id must not verify against a signature over the original.
        // Closed schema must bind the family-id across the owner decision and the nested enrollment request.
        val preferred = OWNER_DECISION_HEX
        val mismatched = preferred.replace("63666d31", "63666d32")
        assertTrue(mismatched != preferred)
        assertTrue(mismatched.contains("63666d32"))
        // Future closed schema must reject family-id cross-binding failures
    }

    @Test
    fun applicantAcceptanceKeyIdWrongLengthIsDifferentEncoding() {
        // Preferred applicant key ID is a 32-byte bstr (5820...). A 31-byte value must be rejected.
        // Closed schema must require exact 32-byte key identifiers.
        val preferred = APPLICANT_ACCEPTANCE_HEX
        // Replace a 5820 with 581f and shorten (illustrative).
        val shortId = preferred.replaceFirst("5820", "581f").replaceFirst("aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e", "aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c")
        assertTrue(shortId != preferred)
        assertTrue(shortId.contains("581f"))
        // Future closed schema must require exact 32-byte key IDs
    }

    @Test
    fun enrollmentProofFamilyIdCrossBindingNote() {
        // Enrollment proof family-id must match the family-id later used in the owner decision.
        // This fixture documents the binding requirement for review.
        val proof = ENROLLMENT_PROOF_HEX
        val decision = OWNER_DECISION_HEX
        assertTrue(proof.contains("63666d31") && decision.contains("63666d31"))
        // Future verifier must enforce exact family-id match across the enrollment chain
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val OWNER_DECISION_HEX =
            "a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e0768415050524f5645440803"

        private const val APPLICANT_ACCEPTANCE_HEX =
            "a6010202040358200000000000000000000000000000000000000000000000000000000000000001" +
                "045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "05a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296" +
                "2258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f50604"
    }
}
