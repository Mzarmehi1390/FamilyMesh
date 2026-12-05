package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for missing algorithm labels and short signatures
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject protected headers without an
 * alg label and signatures that are not exactly 64-byte low-S values.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2MissingAlgAndShortSignatureSelfCheckTest {

    @Test
    fun protectedHeaderMissingAlgIsDifferentEncoding() {
        // Current sketch protected header is a30128.... Missing alg would be a0 or a smaller map.
        // Closed schema must require the alg label.
        val preferred = ENROLLMENT_PROOF_COSE
        val missingAlg = preferred.replace("a30128", "a0")
        assertTrue(missingAlg != preferred)
        assertTrue(missingAlg.contains("a0"))
        assertTrue(missingAlg.length < preferred.length)
        // Future closed schema must require alg present and equal to ESP256
    }

    @Test
    fun coseSign1ShortSignatureIsDifferentEncoding() {
        // Preferred ends with 5840 + 64-byte signature. A 32-byte signature would be 5820 + 32 bytes.
        // Closed schema must reject non-64-byte signatures.
        val preferred = ENROLLMENT_PROOF_COSE
        val shortSig = preferred.substring(0, preferred.length - 128) + "5820" + "00".repeat(32)
        assertTrue(shortSig != preferred)
        assertTrue(shortSig.endsWith("00".repeat(32)))
        assertTrue(shortSig.length < preferred.length)
        // Future closed schema must require exact 64-byte low-S ECDSA signatures
    }

    companion object {
        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
