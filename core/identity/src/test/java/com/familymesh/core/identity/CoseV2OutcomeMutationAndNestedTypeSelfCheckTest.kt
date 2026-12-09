package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for outcome mutation and nested-type constraints
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject owner-decision outcome changes,
 * nested public keys that are not maps, non-integer timestamps, and
 * exact-owner-decision values that are not well-formed COSE_Sign1 objects.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2OutcomeMutationAndNestedTypeSelfCheckTest {

    @Test
    fun ownerDecisionOutcomeApprovedToRejectedIsDifferentEncoding() {
        // Preferred outcome is tstr "APPROVED" (0768415050524f564544).
        // "REJECTED" is a different tstr. A signature over the original must not verify against the mutated payload.
        // Closed schema must treat distinct outcomes as distinct artifacts.
        val preferred = OWNER_DECISION_HEX
        val rejected = preferred.replace("0768415050524f564544", "076852454a4543544544")
        assertTrue(rejected != preferred)
        assertTrue(rejected.contains("076852454a4543544544"))
        // Future closed schema must accept only the allowed outcome strings and bind them to the signed artifact
    }

    @Test
    fun nestedPublicKeyAsBstrIsDifferentEncoding() {
        // Preferred nested COSE_Key is a map (a4 ...). A bstr would use major type 2.
        // Closed schema must require nested public keys to be COSE_Key maps.
        val preferred = INITIAL_OWNER_TRUST_HEX
        // Replace the nested map start a4 with a short bstr 5820 + dummy (illustrative).
        val asBstr = preferred.replaceFirst("07a4", "075820" + "00".repeat(32))
        assertTrue(asBstr != preferred)
        assertTrue(asBstr.contains("075820"))
        // Future closed schema must accept only maps for nested public keys
    }

    @Test
    fun enrollmentProofCreatedAtAsFloatIsDifferentEncoding() {
        // Preferred created-at-ms is small uint (0701). A float would use major type 7.
        // Closed schema must reject non-integer timestamps.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("0701", "07fa3f800000") // illustrative float
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("07fa3f800000"))
        // Future closed schema must accept only integer timestamps
    }

    @Test
    fun exactOwnerDecisionNotCoseSign1IsDifferentEncoding() {
        // Preferred exact-owner-decision is a bstr. A value that is not a tagged COSE_Sign1
        // (e.g. plain map or wrong tag) must be rejected by a future verifier that checks nested structure.
        val preferred = APPLICANT_ACCEPTANCE_HEX
        // Replace the illustrative bstr start with a plain map a1 (not tag 18).
        val notCose = preferred.replaceFirst("035820", "03a1")
        assertTrue(notCose != preferred)
        assertTrue(notCose.contains("03a1"))
        // Future closed schema must require the nested decision to be a valid COSE_Sign1 of an approved owner decision
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val OWNER_DECISION_HEX =
            "a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e0768415050524f5645440803"

        private const val INITIAL_OWNER_TRUST_HEX =
            "a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "060107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296" +
                "2258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5"

        private const val APPLICANT_ACCEPTANCE_HEX =
            "a6010202040358200000000000000000000000000000000000000000000000000000000000000001" +
                "045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "05a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296" +
                "2258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f50604"
    }
}
