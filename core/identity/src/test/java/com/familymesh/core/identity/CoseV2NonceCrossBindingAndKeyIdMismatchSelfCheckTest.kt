package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for nonce cross-binding and key-id mismatches on the
 * review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nonces that do not match across
 * nested enrollment artifacts and key identifiers that do not bind to the
 * corresponding public key.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NonceCrossBindingAndKeyIdMismatchSelfCheckTest {

    @Test
    fun enrollmentProofNonceMismatchIsDifferentEncoding() {
        // Preferred nonce is the 32-byte value starting 5820aa3ea3.... A different nonce must not verify against a signature over the original.
        // Closed schema must enforce exact nonce match across the enrollment chain where required.
        val preferred = ENROLLMENT_PROOF_HEX
        val mismatched = preferred.replace(
            "5820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e",
            "5820bb3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e"
        )
        assertTrue(mismatched != preferred)
        assertTrue(mismatched.contains("5820bb3ea3"))
        // Future closed schema must reject nonce cross-binding failures
    }

    @Test
    fun ownerDecisionApplicantKeyIdMismatchIsDifferentEncoding() {
        // Preferred applicant key ID appears in the owner decision. A different key ID must not bind.
        // Closed schema must enforce that the key ID matches the applicant public key.
        val preferred = OWNER_DECISION_HEX
        val mismatched = preferred.replace(
            "055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e",
            "055820bb3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e"
        )
        assertTrue(mismatched != preferred)
        assertTrue(mismatched.contains("055820bb3ea3"))
        // Future closed schema must reject key-id mismatches against the signed key
    }

    @Test
    fun enrollmentProofAndOwnerDecisionShareNonceBindingNote() {
        // Document the preferred binding: enrollment proof nonce and related identifiers are consistent in the published sketches.
        val proof = ENROLLMENT_PROOF_HEX
        val decision = OWNER_DECISION_HEX
        assertTrue(proof.contains("5820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e"))
        assertTrue(decision.contains("5820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e"))
        // Future verifier must enforce exact nonce and key-id equality across the chain where applicable
    }

    @Test
    fun applicantAcceptanceNonceMismatchIsDifferentEncoding() {
        // Applicant acceptance contains a nonce/key binding. Mismatch must be rejected.
        val preferred = APPLICANT_ACCEPTANCE_HEX
        val mismatched = preferred.replace(
            "0358200000000000000000000000000000000000000000000000000000000000000001",
            "0358200000000000000000000000000000000000000000000000000000000000000002"
        )
        assertTrue(mismatched != preferred)
        assertTrue(mismatched.contains("0000000000000000000000000000000000000000000000000000000000000002"))
        // Future closed schema must reject mismatched nonces in acceptance artifacts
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
