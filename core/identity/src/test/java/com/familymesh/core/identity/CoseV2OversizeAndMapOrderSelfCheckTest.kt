package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for oversize field limits and non-preferred map-key
 * ordering on the review-only COSE v2 complete-payload sketches.
 *
 * Strengthens protocol-review fixtures for the draft COSE v2 profile.
 * Does not implement a production parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2OversizeAndMapOrderSelfCheckTest {

    @Test
    fun enrollmentProofRequestIdOversizeIsLargerEncoding() {
        // Current request-id is the 3-byte tstr "rq1" (0363727131).
        // A 257-byte request-id would use a longer length prefix and more content.
        // Closed schema (max 256 UTF-8 bytes for identifiers) must reject it.
        val current = ENROLLMENT_PROOF_HEX
        // Construct an illustrative longer request-id encoding: label 3 + tstr of 257 'A's
        // CBOR: 03 79 0101 41*257  (major 3, additional 25 = 2-byte length 0x0101 = 257)
        val oversizeRequestId = "03790101" + "41".repeat(257)
        val mutated = current.replace("0363727131", oversizeRequestId)
        assertTrue(mutated.length > current.length)
        assertTrue(mutated.contains("03790101"))
        // Future closed schema must reject request-id / family-id > 256 bytes
    }

    @Test
    fun nestedCoseKeyExtraLabelIsLargerEncoding() {
        // Nested COSE_Key in initial-owner-trust is map(4). Increase to map(5) and append extra label.
        // Original nested starts with a4 01 02 20 01 ...
        val withoutExtra = INITIAL_OWNER_TRUST_HEX
        val withExtra = withoutExtra.replaceFirst("07a4", "07a5") + "0a01"
        assertTrue(withExtra.length > withoutExtra.length)
        assertTrue(withExtra.endsWith("0a01"))
        // Closed schema must reject unknown labels inside the nested COSE_Key
    }

    @Test
    fun nonLexicographicMapKeyOrderDiffersFromPreferred() {
        // Preferred enrollment-proof encoding has keys in ascending order (1,2,3,...).
        // Swapping the first two pairs produces a different byte sequence that a
        // deterministic encoder must not emit and a strict parser may reject.
        val preferred = ENROLLMENT_PROOF_HEX
        // Original starts a9 01 02 02 01 ... (label 1 = 2, label 2 = 1)
        // Swap to a9 02 01 01 02 ... (label 2 first)
        val reordered = preferred.replaceFirst("a901020201", "a902010102")
        assertTrue(reordered != preferred)
        assertTrue(reordered.startsWith("a902010102"))
        // Deterministic CBOR requires lexicographic (ascending) map-key order
    }

    @Test
    fun exactOwnerDecisionOversizeWouldExceedLimit() {
        // Applicant-acceptance exact-owner-decision is currently a 32-byte bstr.
        // A value longer than 4096 bytes must be rejected by the closed schema.
        val current = APPLICANT_ACCEPTANCE_HEX
        // Illustrative: replace the 32-byte bstr length prefix 58 20 with a longer one
        // (e.g. 59 1001 = 4097 bytes) and note the resulting encoding is larger.
        val longerPrefix = current.replace("035820", "03591001")
        assertTrue(longerPrefix.length > current.length)
        // Closed schema must reject exact-owner-decision bstr longer than 4096 bytes
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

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
