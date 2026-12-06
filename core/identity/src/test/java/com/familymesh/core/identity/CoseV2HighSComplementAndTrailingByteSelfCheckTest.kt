package com.familymesh.core.identity

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-Kotlin self-checks for high-S signature complements and trailing bytes
 * on the review-only COSE v2 sketches.
 *
 * Documents that a closed schema must reject ECDSA signatures whose S
 * component exceeds the P-256 curve order half (high-S) and COSE_Sign1
 * objects that contain extra trailing bytes after the tagged four-element
 * array.
 *
 * Strengthens protocol-review fixtures. Does not implement a production
 * parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2HighSComplementAndTrailingByteSelfCheckTest {

    @Test
    fun coseSign1HighSSignatureIsDifferentEncoding() {
        // Preferred signature uses a low-S value. A high-S complement (S = n - S)
        // is a different 64-byte encoding that a strict low-S policy must reject.
        val preferred = ENROLLMENT_PROOF_COSE
        // Replace a plausible low-S trailing fragment with a high-S style pattern (documentation only).
        val highS = preferred.replace(
            "d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a",
            "2a26fe9fcc5df1eafdcf998924ba1b0d6f4e36a580a76c0ac6c1a7f0c09665"
        )
        assertTrue(highS != preferred)
        assertTrue(highS.length == preferred.length)
        // Future closed schema must enforce low-S policy for ESP256
    }

    @Test
    fun coseSign1TrailingByteIsDifferentEncoding() {
        // Preferred ends exactly after the signature. An extra byte is a different encoding.
        // Closed schema must reject trailing data after a well-formed COSE_Sign1.
        val preferred = ENROLLMENT_PROOF_COSE
        val trailing = preferred + "00"
        assertTrue(trailing != preferred)
        assertTrue(trailing.length > preferred.length)
        assertTrue(trailing.endsWith("00"))
        // Future closed schema must reject non-canonical trailing bytes
    }

    @Test
    fun enrollmentProofExtraTopLevelLabelIsDifferentEncoding() {
        // Preferred map has a fixed set of labels. An extra label produces a different map.
        // Closed schema must reject unexpected labels.
        val preferred = ENROLLMENT_PROOF_HEX
        val extra = preferred.replace("a9", "aa0a01") // add label 10 = 1 at the start (documentation)
        assertTrue(extra != preferred)
        assertTrue(extra.startsWith("aa"))
        // Future closed schema must accept only the defined label set
    }

    companion object {
        private const val ENROLLMENT_PROOF_HEX =
            "a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e" +
                "06664d454d42455207011a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d42455207011a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"
    }
}
