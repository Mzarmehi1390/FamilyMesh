package com.familymesh.core.messaging

import com.familymesh.core.common.domain.messaging.AttachmentCodec
import com.familymesh.core.common.domain.messaging.ChatMessage
import com.familymesh.core.common.domain.messaging.Conversation
import com.familymesh.core.common.domain.messaging.MessageAttachmentKind
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.OutgoingAttachment
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.crypto.DeviceAgreementKeyManager
import com.familymesh.core.crypto.MessageCipherSuite
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.transport.LoopbackMeshTransport
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MessagePipelineTest {

    private val now = 1_760_000_000_000L
    private val sharedSecret = ByteArray(32) { index -> (index * 11).toByte() }
    private val agreementKeyBytes = ByteArray(65) { index ->
        if (index == 0) 0x04.toByte() else 0x21.toByte()
    }

    @Test
    fun roundTripsASealedMessageBetweenTwoDevices() = runBlocking {
        val (senderTransport, receiverTransport) =
            LoopbackMeshTransport.createPair("device-a", "device-b")
        senderTransport.start()
        receiverTransport.start()

        val senderRepository = InMemoryMessagingRepository()
        val receiverRepository = InMemoryMessagingRepository()
        val receiverAgreementKeys = InMemoryAgreementKeyRepository().apply {
            storeVerifiedAgreementKey(
                familySpaceId = "family-1",
                deviceKeyId = "device-a",
                agreementKeyId = "agreement-a",
                agreementPublicKeyBytes = agreementKeyBytes,
                verifiedAtEpochMillis = now,
            )
        }

        val sender = MessageSendService(
            transport = senderTransport,
            cipherSuite = cipherSuite(),
            repository = senderRepository,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
        )
        val receiver = MessageReceiveService(
            cipherSuite = cipherSuite(),
            repository = receiverRepository,
            agreementKeys = receiverAgreementKeys,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-b")),
        )

        val outgoing = sender.send(
            familySpaceId = "family-1",
            peerDeviceKeyId = "device-b",
            peerAgreementPublicKeyBytes = agreementKeyBytes,
            body = "شام ساعت هفت آماده است",
            sentAtEpochMillis = now,
        )
        assertTrue(outgoing.toString(), outgoing is OutgoingMessageResult.Sent)

        val inbound = withTimeout(5_000) { receiverTransport.observeInbound().first() }
        val incoming = receiver.receive("family-1", inbound, nowEpochMillis = now)

        assertTrue(incoming.toString(), incoming is IncomingMessageResult.Stored)
        val stored = (incoming as IncomingMessageResult.Stored).message
        assertEquals("شام ساعت هفت آماده است", stored.body)
        assertEquals("device-a", stored.senderDeviceKeyId)
        assertEquals(MessageDeliveryState.DELIVERED, stored.deliveryState)
        assertNotNull(receiverRepository.findMessage(stored.id))
    }

    @Test
    fun roundTripsAnAttachmentBetweenTwoDevices() = runBlocking {
        val (senderTransport, receiverTransport) =
            LoopbackMeshTransport.createPair("device-a", "device-b")
        senderTransport.start()
        receiverTransport.start()

        val senderRepository = InMemoryMessagingRepository()
        val receiverRepository = InMemoryMessagingRepository()
        val receiverAgreementKeys = InMemoryAgreementKeyRepository().apply {
            storeVerifiedAgreementKey(
                familySpaceId = "family-1",
                deviceKeyId = "device-a",
                agreementKeyId = "agreement-a",
                agreementPublicKeyBytes = agreementKeyBytes,
                verifiedAtEpochMillis = now,
            )
        }

        val sender = MessageSendService(
            transport = senderTransport,
            cipherSuite = cipherSuite(),
            repository = senderRepository,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
        )
        val receiver = MessageReceiveService(
            cipherSuite = cipherSuite(),
            repository = receiverRepository,
            agreementKeys = receiverAgreementKeys,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-b")),
        )

        val content = ByteArray(2048) { index -> (index % 251).toByte() }
        val outgoing = sender.send(
            familySpaceId = "family-1",
            peerDeviceKeyId = "device-b",
            peerAgreementPublicKeyBytes = agreementKeyBytes,
            body = "",
            sentAtEpochMillis = now,
            attachment = OutgoingAttachment(MessageAttachmentKind.IMAGE, "photo.jpg", content),
        )
        assertTrue(outgoing.toString(), outgoing is OutgoingMessageResult.Sent)
        assertEquals("photo.jpg", (outgoing as OutgoingMessageResult.Sent).message.attachment?.fileName)
        assertTrue(receiverTransport.observeInbound().first().payload.size > 1_000)

        val inbound = receiverTransport.observeInbound().first()
        val incoming = receiver.receive("family-1", inbound, nowEpochMillis = now)

        assertTrue(incoming.toString(), incoming is IncomingMessageResult.Stored)
        val stored = (incoming as IncomingMessageResult.Stored).message
        assertEquals("photo.jpg", stored.attachment?.fileName)
        assertEquals(MessageAttachmentKind.IMAGE, stored.attachment?.kind)
        assertEquals(2048, stored.attachment?.byteCount)
        val decoded = AttachmentCodec.decode(stored.body)
        assertNotNull(decoded)
        assertArrayEquals(content, decoded!!.content)
    }

    @Test
    fun aReplayedEnvelopeIsRefusedAfterTheFirstStore() = runBlocking {
        val (senderTransport, receiverTransport) =
            LoopbackMeshTransport.createPair("device-a", "device-b")
        senderTransport.start()
        receiverTransport.start()
        val receiverAgreementKeys = InMemoryAgreementKeyRepository().apply {
            storeVerifiedAgreementKey(
                "family-1", "device-a", "agreement-a", agreementKeyBytes, now,
            )
        }
        val receiver = MessageReceiveService(
            cipherSuite = cipherSuite(),
            repository = InMemoryMessagingRepository(),
            agreementKeys = receiverAgreementKeys,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-b")),
        )
        val sender = MessageSendService(
            transport = senderTransport,
            cipherSuite = cipherSuite(),
            repository = InMemoryMessagingRepository(),
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
        )
        sender.send("family-1", "device-b", agreementKeyBytes, "پیام", now)
        val inbound = withTimeout(5_000) { receiverTransport.observeInbound().first() }

        assertTrue(receiver.receive("family-1", inbound, now) is IncomingMessageResult.Stored)
        assertEquals(
            IncomingMessageResult.Duplicate,
            receiver.receive("family-1", inbound, now),
        )
    }

    @Test
    fun anUnknownPeerCannotBeDecrypted() = runBlocking {
        val (senderTransport, receiverTransport) =
            LoopbackMeshTransport.createPair("device-a", "device-b")
        senderTransport.start()
        receiverTransport.start()
        val receiver = MessageReceiveService(
            cipherSuite = cipherSuite(),
            repository = InMemoryMessagingRepository(),
            agreementKeys = InMemoryAgreementKeyRepository(),
            deviceKeyManager = FakeDeviceKeyManager(identity("device-b")),
        )
        val sender = MessageSendService(
            transport = senderTransport,
            cipherSuite = cipherSuite(),
            repository = InMemoryMessagingRepository(),
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
        )
        sender.send("family-1", "device-b", agreementKeyBytes, "پیام", now)
        val inbound = withTimeout(5_000) { receiverTransport.observeInbound().first() }

        assertEquals(
            IncomingMessageResult.UnknownPeer,
            receiver.receive("family-1", inbound, now),
        )
    }

    @Test
    fun aStaleSendTimeIsRefusedBeforeDecryption() = runBlocking {
        val (senderTransport, receiverTransport) =
            LoopbackMeshTransport.createPair("device-a", "device-b")
        senderTransport.start()
        receiverTransport.start()
        val receiverAgreementKeys = InMemoryAgreementKeyRepository().apply {
            storeVerifiedAgreementKey(
                "family-1", "device-a", "agreement-a", agreementKeyBytes, now,
            )
        }
        val receiver = MessageReceiveService(
            cipherSuite = cipherSuite(),
            repository = InMemoryMessagingRepository(),
            agreementKeys = receiverAgreementKeys,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-b")),
        )
        val sender = MessageSendService(
            transport = senderTransport,
            cipherSuite = cipherSuite(),
            repository = InMemoryMessagingRepository(),
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
        )
        sender.send("family-1", "device-b", agreementKeyBytes, "پیام", now)
        val inbound = withTimeout(5_000) { receiverTransport.observeInbound().first() }

        assertEquals(
            IncomingMessageResult.RejectedByPolicy,
            receiver.receive(
                "family-1",
                inbound,
                nowEpochMillis = now + MessageAcceptancePolicy.MAX_AGE_MILLIS + 1,
            ),
        )
    }

    @Test
    fun anEnvelopeForAnotherDeviceIsRefused() = runBlocking {
        val (senderTransport, receiverTransport) =
            LoopbackMeshTransport.createPair("device-a", "device-b")
        senderTransport.start()
        receiverTransport.start()
        val receiver = MessageReceiveService(
            cipherSuite = cipherSuite(),
            repository = InMemoryMessagingRepository(),
            agreementKeys = InMemoryAgreementKeyRepository(),
            deviceKeyManager = FakeDeviceKeyManager(identity("device-c")),
        )
        val sender = MessageSendService(
            transport = senderTransport,
            cipherSuite = cipherSuite(),
            repository = InMemoryMessagingRepository(),
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
        )
        sender.send("family-1", "device-b", agreementKeyBytes, "پیام", now)
        val inbound = withTimeout(5_000) { receiverTransport.observeInbound().first() }

        assertEquals(
            IncomingMessageResult.NotAddressedToThisDevice,
            receiver.receive("family-1", inbound, now),
        )
    }

    @Test
    fun anUnreachablePeerLeavesTheMessageQueued() = runBlocking {
        val (senderTransport, _) = LoopbackMeshTransport.createPair("device-a", "device-b")
        val repository = InMemoryMessagingRepository()
        val sender = MessageSendService(
            transport = senderTransport,
            cipherSuite = cipherSuite(),
            repository = repository,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
        )

        val result = sender.send("family-1", "device-b", agreementKeyBytes, "پیام", now)

        assertTrue(result.toString(), result is OutgoingMessageResult.Queued)
        val queued = (result as OutgoingMessageResult.Queued).message
        assertEquals(MessageDeliveryState.QUEUED, queued.deliveryState)
        assertEquals(MessageDeliveryState.QUEUED, repository.findMessage(queued.id)?.deliveryState)
    }

    @Test
    fun aQueuedMessageIsFlushedOnceThePeerIsReachable() = runBlocking {
        val (senderTransport, receiverTransport) =
            LoopbackMeshTransport.createPair("device-a", "device-b")
        val senderRepository = InMemoryMessagingRepository()
        val agreementKeyStore = InMemoryAgreementKeyRepository().apply {
            storeVerifiedAgreementKey(
                "family-1", "device-b", "agreement-b", agreementKeyBytes, now,
            )
        }
        val sender = MessageSendService(
            transport = senderTransport,
            cipherSuite = cipherSuite(),
            repository = senderRepository,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
            messageIds = { "message-queued" },
        )

        val offline = sender.send("family-1", "device-b", agreementKeyBytes, "پیام", now)
        assertTrue(offline.toString(), offline is OutgoingMessageResult.Queued)

        senderTransport.start()
        receiverTransport.start()
        val delivery = MessageDeliveryService(
            repository = senderRepository,
            agreementKeys = agreementKeyStore,
            sendService = sender,
        )

        val flushed = delivery.flush("family-1", "device-b", nowEpochMillis = now)

        assertTrue(flushed.toString(), flushed is MessageDeliveryResult.Flushed)
        assertEquals(1, (flushed as MessageDeliveryResult.Flushed).sent)
        assertEquals(0, flushed.remaining)
        assertEquals(
            MessageDeliveryState.SENT,
            senderRepository.findMessage("message-queued")?.deliveryState,
        )

        val inbound = withTimeout(5_000) { receiverTransport.observeInbound().first() }
        assertEquals("device-a", inbound.peerDeviceKeyId)
    }

    @Test
    fun flushingWithoutAPeerKeyIsRefused() = runBlocking {
        val (senderTransport, _) = LoopbackMeshTransport.createPair("device-a", "device-b")
        val sender = MessageSendService(
            transport = senderTransport,
            cipherSuite = cipherSuite(),
            repository = InMemoryMessagingRepository(),
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
        )
        val delivery = MessageDeliveryService(
            repository = InMemoryMessagingRepository(),
            agreementKeys = InMemoryAgreementKeyRepository(),
            sendService = sender,
        )

        assertEquals(
            MessageDeliveryResult.MissingPeerKey,
            delivery.flush("family-1", "device-b", nowEpochMillis = now),
        )
    }

    @Test
    fun aStoredMessageIsAcknowledgedByASealedReceipt() = runBlocking {
        val (senderTransport, receiverTransport) =
            LoopbackMeshTransport.createPair("device-a", "device-b")
        senderTransport.start()
        receiverTransport.start()

        val senderRepository = InMemoryMessagingRepository()
        val receiverRepository = InMemoryMessagingRepository()
        val senderAgreementKeys = InMemoryAgreementKeyRepository().apply {
            storeVerifiedAgreementKey("family-1", "device-b", "agreement-b", agreementKeyBytes, now)
        }
        val receiverAgreementKeys = InMemoryAgreementKeyRepository().apply {
            storeVerifiedAgreementKey("family-1", "device-a", "agreement-a", agreementKeyBytes, now)
        }

        val sender = MessageSendService(
            transport = senderTransport,
            cipherSuite = cipherSuite(),
            repository = senderRepository,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
            messageIds = { "message-1" },
        )
        val senderReceiver = MessageReceiveService(
            cipherSuite = cipherSuite(),
            repository = senderRepository,
            agreementKeys = senderAgreementKeys,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
        )
        val receiver = MessageReceiveService(
            cipherSuite = cipherSuite(),
            repository = receiverRepository,
            agreementKeys = receiverAgreementKeys,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-b")),
        )
        val receiptService = MessageReceiptService(
            transport = receiverTransport,
            cipherSuite = cipherSuite(),
            deviceKeyManager = FakeDeviceKeyManager(identity("device-b")),
            receiptIds = { "receipt-1" },
        )

        assertTrue(sender.send("family-1", "device-b", agreementKeyBytes, "پیام", now) is
            OutgoingMessageResult.Sent)
        val delivered = withTimeout(5_000) { receiverTransport.observeInbound().first() }
        val stored = receiver.receive("family-1", delivered, now)
        assertTrue(stored.toString(), stored is IncomingMessageResult.Stored)
        val messageId = (stored as IncomingMessageResult.Stored).message.id

        assertEquals(
            ReceiptSendResult.Sent,
            receiptService.sendReceipt(
                familySpaceId = "family-1",
                peerDeviceKeyId = "device-a",
                peerAgreementPublicKeyBytes = agreementKeyBytes,
                messageId = messageId,
                receivedAtEpochMillis = now,
            ),
        )

        val acknowledgement = withTimeout(5_000) { senderTransport.observeInbound().first() }
        val applied = senderReceiver.receive("family-1", acknowledgement, now)

        assertTrue(applied.toString(), applied is IncomingMessageResult.ReceiptApplied)
        assertEquals(messageId, (applied as IncomingMessageResult.ReceiptApplied).messageId)
        assertEquals(
            MessageDeliveryState.DELIVERED,
            senderRepository.findMessage(messageId)?.deliveryState,
        )
    }

    @Test
    fun aReceiptForAnUnknownMessageIsRefused() = runBlocking {
        val (senderTransport, receiverTransport) =
            LoopbackMeshTransport.createPair("device-a", "device-b")
        senderTransport.start()
        receiverTransport.start()
        val senderAgreementKeys = InMemoryAgreementKeyRepository().apply {
            storeVerifiedAgreementKey("family-1", "device-b", "agreement-b", agreementKeyBytes, now)
        }
        val senderReceiver = MessageReceiveService(
            cipherSuite = cipherSuite(),
            repository = InMemoryMessagingRepository(),
            agreementKeys = senderAgreementKeys,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
        )
        val receiptService = MessageReceiptService(
            transport = receiverTransport,
            cipherSuite = cipherSuite(),
            deviceKeyManager = FakeDeviceKeyManager(identity("device-b")),
        )

        receiptService.sendReceipt(
            "family-1", "device-a", agreementKeyBytes, "missing-message", now,
        )
        val acknowledgement = withTimeout(5_000) { senderTransport.observeInbound().first() }

        assertEquals(
            IncomingMessageResult.UnknownReceiptTarget,
            senderReceiver.receive("family-1", acknowledgement, now),
        )
    }

    @Test
    fun aQueuedMessageIsFlushedOnTheBackgroundRetryPass() = runBlocking {
        val (senderTransport, receiverTransport) =
            LoopbackMeshTransport.createPair("device-a", "device-b")
        val senderRepository = InMemoryMessagingRepository()
        val senderAgreementKeys = InMemoryAgreementKeyRepository().apply {
            storeVerifiedAgreementKey(
                "family-1", "device-b", "agreement-b", agreementKeyBytes, now,
            )
        }
        val sender = MessageSendService(
            transport = senderTransport,
            cipherSuite = cipherSuite(),
            repository = senderRepository,
            deviceKeyManager = FakeDeviceKeyManager(identity("device-a")),
            messageIds = { "message-queued" },
        )
        assertTrue(
            sender.send("family-1", "device-b", agreementKeyBytes, "پیام", now) is
                OutgoingMessageResult.Queued
        )

        val delivery = MessageDeliveryService(
            repository = senderRepository,
            agreementKeys = senderAgreementKeys,
            sendService = sender,
            now = { now },
        )
        assertEquals(
            QueuedFlushSummary(sent = 0, failed = 0, remaining = 1),
            delivery.flushAll(),
        )

        senderTransport.start()
        receiverTransport.start()

        val summary = delivery.flushAll()

        assertEquals(1, summary.sent)
        assertEquals(0, summary.remaining)
        assertEquals(
            MessageDeliveryState.SENT,
            senderRepository.findMessage("message-queued")?.deliveryState,
        )
    }

    private fun cipherSuite() = MessageCipherSuite(FakeAgreementKeyManager(sharedSecret))

    private fun identity(keyId: String) = DevicePublicIdentity(
        keyId = keyId,
        publicKeyBytes = ByteArray(65) { index ->
            if (index == 0) 0x04.toByte() else 0x11.toByte()
        },
        createdAtEpochMillis = 0L,
    )

    private class FakeDeviceKeyManager(
        private val identity: DevicePublicIdentity,
    ) : DeviceKeyManager {
        override suspend fun getPublicIdentity(): DevicePublicIdentity = identity

        override suspend fun createPublicIdentity(): DevicePublicIdentity = identity
    }

    private class FakeAgreementKeyManager(
        private val sharedSecret: ByteArray,
    ) : DeviceAgreementKeyManager {
        override suspend fun getAgreementPublicKey(): com.familymesh.core.crypto.DeviceAgreementPublicKey =
            throw UnsupportedOperationException("Not used by this test.")

        override suspend fun createAgreementKey(): com.familymesh.core.crypto.DeviceAgreementPublicKey =
            throw UnsupportedOperationException("Not used by this test.")

        override suspend fun agreeWith(remoteAgreementPublicKeyBytes: ByteArray): ByteArray {
            require(remoteAgreementPublicKeyBytes.isNotEmpty()) { "Remote key is empty." }
            return sharedSecret
        }
    }

    private class InMemoryMessagingRepository : MessagingRepository {
        private val conversations = mutableListOf<Conversation>()
        private val messages = mutableMapOf<String, ChatMessage>()

        override fun observeConversations(familySpaceId: String): Flow<List<Conversation>> =
            flowOf(conversations.filter { it.familySpaceId == familySpaceId })

        override fun observeChats(
            familySpaceId: String,
        ): Flow<List<com.familymesh.core.common.domain.messaging.ChatSummary>> =
            flowOf(emptyList())

        override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
            flowOf(messages.values.filter { it.conversationId == conversationId })

        override suspend fun ensureConversation(
            familySpaceId: String,
            peerDeviceKeyId: String,
            createdAtEpochMillis: Long,
        ): Conversation {
            conversations.firstOrNull {
                it.familySpaceId == familySpaceId && it.peerDeviceKeyId == peerDeviceKeyId
            }?.let { return it }
            val conversation = Conversation(
                id = UUID.randomUUID().toString(),
                familySpaceId = familySpaceId,
                peerDeviceKeyId = peerDeviceKeyId,
                createdAtEpochMillis = createdAtEpochMillis,
            )
            conversations += conversation
            return conversation
        }

        override suspend fun findMessage(messageId: String): ChatMessage? = messages[messageId]

        override suspend fun listConversations(): List<Conversation> = conversations.toList()

        override suspend fun findQueuedMessages(conversationId: String): List<ChatMessage> =
            messages.values
                .filter {
                    it.conversationId == conversationId &&
                        it.deliveryState == MessageDeliveryState.QUEUED &&
                        it.outgoing
                }
                .sortedBy { it.sentAtEpochMillis }

        override suspend fun insertMessage(message: ChatMessage): Boolean {
            if (messages.containsKey(message.id)) return false
            messages[message.id] = message
            return true
        }

        override suspend fun updateDeliveryState(
            messageId: String,
            state: MessageDeliveryState,
        ): Boolean {
            val existing = messages[messageId] ?: return false
            messages[messageId] = existing.copy(deliveryState = state)
            return true
        }

        override suspend fun deleteConversation(
            familySpaceId: String,
            peerDeviceKeyId: String,
        ): Boolean {
            val conversation = conversations.firstOrNull {
                it.familySpaceId == familySpaceId && it.peerDeviceKeyId == peerDeviceKeyId
            } ?: return false
            conversations.remove(conversation)
            messages.values.filter { it.conversationId == conversation.id }
                .forEach { messages.remove(it.id) }
            return true
        }
    }

    private class InMemoryAgreementKeyRepository : PeerAgreementKeyRepository {
        private val keys = mutableMapOf<String, ByteArray>()

        override suspend fun storeVerifiedAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
            agreementKeyId: String,
            agreementPublicKeyBytes: ByteArray,
            verifiedAtEpochMillis: Long,
        ): Boolean {
            val key = "$familySpaceId|$deviceKeyId"
            val existing = keys[key]
            if (existing != null) return existing.contentEquals(agreementPublicKeyBytes)
            keys[key] = agreementPublicKeyBytes.copyOf()
            return true
        }

        override suspend fun findAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
        ): ByteArray? = keys["$familySpaceId|$deviceKeyId"]?.copyOf()

        override suspend fun deleteAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
        ): Boolean = keys.remove("$familySpaceId|$deviceKeyId") != null
    }
}
