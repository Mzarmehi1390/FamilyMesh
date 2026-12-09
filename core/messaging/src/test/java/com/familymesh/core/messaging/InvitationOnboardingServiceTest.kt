package com.familymesh.core.messaging

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.common.domain.invitation.ReceivedInvitation
import com.familymesh.core.common.domain.invitation.ReceivedInvitationRepository
import com.familymesh.core.crypto.FamilyInvitationSigner
import com.familymesh.core.crypto.SignedFamilyInvitationTextCodec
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

class InvitationOnboardingServiceTest {

    private val now = 1_000L

    @Test
    fun storesAConfirmedInvitationAfterTheFingerprintMatches() = runBlocking {
        val keyPair = generateP256KeyPair()
        val fingerprint = DeviceKeyFingerprint.fromEncodedPublicKey(keyPair.public.encoded)
        val repository = InMemoryReceivedInvitations()
        val service = InvitationOnboardingService(InvitationAcceptanceService(), repository)

        val result = service.confirmAndStore(
            text = invitationText(keyPair, expiresAtEpochMillis = 61_000L),
            confirmedFingerprint = fingerprint.uppercase(),
            nowEpochMillis = now,
        )

        assertTrue(result.toString(), result is InvitationOnboardingResult.Stored)
        val stored = (result as InvitationOnboardingResult.Stored).invitation
        assertEquals("family-1", stored.familySpaceId)
        assertEquals(FamilyRole.MEMBER, stored.role)
        assertEquals("invitation-1", repository.stored?.invitationId)
    }

    @Test
    fun aMismatchedFingerprintStoresNothing() = runBlocking {
        val keyPair = generateP256KeyPair()
        val repository = InMemoryReceivedInvitations()
        val service = InvitationOnboardingService(InvitationAcceptanceService(), repository)

        val result = service.confirmAndStore(
            text = invitationText(keyPair, expiresAtEpochMillis = 61_000L),
            confirmedFingerprint = "00ff00ff00ff",
            nowEpochMillis = now,
        )

        assertEquals(InvitationOnboardingResult.FingerprintMismatch, result)
        assertEquals(null, repository.stored)
    }

    @Test
    fun anEmptyFingerprintStoresNothing() = runBlocking {
        val keyPair = generateP256KeyPair()
        val repository = InMemoryReceivedInvitations()
        val service = InvitationOnboardingService(InvitationAcceptanceService(), repository)

        val result = service.confirmAndStore(
            text = invitationText(keyPair, expiresAtEpochMillis = 61_000L),
            confirmedFingerprint = "   ",
            nowEpochMillis = now,
        )

        assertEquals(InvitationOnboardingResult.FingerprintMismatch, result)
        assertEquals(null, repository.stored)
    }

    @Test
    fun anExpiredInvitationIsRefusedBeforeStoring() = runBlocking {
        val keyPair = generateP256KeyPair()
        val fingerprint = DeviceKeyFingerprint.fromEncodedPublicKey(keyPair.public.encoded)
        val repository = InMemoryReceivedInvitations()
        val service = InvitationOnboardingService(InvitationAcceptanceService(), repository)

        val result = service.confirmAndStore(
            text = invitationText(keyPair, expiresAtEpochMillis = 61_000L),
            confirmedFingerprint = fingerprint,
            nowEpochMillis = 61_000L,
        )

        assertTrue(result is InvitationOnboardingResult.Refused)
        assertEquals(
            InvitationAcceptanceResult.Expired,
            (result as InvitationOnboardingResult.Refused).result,
        )
        assertEquals(null, repository.stored)
    }

    @Test
    fun aDifferentConfirmationForTheSameInvitationConflicts() = runBlocking {
        val keyPair = generateP256KeyPair()
        val fingerprint = DeviceKeyFingerprint.fromEncodedPublicKey(keyPair.public.encoded)
        val repository = InMemoryReceivedInvitations()
        val service = InvitationOnboardingService(InvitationAcceptanceService(), repository)
        service.confirmAndStore(
            invitationText(keyPair, expiresAtEpochMillis = 61_000L),
            fingerprint,
            now,
        )

        val conflictingRepository = InMemoryReceivedInvitations().apply {
            stored = ReceivedInvitation(
                familySpaceId = "family-1",
                invitationId = "invitation-1",
                role = FamilyRole.ADMIN,
                expiresAtEpochMillis = 61_000L,
                inviterDeviceKeyId = "other-device",
                inviterKeyFingerprint = "other-fingerprint",
                confirmedAtEpochMillis = 500L,
            )
        }
        val conflictingService = InvitationOnboardingService(
            InvitationAcceptanceService(),
            conflictingRepository,
        )

        assertEquals(
            InvitationOnboardingResult.Conflict,
            conflictingService.confirmAndStore(
                invitationText(keyPair, expiresAtEpochMillis = 61_000L),
                fingerprint,
                now,
            ),
        )
    }

    private suspend fun invitationText(keyPair: KeyPair, expiresAtEpochMillis: Long): String {
        val invitation = FamilyInvitation(
            id = "invitation-1",
            familySpaceId = "family-1",
            role = FamilyRole.MEMBER,
            createdAtEpochMillis = 500L,
            expiresAtEpochMillis = expiresAtEpochMillis,
        )
        val signed = FamilyInvitationSigner(TestSigner(keyPair.private))
            .sign(invitation, identity(keyPair))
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

    private class InMemoryReceivedInvitations : ReceivedInvitationRepository {
        var stored: ReceivedInvitation? = null

        override fun observeReceivedInvitations(): Flow<List<ReceivedInvitation>> =
            flowOf(listOfNotNull(stored))

        override suspend fun findReceivedInvitation(
            familySpaceId: String,
            invitationId: String,
        ): ReceivedInvitation? = stored?.takeIf {
            it.familySpaceId == familySpaceId && it.invitationId == invitationId
        }

        override suspend fun storeConfirmedInvitation(invitation: ReceivedInvitation): Boolean {
            val existing = stored
            if (existing != null) {
                return existing.familySpaceId == invitation.familySpaceId &&
                    existing.invitationId == invitation.invitationId &&
                    existing.inviterKeyFingerprint == invitation.inviterKeyFingerprint &&
                    existing.role == invitation.role
            }
            stored = invitation
            return true
        }

        override suspend fun deleteReceivedInvitation(
            familySpaceId: String,
            invitationId: String,
        ): Boolean {
            val existing = stored ?: return false
            if (existing.familySpaceId != familySpaceId ||
                existing.invitationId != invitationId
            ) {
                return false
            }
            stored = null
            return true
        }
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
