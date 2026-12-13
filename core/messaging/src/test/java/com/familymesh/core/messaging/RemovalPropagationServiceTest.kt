package com.familymesh.core.messaging

import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.EnrollmentFinalizationResult
import com.familymesh.core.common.domain.InitialOwnerTrust
import com.familymesh.core.common.domain.InitialOwnerTrustRepository
import com.familymesh.core.common.domain.PendingEnrollmentRequest
import com.familymesh.core.common.domain.messaging.ChatMessage
import com.familymesh.core.common.domain.messaging.Conversation
import com.familymesh.core.common.domain.messaging.ConversationChainRepository
import com.familymesh.core.common.domain.messaging.ConversationChainState
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.common.domain.messaging.RatchetDirection
import com.familymesh.core.crypto.DeviceAgreementKeyManager
import com.familymesh.core.crypto.DeviceAgreementPublicKey
import com.familymesh.core.crypto.DeviceRemovalNoticeSigner
import com.familymesh.core.crypto.DeviceRemovalNoticeVerifier
import com.familymesh.core.crypto.MessageCipherSuite
import com.familymesh.core.crypto.SealedMessageTextCodec
import com.familymesh.core.crypto.SignedDeviceRemovalNoticeTextCodec
import com.familymesh.core.identity.DeviceKeyFingerprint
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.transport.MeshInboundPayload
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemovalPropagationServiceTest {

    private val ownerKeyPair = generateP256KeyPair()
    private val otherKeyPair = generateP256KeyPair()
    private val sharedSecret = ByteArray(32) { 0x22.toByte() }
    private val peerAgreementKey = ByteArray(65) { index ->
        if (index == 0) 0x04.toByte() else 0x33.toByte()
    }
    private val now = 2_000L

    @Test
    fun propagatesOneNoticePerRemainingDeviceWithAStoredKey() = runBlocking {
        val service = propagation(authenticatedDevices = listOf(REMOVED, REMAINING, KEYLESS))

        val result = service.propagate(FAMILY_ID, REMOVED, now)

        assertTrue(result.toString(), result is RemovalPropagationResult.Propagated)
        val propagated = result as RemovalPropagationResult.Propagated
        assertEquals(listOf(REMAINING), propagated.envelopes.map { it.peerDeviceKeyId })
        assertEquals(1, propagated.skippedPeers)

        val notice = SignedDeviceRemovalNoticeTextCodec.decode(propagated.noticeText)
        assertEquals(REMOVED, notice.removedDeviceKeyId)
        assertEquals(identity(ownerKeyPair).keyId, notice.ownerDeviceKeyId)
        assertTrue(DeviceRemovalNoticeVerifier.verifySelfConsistent(notice))
    }

    @Test
    fun theEnvelopeArrivesAsARemovalContentAndTheNoticeVerifies() = runBlocking {
        val propagated = propagation(authenticatedDevices = listOf(REMOVED, REMAINING))
            .propagate(FAMILY_ID, REMOVED, now) as RemovalPropagationResult.Propagated
        val envelope = propagated.envelopes.single()

        val receiverIdentity = identity("device-b")
        val receiverAgreementKeys = InMemoryAgreementKeys(
            keys = mutableMapOf(identity(ownerKeyPair).keyId to peerAgreementKey)
        )
        val cipherSuite = MessageCipherSuite(FakeAgreementKeyManager(sharedSecret))
        val receiver = MessageReceiveService(
            cipherSuite = cipherSuite,
            repository = InMemoryMessagingRepository(),
            agreementKeys = receiverAgreementKeys,
            deviceKeyManager = FakeDeviceKeyManager(receiverIdentity),
            ratchet = ConversationRatchetService(cipherSuite, InMemoryChains()),
        )

        val received = receiver.receive(
            familySpaceId = FAMILY_ID,
            inbound = MeshInboundPayload(
                peerDeviceKeyId = identity(ownerKeyPair).keyId,
                payload = envelope.sealedText.toByteArray(),
            ),
            nowEpochMillis = now,
        )

        assertTrue(received.toString(), received is IncomingMessageResult.RemovalNoticeReceived)
        val notice = SignedDeviceRemovalNoticeTextCodec.decode(
            (received as IncomingMessageResult.RemovalNoticeReceived).noticeText
        )
        assertEquals(REMOVED, notice.removedDeviceKeyId)
        assertTrue(DeviceRemovalNoticeVerifier.verifySelfConsistent(notice))
    }

    @Test
    fun anotherDeviceMayNotSignANotice() = runBlocking {
        val service = propagation(
            authenticatedDevices = listOf(REMOVED, REMAINING),
            senderKeyPair = otherKeyPair,
        )

        assertEquals(
            RemovalPropagationResult.NotTheOwner,
            service.propagate(FAMILY_ID, REMOVED, now),
        )
    }

    @Test
    fun aFamilyWithoutOtherDevicesPropagatesNothing() = runBlocking {
        val service = propagation(authenticatedDevices = listOf(REMOVED))

        assertEquals(
            RemovalPropagationResult.NoRecipients,
            service.propagate(FAMILY_ID, REMOVED, now),
        )
    }

    @Test
    fun aBlankRequestIsRefused() = runBlocking {
        val service = propagation(authenticatedDevices = listOf(REMOVED, REMAINING))

        assertEquals(RemovalPropagationResult.InvalidRequest, service.propagate("", REMOVED, now))
        assertEquals(RemovalPropagationResult.InvalidRequest, service.propagate(FAMILY_ID, "", now))
    }

    private fun propagation(
        authenticatedDevices: List<String>,
        senderKeyPair: KeyPair = ownerKeyPair,
    ): RemovalPropagationService {
        val senderIdentity = identity(senderKeyPair)
        val cipherSuite = MessageCipherSuite(FakeAgreementKeyManager(sharedSecret))
        return RemovalPropagationService(
            deviceKeyManager = FakeDeviceKeyManager(senderIdentity),
            signer = DeviceRemovalNoticeSigner(TestSigner(senderKeyPair.private)),
            initialOwners = object : InitialOwnerTrustRepository {
                override fun observeInitialOwners(): Flow<List<InitialOwnerTrust>> = flowOf(
                    listOf(
                        InitialOwnerTrust(
                            familySpaceId = FAMILY_ID,
                            ownerMemberId = "owner-member",
                            ownerDeviceKeyId = identity(ownerKeyPair).keyId,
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
            finalization = object : EnrollmentFinalizationRepository {
                override fun observeAuthenticatedDevices(
                    familySpaceId: String,
                ): Flow<List<com.familymesh.core.common.domain.AuthenticatedFamilyDevice>> =
                    flowOf(
                        authenticatedDevices.map { deviceKeyId ->
                            com.familymesh.core.common.domain.AuthenticatedFamilyDevice(
                                familySpaceId = familySpaceId,
                                requestId = "request-$deviceKeyId",
                                deviceKeyId = deviceKeyId,
                                publicKeyBase64 = "cHVibGlj",
                                role = com.familymesh.core.common.domain.FamilyRole.MEMBER,
                                joinedAtEpochMillis = 1_500L,
                                acceptanceSignatureBase64 = "c2ln",
                            )
                        }
                    )

                override suspend fun findPendingRequest(
                    familySpaceId: String,
                    requestId: String,
                ): PendingEnrollmentRequest? = null

                override suspend fun recordVerifiedInvitation(
                    familySpaceId: String,
                    requestId: String,
                    invitationId: String,
                ): Boolean = false

                override suspend fun findFinalized(
                    familySpaceId: String,
                    requestId: String,
                    deviceKeyId: String,
                    acceptanceSignatureBase64: String,
                ): EnrollmentFinalizationResult = EnrollmentFinalizationResult.REQUEST_NOT_PENDING

                override suspend fun finalizeEnrollment(
                    device: com.familymesh.core.common.domain.AuthenticatedFamilyDevice,
                ): EnrollmentFinalizationResult = EnrollmentFinalizationResult.CONFLICT
            },
            agreementKeys = InMemoryAgreementKeys(
                keys = mutableMapOf(REMAINING to peerAgreementKey)
            ),
            ratchet = ConversationRatchetService(cipherSuite, InMemoryChains()),
        )
    }

    private fun identity(keyId: String) = DevicePublicIdentity(
        keyId = keyId,
        publicKeyBytes = ByteArray(65) { index ->
            if (index == 0) 0x04.toByte() else 0x44.toByte()
        },
        createdAtEpochMillis = 0L,
    )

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

    private class FakeDeviceKeyManager(
        private val identity: DevicePublicIdentity,
    ) : DeviceKeyManager {
        override suspend fun getPublicIdentity(): DevicePublicIdentity = identity

        override suspend fun createPublicIdentity(): DevicePublicIdentity = identity
    }

    private class FakeAgreementKeyManager(
        private val sharedSecret: ByteArray,
    ) : DeviceAgreementKeyManager {
        override suspend fun getAgreementPublicKey(): DeviceAgreementPublicKey =
            throw UnsupportedOperationException("Not used by this test.")

        override suspend fun createAgreementKey(): DeviceAgreementPublicKey =
            throw UnsupportedOperationException("Not used by this test.")

        override suspend fun agreeWith(remoteAgreementPublicKeyBytes: ByteArray): ByteArray {
            require(remoteAgreementPublicKeyBytes.isNotEmpty()) { "Remote key is empty." }
            return sharedSecret
        }
    }

    private class InMemoryAgreementKeys(
        private val keys: MutableMap<String, ByteArray>,
    ) : PeerAgreementKeyRepository {
        override suspend fun storeVerifiedAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
            agreementKeyId: String,
            agreementPublicKeyBytes: ByteArray,
            verifiedAtEpochMillis: Long,
        ): Boolean {
            keys[deviceKeyId] = agreementPublicKeyBytes
            return true
        }

        override suspend fun findAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
        ): ByteArray? = keys[deviceKeyId]

        override suspend fun deleteAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
        ): Boolean {
            keys.remove(deviceKeyId)
            return true
        }
    }

    private class InMemoryChains : ConversationChainRepository {
        private val states =
            mutableMapOf<Triple<String, String, RatchetDirection>, ConversationChainState>()

        override suspend fun findChain(
            familySpaceId: String,
            peerDeviceKeyId: String,
            direction: RatchetDirection,
        ): ConversationChainState? =
            states[Triple(familySpaceId, peerDeviceKeyId, direction)]

        override suspend fun insertChain(state: ConversationChainState): Boolean {
            val key = Triple(state.familySpaceId, state.peerDeviceKeyId, state.direction)
            if (states.containsKey(key)) return false
            states[key] = state
            return true
        }

        override suspend fun updateChain(state: ConversationChainState): Boolean {
            val key = Triple(state.familySpaceId, state.peerDeviceKeyId, state.direction)
            if (!states.containsKey(key)) return false
            states[key] = state
            return true
        }

        override suspend fun deleteChains(
            familySpaceId: String,
            peerDeviceKeyId: String,
        ): Boolean {
            val removed = states.keys.removeAll {
                it.first == familySpaceId && it.second == peerDeviceKeyId
            }
            return removed
        }
    }

    private class InMemoryMessagingRepository : MessagingRepository {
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
        ): Boolean = false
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
        const val REMOVED = "removed-device"
        const val REMAINING = "device-b"
        const val KEYLESS = "device-c"
    }
}
