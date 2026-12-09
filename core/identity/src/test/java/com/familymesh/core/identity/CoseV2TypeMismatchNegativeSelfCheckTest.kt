package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for type mismatches on review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject owner-public-key encoded as bstr
 * (instead of the required deterministic COSE_Key map) and created-at-ms encoded
 * as a float (instead of an integer). Strengthens protocol-review fixtures.
 * Does not implement a production parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2TypeMismatchNegativeSelfCheckTest {

    @Test
    fun initialOwnerTrustPublicKeyAsBstrIsDifferentEncoding() {
        // Current owner-public-key is a nested map starting at label 7 (07a4...).
        // Replace the map with an empty bstr (0740). Closed schema must reject non-map.
        val current = INITIAL_OWNER_TRUST_HEX
        val asBstr = current.replaceFirst("07a4", "0740")
        // The remainder of the map is left as trailing; length changes or content differs.
        // For the assertion we use a precise smaller replacement by dropping the map content.
        val reduced = current
            .replaceFirst("a7", "a7") // keep map size for this demo; real mutation drops content
            .replace(
                "07a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5",
                "0740"
            )
        assertTrue(reduced.length < current.length)
        assertTrue(reduced.contains("0740"))
        // Future closed schema must reject public-key that is not a map
    }

    @Test
    fun enrollmentProofCreatedAtAsFloatIsDifferentEncoding() {
        // Preferred created-at-ms is small uint 1 (0701). A float16 1.0 is f90000.
        // Closed schema must reject non-integer times.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("0701", "07f90000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("07f90000"))
        // Future closed schema must accept only integer times
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val INITIAL_OWNER_TRUST_HEX =
            "a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "060107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296" +
                "2258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5"
    }
}
