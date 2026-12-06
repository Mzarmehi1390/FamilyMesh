package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for null simple values, boolean type mismatches,
 * overlong length encodings, and empty maps on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject null (simple value 22) in place of
 * required integers or byte strings, boolean true/false encodings for fields that
 * must be integers, overlong CBOR length prefixes on otherwise-valid byte strings,
 * and empty maps where a non-empty structured map is required.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NullBooleanOverlongAndEmptyMapSelfCheckTest {

    @Test
    fun timestampAsNullSimpleValueIsDifferentEncoding() {
        // Preferred created-at is a positive integer (1a...). Null (f6) is a different simple value.
        // Closed schema must require a positive integer timestamp.
        val preferred = ENROLLMENT_PROOF_HEX
        val asNull = preferred.replace("1a00000001", "f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject null in place of timestamps
    }

    @Test
    fun roleAsBooleanTrueIsDifferentEncoding() {
        // Preferred role is a text string. Boolean true (f5) is a different type.
        // Closed schema must require the role field as a text string from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asBool = preferred.replace("664d454d424552", "f5")
        assertTrue(asBool != preferred)
        assertTrue(asBool.contains("f5"))
        // Future closed schema must reject boolean role values
    }

    @Test
    fun nestedKeyIdOverlongLengthIsDifferentEncoding() {
        // Preferred key-id uses a short definite length (5820 for 32 bytes). An overlong length
        // encoding (5a00000020) is a different encoding of the same length that must be rejected
        // under a closed canonical schema.
        val preferred = ENROLLMENT_PROOF_HEX
        val overlong = preferred.replace("5820", "5a00000020")
        assertTrue(overlong != preferred)
        assertTrue(overlong.contains("5a00000020"))
        // Future closed schema must reject overlong length prefixes
    }

    @Test
    fun nestedPublicKeyEmptyMapIsDifferentEncoding() {
        // Preferred nested COSE_Key is a non-empty map (a4... or similar). An empty map (a0)
        // is a different encoding.
        // Closed schema must require the expected labels and coordinate lengths.
        val preferred = ENROLLMENT_PROOF_HEX
        val emptyMap = preferred.replace("a401", "a0")
        assertTrue(emptyMap != preferred)
        assertTrue(emptyMap.contains("a0"))
        // Future closed schema must reject empty maps for nested COSE_Key
    }

    @Test
    fun algorithmAsBooleanFalseIsDifferentEncoding() {
        // Preferred algorithm is the negative integer -7 (0128). Boolean false (f4) is a different type.
        // Closed schema must require the exact integer algorithm identifier.
        val preferred = ENROLLMENT_PROOF_COSE
        val asBool = preferred.replace("0128", "f4")
        assertTrue(asBool != preferred)
        assertTrue(asBool.contains("f4"))
        // Future closed schema must reject non-integer algorithm identifiers
    }

    @Test
    fun unprotectedHeaderAsNullIsDifferentEncoding() {
        // Preferred unprotected header is an empty map (a0). Encoding it as null (f6) is a different type.
        // Closed schema must require a map (empty or otherwise constrained) for the unprotected header.
        val preferred = ENROLLMENT_PROOF_COSE
        val asNull = preferred.replace("a0", "f6", false) // first occurrence is typically the unprotected
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must require a map for the unprotected header slot
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
