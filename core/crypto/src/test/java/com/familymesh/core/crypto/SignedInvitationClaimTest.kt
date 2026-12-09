package com.familymesh.core.crypto

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.PendingEnrollmentRequest
import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.identity.DeviceKeyFingerprint
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SignedInvitationClaimTest {

    private val inviterKeyPair = generateP256KeyPair()
    private val applicantKeyPair = generateP256KeyPair()
    private val now = 2_000L

    @Test
    fun verifiesAClaimThatBindsOneInvitationToOneRequest() {
        val claim = claim()
        val verified = InvitationClaimVerifier.verify(
            claim = claim,
            request = request(),
            nowEpochMillis = now,
        )

        assertNotNull(verified)
        assertEquals("invitation-1", verified?.invitationId)
        assertEquals("request-1", verified?.requestId)
        assertEquals(FamilyRole.MEMBER, verified?.role)
        assertEquals(inviterIdentity().keyId, verified?.inviterDeviceKeyId)
        assertEquals(
            DeviceKeyFingerprint.fromEncodedPublicKey(inviterKeyPair.public.encoded),
            verified?.inviterKeyFingerprint,
        )
    }

    @Test
    fun theClaimedApplicantKeyIsBoundToTheClaimedDeviceKeyId() {
        val claim = claim()

        assertEquals(applicantIdentity().keyId, claim.applicantKeyFingerprint())
        assertNotNull(
            InvitationClaimVerifier.verify(
                claim = claim,
                request = request(),
                nowEpochMillis = now,
                trustedApplicantSigningPublicKeyBytes = applicantKeyPair.public.encoded,
            )
        )
        assertNotNull(
            InvitationClaimVerifier.verify(
                claim = claim,
                request = request(),
                nowEpochMillis = now,
                trustedInviterSigningPublicKeyBytes = inviterKeyPair.public.encoded,
            )
        )
    }

    @Test
    fun rejectsAClaimForAnotherRequestFamilyOrApplicant() {
        val claim = claim()

        assertNull(
            InvitationClaimVerifier.verify(
                claim, request(requestId = "request-2"), now,
            )
        )
        assertNull(
            InvitationClaimVerifier.verify(
                claim, request(familySpaceId = "family-2"), now,
            )
        )
        assertNull(
            InvitationClaimVerifier.verify(
                claim, request(role = FamilyRole.ADMIN), now,
            )
        )
        assertNull(
            InvitationClaimVerifier.verify(
                claim,
                request(),
                now,
                trustedApplicantSigningPublicKeyBytes = inviterKeyPair.public.encoded,
            )
        )
    }

    @Test
    fun rejectsAClaimWhoseEmbeddedKeyDoesNotMatchItsDeviceKeyId() {
        val claim = claim()
        val swapped = SignedInvitationClaim(
            familySpaceId = claim.familySpaceId,
            invitationId = claim.invitationId,
            requestId = claim.requestId,
            applicantDeviceKeyId = claim.applicantDeviceKeyId,
            invitationText = claim.invitationText,
            applicantSigningPublicKeyBytes = inviterKeyPair.public.encoded,
            signature = claim.signature,
        )

        assertNull(InvitationClaimVerifier.verify(swapped, request(), now))
    }

    @Test
    fun rejectsAnExpiredInvitation() {
        val claim = claim()

        assertNull(InvitationClaimVerifier.verify(claim, request(), 61_000L))
    }

    @Test
    fun rejectsAChangedInvitationText() {
        val claim = claim()
        val changed = SignedInvitationClaim(
            familySpaceId = claim.familySpaceId,
            invitationId = claim.invitationId,
            requestId = claim.requestId,
            applicantDeviceKeyId = claim.applicantDeviceKeyId,
            invitationText = claim.invitationText + "x",
            applicantSigningPublicKeyBytes = claim.applicantSigningPublicKeyBytes,
            signature = claim.signature,
        )

        assertNull(InvitationClaimVerifier.verify(changed, request(), now))
    }

    @Test
    fun roundTripsTheClaimTextAndKeepsTheSignatureValid() {
        val claim = claim()

        val decoded = SignedInvitationClaimTextCodec.decode(
            SignedInvitationClaimTextCodec.encode(claim)
        )

        assertEquals(claim.invitationId, decoded.invitationId)
        assertEquals(claim.requestId, decoded.requestId)
        assertEquals(claim.invitationText, decoded.invitationText)
        assertEquals(claim.applicantDeviceKeyId, decoded.applicantDeviceKeyId)
        assertNotNull(InvitationClaimVerifier.verify(decoded, request(), now))
    }

    @Test
    fun rejectsMalformedClaimText() {
        val text = SignedInvitationClaimTextCodec.encode(claim())

        assertThrowsAny {
            SignedInvitationClaimTextCodec.decode(text + "=")
        }
        assertThrowsAny {
            SignedInvitationClaimTextCodec.decode("FMRC2.AAAA")
        }
    }

    private fun assertThrowsAny(block: () -> Unit) {
        try {
            block()
        } catch (_: Exception) {
            return
        }
        throw AssertionError("Expected a refusal.")
    }

    private fun claim(): SignedInvitationClaim = runBlocking {
        val invitation = FamilyInvitation(
            id = "invitation-1",
            familySpaceId = "family-1",
            role = FamilyRole.MEMBER,
            createdAtEpochMillis = 1_000L,
            expiresAtEpochMillis = 61_000L,
        )
        val signedInvitation = FamilyInvitationSigner(TestSigner(inviterKeyPair.private))
            .sign(invitation, inviterIdentity())
        InvitationClaimSigner(TestSigner(applicantKeyPair.private)).sign(
            familySpaceId = "family-1",
            requestId = "request-1",
            applicantIdentity = applicantIdentity(),
            invitation = signedInvitation,
        )
    }

    private fun request(
        requestId: String = "request-1",
        familySpaceId: String = "family-1",
        role: FamilyRole = FamilyRole.MEMBER,
    ) = PendingEnrollmentRequest(
        requestId = requestId,
        familySpaceId = familySpaceId,
        deviceKeyId = applicantIdentity().keyId,
        requestedRole = role,
        createdAtEpochMillis = 1_500L,
        expiresAtEpochMillis = 61_000L,
        receivedAtEpochMillis = 1_600L,
    )

    private fun inviterIdentity() = identity(inviterKeyPair)

    private fun applicantIdentity() = identity(applicantKeyPair)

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
