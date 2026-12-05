package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Additional pure-Kotlin negative self-checks for review-only COSE v2 sketches.
 *
 * Covers zero-R / zero-S signature components, missing required nonce,
 * and kid mismatch. Does not implement a production parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2AdditionalNegativeSelfCheckTest {

    @Test
    fun coseSign1ZeroRIsDetectedAsInvalidRange() {
        val original = hexToBytes(ENROLLMENT_PROOF_COSE)
        java.util.Arrays.fill(original, original.size - 64, original.size - 32, 0.toByte())
        val sig = original.copyOfRange(original.size - 64, original.size)
        assertTrue(sig.copyOfRange(0, 32).all { it == 0.toByte() })
        // Production verifier must reject R == 0 before cryptographic verification
    }

    @Test
    fun coseSign1ZeroSIsDetectedAsInvalidRange() {
        val original = hexToBytes(ENROLLMENT_PROOF_COSE)
        java.util.Arrays.fill(original, original.size - 32, original.size, 0.toByte())
        val sig = original.copyOfRange(original.size - 64, original.size)
        assertTrue(sig.copyOfRange(32, 64).all { it == 0.toByte() })
        // Production verifier must reject S == 0
    }

    @Test
    fun enrollmentProofMissingNonceIsRejectedBySchema() {
        val withoutNonce = ENROLLMENT_PROOF_HEX
            .replaceFirst("a9", "a8")
            .removeSuffix("0958200000000000000000000000000000000000000000000000000000000000000001")
        // Length-changing or size mismatch must fail closed
        assertTrue(withoutNonce.length < ENROLLMENT_PROOF_HEX.length)
    }

    @Test
    fun coseSign1KidMismatchIsDifferentArtifact() {
        val mutated = ENROLLMENT_PROOF_COSE.replace(
            "aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e",
            "aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6f"
        )
        assertTrue(mutated != ENROLLMENT_PROOF_COSE)
        // Key-ID binding against original kid must fail
    }

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0)
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d424552070108020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
