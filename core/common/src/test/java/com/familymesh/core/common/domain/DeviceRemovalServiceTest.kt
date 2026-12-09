package com.familymesh.core.common.domain

import com.familymesh.core.common.domain.messaging.ChatMessage
import com.familymesh.core.common.domain.messaging.Conversation
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceRemovalServiceTest {

    private val resolver = object : TrustedFamilyMembershipResolver {
        override suspend fun resolveActor(
            familySpaceId: String,
            actorDeviceKeyId: String,
        ): ResolvedFamilyActor? {
            if (familySpaceId != FAMILY_ID) return null
            val role = when (actorDeviceKeyId) {
                "owner-device" -> FamilyRole.OWNER
                "admin-device" -> FamilyRole.ADMIN
                "member-device" -> FamilyRole.MEMBER
                else -> return null
            }
            return ResolvedFamilyActor(
                familySpaceId = familySpaceId,
                memberId = actorDeviceKeyId,
                deviceKeyId = actorDeviceKeyId,
                role = role,
                membershipVersion = 1L,
            )
        }
    }

    private fun service(
        membership: FakeMembership = FakeMembership(),
        agreementKeys: FakeAgreementKeys = FakeAgreementKeys(),
        messaging: FakeMessaging = FakeMessaging(),
        chains: FakeChains = FakeChains(),
    ) = DeviceRemovalService(
        authorizationService = FamilyAuthorizationService(resolver),
        membership = membership,
        agreementKeys = agreementKeys,
        messaging = messaging,
        chains = chains,
    )

    @Test
    fun anOwnerRemovesAnAuthenticatedDeviceAndItsMessageState() = runBlocking {
        val membership = FakeMembership(devices = mutableSetOf("member-device"))
        val agreementKeys = FakeAgreementKeys()
        val messaging = FakeMessaging()
        val chains = FakeChains()

        val result = service(membership, agreementKeys, messaging, chains)
            .remove(FAMILY_ID, "owner-device", "member-device")

        assertEquals(DeviceRemovalResult.Removed, result)
        assertFalse("member-device" in membership.devices)
        assertTrue(agreementKeys.deleted)
        assertTrue(messaging.deleted)
        assertTrue(chains.deleted)
    }

    @Test
    fun aRegularMemberCannotRemoveAnotherDevice() = runBlocking {
        val membership = FakeMembership(devices = mutableSetOf("admin-device"))

        assertEquals(
            DeviceRemovalResult.NotAuthorized,
            service(membership).remove(FAMILY_ID, "member-device", "admin-device"),
        )
        assertTrue("admin-device" in membership.devices)
    }

    @Test
    fun anUnverifiedActorCannotRemoveAnything() = runBlocking {
        val membership = FakeMembership(devices = mutableSetOf("member-device"))

        assertEquals(
            DeviceRemovalResult.NotAuthorized,
            service(membership).remove(FAMILY_ID, "unknown-device", "member-device"),
        )
        assertTrue("member-device" in membership.devices)
    }

    @Test
    fun thePinnedOwnerCannotBeRemoved() = runBlocking {
        val membership = FakeMembership(
            pinnedOwner = "owner-device",
            devices = mutableSetOf("owner-device", "member-device"),
        )

        assertEquals(
            DeviceRemovalResult.TargetIsOwner,
            service(membership).remove(FAMILY_ID, "admin-device", "owner-device"),
        )
        assertTrue("owner-device" in membership.devices)
    }

    @Test
    fun selfRemovalAndUnknownTargetsAreRefused() = runBlocking {
        val membership = FakeMembership(devices = mutableSetOf("member-device"))

        assertEquals(
            DeviceRemovalResult.SelfRemovalRefused,
            service(membership).remove(FAMILY_ID, "admin-device", "admin-device"),
        )
        assertEquals(
            DeviceRemovalResult.TargetNotFound,
            service(membership).remove(FAMILY_ID, "admin-device", "missing-device"),
        )
        assertEquals(
            DeviceRemovalResult.NotAuthorized,
            service(membership).remove("family-2", "admin-device", "member-device"),
        )
    }

    private class FakeMembership(
        var pinnedOwner: String? = null,
        val devices: MutableSet<String> = mutableSetOf(),
    ) : DeviceMembershipRepository {
        override suspend fun findPinnedOwnerDeviceKeyId(familySpaceId: String): String? =
            pinnedOwner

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

    private class FakeChains : com.familymesh.core.common.domain.messaging.ConversationChainRepository {
        var deleted = false

        override suspend fun findChain(
            familySpaceId: String,
            peerDeviceKeyId: String,
            direction: com.familymesh.core.common.domain.messaging.RatchetDirection,
        ): com.familymesh.core.common.domain.messaging.ConversationChainState? = null

        override suspend fun insertChain(
            state: com.familymesh.core.common.domain.messaging.ConversationChainState,
        ): Boolean = false

        override suspend fun updateChain(
            state: com.familymesh.core.common.domain.messaging.ConversationChainState,
        ): Boolean = false

        override suspend fun deleteChains(
            familySpaceId: String,
            peerDeviceKeyId: String,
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

    private companion object {
        const val FAMILY_ID = "family-1"
    }
}
