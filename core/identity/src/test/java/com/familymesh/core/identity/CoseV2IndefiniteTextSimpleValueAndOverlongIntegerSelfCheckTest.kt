package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for indefinite-length, simple-value, and overlong
 * integer encodings on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject family identifiers encoded with
 * indefinite-length text strings, outcomes encoded as the simple value true,
 * timestamps using overlong integer encodings, roles encoded as the simple
 * value false, protected headers encoded as indefinite-length byte strings,
 * and signatures encoded as the simple value null.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2IndefiniteTextSimpleValueAndOverlongIntegerSelfCheckTest {

    @Test
    fun enrollmentProofFamilyIdAsIndefiniteTextIsDifferentEncoding() {
        // Preferred family-id is a definite-length text string (63666d31).
        // An indefinite-length text string (7f ... ff) is a different encoding.
        // Closed schema must require definite-length text for family identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val indefinite = preferred.replace("63666d31", "7f63666d31ff")
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("7f63666d31ff"))
        // Future closed schema must reject indefinite-length text strings
    }

    @Test
    fun enrollmentProofOutcomeAsTrueIsDifferentEncoding() {
        // Preferred outcome is an integer (01). Encoding it as the simple value true (f5) is a different type.
        // Closed schema must require a numeric integer outcome from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asTrue = preferred.replace("0701", "07f5")
        assertTrue(asTrue != preferred)
        assertTrue(asTrue.contains("07f5"))
        // Future closed schema must reject non-integer outcomes
    }

    @Test
    fun enrollmentProofTimestampAsOverlongIntegerIsDifferentEncoding() {
        // Preferred created-at is a definite 4-byte unsigned integer (1a00000001).
        // An overlong encoding of the same value (1b0000000000000001) is non-canonical.
        // Closed schema must require the shortest integer encoding.
        val preferred = ENROLLMENT_PROOF_HEX
        val overlong = preferred.replace("1a00000001", "1b0000000000000001")
        assertTrue(overlong != preferred)
        assertTrue(overlong.contains("1b0000000000000001"))
        // Future closed schema must reject overlong integer encodings
    }

    @Test
    fun enrollmentProofRoleAsFalseIsDifferentEncoding() {
        // Preferred role is a text string (664d454d424552). Encoding it as the simple value false (f4) is a different type.
        // Closed schema must require a non-simple-value text role from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFalse = preferred.replace("664d454d424552", "f4")
        assertTrue(asFalse != preferred)
        assertTrue(asFalse.contains("f4"))
        // Future closed schema must reject simple-value role values
    }

    @Test
    fun coseSign1ProtectedHeaderAsIndefiniteBstrIsDifferentEncoding() {
        // Preferred protected header is a definite-length bstr (5859...).
        // An indefinite-length bstr (5f ... ff) is a different encoding.
        // Closed schema must require definite-length byte-string protected headers.
        val preferred = ENROLLMENT_PROOF_COSE
        val indefinite = preferred.replace("5859", "5f5859ff")
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("5f5859ff"))
        // Future closed schema must reject indefinite-length protected headers
    }

    @Test
    fun coseSign1SignatureAsNullSimpleValueIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr (5840...). Encoding it as the simple value null (f6) is a different type.
        // Closed schema must require a byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asNull = preferred.replace("5840", "f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject non-bstr signatures
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
