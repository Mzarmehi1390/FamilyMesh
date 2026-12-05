package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for remaining high-S complements, exact-length
 * constraints, additional type mismatches, preferred encodings, and extra
 * labels on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject high-S signature components
 * under the proposed low-S policy, key identifiers and nonces that are not
 * exactly 32 bytes, roles encoded as integers, outcomes encoded as bstr,
 * overlong integer encodings, and unknown top-level labels.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser, verifier, or low-S conversion.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2LengthTypeAndHighSSelfCheckTest {

    @Test
    fun highSFromKat0003IsDocumented() {
        // Concrete high-S (n - s) from the low-S review notes for KAT 0003 (applicant-acceptance).
        val lowS = "6a6e78fc2bf11d648200615da01bb1c9e5c6ea3ef68912657cf1135e02e7dc20"
        val highS = "95918702d40ee29c7dff9ea25fe44e35d720106eb08e8c1f76c8b764f97b4931"
        assertTrue(lowS != highS)
        assertTrue(lowS.length == 64 && highS.length == 64)
        // A future verifier under the proposed low-S policy must reject this S.
    }

    @Test
    fun highSFromKat0004IsDocumented() {
        // Concrete high-S (n - s) from the low-S review notes for KAT 0004 (initial-owner-trust).
        val lowS = "03f80613b6b2c59272f495119245b29e29146d853d53603437855064e31a94b1"
        val highS = "fc07f9eb494d3a6e8d0b6aee6dba4d6193d28d2869c43e50bc347a5e194890a0"
        assertTrue(lowS != highS)
        assertTrue(lowS.length == 64 && highS.length == 64)
        // Distinct from the published low-S; documents the high-S complement for review.
    }

    @Test
    fun enrollmentProofNonceWrongLengthIsDifferentEncoding() {
        // Preferred nonce is exactly 32 bytes (095820 + 32 bytes). A 31-byte nonce uses 581f.
        // Closed schema must reject nonces that are not exactly 32 bytes.
        val current = ENROLLMENT_PROOF_HEX
        val shortNonce = current.replace(
            "0958200000000000000000000000000000000000000000000000000000000000000001",
            "09581f000000000000000000000000000000000000000000000000000000000001"
        )
        assertTrue(shortNonce != current)
        assertTrue(shortNonce.contains("09581f"))
        // Future closed schema must accept only exact 32-byte nonces
    }

    @Test
    fun ownerDecisionApplicantKeyIdWrongLengthIsDifferentEncoding() {
        // Preferred applicant key ID is exactly 32 bytes. A 33-byte value must be rejected.
        val current = OWNER_DECISION_HEX
        val longKid = current.replace(
            "055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e",
            "055821aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e00"
        )
        assertTrue(longKid != current)
        assertTrue(longKid.contains("055821"))
        // Closed schema must reject key IDs that are not exactly 32 bytes
    }

    @Test
    fun enrollmentProofRoleAsIntegerIsDifferentEncoding() {
        // Preferred role is tstr "MEMBER" (06664d454d424552). An integer 1 would be 0601.
        // Closed schema must reject non-text roles.
        val preferred = ENROLLMENT_PROOF_HEX
        val asInt = preferred.replace("06664d454d424552", "0601")
        assertTrue(asInt != preferred)
        assertTrue(asInt.contains("0601"))
        // Future closed schema must accept only allowed text roles
    }

    @Test
    fun ownerDecisionOutcomeAsBstrIsDifferentEncoding() {
        // Preferred outcome is tstr "APPROVED". A bstr of the same bytes would use major type 2.
        // Closed schema must reject non-text outcomes.
        val preferred = OWNER_DECISION_HEX
        val asBstr = preferred.replace("0768415050524f564544", "0748415050524f564544")
        assertTrue(asBstr != preferred)
        assertTrue(asBstr.contains("0748"))
        // Future closed schema must accept only the allowed text outcomes
    }

    @Test
    fun enrollmentProofVersionOverlongIsDifferentEncoding() {
        // Preferred version is small uint 2 (0102). Overlong two-byte encoding is 01190002.
        // Closed schema / preferred CBOR must reject non-shortest encodings.
        val preferred = ENROLLMENT_PROOF_HEX
        val overlong = preferred.replace("0102", "01190002")
        assertTrue(overlong != preferred)
        assertTrue(overlong.contains("01190002"))
        // Future closed schema must accept only preferred integer encodings
    }

    @Test
    fun enrollmentProofExtraTopLevelLabelIsLargerEncoding() {
        // Increase map size from a9 to aa and append an extra label 10 with value 0.
        // Closed schema must reject unknown top-level labels.
        val current = ENROLLMENT_PROOF_HEX
        val withExtra = current.replaceFirst("a9", "aa") + "0a00"
        assertTrue(withExtra.length > current.length)
        assertTrue(withExtra.endsWith("0a00"))
        // Future closed schema must reject labels outside the proposed set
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
