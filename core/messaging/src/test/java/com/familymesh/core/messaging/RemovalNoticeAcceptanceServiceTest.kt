package com.familymesh.core.messaging

import com.familymesh.core.common.domain.DeviceRemovalService
import com.familymesh.core.common.domain.FamilyAuthorizationService
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.InitialOwnerPinRepository
import com.familymesh.core.common.domain.InitialOwnerPinResult
import com.familymesh.core.common.domain.InitialOwnerTrust
import com.familymesh.core.common.domain.InitialOwnerTrustRepository
import com.familymesh.core.common.domain.ResolvedFamilyActor
import com.familymesh.core.common.domain.TrustedFamilyMembershipResolver
import com.familymesh.core.common.domain.TrustedInitialOwner
import com.familymesh.core.common.domain.messaging.ChatMessage
import com.familymesh.core.common.domain.messaging.Conversation
import com.familymesh.core.common.domain.messaging.ConversationChainRepository
import com.familymesh.core.common.domain.messaging.ConversationChainState
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.common.domain.messaging.RatchetDirection
import com.familymesh.core.crypto.DeviceRemovalNoticeSigner
import com.familymesh.core.crypto.SignedDeviceRemovalNotice
import com.familymesh.core.identity.DeviceKeyFingerprint
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemovalNoticeAcceptanceServiceTest {

    private val ownerKeyPair = generateP256KeyPair()
    private val otherKeyPair = generateP256KeyPair()
    private val now = 2_000L

    @Test
    fun appliesANoticeFromThePinnedOwner() = runBlocking {
        val membership = FakeMembership(devices = mutableSetOf(REMOVED_DEVICE))
        val service = service(membership = membership)

        val result = service.accept(notice(), now)

        assertTrue(result.toString(), result is RemovalNoticeAcceptanceResult.Removed)
        assertEquals(
            REMOVED_DEVICE,
            (result as RemovalNoticeAcceptanceResult.Removed).removedDeviceKeyId,
        )
        assertFalse(REMOVED_DEVICE in membership.devices)
    }

    @Test
    fun aRepeatedNoticeChangesNothing() = runBlocking {
        val membership = FakeMembership(devices = mutableSetOf(REMOVED_DEVICE))
        val service = service(membership = membership)
        service.accept(notice(), now)

        assertEquals(
            RemovalNoticeAcceptanceResult.AlreadyRemoved(REMOVED_DEVICE),
            service.accept(notice(), now),
        )
    }

    @Test
    fun aNoticeFromAnotherSignerIsRefused() = runBlocking {
        val membership = FakeMembership(devices = mutableSetOf(REMOVED_DEVICE))
        val service = service(
            membership = membership,
            pinnedOwnerDeviceKeyId = identity(otherKeyPair).keyId,
        )

        assertEquals(
            RemovalNoticeAcceptanceResult.SignerIsNotThePinnedOwner,
            service.accept(notice(), now),
        )
        assertTrue(REMOVED_DEVICE in membership.devices)
    }

    @Test
    fun anUnknownFamilyIsRefused() = runBlocking {
        val service = service(pinnedFamilyId = "family-2")

        assertEquals(RemovalNoticeAcceptanceResult.UnknownFamily, service.accept(notice(), now))
    }

    @Test
    fun anExpiredNoticeIsRefused() = runBlocking {
        val membership = FakeMembership(devices = mutableSetOf(REMOVED_DEVICE))
        val service = service(membership = membership)

        assertEquals(
            RemovalNoticeAcceptanceResult.NoticeExpired,
            service.accept(notice(), 61_000L),
        )
        assertTrue(REMOVED_DEVICE in membership.devices)
    }

    @Test
    fun aTamperedNoticeIsRefused() = runBlocking {
        val membership = FakeMembership(devices = mutableSetOf(REMOVED_DEVICE))
        val service = service(membership = membership)
        val original = notice()
        val tampered = SignedDeviceRemovalNotice(
            familySpaceId = original.familySpaceId,
            removalId = original.removalId,
            removedDeviceKeyId = identity(otherKeyPair).keyId,
            ownerDeviceKeyId = original.ownerDeviceKeyId,
            issuedAtEpochMillis = original.issuedAtEpochMillis,
            expiresAtEpochMillis = original.expiresAtEpochMillis,
            ownerSigningPublicKeyBytes = original.ownerSigningPublicKeyBytes,
            signature = original.signature,
        )

        assertEquals(
            RemovalNoticeAcceptanceResult.InvalidNotice,
            service.accept(tampered, now),
        )
        assertTrue(REMOVED_DEVICE in membership.devices)
    }

    @Test
    fun aNoticeThatDoesNotMatchThePinnedKeyIsRefused() = runBlocking {
        val membership = FakeMembership(devices = mutableSetOf(REMOVED_DEVICE))
        val service = service(
            membership = membership,
            pinnedKeyBase64 = Base64.getEncoder().encodeToString(otherKeyPair.public.encoded),
        )

        assertEquals(
            RemovalNoticeAcceptanceResult.InvalidNotice,
            service.accept(notice(), now),
        )
        assertTrue(REMOVED_DEVICE in membership.devices)
    }

    private fun service(
        membership: FakeMembership = FakeMembership(devices = mutableSetOf(REMOVED_DEVICE)),
        pinnedFamilyId: String = FAMILY_ID,
        pinnedOwnerDeviceKeyId: String = identity(ownerKeyPair).keyId,
        pinnedKeyBase64: String = Base64.getEncoder().encodeToString(ownerKeyPair.public.encoded),
    ): RemovalNoticeAcceptanceService = RemovalNoticeAcceptanceService(
        initialOwners = object : InitialOwnerTrustRepository {
            override fun observeInitialOwners(): Flow<List<InitialOwnerTrust>> = flowOf(
                listOf(
                    InitialOwnerTrust(
                        familySpaceId = pinnedFamilyId,
                        ownerMemberId = "owner-member",
                        ownerDeviceKeyId = pinnedOwnerDeviceKeyId,
                        establishedAtEpochMillis = 1_000L,
                    )
                )
            )

            override suspend fun establishInitialOwner(
                familySpaceId: String,
                ownerDeviceKeyId: String,
                displayName: String,
                establishedAtEpochMillis: Long,
            ): Boolean = false
        },
        trustedOwners = object : InitialOwnerPinRepository {
            override fun observeTrustedOwners(): Flow<List<TrustedInitialOwner>> = flowOf(
                listOf(
                    TrustedInitialOwner(
                        familySpaceId = pinnedFamilyId,
                        ownerMemberId = "owner-member",
                        ownerDeviceKeyId = pinnedOwnerDeviceKeyId,
                        ownerPublicKeyBase64 = pinnedKeyBase64,
                        establishedAtEpochMillis = 1_000L,
                        pinnedAtEpochMillis = 1_100L,
                    )
                )
            )

            override suspend fun pinInitialOwner(
                familySpaceId: String,
                ownerMemberId: String,
                ownerDeviceKeyId: String,
                ownerPublicKeyBase64: String,
                establishedAtEpochMillis: Long,
                confirmedFingerprint: String,
                pinnedAtEpochMillis: Long,
            ): InitialOwnerPinResult = InitialOwnerPinResult.CONFLICT

            override suspend fun deleteTrustedOwner(familySpaceId: String): Boolean = true
        },
        removal = DeviceRemovalService(
            authorizationService = FamilyAuthorizationService(
                object : TrustedFamilyMembershipResolver {
                    override suspend fun resolveActor(
                        familySpaceId: String,
                        actorDeviceKeyId: String,
                    ): ResolvedFamilyActor? {
                        if (familySpaceId != FAMILY_ID) return null
                        if (actorDeviceKeyId != identity(ownerKeyPair).keyId) return null
                        return ResolvedFamilyActor(
                            familySpaceId = familySpaceId,
                            memberId = "owner-member",
                            deviceKeyId = actorDeviceKeyId,
                            role = FamilyRole.OWNER,
                            membershipVersion = 1L,
                        )
                    }
                }
            ),
            membership = membership,
            agreementKeys = FakeAgreementKeys(),
            messaging = FakeMessaging(),
        ),
    )

    private fun notice(): SignedDeviceRemovalNotice = runBlocking {
        DeviceRemovalNoticeSigner(TestSigner(ownerKeyPair.private)).sign(
            familySpaceId = FAMILY_ID,
            removalId = "removal-1",
            removedDeviceKeyId = REMOVED_DEVICE,
            ownerIdentity = identity(ownerKeyPair),
            issuedAtEpochMillis = 1_000L,
            expiresAtEpochMillis = 61_000L,
        )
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

    private class FakeMembership(
        val devices: MutableSet<String>,
    ) : com.familymesh.core.common.domain.DeviceMembershipRepository {
        override suspend fun findPinnedOwnerDeviceKeyId(familySpaceId: String): String? = null

        override suspend fun removeAuthenticatedDevice(
            familySpaceId: String,
            deviceKeyId: String,
        ): Boolean = devices.remove(deviceKeyId)
    }

    private class FakeAgreementKeys : PeerAgreementKeyRepository {
        var deleted = false

        override suspend fun storeVerifiedAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
            agreementKeyId: String,
            agreementPublicKeyBytes: ByteArray,
            verifiedAtEpochMillis: Long,
        ): Boolean = true

        override suspend fun findAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
        ): ByteArray? = null

        override suspend fun deleteAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
        ): Boolean {
            deleted = true
            return true
        }
    }

    private class FakeMessaging : MessagingRepository {
        var deleted = false

        override fun observeConversations(familySpaceId: String): Flow<List<Conversation>> =
            flowOf(emptyList())

        override fun observeChats(
            familySpaceId: String,
        ): Flow<List<com.familymesh.core.common.domain.messaging.ChatSummary>> = flowOf(emptyList())

        override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
            flowOf(emptyList())

        override suspend fun ensureConversation(
            familySpaceId: String,
            peerDeviceKeyId: String,
            createdAtEpochMillis: Long,
        ): Conversation = throw UnsupportedOperationException("Not used by this test.")

        override suspend fun findMessage(messageId: String): ChatMessage? = null

        override suspend fun listConversations(): List<Conversation> = emptyList()

        override suspend fun findQueuedMessages(conversationId: String): List<ChatMessage> =
            emptyList()

        override suspend fun insertMessage(message: ChatMessage): Boolean = false

        override suspend fun updateDeliveryState(
            messageId: String,
            state: MessageDeliveryState,
        ): Boolean = false

        override suspend fun deleteConversation(
            familySpaceId: String,
            peerDeviceKeyId: String,
        ): Boolean {
            deleted = true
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

    private companion object {
        const val FAMILY_ID = "family-1"
        const val REMOVED_DEVICE = "removed-device"
    }
}
