package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional missing-required-label cases and
 * cross-binding requirements on the review-only COSE v2 complete-payload sketches.
 *
 * Strengthens protocol-review fixtures for the draft COSE v2 profile.
 * Does not implement a production parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2AdditionalSchemaAndBindingSelfCheckTest {

    @Test
    fun enrollmentProofMissingRoleIsSmallerEncoding() {
        // Reduce map header a9 -> a8 and drop the role field (label 6 + "MEMBER").
        val withoutRole = ENROLLMENT_PROOF_HEX
            .replaceFirst("a9", "a8")
            .replace("06664d454d424552", "")
        assertTrue(withoutRole.length < ENROLLMENT_PROOF_HEX.length)
        assertTrue(withoutRole.contains("0701"))
        // Closed schema must reject missing label 6 (requested role)
    }

    @Test
    fun ownerDecisionMissingApplicantKeyIdIsSmallerEncoding() {
        // Reduce map header a8 -> a7 and drop the applicant key ID (label 5 + 32-byte bstr).
        val withoutApplicant = OWNER_DECISION_HEX
            .replaceFirst("a8", "a7")
            .replace(
                "055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e",
                ""
            )
        assertTrue(withoutApplicant.length < OWNER_DECISION_HEX.length)
        assertTrue(withoutApplicant.contains("065820"))
        // Closed schema must reject missing label 5 (applicant key ID)
    }

    @Test
    fun applicantAcceptanceMustBindExactOwnerDecision() {
        // Document the required exact binding: the 32-byte exact-owner-decision
        // in the acceptance sketch must match the deterministic encoding of the
        // approved owner decision (or its digest under the final schema).
        // A future verifier must reject any acceptance whose label-3 bstr does not
        // correspond to a previously verified owner decision for the same family/request.
        assertTrue(APPLICANT_ACCEPTANCE_HEX.contains(
            "0358200000000000000000000000000000000000000000000000000000000000000001"
        ))
        // Illustrative binding placeholder; real vectors will freeze the exact bytes or digest.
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
