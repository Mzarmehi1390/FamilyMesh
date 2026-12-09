package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for duplicate map labels, missing time fields,
 * and non-positive timestamps on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject maps with duplicate labels,
 * enrollment-proofs missing the created-at-ms label, and timestamps that
 * are not strictly positive integers.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2DuplicateLabelAndMissingTimeSelfCheckTest {

    @Test
    fun enrollmentProofDuplicateProtocolVersionLabelIsDifferentEncoding() {
        // Preferred map starts a9 with unique labels. Duplicate label 1 produces a non-canonical
        // encoding that preferred CBOR and a closed schema must reject.
        val preferred = ENROLLMENT_PROOF_HEX
        // Insert a second 0102 after the first protocol-version pair and bump map size.
        val duplicate = preferred
            .replaceFirst("a9", "aa")
            .replaceFirst("0102", "01020102")
        assertTrue(duplicate != preferred)
        assertTrue(duplicate.length > preferred.length)
        assertTrue(duplicate.contains("01020102"))
        // Future closed schema must reject duplicate labels (CBOR maps require unique keys)
    }

    @Test
    fun enrollmentProofMissingCreatedAtIsSmallerEncoding() {
        // Preferred has label 7 (created-at-ms) as 0701. Dropping it reduces map size and removes the pair.
        // Closed schema must require created-at-ms.
        val preferred = ENROLLMENT_PROOF_HEX
        val missing = preferred
            .replaceFirst("a9", "a8")
            .replace("0701", "")
        assertTrue(missing.length < preferred.length)
        assertTrue(!missing.contains("0701"))
        // Future closed schema must require the created-at-ms label with a positive integer
    }

    @Test
    fun enrollmentProofCreatedAtNegativeIsDifferentEncoding() {
        // Preferred created-at is small positive uint (0701). Negative would use major type 1 (e.g. 2700 for -1).
        // Closed schema must reject non-positive timestamps.
        val preferred = ENROLLMENT_PROOF_HEX
        val negative = preferred.replace("0701", "072700") // illustrative negative encoding
        assertTrue(negative != preferred)
        assertTrue(negative.contains("072700"))
        // Future closed schema must accept only strictly positive integer timestamps
    }

    @Test
    fun ownerDecisionDuplicateApplicantKeyIdLabelIsDifferentEncoding() {
        // Preferred applicant key-id appears once under its label. Duplicate produces larger non-canonical map.
        val preferred = OWNER_DECISION_HEX
        val duplicate = preferred
            .replaceFirst("a8", "a9")
            .replaceFirst(
                "055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e",
                "055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e"
            )
        assertTrue(duplicate != preferred)
        assertTrue(duplicate.length > preferred.length)
        // Future closed schema must reject duplicate labels
    }

    @Test
    fun nestedCoseKeyDuplicateCrvLabelIsDifferentEncoding() {
        // Preferred nested map is a4 with unique labels. Duplicate crv label is non-canonical.
        val preferred = INITIAL_OWNER_TRUST_HEX
        val duplicate = preferred.replace(
            "a401022001",
            "a5010220012001"
        )
        assertTrue(duplicate != preferred)
        assertTrue(duplicate.contains("a50102"))
        // Future closed schema must reject duplicate labels inside nested COSE_Key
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
    }
}
