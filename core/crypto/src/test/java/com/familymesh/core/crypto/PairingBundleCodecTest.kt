package com.familymesh.core.crypto

import com.familymesh.core.common.domain.DeviceEnrollmentRequest
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.identity.DeviceEnrollmentProofSigner
import com.familymesh.core.identity.DeviceKeyFingerprint
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.identity.EnrollmentProofTextCodec
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The `FMJOIN1.` frame: it must round-trip both halves unchanged, and refuse a
 * bundle whose halves are missing, swapped, or broken.
 */
class PairingBundleCodecTest {

    private val applicantKeyPair = generateP256KeyPair()
    private val inviterKeyPair = generateP256KeyPair()

    @Test
    fun roundTripsBothHalvesUnchanged() = runBlocking {
        val bundle = PairingBundleCodec.decodeApplicantBundle(encodedBundle())

        assertTrue(bundle.requestText.startsWith("FMER1."))
        assertTrue(bundle.claimText.startsWith("FMRC1."))
        assertEquals(
            EnrollmentProofTextCodec.decode(bundle.requestText).proof.requestId,
            "request-1",
        )
        assertEquals(
            SignedInvitationClaimTextCodec.decode(bundle.claimText).requestId,
            "request-1",
        )
    }

    @Test
    fun refusesAWrongPrefixMissingHalfOrSwappedOrder() {
        assertRefused("FMJOIN2.x\ny")
        assertRefused("FMJOIN1." + requestText())
        assertRefused(
            "FMJOIN1." + claimText() + "\n" + requestText(),
        )
        assertRefused("FMJOIN1.\n" + claimText())
    }

    @Test
    fun refusesABrokenHalf() {
        assertRefused("FMJOIN1." + requestText() + "corrupt\n" + claimText())
    }

    private fun encodedBundle(): String = runBlocking {
        PairingBundleCodec.encodeApplicantBundle(requestText(), claimText())
    }

    private fun requestText(): String = runBlocking {
        val request = DeviceEnrollmentRequest(
            id = "request-1",
            familySpaceId = "family-1",
            deviceKeyId = identity(applicantKeyPair).keyId,
            requestedRole = FamilyRole.MEMBER,
            createdAtEpochMillis = 1_500L,
            expiresAtEpochMillis = 61_000L,
            displayName = "Ali",
        )
        EnrollmentProofTextCodec.encode(
            DeviceEnrollmentProofSigner(TestSigner(applicantKeyPair.private))
                .sign(request, identity(applicantKeyPair)),
            identity(applicantKeyPair),
        )
    }

    private fun claimText(): String = runBlocking {
        val invitation = FamilyInvitation(
            id = "invitation-1",
            familySpaceId = "family-1",
            role = FamilyRole.MEMBER,
            createdAtEpochMillis = 1_000L,
            expiresAtEpochMillis = 61_000L,
        )
        val signedInvitation = FamilyInvitationSigner(TestSigner(inviterKeyPair.private))
            .sign(invitation, identity(inviterKeyPair))
        val claim = InvitationClaimSigner(TestSigner(applicantKeyPair.private)).sign(
            familySpaceId = "family-1",
            requestId = "request-1",
            applicantIdentity = identity(applicantKeyPair),
            invitation = signedInvitation,
        )
        SignedInvitationClaimTextCodec.encode(claim)
    }

    private fun assertRefused(text: String) {
        try {
            PairingBundleCodec.decodeApplicantBundle(text)
            throw AssertionError("Expected the bundle to be refused: $text")
        } catch (_: IllegalArgumentException) {
            // Expected.
        } catch (_: Exception) {
            // A half that fails its own codec also refuses the bundle.
        }
    }

    private fun identity(keyPair: KeyPair) = DevicePublicIdentity(
        keyId = DeviceKeyFingerprint.fromEncodedPublicKey(keyPair.public.encoded),
        publicKeyBytes = keyPair.public.encoded,
        createdAtEpochMillis = 0L,
    )

    private fun generateP256KeyPair(): KeyPair =
        KeyPairGenerator.getInstance("EC").run {
            initialize(ECGenParameterSpec("secp256r1"))
            generateKeyPair()
        }

    private class TestSigner(private val privateKey: PrivateKey) : DeviceMessageSigner {
        override suspend fun sign(message: ByteArray): ByteArray =
            Signature.getInstance("SHA256withECDSA").run {
                initSign(privateKey)
                update(message)
                sign()
            }
    }
}
