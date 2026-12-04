package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for type mismatches and additional empty-field cases
 * on the review-only COSE v2 complete-payload sketches.
 *
 * Strengthens protocol-review fixtures for the draft COSE v2 profile.
 * Does not implement a production parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2TypeMismatchSelfCheckTest {

    @Test
    fun enrollmentProofProtocolVersionAsTstrIsDifferentEncoding() {
        // Preferred protocol-version is uint 2 (0102). Encoding it as tstr "2" must be rejected.
        val preferred = ENROLLMENT_PROOF_HEX
        // Replace 0102 with 016132 (tstr "2")
        val asTstr = preferred.replace("0102", "016132")
        assertTrue(asTstr != preferred)
        assertTrue(asTstr.contains("016132"))
        // Closed schema must accept only uint 2 for protocol-version
    }

    @Test
    fun enrollmentProofArtifactTypeAsTstrIsDifferentEncoding() {
        // Preferred artifact-type is uint 1 (0201). Encoding it as tstr must be rejected.
        val preferred = ENROLLMENT_PROOF_HEX
        val asTstr = preferred.replace("0201", "026131") // tstr "1"
        assertTrue(asTstr != preferred)
        assertTrue(asTstr.contains("026131"))
        // Closed schema must accept only the expected uint for artifact-type
    }

    @Test
    fun enrollmentProofEmptyFamilyIdIsSmallerEncoding() {
        // Current family-id is tstr "fm1" (0463666d31). Empty tstr is 60.
        val current = ENROLLMENT_PROOF_HEX
        val emptyFamily = current.replace("0463666d31", "0460")
        assertTrue(emptyFamily.length < current.length)
        assertTrue(emptyFamily.contains("0460"))
        // Closed schema must reject empty identifier strings
    }

    @Test
    fun ownerDecisionEmptyOutcomeIsSmallerEncoding() {
        // Current outcome is tstr "APPROVED" (0768415050524f564544). Empty tstr is 60.
        val current = OWNER_DECISION_HEX
        val emptyOutcome = current.replace("0768415050524f564544", "0760")
        assertTrue(emptyOutcome.length < current.length)
        assertTrue(emptyOutcome.contains("0760"))
        // Closed schema must reject empty or unrecognized outcome strings
    }

    @Test
    fun applicantAcceptanceExactDecisionAsTstrIsDifferentEncoding() {
        // exact-owner-decision must be bstr. Encoding the label value as tstr must be rejected.
        val preferred = APPLICANT_ACCEPTANCE_HEX
        // The current starts with a6 01 02 02 04 03 58 20 ...
        // Replace the bstr indicator with tstr of similar content for illustration
        val asTstr = preferred.replace("035820", "0360") // empty for size difference, or more precise
        assertTrue(asTstr.length < preferred.length)
        // Closed schema must accept only bstr for exact-owner-decision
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
