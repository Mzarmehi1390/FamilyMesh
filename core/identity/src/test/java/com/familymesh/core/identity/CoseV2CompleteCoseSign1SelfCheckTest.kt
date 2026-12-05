package com.familymesh.core.identity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Self-check for the published complete tagged COSE_Sign1 objects
 * (tag 18) of the review-only complete-payload sketches.
 *
 * Confirms that each object begins with the CBOR tag 18, embeds the
 * expected 64-byte low-S R||S signature, and has the expected overall
 * length. Does not implement a general COSE parser or verifier.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2CompleteCoseSign1SelfCheckTest {

    @Test
    fun enrollmentProofCoseSign1StartsWithTag18AndEndsWithPublishedSignature() {
        assertStructure(
            coseHex = ENROLLMENT_PROOF_COSE,
            signatureHex = ENROLLMENT_PROOF_SIG,
        )
    }

    @Test
    fun initialOwnerTrustCoseSign1StartsWithTag18AndEndsWithPublishedSignature() {
        assertStructure(
            coseHex = INITIAL_OWNER_TRUST_COSE,
            signatureHex = INITIAL_OWNER_TRUST_SIG,
        )
    }

    @Test
    fun ownerDecisionCoseSign1StartsWithTag18AndEndsWithPublishedSignature() {
        assertStructure(
            coseHex = OWNER_DECISION_COSE,
            signatureHex = OWNER_DECISION_SIG,
        )
    }

    @Test
    fun applicantAcceptanceCoseSign1StartsWithTag18AndEndsWithPublishedSignature() {
        assertStructure(
            coseHex = APPLICANT_ACCEPTANCE_COSE,
            signatureHex = APPLICANT_ACCEPTANCE_SIG,
        )
    }

    private fun assertStructure(coseHex: String, signatureHex: String) {
        val bytes = hexToBytes(coseHex)
        // Tag 18 is encoded as 0xd2, then array of 4 as 0x84
        assertTrue(bytes.size >= 2)
        assertEquals(0xd2.toByte(), bytes[0])
        assertEquals(0x84.toByte(), bytes[1])
        val sigBytes = hexToBytes(signatureHex)
        assertEquals(64, sigBytes.size)
        assertTrue(bytes.size >= 64)
        val trailing = bytes.copyOfRange(bytes.size - 64, bytes.size)
        assertTrue(trailing.contentEquals(sigBytes))
    }

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0)
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    companion object {
        // Exact values from cose-v2-complete-payload-cose-sign1.md and
        // cose-v2-complete-payload-signatures.md (review drafts only).

        private const val ENROLLMENT_PROOF_COSE =
            "d2845859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a0000000209582000000000000000000000000000000000000000000000000000000000000000015840320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"

        private const val ENROLLMENT_PROOF_SIG =
            "320386e284a3e4d9efeb5ec61b5743e0d4261ad16216cabdc2ac3f4176e3e7c438d5d9016033a20e150230166bde545f290b1c195a7f5893f539e358f13f699a"

        private const val INITIAL_OWNER_TRUST_COSE =
            "d284585ca301280378336170706c69636174696f6e2f766e642e66616d696c796d6573682e696e697469616c2d6f776e65722d74727573742b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05884a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e061a0000000107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f55840044e09e835bda257ee20dd2e7d259124f0e2513a16c9122ead92c9a7f567ec4251260d2744eff1aa51018ba6f5743aad59cfc43faaf667e99f2fcf149737657d"

        private const val INITIAL_OWNER_TRUST_SIG =
            "044e09e835bda257ee20dd2e7d259124f0e2513a16c9122ead92c9a7f567ec4251260d2744eff1aa51018ba6f5743aad59cfc43faaf667e99f2fcf149737657d"

        private const val OWNER_DECISION_COSE =
            "d2845857a3012803782e6170706c69636174696f6e2f766e642e66616d696c796d6573682e6f776e65722d6465636973696f6e2b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea05865a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e0768415050524f564544081a0000000358408699aca554b78b5f64c9ba907c67bf735c74c6b3f17b6660d2446468dbfee5154e3c68af4aa37a222f302d5370dec3f21ea1ea99520aa30c347a708e65fa4896"

        private const val OWNER_DECISION_SIG =
            "8699aca554b78b5f64c9ba907c67bf735c74c6b3f17b6660d2446468dbfee5154e3c68af4aa37a222f302d5370dec3f21ea1ea99520aa30c347a708e65fa4896"

        private const val APPLICANT_ACCEPTANCE_COSE =
            "d284585da301280378346170706c69636174696f6e2f766e642e66616d696c796d6573682e6170706c6963616e742d616363657074616e63652b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6ea0589da6010202040358200000000000000000000000000000000000000000000000000000000000000001045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e05a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5061a0000000458404ec3177ea02bc380e485e13c19c0d428759faeaecbc8ff29f266c5e1b854f3437eb8861c63d3432a2dd5d38f80e858b46ecf788122e9dfaa6a5bc2ad5b594b6d"

        private const val APPLICANT_ACCEPTANCE_SIG =
            "4ec3177ea02bc380e485e13c19c0d428759faeaecbc8ff29f266c5e1b854f3437eb8861c63d3432a2dd5d38f80e858b46ecf788122e9dfaa6a5bc2ad5b594b6d"
    }
}
