package com.familymesh.core.identity

import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Self-check that the published complete-payload Sig_structure CBOR encodings
 * produce the exact SHA-256 digests recorded in the review-draft vector notes.
 *
 * This test does not implement a COSE parser, signer, or verifier.
 * It only confirms internal consistency of the documentation fixtures so that
 * independent second implementations can rely on the published targets.
 *
 * No production COSE, E2EE, or network transport is claimed.
 */
class CoseV2VectorDigestSelfCheckTest {

    @Test
    fun enrollmentProofSigStructureDigestMatchesPublishedValue() {
        assertDigest(
            sigStructureHex = ENROLLMENT_PROOF_SIG_STRUCTURE,
            expectedDigestHex = ENROLLMENT_PROOF_DIGEST,
        )
    }

    @Test
    fun initialOwnerTrustSigStructureDigestMatchesPublishedValue() {
        assertDigest(
            sigStructureHex = INITIAL_OWNER_TRUST_SIG_STRUCTURE,
            expectedDigestHex = INITIAL_OWNER_TRUST_DIGEST,
        )
    }

    @Test
    fun ownerDecisionSigStructureDigestMatchesPublishedValue() {
        assertDigest(
            sigStructureHex = OWNER_DECISION_SIG_STRUCTURE,
            expectedDigestHex = OWNER_DECISION_DIGEST,
        )
    }

    @Test
    fun applicantAcceptanceSigStructureDigestMatchesPublishedValue() {
        assertDigest(
            sigStructureHex = APPLICANT_ACCEPTANCE_SIG_STRUCTURE,
            expectedDigestHex = APPLICANT_ACCEPTANCE_DIGEST,
        )
    }

    private fun assertDigest(sigStructureHex: String, expectedDigestHex: String) {
        val bytes = hexToBytes(sigStructureHex)
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        assertEquals(expectedDigestHex, digest.toHexString())
    }

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0) { "Hex length must be even" }
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    private fun ByteArray.toHexString(): String =
        joinToString("") { "%02x".format(it) }

    companion object {
        // Exact values taken from docs/architecture/decisions/vectors/
        // cose-v2-complete-payload-sigstructure-sketches.md and
        // cose-v2-complete-payload-sigstructure-digests.md (review drafts only).

        private const val ENROLLMENT_PROOF_SIG_STRUCTURE =
            "846a5369676e6174757265315859a301280378306170706c69636174696f6e2f766e642e66616d696c796d6573682e656e726f6c6c6d656e742d70726f6f662b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e581e46616d696c794d6573682d456e726f6c6c6d656e7450726f6f662d7632005869a90102020103637271310463666d31055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e06664d454d424552071a00000001081a000000020958200000000000000000000000000000000000000000000000000000000000000001"

        private const val ENROLLMENT_PROOF_DIGEST =
            "63c235227c78d7a0cfd9e2f0d5202a58ee880025942bb7c2f3ca91d259847e12"

        private const val INITIAL_OWNER_TRUST_SIG_STRUCTURE =
            "846a5369676e617475726531585ca301280378336170706c69636174696f6e2f766e642e66616d696c796d6573682e696e697469616c2d6f776e65722d74727573742b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e582046616d696c794d6573682d496e697469616c4f776e657254727573742d7632005884a7010202020363666d3104636f7731055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e061a0000000107a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5"

        private const val INITIAL_OWNER_TRUST_DIGEST =
            "9f3612224d7e040859522c5ac19196c936d742852f682318167b5aef9d89001d"

        private const val OWNER_DECISION_SIG_STRUCTURE =
            "846a5369676e6174757265315857a3012803782e6170706c69636174696f6e2f766e642e66616d696c796d6573682e6f776e65722d6465636973696f6e2b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e581c46616d696c794d6573682d4f776e65724465636973696f6e2d7632005865a8010202030363666d310463727131055820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e065820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e0768415050524f564544081a00000003"

        private const val OWNER_DECISION_DIGEST =
            "9588f6bcffe387882543e3ba2dd3680bf1293b9b7790226e8fe0cf8246d1f2ee"

        private const val APPLICANT_ACCEPTANCE_SIG_STRUCTURE =
            "846a5369676e617475726531585da301280378346170706c69636174696f6e2f766e642e66616d696c796d6573682e6170706c6963616e742d616363657074616e63652b63626f72045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e582246616d696c794d6573682d4170706c6963616e74416363657074616e63652d763200589da6010202040358200000000000000000000000000000000000000000000000000000000000000001045820aa3ea3d23cf530a1f41c88d53c066ea6b2f183932e852ffe74da31c6a8554c6e05a4010220012158206b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c2962258204fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5061a00000004"

        private const val APPLICANT_ACCEPTANCE_DIGEST =
            "808230ff126b5ad23f8e098e7913fe3c6bf9f7f8d938168974cd8eede83f38dd"
    }
}
