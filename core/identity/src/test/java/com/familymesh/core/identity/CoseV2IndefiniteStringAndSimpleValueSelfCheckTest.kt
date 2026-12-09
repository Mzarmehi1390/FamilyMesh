package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for indefinite-length strings and simple-value type
 * mismatches on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject indefinite-length text or byte
 * strings (major type 2/3 with 5f/7f ... ff) and simple values (true, null)
 * where preferred definite CBOR encodings of integers, text, or byte strings
 * are required.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2IndefiniteStringAndSimpleValueSelfCheckTest {

    @Test
    fun enrollmentProofIndefiniteRequestIdIsDifferentEncoding() {
        // Preferred request-id is definite tstr "rq1" (0363727131).
        // Indefinite text string uses 7f ... ff. Closed schema / preferred CBOR must reject it.
        val preferred = ENROLLMENT_PROOF_HEX
        val indefinite = preferred.replace("0363727131", "7f63727131ff")
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("7f"))
        assertTrue(indefinite.contains("ff"))
        // Future closed schema must accept only definite preferred text encodings
    }

    @Test
    fun enrollmentProofIndefiniteNonceIsDifferentEncoding() {
        // Preferred nonce is definite 32-byte bstr (095820 + 32 bytes of zeros ending in 01).
        // Indefinite byte string starts with 5f and ends with ff.
        val preferred = ENROLLMENT_PROOF_HEX
        val definiteNonce = "0958200000000000000000000000000000000000000000000000000000000000000001"
        val indefiniteNonce = "095f5820000000000000000000000000000000000000000000000000000000000000000001ff"
        val indefinite = preferred.replace(definiteNonce, indefiniteNonce)
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("5f"))
        assertTrue(indefinite.contains("ff"))
        // Future closed schema must accept only definite preferred byte-string encodings for nonces
    }

    @Test
    fun enrollmentProofVersionAsTrueIsDifferentEncoding() {
        // Preferred protocol version is small uint 2 (0102). Simple value true is f5.
        // Closed schema must reject non-integer versions.
        val preferred = ENROLLMENT_PROOF_HEX
        val asTrue = preferred.replace("0102", "01f5")
        assertTrue(asTrue != preferred)
        assertTrue(asTrue.contains("01f5"))
        // Future closed schema must accept only the allowed integer protocol versions
    }

    @Test
    fun ownerDecisionOutcomeAsNullIsDifferentEncoding() {
        // Preferred outcome is definite tstr "APPROVED". Simple value null is f6.
        // Closed schema must reject non-text outcomes.
        val preferred = OWNER_DECISION_HEX
        val asNull = preferred.replace("0768415050524f564544", "07f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("07f6"))
        // Future closed schema must accept only the allowed text outcomes
    }

    @Test
    fun nestedCoseKeyIndefiniteCoordinateIsDifferentEncoding() {
        // Preferred x-coordinate is definite 32-byte bstr. Indefinite form must be rejected.
        val preferred = INITIAL_OWNER_TRUST_HEX
        val definiteCoord = "2158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296"
        val indefiniteCoord = "215f58206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296ff"
        val indefinite = preferred.replace(definiteCoord, indefiniteCoord)
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("5f"))
        // Future closed schema must require definite 32-byte coordinates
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
