package com.familymesh.core.messaging

import com.familymesh.core.common.domain.messaging.ConversationChainRepository
import com.familymesh.core.common.domain.messaging.ConversationChainState
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.common.domain.messaging.RatchetDirection
import com.familymesh.core.crypto.AgreementKeyBindingIssuer
import com.familymesh.core.crypto.AgreementKeyBindingTextCodec
import com.familymesh.core.crypto.AgreementKeyBindingVerifier
import com.familymesh.core.crypto.AgreementKeyFingerprint
import com.familymesh.core.crypto.DeviceAgreementKeyManager
import com.familymesh.core.crypto.DeviceAgreementPublicKey
import com.familymesh.core.crypto.MessageCipherSuite
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.transport.LoopbackMeshTransport
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The two-phase rotation of ADR 0035: a binding issued while the old key is
 * still active, applied by the peer, then committed here.
 */
class AgreementKeyRotationTest {

    private val now = 1_760_000_000_000L
    private lateinit var signingPair: KeyPair
    private lateinit var signer: DeviceMessageSigner
    private lateinit var identity: DevicePublicIdentity
    private lateinit var keys: FakeAgreementKeys
    private lateinit var chains: FakeChains
    private lateinit var rotation: AgreementKeyRotationService

    @Before
    fun setUp() {
        val generator = KeyPairGenerator.getInstance("EC")
        generator.initialize(ECGenParameterSpec("secp256r1"))
        signingPair = generator.generateKeyPair()
        signer = DeviceMessageSigner { message ->
            Signature.getInstance("SHA256withECDSA").run {
                initSign(signingPair.private)
                update(message)
                sign()
            }
        }
        identity = DevicePublicIdentity(
            keyId = "device-a",
            publicKeyBytes = signingPair.public.encoded,
            createdAtEpochMillis = 1L,
        )
        keys = FakeAgreementKeys()
        chains = FakeChains()
        rotation = AgreementKeyRotationService(
            deviceKeyManager = FakeDeviceKeyManager(identity),
            agreementKeyManager = keys,
            bindingIssuer = AgreementKeyBindingIssuer(signer),
            chains = chains,
        )
    }

    @Test
    fun prepareIssuesAValidBindingWhileTheOldKeyStaysActive() = runBlocking {
        keys.activateFirst()

        val prepared = rotation.prepare("family-1", now) as AgreementKeyRotationResult.Prepared

        val binding = AgreementKeyBindingTextCodec.decode(prepared.bindingText)
        assertTrue(AgreementKeyBindingVerifier.verify(binding, signingPair.public.encoded))
        assertEquals(keys.prepared!!.keyId, binding.agreementKeyId)
        assertFalse(keys.active!!.keyId == keys.prepared!!.keyId)
        assertFalse(keys.committed)
        assertEquals(0, chains.clearedFamilies.size)
    }

    @Test
    fun commitSwitchesTheKeyAndClearsTheFamilyChains() = runBlocking {
        keys.activateFirst()
        rotation.prepare("family-1", now)

        val committed = rotation.commit("family-1")

        assertEquals(AgreementKeyRotationResult.Committed, committed)
        assertTrue(keys.committed)
        assertEquals(listOf("family-1"), chains.clearedFamilies)
    }

    @Test
    fun discardKeepsTheOldKey() = runBlocking {
        keys.activateFirst()
        rotation.prepare("family-1", now)

        assertEquals(AgreementKeyRotationResult.Discarded, rotation.discard())
        assertFalse(keys.committed)
        assertEquals(0, chains.clearedFamilies.size)
    }

