package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin negative self-checks for missing required labels on the
 * remaining complete-payload sketches (applicant-acceptance and
 * initial-owner-trust).
 *
 * Strengthens protocol-review fixtures for the draft COSE v2 profile.
 * Does not implement a production parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2MissingRequiredLabelSelfCheckTest {

    @Test
    fun applicantAcceptanceMissingExactDecisionIsSmallerEncoding() {
        // Reduce map header a6 -> a5 and drop the exact-owner-decision field
        // (label 3 + 32-byte illustrative bstr).
        val withoutDecision = APPLICANT_ACCEPTANCE_HEX
            .replaceFirst("a6", "a5")
            .replace(
                "0358200000000000000000000000000000000000000000000000000000000000000001",
                ""
            )
        assertTrue(withoutDecision.length < APPLICANT_ACCEPTANCE_HEX.length)
        assertTrue(withoutDecision.contains("045820"))
        // Closed schema must reject missing label 3 (exact-owner-decision)
    }

    @Test
    fun initialOwnerTrustMissingPublicKeyIsSmallerEncoding() {
        // Reduce map header a7 -> a6 and drop the nested owner-public-key map (label 7).
        val withoutKey = INITIAL_OWNER_TRUST_HEX
            .replaceFirst("a7", "a6")
            .replace(
                "07a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5",
                ""
            )
        assertTrue(withoutKey.length < INITIAL_OWNER_TRUST_HEX.length)
        assertTrue(withoutKey.endsWith("0601"))
        // Closed schema must reject missing label 7 (owner-public-key)
    }

    companion object {
        private const val APPLICANT_ACCEPTANCE_HEX =
            "a6010202040358200000000000000000000000000000000000000000000000000000000000000001" +
                "045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "05a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296" +
                "2258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f50604"

        private const val INITIAL_OWNER_TRUST_HEX =
            "a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "060107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296" +
                "2258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5"
    }
}
