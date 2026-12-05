package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for long signatures, wrong COSE tags, non-map payloads,
 * and zero timestamps on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject signatures longer than 64 bytes,
 * objects that are not tagged as COSE_Sign1 (tag 18), payloads that are not
 * definite maps, and non-positive timestamps.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2LongSignatureWrongTagAndPayloadTypeSelfCheckTest {

    @Test
    fun coseSign1LongSignatureIsDifferentEncoding() {
        // Preferred ends with 5840 + 64-byte signature. A 65-byte signature would be 5841 + 65 bytes.
        // Closed schema must reject non-64-byte signatures.
        val preferred = ENROLLMENT_PROOF_COSE
        val longSig = preferred.substring(0, preferred.length - 128) + "5841" + "00".repeat(65)
        assertTrue(longSig != preferred)
        assertTrue(longSig.endsWith("00".repeat(65)))
        assertTrue(longSig.length > preferred.length)
        // Future closed schema must require exact 64-byte low-S ECDSA signatures
    }

    @Test
    fun coseSign1WrongTagIsDifferentEncoding() {
        // Preferred begins with d284 (tag 18 + array of 4). Tag 17 is d1.
        // Closed schema must accept only COSE_Sign1 (tag 18).
        val preferred = ENROLLMENT_PROOF_COSE
        val wrongTag = "d1" + preferred.substring(2)
        assertTrue(wrongTag != preferred)
        assertTrue(wrongTag.startsWith("d1"))
        // Future closed schema must require tag 18 for enrollment artifacts
    }

    @Test
    fun enrollmentProofPayloadAsArrayIsDifferentEncoding() {
        // Preferred payload is a map (a9...). An array of 9 would be 89.
        // Closed schema must reject non-map payloads.
        val preferred = ENROLLMENT_PROOF_HEX
        val asArray = preferred.replaceFirst("a9", "89")
        assertTrue(asArray != preferred)
        assertTrue(asArray.startsWith("89"))
        // Future closed schema must accept only definite maps with the required labels
    }

    @Test
    fun enrollmentProofCreatedAtZeroIsDifferentEncoding() {
        // Preferred created-at is 0701 (positive 1). Zero is 0700.
        // Closed schema must reject non-positive timestamps under the proposed time rules.
        val preferred = ENROLLMENT_PROOF_HEX
        val zero = preferred.replace("0701", "0700")
        assertTrue(zero != preferred)
        assertTrue(zero.contains("0700"))
        // Future closed schema must require strictly positive integer times
    }

    @Test
    fun completeCoseTrailingByteIsLongerEncoding() {
        // Appending a single 00 after the complete tagged object must be rejected.
        val preferred = ENROLLMENT_PROOF_COSE
        val withTrailing = preferred + "00"
        assertTrue(withTrailing != preferred)
        assertTrue(withTrailing.length > preferred.length)
        assertTrue(withTrailing.endsWith("00"))
        // Future parser must reject trailing data after a complete COSE_Sign1
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