    @Test
    fun aRekeyMessageRoundTripsAndIsAppliedByThePeer() = runBlocking {
        keys.activateFirst()
        val prepared = rotation.prepare("family-1", now) as AgreementKeyRotationResult.Prepared

        val (senderTransport, receiverTransport) =
            LoopbackMeshTransport.createPair("device-a", "device-b")
        senderTransport.start()
        receiverTransport.start()

        val senderKeys = InMemoryPeerKeys().apply {
            storeVerifiedAgreementKey("family-1", "device-b", "peer-key", ByteArray(65) { 0x04 }, now)
        }
        val receiverKeys = InMemoryPeerKeys().apply {
            storeVerifiedAgreementKey("family-1", "device-a", "old-a-key", keys.active!!.agreementPublicKeyBytes, now - 1_000)
        }
        val receiverChains = FakeChains()
        val sender = MessageSendService(
            transport = senderTransport,
            cipherSuite = MessageCipherSuite(keys),
            repository = InMemoryMessages(),
            deviceKeyManager = FakeDeviceKeyManager(identity),
        )
        val receiver = MessageReceiveService(
            cipherSuite = MessageCipherSuite(receiverKeysManager()),
            repository = InMemoryMessages(),
            agreementKeys = receiverKeys,
            deviceKeyManager = FakeDeviceKeyManager(identityB()),
        )

        assertTrue(
            sender.sendRekey("family-1", "device-b", ByteArray(65) { 0x04 }, prepared.bindingText, now)
                is RekeySendResult.Delivered,
        )
        val inbound = kotlinx.coroutines.withTimeout(5_000) {
            receiverTransport.observeInbound().first()
        }
        val result = receiver.receive("family-1", inbound, nowEpochMillis = now)

        val received = result as IncomingMessageResult.RekeyReceived
        val binding = AgreementKeyBindingTextCodec.decode(received.bindingText)
        val acceptance = AgreementKeyAcceptanceService(receiverKeys, receiverChains)
        val applied = acceptance.acceptRekey(
            familySpaceId = "family-1",
            deviceKeyId = "device-a",
            deviceSigningPublicKeyBytes = signingPair.public.encoded,
            binding = binding,
            nowEpochMillis = now,
        )
        assertEquals(AgreementKeyAcceptanceResult.Stored, applied)
        assertTrue(
            receiverKeys.findAgreementKey("family-1", "device-a")!!
                .contentEquals(keys.prepared!!.agreementPublicKeyBytes),
        )
        assertEquals(listOf("family-1"), receiverChains.clearedPeers.map { it.second })
    }

    @Test
    fun anOlderBindingIsRefused() = runBlocking {
        val peers = InMemoryPeerKeys().apply {
            storeVerifiedAgreementKey("family-1", "device-a", "old-key", ByteArray(65) { 0x04 }, now)
        }
        val chains = FakeChains()
        val acceptance = AgreementKeyAcceptanceService(peers, chains)
        val binding = AgreementKeyBindingTextCodec.decode(
            (rotation.prepare("family-1", now - 10_000) as AgreementKeyRotationResult.Prepared).bindingText,
        )

        assertEquals(
            AgreementKeyAcceptanceResult.Rejected,
            acceptance.acceptRekey("family-1", "device-a", signingPair.public.encoded, binding, now),
        )
    }

    @Test
    fun theCurrentKeyIsReportedAsAlreadyCurrent() = runBlocking {
        keys.activateFirst()
        rotation.prepare("family-1", now)
        val prepared = keys.prepared!!
        val peers = InMemoryPeerKeys().apply {
            storeVerifiedAgreementKey(
                "family-1", "device-a", "current", prepared.agreementPublicKeyBytes, now,
            )
        }
        val acceptance = AgreementKeyAcceptanceService(peers, FakeChains())
        val binding = AgreementKeyBindingTextCodec.decode(
            (rotation.prepare("family-1", now + 1_000) as AgreementKeyRotationResult.Prepared).bindingText,
        )

        assertEquals(
            AgreementKeyAcceptanceResult.AlreadyCurrent,
            acceptance.acceptRekey("family-1", "device-a", signingPair.public.encoded, binding, now + 1_000),
        )
    }

