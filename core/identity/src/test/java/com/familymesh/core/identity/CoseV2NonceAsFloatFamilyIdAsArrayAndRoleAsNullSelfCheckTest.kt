package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for additional type and structure mismatches
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject nonces encoded as floating-point
 * values, family identifiers encoded as arrays instead of text, roles encoded
 * as null, timestamps encoded as arrays, protected headers encoded as floats,
 * and signatures encoded as maps.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2NonceAsFloatFamilyIdAsArrayAndRoleAsNullSelfCheckTest {

    @Test
    fun enrollmentProofNonceAsFloatIsDifferentEncoding() {
        // Preferred nonce is a 32-byte bstr (5820...). Encoding it as a float (fa...) is a different type.
        // Closed schema must require a 32-byte byte-string nonce.
        val preferred = ENROLLMENT_PROOF_HEX
        val asFloat = preferred.replace("5820", "fa00000000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa00000000"))
        // Future closed schema must reject non-bstr nonces
    }

    @Test
    fun enrollmentProofFamilyIdAsArrayIsDifferentEncoding() {
        // Preferred family-id is a text string (63666d31). Encoding it as an array (8163666d31) is a different structure.
        // Closed schema must require the family-id field as a text string.
        val preferred = ENROLLMENT_PROOF_HEX
        val asArray = preferred.replace("63666d31", "8163666d31")
        assertTrue(asArray != preferred)
        assertTrue(asArray.contains("8163666d31"))
        // Future closed schema must reject non-text family identifiers
    }

    @Test
    fun enrollmentProofRoleAsNullIsDifferentEncoding() {
        // Preferred role is a text string (664d454d424552). Encoding it as null (f6) is a different type.
        // Closed schema must require a non-null text role from the allowed set.
        val preferred = ENROLLMENT_PROOF_HEX
        val asNull = preferred.replace("664d454d424552", "f6")
        assertTrue(asNull != preferred)
        assertTrue(asNull.contains("f6"))
        // Future closed schema must reject null role values
    }

    @Test
    fun enrollmentProofTimestampAsArrayIsDifferentEncoding() {
        // Preferred created-at is an unsigned integer (1a00000001). Encoding it as an array (81...) is a different structure.
        // Closed schema must require a numeric integer timestamp.
        val preferred = ENROLLMENT_PROOF_HEX
        val asArray = preferred.replace("1a00000001", "8101")
        assertTrue(asArray != preferred)
        assertTrue(asArray.contains("8101"))
        // Future closed schema must reject non-integer timestamps
    }

    @Test
    fun coseSign1ProtectedHeaderAsFloatIsDifferentEncoding() {
        // Preferred protected header is a bstr (5859...). Encoding it as a float (fa...) is a different type.
        // Closed schema must require a byte-string protected header.
        val preferred = ENROLLMENT_PROOF_COSE
        val asFloat = preferred.replace("5859", "fa00000000")
        assertTrue(asFloat != preferred)
        assertTrue(asFloat.contains("fa00000000"))
        // Future closed schema must reject non-bstr protected headers
    }

    @Test
    fun coseSign1SignatureAsMapIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr (5840...). Encoding it as a map (a0) is a different structure.
        // Closed schema must require a byte-string signature of exact length 64.
        val preferred = ENROLLMENT_PROOF_COSE
        val asMap = preferred.replace("5840", "a0")
        assertTrue(asMap != preferred)
        assertTrue(asMap.contains("a0"))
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
