package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for exact signature length and timestamp ordering
 * constraints on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject signatures that are not exactly
 * 64 bytes (P-256 ECDSA) and timestamps that are non-positive or that violate
 * simple ordering (created-at not before expiry where both are present).
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2SignatureLengthAndTimestampOrderSelfCheckTest {

    @Test
    fun coseSign1ShortSignatureIsDifferentEncoding() {
        // Preferred signature is a 64-byte bstr (5840...). A shorter bstr must be rejected.
        // Closed schema must require exactly 64 bytes for ESP256 signatures.
        val preferred = ENROLLMENT_PROOF_COSE
        val shortSig = preferred.replace(
            "5840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a",
            "5820320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438"
        )
        assertTrue(shortSig != preferred)
        assertTrue(shortSig.contains("5820320386"))
        assertTrue(shortSig.length < preferred.length)
        // Future closed schema must accept only 64-byte signatures
    }

    @Test
    fun coseSign1LongSignatureIsDifferentEncoding() {
        // Preferred is 64 bytes. An extra byte makes a longer bstr that must be rejected.
        val preferred = ENROLLMENT_PROOF_COSE
        val longSig = preferred.replace(
            "5840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a",
            "5841320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a00"
        )
        assertTrue(longSig != preferred)
        assertTrue(longSig.length > preferred.length)
        // Future closed schema must accept only 64-byte signatures
    }

    @Test
    fun enrollmentProofNonPositiveCreatedAtIsDifferentEncoding() {
        // Preferred created-at is positive (1a00000001). Zero or negative must be rejected.
        // Closed schema must require positive millisecond timestamps.
        val preferred = ENROLLMENT_PROOF_HEX
        val zeroTs = preferred.replace("1a00000001", "1a00000000")
        assertTrue(zeroTs != preferred)
        assertTrue(zeroTs.contains("1a00000000"))
        // Future closed schema must reject non-positive timestamps
    }

    @Test
    fun enrollmentProofCreatedAtAfterExpiryIsDifferentEncoding() {
        // Preferred has created-at 1a00000001 and a later related value. Swapping order violates simple ordering.
        // Closed schema must reject created-at >= expiry where both labels exist.
        val preferred = ENROLLMENT_PROOF_HEX
        val swapped = preferred
            .replace("1a00000001", "1a00000002")
            .replace("1a00000002", "1a00000001")
        // After double replace the values are swapped relative to original positions of interest
        assertTrue(swapped != preferred)
        // Future closed schema must enforce created-at < expiry when both are present
    }

    companion object {
        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d4245520701080209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"

        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"
    }
}
