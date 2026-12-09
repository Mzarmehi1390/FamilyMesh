package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for cross-binding requirements and additional type
 * mismatches on the review-only COSE v2 complete-payload sketches.
 *
 * Documents that a closed schema must reject key identifiers encoded as text
 * (instead of the required 32-byte bstr), outcome encoded as an integer
 * (instead of a text string), empty outcome strings, and protocol version
 * encoded as text. Also records the required exact family-id binding between
 * enrollment-proof and owner-decision artifacts.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2CrossBindingAndTypeSelfCheckTest {

    @Test
    fun ownerDecisionApplicantKeyIdAsTextIsDifferentEncoding() {
        // Current applicant key ID is 32-byte bstr (055820 + 32 bytes).
        // A text string of the same length would use major type 3.
        // Closed schema must reject non-bstr key identifiers.
        val current = OWNER_DECISION_HEX
        // Replace the bstr with a short illustrative tstr for the assertion.
        val asText = current.replace(
            "055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e",
            "056c6b65792d69642d74657874" // label 5 + tstr "key-id-text"
        )
        assertTrue(asText != current)
        assertTrue(asText.contains("056c"))
        // Future closed schema must accept only exact 32-byte bstr for key IDs
    }

    @Test
    fun ownerDecisionOutcomeAsIntegerIsDifferentEncoding() {
        // Preferred outcome is tstr "APPROVED" (0768415050524f564544).
        // An integer 1 would be 0701. Closed schema must reject non-text outcomes.
        val preferred = OWNER_DECISION_HEX
        val asInt = preferred.replace("0768415050524f564544", "0701")
        assertTrue(asInt != preferred)
        assertTrue(asInt.contains("0701"))
        // Future closed schema must accept only the allowed text outcomes
    }

    @Test
    fun ownerDecisionEmptyOutcomeIsSmallerEncoding() {
        // Current outcome is tstr "APPROVED". Empty tstr is 60.
        // Closed schema must reject empty outcome strings.
        val current = OWNER_DECISION_HEX
        val emptyOutcome = current.replace("0768415050524f564544", "0760")
        assertTrue(emptyOutcome.length < current.length)
        assertTrue(emptyOutcome.contains("0760"))
        // Future closed schema must reject empty or unrecognized outcome values
    }

    @Test
    fun enrollmentProofVersionAsTextIsDifferentEncoding() {
        // Preferred version is small uint 2 (0102). A text "2" is 6132.
        // Closed schema must reject non-integer protocol versions.
        val preferred = ENROLLMENT_PROOF_HEX
        val asText = preferred.replace("0102", "016132")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("016132"))
        // Future closed schema must accept only integer protocol version 2
    }

    @Test
    fun enrollmentProofAndOwnerDecisionFamilyIdsMustMatch() {
        // Both published sketches use family-id "fm1" (63666d31).
        // A future verifier must reject an owner-decision whose family-id does not
        // exactly match the family-id of the enrollment-proof it claims to decide.
        assertTrue(ENROLLMENT_PROOF_HEX.contains("0463666d31"))
        assertTrue(OWNER_DECISION_HEX.contains("0363666d31"))
        // Illustrative mismatch would be a different tstr under the same label.
        val mismatched = OWNER_DECISION_HEX.replace("0363666d31", "0363666d32") // "fm2"
        assertTrue(mismatched != OWNER_DECISION_HEX)
        // Closed binding rules must reject family-id mismatch across related artifacts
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
