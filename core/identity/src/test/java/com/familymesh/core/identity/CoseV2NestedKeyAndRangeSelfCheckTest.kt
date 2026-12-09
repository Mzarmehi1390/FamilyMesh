package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for nested COSE_Key curve and key-type constraints,
 * empty role strings, out-of-range protocol versions, and missing nested labels
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nested keys that are not EC2/P-256,
 * empty role strings, protocol versions outside the proposed range, and incomplete
 * nested key maps.
 *
 * Strengthens protocol-review fixtures. Does not implement a production parser
 * or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NestedKeyAndRangeSelfCheckTest {

    @Test
    fun nestedCoseKeyWrongKtyIsDifferentEncoding() {
        // Preferred nested kty is 2 (EC2): 0102. kty=1 (OKP) would be 0101.
        // Closed schema must accept only EC2 keys for the enrollment profile.
        val preferred = INITIAL_OWNER_TRUST_HEX
        val wrongKty = preferred.replace("a40102", "a40101")
        assertTrue(wrongKty != preferred)
        assertTrue(wrongKty.contains("a40101"))
        // Future closed schema must accept only kty=2 (EC2) nested keys
    }

    @Test
    fun nestedCoseKeyWrongCrvIsDifferentEncoding() {
        // Preferred crv is 1 (P-256): 2001. crv=2 (P-384) would be 2002.
        // Closed schema must accept only P-256 curves.
        val preferred = INITIAL_OWNER_TRUST_HEX
        val wrongCrv = preferred.replace("2001", "2002")
        assertTrue(wrongCrv != preferred)
        assertTrue(wrongCrv.contains("2002"))
        // Future closed schema must accept only crv=1 (P-256)
    }

    @Test
    fun nestedCoseKeyMissingKtyIsSmallerEncoding() {
        // Preferred nested map is a4 with kty label. Dropping kty reduces to a3 and removes 0102.
        // Closed schema must require the kty label.
        val preferred = INITIAL_OWNER_TRUST_HEX
        val missingKty = preferred
            .replaceFirst("a4", "a3")
            .replace("0102", "")
        assertTrue(missingKty.length < preferred.length)
        assertTrue(!missingKty.contains("0102"))
        // Future closed schema must require kty, crv, x, and y in nested COSE_Key
    }

    @Test
    fun enrollmentProofEmptyRoleIsSmallerEncoding() {
        // Preferred role is tstr "MEMBER" (06664d454d424552). Empty tstr is 0660.
        // Closed schema must reject empty role strings.
        val preferred = ENROLLMENT_PROOF_HEX
        val empty = preferred.replace("06664d454d424552", "0660")
        assertTrue(empty != preferred)
        assertTrue(empty.length < preferred.length)
        assertTrue(empty.contains("0660"))
        // Future closed schema must accept only non-empty allowed role strings
    }

    @Test
    fun enrollmentProofProtocolVersionZeroIsDifferentEncoding() {
        // Preferred protocol version is 2 (0102). Version 0 is 0100.
        // Closed schema must reject versions outside the allowed range (proposed >= 1).
        val preferred = ENROLLMENT_PROOF_HEX
        val versionZero = preferred.replace("0102", "0100")
        assertTrue(versionZero != preferred)
        assertTrue(versionZero.contains("0100"))
        // Future closed schema must accept only protocol versions in the defined range
    }

    @Test
    fun enrollmentProofProtocolVersionNinetyNineIsDifferentEncoding() {
        // Preferred protocol version is 2 (0102). Version 99 is 011863.
        // Closed schema must reject out-of-range versions.
        val preferred = ENROLLMENT_PROOF_HEX
        val versionHigh = preferred.replace("0102", "011863")
        assertTrue(versionHigh != preferred)
        assertTrue(versionHigh.contains("011863"))
        // Future closed schema must accept only protocol versions in the defined range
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
