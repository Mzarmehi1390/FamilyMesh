package com.familymesh.core.messaging

import com.familymesh.core.common.domain.messaging.ChatMessage
import com.familymesh.core.common.domain.messaging.Conversation
import com.familymesh.core.common.domain.messaging.ChatSummary
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.crypto.MessageCipherSuite
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.transport.MeshInboundPayload
import com.familymesh.core.transport.MeshPeer
import com.familymesh.core.transport.MeshSendResult
import com.familymesh.core.transport.MeshTransport
import com.familymesh.core.transport.MeshTransportState
import java.util.UUID
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The fan-out a family group relies on: one sender seals the same body once
 * per member, over one link each, and every member stores its own copy with
 * its own message ID (ADR-less extension of the pairwise scheme).
 */
class GroupFanoutTest {

    private val now = 1_760_000_000_000L
    private val family = "family-1"
    private val devices = listOf("device-a", "device-b", "device-c")
    private val sharedSecret = ByteArray(32) { index -> (index * 5).toByte() }
    private val peerKeyBytes = ByteArray(65) { index ->
        if (index == 0) 0x04.toByte() else 0x33.toByte()
    }

    @Test
    fun oneSenderReachesBothMembersAndBothStoreTheirOwnCopy() = runBlocking {
        val links = GroupLink(devices)
        val sender = buildDevice("device-a", links)
        val receiverB = buildDevice("device-b", links)
        val receiverC = buildDevice("device-c", links)

        val toB = sender.send.send(family, "device-b", peerKeyBytes, "شب همه جمع هستیم", now)
        val toC = sender.send.send(family, "device-c", peerKeyBytes, "شب همه جمع هستیم", now)
        assertTrue(toB.toString(), toB is OutgoingMessageResult.Sent)
        assertTrue(toC.toString(), toC is OutgoingMessageResult.Sent)

        val inboundB = withTimeout(5_000) { receiverB.receiveLink.first() }
        val storedB = receiveOn(receiverB, inboundB)
        val inboundC = withTimeout(5_000) { receiverC.receiveLink.first() }
        val storedC = receiveOn(receiverC, inboundC)

        assertEquals("device-a", storedB.senderDeviceKeyId)
        assertEquals("شب همه جمع هستیم", storedB.body)
        assertEquals("شب همه جمع هستیم", storedC.body)
        // Each member stores its own copy under its own message ID.
        assertTrue(storedB.id != storedC.id)
    }

    @Test
    fun aMemberThatMissesTheMessageStillGetsItsOwnLater() = runBlocking {
        val links = GroupLink(devices)
        val sender = buildDevice("device-a", links)
        val receiverC = buildDevice("device-c", links)

        assertTrue(
            sender.send.send(family, "device-c", peerKeyBytes, "پیام جداگانه", now)
                is OutgoingMessageResult.Sent,
        )
        val inbound = withTimeout(5_000) { receiverC.receiveLink.first() }
        val stored = receiveOn(receiverC, inbound)

        assertEquals("device-a", stored.senderDeviceKeyId)
        assertEquals("پیام جداگانه", stored.body)
    }

    // ---- fixtures ----

    private class DeviceFixture(
        val identity: DevicePublicIdentity,
        val transport: MeshTransport,
        val send: MessageSendService,
        val receiveService: MessageReceiveService,
        val receiveLink: Flow<MeshInboundPayload>,
    )

    private fun buildDevice(
        deviceId: String,
        links: GroupLink,
    ): DeviceFixture = runBlocking {
        val identity = DevicePublicIdentity(deviceId, ByteArray(65) { 0x04 }, 1L)
        val keys = InMemoryPeerKeys()
        devices.filter { it != deviceId }.forEach { peer ->
            keys.storeVerifiedAgreementKey(family, peer, "key-$peer", peerKeyBytes, now)
        }
        val transport = links.transportFor(deviceId)
        val sender = MessageSendService(
            transport = transport,
            cipherSuite = MessageCipherSuite(FakeAgreementKeys(sharedSecret)),
            repository = InMemoryMessages(),
            deviceKeyManager = FakeDeviceKeyManager(identity),
        )
        val receiver = MessageReceiveService(
            cipherSuite = MessageCipherSuite(FakeAgreementKeys(sharedSecret)),
            repository = InMemoryMessages(),
            agreementKeys = keys,
            deviceKeyManager = FakeDeviceKeyManager(identity),
        )
        DeviceFixture(identity, transport, sender, receiver, transport.observeInbound())
    }

    private suspend fun receiveOn(fixture: DeviceFixture, inbound: MeshInboundPayload): ChatMessage {
        val result = fixture.receiveService.receive(family, inbound, nowEpochMillis = now)
        assertTrue(result.toString(), result is IncomingMessageResult.Stored)
        return (result as IncomingMessageResult.Stored).message
    }

