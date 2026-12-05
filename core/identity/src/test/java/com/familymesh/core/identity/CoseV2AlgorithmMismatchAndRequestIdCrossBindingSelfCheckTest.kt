package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for algorithm mismatches in protected headers and
 * request-id cross-binding failures on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject COSE_Sign1 objects whose protected
 * header does not contain the expected algorithm (ESP256 / -7) and enrollment
 * chains whose request identifiers do not match across nested artifacts.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2AlgorithmMismatchAndRequestIdCrossBindingSelfCheckTest {

    @Test
    fun coseSign1ProtectedWrongAlgIsDifferentEncoding() {
        // Preferred protected map contains alg = -7 (ES256 / ESP256): 01 26 (negative one-byte).
        // A different algorithm (e.g. alg = -8) must be rejected by a closed schema.
        val preferred = ENROLLMENT_PROOF_COSE
        // Illustrative replace of the alg value 26 with 27 (alg = -8).
        val wrongAlg = preferred.replace("0126", "0127")
        assertTrue(wrongAlg != preferred)
        assertTrue(wrongAlg.contains("0127"))
        // Future closed schema must accept only alg = -7 in protected headers
    }

    @Test
    fun ownerDecisionRequestIdMismatchIsDifferentEncoding() {
        // Preferred request-id is "rq1" (63727131). A different request-id must not bind to the enrollment proof.
        // Closed schema must enforce exact request-id match across the enrollment chain.
        val preferred = OWNER_DECISION_HEX
        val mismatched = preferred.replace("63727131", "63727132")
        assertTrue(mismatched != preferred)
        assertTrue(mismatched.contains("63727132"))
        // Future closed schema must reject request-id cross-binding failures
    }

    @Test
    fun enrollmentProofAndOwnerDecisionShareRequestId() {
        // Document the preferred binding: both artifacts contain the same request-id "rq1".
        val proof = ENROLLMENT_PROOF_HEX
        val decision = OWNER_DECISION_HEX
        assertTrue(proof.contains("63727131") && decision.contains("63727131"))
        // Future verifier must enforce exact request-id equality across the chain
    }

    @Test
    fun coseSign1MissingAlgIsSmallerEncoding() {
        // Preferred protected is a map containing the alg label. Removing the alg reduces the map size.
        // Closed schema must require the algorithm label.
        val preferred = ENROLLMENT_PROOF_COSE
        // Illustrative: drop the alg pair 0126 and reduce map header if present.
        val missingAlg = preferred.replace("0126", "")
        assertTrue(missingAlg != preferred)
        assertTrue(missingAlg.length < preferred.length)
        // Future closed schema must require the alg label in the protected header
    }

    companion object {
        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"

        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val OWNER_DECISION_HEX =
            "a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e0768415050524f5645440803"
    }
}
