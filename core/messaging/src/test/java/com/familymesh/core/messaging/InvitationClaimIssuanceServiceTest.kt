package com.familymesh.core.messaging

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.common.domain.invitation.ReceivedInvitation
import com.familymesh.core.common.domain.invitation.ReceivedInvitationRepository
import com.familymesh.core.crypto.FamilyInvitationSigner
import com.familymesh.core.crypto.InvitationClaimSigner
import com.familymesh.core.crypto.SignedFamilyInvitationTextCodec
import com.familymesh.core.crypto.SignedInvitationClaimTextCodec
import com.familymesh.core.identity.DeviceKeyFingerprint
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InvitationClaimIssuanceServiceTest {

    private val inviterKeyPair = generateP256KeyPair()
    private val applicantKeyPair = generateP256KeyPair()
    private val now = 2_000L

    @Test
    fun issuesAClaimForAConfirmedInvitation() = runBlocking {
        val service = service(confirmed = confirmedInvitation())

        val result = service.issue(
            familySpaceId = "family-1",
            invitationId = "invitation-1",
            requestId = "request-1",
            applicantIdentity = identity(applicantKeyPair),
            nowEpochMillis = now,
        )

        assertTrue(result.toString(), result is InvitationClaimIssuanceResult.Issued)
        val issued = result as InvitationClaimIssuanceResult.Issued
        assertEquals("request-1", issued.claim.requestId)
        assertEquals("invitation-1", issued.claim.invitationId)
        assertEquals(identity(applicantKeyPair).keyId, issued.claim.applicantDeviceKeyId)
        assertEquals(issued.claimText, SignedInvitationClaimTextCodec.encode(issued.claim))
    }

    @Test
    fun refusesAnInvitationThisDeviceNeverConfirmed() = runBlocking {
        val service = service(confirmed = null)

        assertEquals(
            InvitationClaimIssuanceResult.InvitationNotConfirmed,
            service.issue("family-1", "invitation-1", "request-1", identity(applicantKeyPair), now),
        )
    }

    @Test
    fun refusesWhenTheConfirmedRecordDescribesAnotherInvitation() = runBlocking {
        val service = service(confirmed = confirmedInvitation(inviterDeviceKeyId = "other-device"))

        assertEquals(
            InvitationClaimIssuanceResult.ConfirmedInvitationMismatch,
            service.issue("family-1", "invitation-1", "request-1", identity(applicantKeyPair), now),
        )
    }

    @Test
    fun refusesWhenTheConfirmedRecordHasNoStoredText() = runBlocking {
        val service = service(confirmed = confirmedInvitation().copy(invitationText = ""))

        assertEquals(
            InvitationClaimIssuanceResult.InvitationTextMissing,
            service.issue("family-1", "invitation-1", "request-1", identity(applicantKeyPair), now),
        )
    }

    @Test
    fun refusesAnInvitationPastItsWindow() = runBlocking {
        val service = service(confirmed = confirmedInvitation())

        assertEquals(
            InvitationClaimIssuanceResult.InvitationExpired,
            service.issue("family-1", "invitation-1", "request-1", identity(applicantKeyPair), 61_000L),
        )
    }

    @Test
    fun refusesAnEmptyRequestId() = runBlocking {
        val service = service(confirmed = confirmedInvitation())

        assertEquals(
            InvitationClaimIssuanceResult.RequestNotSpecified,
            service.issue("family-1", "invitation-1", "   ", identity(applicantKeyPair), now),
        )
    }

    @Test
    fun reportsAnUnreadableStoreInsteadOfIssuing() = runBlocking {
        val service = service(confirmed = confirmedInvitation(), failingLookup = true)

        assertEquals(
            InvitationClaimIssuanceResult.Unavailable,
            service.issue("family-1", "invitation-1", "request-1", identity(applicantKeyPair), now),
        )
    }

    private fun service(
        confirmed: ReceivedInvitation?,
        failingLookup: Boolean = false,
    ): InvitationClaimIssuanceService = InvitationClaimIssuanceService(
        receivedInvitations = object : ReceivedInvitationRepository {
            override fun observeReceivedInvitations(): Flow<List<ReceivedInvitation>> =
                flowOf(listOfNotNull(confirmed))

            override suspend fun findReceivedInvitation(
                familySpaceId: String,
                invitationId: String,
            ): ReceivedInvitation? {
                if (failingLookup) throw IllegalStateException("store unavailable")
                return confirmed?.takeIf {
                    it.familySpaceId == familySpaceId && it.invitationId == invitationId
                }
            }

            override suspend fun storeConfirmedInvitation(invitation: ReceivedInvitation): Boolean =
                false

            override suspend fun deleteReceivedInvitation(
                familySpaceId: String,
                invitationId: String,
            ): Boolean = false
        },
        claimSigner = InvitationClaimSigner(TestSigner(applicantKeyPair.private)),
    )

    private suspend fun confirmedInvitation(
        inviterDeviceKeyId: String = identity(inviterKeyPair).keyId,
    ) = ReceivedInvitation(
        familySpaceId = "family-1",
        invitationId = "invitation-1",
        role = FamilyRole.MEMBER,
        expiresAtEpochMillis = 61_000L,
        inviterDeviceKeyId = inviterDeviceKeyId,
        inviterKeyFingerprint = DeviceKeyFingerprint.fromEncodedPublicKey(
            inviterKeyPair.public.encoded
        ),
        confirmedAtEpochMillis = 1_000L,
        invitationText = invitationText(),
    )

    private suspend fun invitationText(): String {
        val invitation = FamilyInvitation(
            id = "invitation-1",
            familySpaceId = "family-1",
            role = FamilyRole.MEMBER,
            createdAtEpochMillis = 1_000L,
            expiresAtEpochMillis = 61_000L,
        )
        val signed = FamilyInvitationSigner(TestSigner(inviterKeyPair.private))
            .sign(invitation, identity(inviterKeyPair))
        return SignedFamilyInvitationTextCodec.encode(signed)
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
