package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for empty required text fields, nested COSE_Key
 * structure constraints, and cross-artifact request-id binding on the
 * review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject empty request-id or family-id
 * strings, indefinite-length nested key maps, missing coordinate labels in
 * nested COSE_Key, and request-id mismatches between related enrollment-proof
 * and owner-decision artifacts.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2EmptyFieldAndNestedStructureSelfCheckTest {

    @Test
    fun enrollmentProofEmptyRequestIdIsSmallerEncoding() {
        // Preferred request-id is tstr "rq1" (0363727131). Empty tstr is 0360.
        // Closed schema must reject empty request identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val empty = preferred.replace("0363727131", "0360")
        assertTrue(empty != preferred)
        assertTrue(empty.length < preferred.length)
        assertTrue(empty.contains("0360"))
        // Future closed schema must accept only non-empty request-id within the byte limit
    }

    @Test
    fun initialOwnerTrustEmptyFamilyIdIsSmallerEncoding() {
        // Preferred family-id is tstr "fm1" (0363666d31). Empty tstr is 0360.
        // Closed schema must reject empty family identifiers.
        val preferred = INITIAL_OWNER_TRUST_HEX
        val empty = preferred.replace("0363666d31", "0360")
        assertTrue(empty != preferred)
        assertTrue(empty.length < preferred.length)
        assertTrue(empty.contains("0360"))
        // Future closed schema must accept only non-empty family-id
    }

    @Test
    fun nestedCoseKeyIndefiniteLengthIsDifferentEncoding() {
        // Preferred nested COSE_Key is definite map(4) starting a4.
        // Indefinite map uses bf ... ff. Closed schema / preferred CBOR must reject indefinite lengths.
        val preferred = INITIAL_OWNER_TRUST_HEX
        val indefinite = preferred.replace(
            "07a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5",
            "07bf010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5ff"
        )
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("bf"))
        assertTrue(indefinite.contains("ff"))
        // Future closed schema must accept only definite preferred map encodings for nested keys
    }

    @Test
    fun nestedCoseKeyMissingYCoordinateIsSmallerEncoding() {
        // Preferred nested key has both x (21) and y (22) coordinates.
        // Dropping the y label/value produces a smaller map that a closed schema must reject.
        val preferred = INITIAL_OWNER_TRUST_HEX
        val missingY = preferred
            .replaceFirst("a4", "a3") // reduce nested map size from 4 to 3
            .replace(
                "2258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5",
                ""
            )
        assertTrue(missingY.length < preferred.length)
        assertTrue(!missingY.contains("225820"))
        // Future closed schema must require both 32-byte x and y coordinates
    }

    @Test
    fun enrollmentProofAndOwnerDecisionRequestIdsMustMatch() {
        // Both published sketches use request-id "rq1" (63727131).
        // A future verifier must reject an owner-decision whose request-id does not
        // exactly match the request-id of the enrollment-proof it claims to decide.
        assertTrue(ENROLLMENT_PROOF_HEX.contains("0363727131"))
        assertTrue(OWNER_DECISION_HEX.contains("0463727131"))
        // Illustrative mismatch would be a different tstr under the same label.
        val mismatched = OWNER_DECISION_HEX.replace("0463727131", "0463727132") // "rq2"
        assertTrue(mismatched != OWNER_DECISION_HEX)
        // Closed binding rules must reject request-id mismatch across related artifacts
    }

    @Test
    fun applicantAcceptanceEmptyExactDecisionIsSmallerEncoding() {
        // Preferred exact-owner-decision is a non-empty bstr. Empty bstr is 40.
        // Closed schema must reject empty nested decisions.
        val preferred = APPLICANT_ACCEPTANCE_HEX
        val empty = preferred.replace(
            "0358200000000000000000000000000000000000000000000000000000000000000001",
            "0340"
        )
        assertTrue(empty != preferred)
        assertTrue(empty.length < preferred.length)
        assertTrue(empty.contains("0340"))
        // Future closed schema must accept only non-empty exact-owner-decision bstrs within the limit
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val INITIAL_OWNER_TRUST_HEX =
            "a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "060107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296" +
                "2258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5"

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