    private fun receiverKeysManager(): DeviceAgreementKeyManager = FakeReceiverManager()

    private fun identityB() = DevicePublicIdentity(
        keyId = "device-b",
        publicKeyBytes = signingPair.public.encoded,
        createdAtEpochMillis = 1L,
    )

    private class FakeDeviceKeyManager(
        private val identity: DevicePublicIdentity,
    ) : DeviceKeyManager {
        override suspend fun getPublicIdentity(): DevicePublicIdentity = identity
        override suspend fun createPublicIdentity(): DevicePublicIdentity =
            throw UnsupportedOperationException("Not used by this test.")
    }

    /** Real EC key pairs on the JVM; only the phase transitions are faked. */
    private class FakeAgreementKeys : DeviceAgreementKeyManager {
        var active: DeviceAgreementPublicKey? = null
        var prepared: DeviceAgreementPublicKey? = null
        var committed = false

        suspend fun activateFirst() {
            active = createAgreementKey()
        }

        override suspend fun getAgreementPublicKey(): DeviceAgreementPublicKey? = active

        override suspend fun createAgreementKey(): DeviceAgreementPublicKey = generate()

        override suspend fun prepareAgreementKey(): DeviceAgreementPublicKey {
            prepared = generate()
            return prepared!!
        }

        override suspend fun commitAgreementKey() {
            active = prepared
            prepared = null
            committed = true
        }

        override suspend fun discardPreparedAgreementKey() {
            prepared = null
        }

        override suspend fun agreeWith(remoteAgreementPublicKeyBytes: ByteArray): ByteArray =
            ByteArray(32) { it.toByte() }

        private fun generate(): DeviceAgreementPublicKey {
            val generator = KeyPairGenerator.getInstance("EC")
            generator.initialize(ECGenParameterSpec("secp256r1"))
            val pair = generator.generateKeyPair()
            return DeviceAgreementPublicKey(
                keyId = AgreementKeyFingerprint.fromEncodedAgreementKey(pair.public.encoded),
                agreementPublicKeyBytes = pair.public.encoded,
                // A fixed past instant: the test clock must sit after key creation.
                createdAtEpochMillis = 1_000L,
            )
        }
    }

    private class FakeReceiverManager : DeviceAgreementKeyManager {
        override suspend fun getAgreementPublicKey(): DeviceAgreementPublicKey? = null
        override suspend fun createAgreementKey(): DeviceAgreementPublicKey =
            throw UnsupportedOperationException("Not used by this test.")
        override suspend fun agreeWith(remoteAgreementPublicKeyBytes: ByteArray): ByteArray =
            ByteArray(32) { it.toByte() }
    }

    private class FakeChains : ConversationChainRepository {
        val clearedFamilies = mutableListOf<String>()
        val clearedPeers = mutableListOf<Pair<String, String>>()
        private val rows = mutableMapOf<String, ConversationChainState>()

        override suspend fun findChain(
            familySpaceId: String,
            peerDeviceKeyId: String,
            direction: RatchetDirection,
        ): ConversationChainState? = rows["${familySpaceId}:${peerDeviceKeyId}:${direction.name}"]

        override suspend fun insertChain(state: ConversationChainState): Boolean {
            rows["${state.familySpaceId}:${state.peerDeviceKeyId}:${state.direction.name}"] = state
            return true
        }

        override suspend fun updateChain(state: ConversationChainState): Boolean =
            insertChain(state)

        override suspend fun deleteChains(familySpaceId: String, peerDeviceKeyId: String): Boolean {
            clearedPeers.add(familySpaceId to peerDeviceKeyId)
            return true
        }

        override suspend fun deleteChainsForFamily(familySpaceId: String): Boolean {
            clearedFamilies.add(familySpaceId)
            return true
        }
    }

    private class InMemoryPeerKeys : PeerAgreementKeyRepository {
        private val stored = mutableMapOf<String, StoredKey>()

