package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type mismatches, wrong major types,
 * and structural mutations on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject key identifiers encoded as
 * integers instead of byte strings, roles encoded as floating-point values,
 * protected headers encoded as text instead of byte strings, signatures
 * encoded as text strings, extra unexpected labels in maps, and
 * COSE_Sign1 objects using indefinite-length arrays.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2KeyIdTypeRoleFloatAndIndefiniteArraySelfCheckTest {

    @Test
    fun nestedKeyIdAsIntegerIsDifferentEncoding() {
        // Preferred key-id (kid) is a 32-byte bstr (5820...). Encoding it as an integer is a different type.
        // Closed schema must require byte-string key identifiers of exact length.
        val preferred = ENROLLMENT_PROOF_HEX
        val asInt = preferred.replace("5820", "1a")
        assertTrue(asInt != preferred)
        assertTrue(asInt.contains("1a"))
        // Future closed schema must accept only bstr key IDs of the expected length
    }

    @Test
    fun enrollmentProofRoleAsFloatIsDifferentEncoding() {
        // Preferred role is a text string (e.g. 664d454d424552). A float (fa...) is a different type.
        // Closed schema must require the role field as a text string from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("664d454d424552", "fa00000000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa00000000"))
        // Future closed schema must reject non-text role values
    }

    @Test
    fun coseSign1ProtectedHeaderAsTextIsDifferentEncoding() {
        // Preferred protected header is a bstr (58...). Encoding the protected slot as a tstr (78...) is a different type.
        // Closed schema must require the protected header to be a byte string.
        val preferred = ENROLLMENT_PROOF_COSE
        val asText = preferred.replace("5859", "7859")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("7859"))
        // Future closed schema must require bstr protected headers
    }

    @Test
    fun coseSign1SignatureAsTextIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr (5840...). Encoding it as text (7840...) is a different type.
        // Closed schema must require a byte-string signature.
        val preferred = ENROLLMENT_PROOF_COSE
        val asText = preferred.replace("5840", "7840")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("7840"))
        // Future closed schema must reject non-bstr signatures
    }

    @Test
    fun enrollmentProofExtraMapLabelIsDifferentEncoding() {
        // Preferred map has a closed set of labels. Adding an extra label (e.g. 0a01) changes the encoding.
        // Closed schema must reject maps with unexpected labels.
        val preferred = ENROLLMENT_PROOF_HEX
        val extra = preferred.replace("a9", "aa0a01")
        assertTrue(extra != preferred)
        assertTrue(extra.startsWith("aa"))
        // Future closed schema must enforce a closed set of map labels
    }

    @Test
    fun coseSign1IndefiniteLengthArrayIsDifferentEncoding() {
        // Preferred COSE_Sign1 is a definite-length array of 4 elements inside the tag.
        // An indefinite-length array (9f...ff) is a different encoding that must be rejected.
        val preferred = ENROLLMENT_PROOF_COSE
        val indefinite = preferred.replace("84", "9f")
        assertTrue(indefinite != preferred)
        assertTrue(indefinite.contains("9f"))
        // Future closed schema must require definite-length arrays for COSE_Sign1
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
