package com.familymesh.core.messaging

import com.familymesh.core.common.domain.messaging.ConversationChainRepository
import com.familymesh.core.common.domain.messaging.ConversationChainState
import com.familymesh.core.common.domain.messaging.RatchetDirection
import com.familymesh.core.crypto.DeviceAgreementKeyManager
import com.familymesh.core.crypto.DeviceAgreementPublicKey
import com.familymesh.core.crypto.MessageCipherSuite
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ConversationRatchetServiceTest {

    private val sharedSecret = ByteArray(32) { index -> (index * 13).toByte() }
    private val agreementKeyBytes = ByteArray(65) { index ->
        if (index == 0) 0x04.toByte() else 0x21.toByte()
    }
    private val agreementKey = DeviceAgreementPublicKey(
        keyId = com.familymesh.core.crypto.AgreementKeyFingerprint
            .fromEncodedAgreementKey(agreementKeyBytes),
        agreementPublicKeyBytes = agreementKeyBytes,
        createdAtEpochMillis = 1L,
    )

    private fun suite() = MessageCipherSuite(FakeAgreementKeyManager(sharedSecret, agreementKey))

    private fun ratchet() = ConversationRatchetService(suite(), InMemoryChains())

    @Test
    fun twoDevicesSealAndOpenThroughTheirChains() = runBlocking {
        val sender = ratchet()
        val receiver = ratchet()

        val first = sender.seal(
            familySpaceId = "family-1",
            senderDeviceKeyId = "device-a",
            recipientDeviceKeyId = "device-b",
            peerAgreementPublicKeyBytes = agreementKeyBytes,
            messageId = "message-1",
            sentAtEpochMillis = 1_000L,
            plaintext = "اول".toByteArray(Charsets.UTF_8),
        )
        val second = sender.seal(
            familySpaceId = "family-1",
            senderDeviceKeyId = "device-a",
            recipientDeviceKeyId = "device-b",
            peerAgreementPublicKeyBytes = agreementKeyBytes,
            messageId = "message-2",
            sentAtEpochMillis = 2_000L,
            plaintext = "دوم".toByteArray(Charsets.UTF_8),
        )

        assertEquals(0, first.ratchetCounter)
        assertEquals(1, second.ratchetCounter)
        assertArrayEquals(
            "اول".toByteArray(Charsets.UTF_8),
            receiver.open(first, agreementKeyBytes, "device-b").plaintext,
        )
        assertArrayEquals(
            "دوم".toByteArray(Charsets.UTF_8),
            receiver.open(second, agreementKeyBytes, "device-b").plaintext,
        )
    }

    @Test
    fun aMessageBehindTheChainIsRefused() {
        runBlocking {
            val sender = ratchet()
            val receiver = ratchet()
            val first = sender.seal(
                "family-1", "device-a", "device-b", agreementKeyBytes, "message-1", 1_000L,
                "اول".toByteArray(Charsets.UTF_8),
            )
            val second = sender.seal(
                "family-1", "device-a", "device-b", agreementKeyBytes, "message-2", 2_000L,
                "دوم".toByteArray(Charsets.UTF_8),
            )
            receiver.open(second, agreementKeyBytes, "device-b")

            assertThrows(RatchetException.MessageKeyDiscarded::class.java) {
                runBlocking { receiver.open(first, agreementKeyBytes, "device-b") }
            }
        }
    }

    @Test
    fun skippingForwardIsBounded() = runBlocking {
        val sender = ratchet()
        val receiver = ratchet()
        var message: com.familymesh.core.crypto.SealedMessage? = null
        repeat(6) { index ->
            message = sender.seal(
                "family-1", "device-a", "device-b", agreementKeyBytes, "message-$index", 1_000L,
                "متن".toByteArray(Charsets.UTF_8),
            )
        }

        assertArrayEquals(
            "متن".toByteArray(Charsets.UTF_8),
            receiver.open(message!!, agreementKeyBytes, "device-b").plaintext,
        )
        assertEquals(5, message!!.ratchetCounter)
    }

    @Test
    fun theTwoStoredChainsStayIndependent() = runBlocking {
        val chains = InMemoryChains()
        val service = ConversationRatchetService(suite(), chains)
        service.seal(
            "family-1", "device-a", "device-b", agreementKeyBytes, "message-1", 1_000L,
            "متن".toByteArray(Charsets.UTF_8),
        )

        val sendChain = chains.findChain("family-1", "device-b", RatchetDirection.SEND)
        val receiveChain = chains.findChain("family-1", "device-b", RatchetDirection.RECEIVE)

        assertEquals(1, sendChain?.nextCounter)
        assertEquals(null, receiveChain)
    }

    private class InMemoryChains : ConversationChainRepository {
        private val rows = mutableMapOf<String, ConversationChainState>()

        private fun key(
            familySpaceId: String,
            peerDeviceKeyId: String,
            direction: RatchetDirection,
        ) = "$familySpaceId|$peerDeviceKeyId|${direction.name}"

        override suspend fun findChain(
            familySpaceId: String,
            peerDeviceKeyId: String,
            direction: RatchetDirection,
        ): ConversationChainState? = rows[key(familySpaceId, peerDeviceKeyId, direction)]

        override suspend fun insertChain(state: ConversationChainState): Boolean {
            val rowKey = key(state.familySpaceId, state.peerDeviceKeyId, state.direction)
            if (rows.containsKey(rowKey)) return false
            rows[rowKey] = state
            return true
        }

        override suspend fun updateChain(state: ConversationChainState): Boolean {
            val rowKey = key(state.familySpaceId, state.peerDeviceKeyId, state.direction)
            if (!rows.containsKey(rowKey)) return false
            rows[rowKey] = state
            return true
        }

        override suspend fun deleteChains(
            familySpaceId: String,
            peerDeviceKeyId: String,
        ): Boolean {
            val removed = rows.keys.filter {
                it.startsWith("$familySpaceId|$peerDeviceKeyId|")
            }
            removed.forEach { rows.remove(it) }
            return removed.isNotEmpty()
        }
    }

    private class FakeAgreementKeyManager(
        private val sharedSecret: ByteArray,
        private val publicKey: DeviceAgreementPublicKey,
    ) : DeviceAgreementKeyManager {
        override suspend fun getAgreementPublicKey(): DeviceAgreementPublicKey = publicKey

        override suspend fun createAgreementKey(): DeviceAgreementPublicKey = publicKey

        override suspend fun agreeWith(remoteAgreementPublicKeyBytes: ByteArray): ByteArray {
            require(remoteAgreementPublicKeyBytes.isNotEmpty()) { "Remote key is empty." }
            return sharedSecret
        }
    }
}
