package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type mismatches and null/wrong-length
 * encodings on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject roles encoded as byte strings
 * instead of text, timestamps encoded as text strings, nested public-key
 * coordinates encoded as text, COSE_Sign1 payloads or signatures encoded as
 * null, and key identifiers whose byte length differs from the required 32.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2RoleAsBstrTimestampAsTextAndNullPayloadSelfCheckTest {

    @Test
    fun enrollmentProofRoleAsByteStringIsDifferentEncoding() {
        // Preferred role is a text string (664d454d424552). Encoding it as a bstr (564d454d424552) is a different type.
        // Closed schema must require the role field as a text string from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asBstr = preferred.replace("664d454d424552", "564d454d424552")
        assertTrue(asBstr != preferred)
        assertTrue(asBstr.contains("564d454d424552"))
        // Future closed schema must reject non-text role values
    }

    @Test
    fun enrollmentProofTimestampAsTextIsDifferentEncoding() {
        // Preferred created-at is an unsigned integer (1a00000001). Encoding it as text (7804...) is a different type.
        // Closed schema must require numeric timestamps.
        val preferred = ENROLLMENT_PROOF_HEX
        val asText = preferred.replace("1a00000001", "780431323334")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("7804"))
        // Future closed schema must reject non-integer timestamps
    }

    @Test
    fun nestedCoordinateAsTextIsDifferentEncoding() {
        // Preferred x/y coordinates are 32-byte bstrs (5820...). Encoding a coordinate as text (7820...) is a different type.
        // Closed schema must require byte-string coordinates of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val asText = preferred.replace("5820", "7820")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("7820"))
        // Future closed schema must require bstr coordinates
    }

    @Test
    fun coseSign1PayloadAsNullIsDifferentEncoding() {
        // Preferred payload is a bstr. Encoding the payload slot as null (f6) is a different type.
        // Closed schema must require a non-null byte-string payload.
        val preferred = ENROLLMENT_PROOF_COSE
        val asNull = preferred.replace("a05869", "a0f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("a0f6"))
        // Future closed schema must reject null payloads
    }

    @Test
    fun coseSign1SignatureAsNullIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr (5840...). Encoding it as null (f6) is a different type.
        // Closed schema must require a byte-string signature.
        val preferred = ENROLLMENT_PROOF_COSE
        val asNull = preferred.replace("5840", "f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject null signatures
    }

    @Test
    fun nestedKeyIdWrongLengthIsDifferentEncoding() {
        // Preferred key-id is a 32-byte bstr (5820...). A 31-byte bstr (581f...) is a different length.
        // Closed schema must require key identifiers of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        val wrongLen = preferred.replace("5820", "581f")
        assertTrue(wrongLen != preferred)
        assertTrue(wrongLen.contains("581f"))
        // Future closed schema must enforce exact 32-byte key IDs
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
