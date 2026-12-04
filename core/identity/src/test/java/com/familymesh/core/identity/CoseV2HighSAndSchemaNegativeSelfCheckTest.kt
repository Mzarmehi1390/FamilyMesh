package com.familymesh.core.identity

import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin negative self-checks for high-S signature complements and
 * missing required outcome on owner-decision sketches.
 *
 * Strengthens protocol-review fixtures for the draft COSE v2 profile.
 * Does not implement a production parser, verifier, or low-S conversion.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2HighSAndSchemaNegativeSelfCheckTest {

    @Test
    fun highSComplementIsDifferentFromPublishedLowS() {
        // Concrete high-S (n - s) from the low-S review notes for KAT 0001.
        // A future verifier under the proposed low-S policy must reject this S.
        val lowS = "193ed0dfc2fa72851f01b6ee6fecc32bc9cabde4537b13a721fd76caab338a4b"
        val highS = "e6c12f1f3d058d7be0fe491190133cd3f31c3cc9539c8addd1bc53f8512f9b06"
        assertTrue(lowS != highS)
        assertTrue(lowS.length == 64 && highS.length == 64)
        assertEquals(
            "high-S must equal n - low-S on secp256r1",
            SECP256R1_N,
            BigInteger(lowS, 16).add(BigInteger(highS, 16)),
        )
        // Production verifier must treat S >= n/2 as non-canonical under the proposal.
        // The two values are distinct; a low-S policy rejects the complement.
    }

    @Test
    fun ownerDecisionMissingOutcomeIsSmallerEncoding() {
        // Outcome field is label 7 + text "APPROVED" (not at the absolute end —
        // label 8 / version follows). Drop it and reduce map size a8 -> a7.
        val outcomeField = "0768415050524f564544"
        assertTrue(
            "fixture must contain outcome field once",
            OWNER_DECISION_HEX.contains(outcomeField),
        )
        val withoutOutcome = OWNER_DECISION_HEX
            .replaceFirst("a8", "a7")
            .replaceFirst(outcomeField, "")
        assertTrue(withoutOutcome.length < OWNER_DECISION_HEX.length)
        assertEquals(
            OWNER_DECISION_HEX.length - outcomeField.length,
            withoutOutcome.length,
        )
        assertFalse(withoutOutcome.contains(outcomeField))
        // Closed schema must reject missing label 7 (outcome).
    }

    @Test
    fun enrollmentProofMissingOutcomeLabelNotApplicable() {
        // Enrollment proof uses role (label 6) not outcome; confirm the fixture has no outcome label.
        assertFalse(ENROLLMENT_PROOF_HEX.contains("0768415050524f564544"))
    }

    @Test
    fun highSFromKat0002IsDocumented() {
        val lowS = "33c400b679014b38b2082328561422a9cba4836487d030a16ad21826cd7aa719"
        val highS = "cc3bff4886feb4c84df7dcd7a9ebdd55f14277491f476de388e7b29c2ee87e38"
        assertTrue(lowS != highS)
        assertTrue(lowS.length == 64 && highS.length == 64)
        assertEquals(
            "high-S must equal n - low-S on secp256r1",
            SECP256R1_N,
            BigInteger(lowS, 16).add(BigInteger(highS, 16)),
        )
        // Distinct from the published low-S; documents the high-S complement for review.
    }

    companion object {
        /** secp256r1 / P-256 group order n. */
        private val SECP256R1_N = BigInteger(
            "FFFFFFFF00000000FFFFFFFFFFFFFFFFBCE6FAADA7179E84F3B9CAC2FC632551",
            16,
        )

        private const val OWNER_DECISION_HEX =
            "a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e0768415050524f5645440803"

        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"
    }
}