        private data class StoredKey(
            val agreementKeyId: String,
            val bytes: ByteArray,
            val verifiedAtEpochMillis: Long,
        )

        override suspend fun storeVerifiedAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
            agreementKeyId: String,
            agreementPublicKeyBytes: ByteArray,
            verifiedAtEpochMillis: Long,
        ): Boolean {
            val key = "${familySpaceId}:${deviceKeyId}"
            if (stored.containsKey(key)) return false
            stored[key] = StoredKey(agreementKeyId, agreementPublicKeyBytes, verifiedAtEpochMillis)
            return true
        }

        override suspend fun findAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
        ): ByteArray? = stored["${familySpaceId}:${deviceKeyId}"]?.bytes

        override suspend fun verifiedAtEpochMillis(
            familySpaceId: String,
            deviceKeyId: String,
        ): Long? = stored["${familySpaceId}:${deviceKeyId}"]?.verifiedAtEpochMillis

        override suspend fun replaceVerifiedAgreementKey(
            familySpaceId: String,
            deviceKeyId: String,
            agreementKeyId: String,
            agreementPublicKeyBytes: ByteArray,
            verifiedAtEpochMillis: Long,
        ): Boolean {
            stored["${familySpaceId}:${deviceKeyId}"] =
                StoredKey(agreementKeyId, agreementPublicKeyBytes, verifiedAtEpochMillis)
            return true
        }

        override suspend fun deleteAgreementKey(familySpaceId: String, deviceKeyId: String): Boolean =
            stored.remove("${familySpaceId}:${deviceKeyId}") != null
    }

    private class InMemoryMessages : com.familymesh.core.common.domain.messaging.MessagingRepository {
        private val messages = mutableMapOf<String, com.familymesh.core.common.domain.messaging.ChatMessage>()
        private val conversations = mutableMapOf<String, com.familymesh.core.common.domain.messaging.Conversation>()

        override fun observeConversations(familySpaceId: String) =
            kotlinx.coroutines.flow.flowOf(emptyList<com.familymesh.core.common.domain.messaging.Conversation>())

        override fun observeChats(familySpaceId: String) =
            kotlinx.coroutines.flow.flowOf(emptyList<com.familymesh.core.common.domain.messaging.ChatSummary>())

        override fun observeMessages(conversationId: String) =
            kotlinx.coroutines.flow.flowOf(emptyList<com.familymesh.core.common.domain.messaging.ChatMessage>())

        override suspend fun ensureConversation(
            familySpaceId: String,
            peerDeviceKeyId: String,
            createdAtEpochMillis: Long,
        ): com.familymesh.core.common.domain.messaging.Conversation {
            val id = "${familySpaceId}:${peerDeviceKeyId}"
            return conversations.getOrPut(id) {
                com.familymesh.core.common.domain.messaging.Conversation(
                    id = id,
                    familySpaceId = familySpaceId,
                    peerDeviceKeyId = peerDeviceKeyId,
                    createdAtEpochMillis = createdAtEpochMillis,
                )
            }
        }

        override suspend fun listConversations(): List<com.familymesh.core.common.domain.messaging.Conversation> =
            conversations.values.toList()

        override suspend fun findMessage(messageId: String) = messages[messageId]

        override suspend fun findQueuedMessages(conversationId: String) = emptyList<com.familymesh.core.common.domain.messaging.ChatMessage>()

        override suspend fun insertMessage(message: com.familymesh.core.common.domain.messaging.ChatMessage): Boolean {
            if (messages.containsKey(message.id)) return false
            messages[message.id] = message
            return true
        }

        override suspend fun updateDeliveryState(messageId: String, state: com.familymesh.core.common.domain.messaging.MessageDeliveryState): Boolean =
            messages.containsKey(messageId)

        override suspend fun deleteConversation(familySpaceId: String, peerDeviceKeyId: String): Boolean = true
    }
}
