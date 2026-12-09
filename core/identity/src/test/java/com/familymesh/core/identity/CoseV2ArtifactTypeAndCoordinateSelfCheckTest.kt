package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for artifact-type binding, nested coordinate constraints,
 * empty/invalid text fields, and preferred length encodings on the review-only
 * COSE v2 sketches.
 *
 * Documents that a closed schema must reject mismatched artifact types, coordinates
 * that are not exactly 32-byte bstrs, empty outcomes, roles outside the allowed set,
 * and non-shortest length encodings.
 *
 * Strengthens protocol-review fixtures. Does not implement a production parser,
 * verifier, or low-S conversion.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2ArtifactTypeAndCoordinateSelfCheckTest {

    @Test
    fun enrollmentProofWrongArtifactTypeIsDifferentEncoding() {
        // Preferred artifact-type is 1 (0201). Artifact-type 2 would be 0202.
        // Closed schema must accept only the expected type for the enrollment-proof context.
        val preferred = ENROLLMENT_PROOF_HEX
        val wrongType = preferred.replace("0201", "0202")
        assertTrue(wrongType != preferred)
        assertTrue(wrongType.contains("0202"))
        // Future closed schema must bind artifact-type to the content type / AAD context
    }

    @Test
    fun nestedKeyXCoordinateWrongLengthIsDifferentEncoding() {
        // Preferred x-coordinate is exactly 32 bytes (215820 + 32 bytes). A 31-byte value uses 21581f.
        // Closed schema must reject coordinates that are not exactly 32 bytes.
        val preferred = INITIAL_OWNER_TRUST_HEX
        val shortX = preferred.replace(
            "2158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296",
            "21581f6b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2"
        )
        assertTrue(shortX != preferred)
        assertTrue(shortX.contains("21581f"))
        // Future closed schema must accept only exact 32-byte P-256 coordinates
    }

    @Test
    fun nestedKeyYCoordinateAsTstrIsDifferentEncoding() {
        // Preferred y-coordinate is bstr (225820...). A tstr of the same length uses major type 3.
        // Closed schema must reject non-bstr coordinates.
        val preferred = INITIAL_OWNER_TRUST_HEX
        val asTstr = preferred.replace("225820", "227820")
        assertTrue(asTstr != preferred)
        assertTrue(asTstr.contains("227820"))
        // Future closed schema must accept only bstr x/y coordinates
    }

    @Test
    fun ownerDecisionEmptyOutcomeIsSmallerEncoding() {
        // Preferred outcome "APPROVED" (0768415050524f564544). Empty tstr is 0760.
        // Closed schema must reject empty outcomes.
        val preferred = OWNER_DECISION_HEX
        val empty = preferred.replace("0768415050524f564544", "0760")
        assertTrue(empty != preferred)
        assertTrue(empty.length < preferred.length)
        assertTrue(empty.contains("0760"))
        // Future closed schema must accept only the allowed non-empty outcomes
    }

    @Test
    fun enrollmentProofInvalidRoleIsDifferentEncoding() {
        // Preferred role is tstr "MEMBER". "GUEST" is not in the allowed set {OWNER, ADMIN, MEMBER}.
        // Closed schema must reject roles outside the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val invalid = preferred.replace("06664d454d424552", "06654755455354") // tstr "GUEST"
        assertTrue(invalid != preferred)
        assertTrue(invalid.contains("06654755455354"))
        // Future closed schema must accept only the allowed role strings
    }

    @Test
    fun nonceOverlongLengthEncodingIsDifferentEncoding() {
        // Preferred 32-byte bstr length is 5820. Overlong two-byte length is 590020.
        // Preferred CBOR / closed schema must reject non-shortest length encodings.
        val preferred = ENROLLMENT_PROOF_HEX
        val overlong = preferred.replace("095820", "09590020")
        assertTrue(overlong != preferred)
        assertTrue(overlong.contains("09590020"))
        // Future closed schema must accept only preferred (shortest) length encodings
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
    }
}