    /** One shared secret per device instance; pairwise derivation separates the pairs by their IDs. */
    private class FakeAgreementKeys(
        private val secret: ByteArray,
    ) : com.familymesh.core.crypto.DeviceAgreementKeyManager {
        override suspend fun getAgreementPublicKey(): com.familymesh.core.crypto.DeviceAgreementPublicKey =
            throw UnsupportedOperationException("Not used by this test.")

        override suspend fun createAgreementKey(): com.familymesh.core.crypto.DeviceAgreementPublicKey =
            throw UnsupportedOperationException("Not used by this test.")

        override suspend fun agreeWith(remoteAgreementPublicKeyBytes: ByteArray): ByteArray =
            secret.copyOf()
    }

    private class FakeDeviceKeyManager(
        private val identity: DevicePublicIdentity,
    ) : DeviceKeyManager {
        override suspend fun getPublicIdentity(): DevicePublicIdentity = identity
        override suspend fun createPublicIdentity(): DevicePublicIdentity =
            throw UnsupportedOperationException("Not used by this test.")
    }

    private class InMemoryPeerKeys : PeerAgreementKeyRepository {
        private val stored = mutableMapOf<String, ByteArray>()

        override suspend fun storeVerifiedAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
            agreementKeyId: String,
            agreementPublicKeyBytes: ByteArray,
            verifiedAtEpochMillis: Long,
        ): Boolean {
            stored["$familySpaceId:$deviceKeyId"] = agreementPublicKeyBytes
            return true
        }

        override suspend fun findAgreementKey(familySpaceId: String, deviceKeyId: String): ByteArray? =
            stored["$familySpaceId:$deviceKeyId"]

        override suspend fun deleteAgreementKey(familySpaceId: String, deviceKeyId: String): Boolean =
            stored.remove("$familySpaceId:$deviceKeyId") != null
    }

    private class InMemoryMessages : MessagingRepository {
        private val conversations = mutableMapOf<String, Conversation>()
        private val messages = mutableMapOf<String, ChatMessage>()

        override fun observeConversations(familySpaceId: String) =
            kotlinx.coroutines.flow.flowOf(emptyList<Conversation>())

        override fun observeChats(familySpaceId: String) =
            kotlinx.coroutines.flow.flowOf(emptyList<ChatSummary>())

        override fun observeMessages(conversationId: String) =
            kotlinx.coroutines.flow.flowOf(emptyList<ChatMessage>())

        override suspend fun ensureConversation(
            familySpaceId: String,
            peerDeviceKeyId: String,
            createdAtEpochMillis: Long,
        ): Conversation {
            val id = "$familySpaceId:$peerDeviceKeyId"
            return conversations.getOrPut(id) {
                Conversation(id, familySpaceId, peerDeviceKeyId, createdAtEpochMillis)
            }
        }

        override suspend fun listConversations(): List<Conversation> = conversations.values.toList()

        override suspend fun findMessage(messageId: String): ChatMessage? = messages[messageId]

        override suspend fun findQueuedMessages(conversationId: String): List<ChatMessage> = emptyList()

        override suspend fun insertMessage(message: ChatMessage): Boolean {
            if (messages.containsKey(message.id)) return false
            messages[message.id] = message
            return true
        }

        override suspend fun updateDeliveryState(
            messageId: String,
            state: MessageDeliveryState,
        ): Boolean = messages.containsKey(messageId)

        override suspend fun deleteConversation(familySpaceId: String, peerDeviceKeyId: String): Boolean = true
    }

    /** A link layer that routes by device key ID between every pair of the group. */
    private class GroupLink(private val devices: List<String>) {
        private val channels = devices.associateWith { Channel<MeshInboundPayload>(capacity = 256) }

        fun transportFor(device: String): MeshTransport = object : MeshTransport {
            override val state: Flow<MeshTransportState> =
                MutableStateFlow(MeshTransportState.RUNNING)

            override fun observePeers(): Flow<List<MeshPeer>> {
                val peers: List<MeshPeer> =
                    devices.filter { it != device }.map { MeshPeer(it, 0L) }
                return MutableStateFlow(peers)
            }

            override fun observeInbound(): Flow<MeshInboundPayload> =
                channels.getValue(device).receiveAsFlow()

            override suspend fun start() {}

            override suspend fun stop() {}

            override suspend fun send(peerDeviceKeyId: String, payload: ByteArray): MeshSendResult {
                val channel = channels[peerDeviceKeyId] ?: return MeshSendResult.PeerUnavailable
                channel.send(MeshInboundPayload(device, payload))
                return MeshSendResult.Sent
            }
        }
    }
}
