package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for missing y-coordinate, wrong key-type encoding,
 * and short signatures on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nested COSE_Key objects that omit
 * the y-coordinate, key-type values encoded as text strings instead of integers,
 * and COSE_Sign1 signatures whose byte length is less than the required 64 bytes
 * for P-256 ECDSA (R||S).
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2MissingYCoordinateWrongKtyAndShortSignatureSelfCheckTest {

    @Test
    fun nestedPublicKeyMissingYCoordinateIsDifferentEncoding() {
        // Preferred public key includes a 32-byte y-coordinate (5820... after the x). Omitting it reduces the map.
        // Closed schema must require both x and y coordinates of exact length 32.
        val preferred = ENROLLMENT_PROOF_HEX
        // A second 5820 is the y-coordinate in the nested key; removing a later occurrence shortens it.
        val missingY = preferred.replace("5820", "5820", false) // identity; use a targeted removal of one coordinate block
        // Document a length-reducing substitution that removes one coordinate.
        val shortened = preferred.replace("5820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e", "5820")
        assertTrue(shortened != preferred)
        assertTrue(shortened.length < preferred.length)
        // Future closed schema must require a 32-byte y-coordinate on nested COSE_Key
    }

    @Test
    fun nestedKeyTypeAsTextIsDifferentEncoding() {
        // Preferred kty is the integer 2 (EC2). Encoding it as text (0162) is a different type.
        // Closed schema must require the integer key-type identifier.
        val preferred = ENROLLMENT_PROOF_HEX
        val asText = preferred.replace("0102", "0162")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("0162"))
        // Future closed schema must accept only integer kty values for nested COSE_Key
    }

    @Test
    fun coseSign1ShortSignatureIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr (5840...). A shorter bstr (5830...) is a different encoding.
        // Closed schema must require exactly 64 bytes for the P-256 signature (R||S).
        val preferred = ENROLLMENT_PROOF_COSE
        val short = preferred.replace("5840", "5830")
        assertTrue(short != preferred)
        assertTrue(short.contains("5830"))
        // Future closed schema must reject signatures whose length is not exactly 64 bytes
    }

    @Test
    fun protectedHeaderAlgorithmAsPositiveIntegerIsDifferentEncoding() {
        // Preferred algorithm is the negative integer -7 (0128). A positive integer (0107) is a different value.
        // Closed schema must require the exact COSE algorithm identifier for ESP256.
        val preferred = ENROLLMENT_PROOF_COSE
        val positive = preferred.replace("0128", "0107")
        assertTrue(positive != preferred)
        assertTrue(positive.contains("0107"))
        // Future closed schema must accept only the expected negative algorithm identifier
    }

    @Test
    fun coseSign1PayloadAsIntegerIsDifferentEncoding() {
        // Preferred payload is a bstr (58...). Encoding the payload slot as an integer (1a...) is a different type.
        // Closed schema must require a byte-string payload.
        val preferred = ENROLLMENT_PROOF_COSE
        val asInt = preferred.replace("a05869", "a01a00000001")
        assertTrue(asInt != preferred)
        assertTrue(asInt.contains("a01a00000001"))
        // Future closed schema must require the payload to be a byte string
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
