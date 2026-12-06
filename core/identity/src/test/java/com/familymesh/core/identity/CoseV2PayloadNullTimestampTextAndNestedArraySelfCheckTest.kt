package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for payload-as-null, timestamp-as-text,
 * nested-key-as-array, family-id-as-bstr, and non-empty unprotected headers
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject COSE_Sign1 payloads encoded as
 * the simple value null, timestamps encoded as text strings instead of
 * integers, nested COSE_Key objects encoded as arrays instead of maps,
 * family identifiers encoded as byte strings instead of text, and
 * unprotected headers that contain any labels or values.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2PayloadNullTimestampTextAndNestedArraySelfCheckTest {

    @Test
    fun coseSign1PayloadAsNullIsDifferentEncoding() {
        // Preferred payload is a bstr. The simple value null (f6) is a different type.
        // Closed schema must require a byte-string payload.
        val preferred = ENROLLMENT_PROOF_COSE
        val asNull = preferred.replace("a05869", "a0f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("a0f6"))
        // Future closed schema must reject null payloads
    }

    @Test
    fun enrollmentProofTimestampAsTextIsDifferentEncoding() {
        // Preferred created-at is an unsigned integer (1a...). A text string (78...) is a different type.
        // Closed schema must require integer timestamps.
        val preferred = ENROLLMENT_PROOF_HEX
        val asText = preferred.replace("1a00000001", "78303030303030303031")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("7830"))
        // Future closed schema must reject non-integer timestamps
    }

    @Test
    fun nestedPublicKeyAsArrayIsDifferentEncoding() {
        // Preferred nested public key is a map (a5...). An array (85...) is a different major type.
        // Closed schema must require a map for nested COSE_Key.
        val preferred = ENROLLMENT_PROOF_HEX
        val asArray = preferred.replace("a90102", "850102")
        assertTrue(asArray != preferred)
        assertTrue(asArray.contains("850102"))
        // Future closed schema must require map structure for nested keys
    }

    @Test
    fun enrollmentProofFamilyIdAsBstrIsDifferentEncoding() {
        // Preferred family-id is a text string (63...). A byte string (43...) is a different type.
        // Closed schema must require text family identifiers.
        val preferred = ENROLLMENT_PROOF_HEX
        val asBstr = preferred.replace("63666d31", "43666d31")
        assertTrue(asBstr != preferred)
        assertTrue(asBstr.contains("43666d31"))
        // Future closed schema must reject non-text family-id values
    }

    @Test
    fun coseSign1UnprotectedHeaderNonEmptyIsDifferentEncoding() {
        // Preferred unprotected header is an empty map (a0). A map with a label (a101) is different.
        // Closed schema must require an empty unprotected header.
        val preferred = ENROLLMENT_PROOF_COSE
        val nonEmpty = preferred.replace("a0", "a10102", false)
        assertTrue(nonEmpty != preferred)
        assertTrue(nonEmpty.contains("a10102"))
        // Future closed schema must reject non-empty unprotected headers
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
