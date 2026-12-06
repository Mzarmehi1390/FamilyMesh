package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for content-type type mismatch and empty payload
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject a protected content-type that is
 * encoded as a byte string instead of a text string, and COSE_Sign1 objects
 * whose payload is an empty byte string rather than the expected CBOR map.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2ContentTypeAsBstrAndEmptyPayloadSelfCheckTest {

    @Test
    fun protectedHeaderContentTypeAsBstrIsDifferentEncoding() {
        // Preferred content-type is a definite tstr (7830...).
        // Encoding the same bytes as a bstr (5830...) is a different type.
        // Closed schema must require text for the content-type media type.
        val preferred = ENROLLMENT_PROOF_COSE
        val asBstr = preferred.replace("7830", "5830")
        assertTrue(asBstr != preferred)
        assertTrue(asBstr.contains("5830"))
        // Future closed schema must accept only text strings for content-type
    }

    @Test
    fun coseSign1EmptyPayloadIsDifferentEncoding() {
        // Preferred payload is a non-empty bstr containing the enrollment map (5869...).
        // An empty payload bstr (40) is a different encoding.
        // Closed schema must require a non-empty payload of the expected CBOR map.
        val preferred = ENROLLMENT_PROOF_COSE
        val emptyPayload = preferred.replace("a05869", "a040")
        assertTrue(emptyPayload != preferred)
        assertTrue(emptyPayload.contains("a040"))
        // Future closed schema must reject empty payloads on COSE_Sign1 enrollment objects
    }

    @Test
    fun protectedHeaderAlgorithmAsTextIsDifferentEncoding() {
        // Preferred algorithm is the negative integer -7 (0128).
        // Encoding it as a text string (0160) is a different type.
        // Closed schema must require the integer COSE algorithm identifier.
        val preferred = ENROLLMENT_PROOF_COSE
        val asText = preferred.replace("0128", "0160")
        assertTrue(asText != preferred)
        assertTrue(asText.contains("0160"))
        // Future closed schema must accept only the expected integer algorithm value
    }

    @Test
    fun enrollmentProofMissingNonceIsDifferentEncoding() {
        // Preferred includes a 32-byte nonce (095820...).
        // Omitting the nonce label/value reduces the map.
        // Closed schema must require the nonce field.
        val preferred = ENROLLMENT_PROOF_HEX
        val missingNonce = preferred.replace("095820", "")
        assertTrue(missingNonce != preferred)
        assertTrue(missingNonce.length < preferred.length)
        // Future closed schema must require a 32-byte nonce
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
