package com.familymesh.core.storage.family

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MessagingDaoTest {
    private lateinit var context: Context
    private lateinit var database: FamilyMeshDatabase
    private lateinit var dao: MessagingDao

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(
            context,
            FamilyMeshDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = database.messagingDao()
        runBlocking {
            database.familySpaceDao().insertFamilySpace(
                FamilySpaceEntity(
                    id = FAMILY_ID,
                    name = "Test family",
                    createdAtEpochMillis = 1_000L,
                )
            )
        }
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun ensureConversation_isStablePerFamilyAndPeer() = runBlocking {
        val first = dao.ensureConversation(conversation("device-b"))
        val second = dao.ensureConversation(conversation("device-b"))
        val other = dao.ensureConversation(conversation("device-c"))

        assertEquals(first.conversationId, second.conversationId)
        assertEquals(FAMILY_ID, first.familySpaceId)
        assertEquals("device-b", first.peerDeviceKeyId)
        assertFalse(first.conversationId == other.conversationId)
    }

    @Test
    fun insertMessage_rejectsASecondRowWithTheSameId() = runBlocking {
        val conversation = dao.ensureConversation(conversation("device-b"))
        val message = message(conversationId = conversation.conversationId)

        assertTrue(dao.insertMessage(message) != -1L)
        assertTrue(dao.insertMessage(message.copy(body = "changed")) == -1L)
        assertEquals("متن", dao.getMessage(message.id)?.body)
    }

    @Test
    fun updateDeliveryState_changesOnlyKnownMessages() = runBlocking {
        val conversation = dao.ensureConversation(conversation("device-b"))
        val message = message(conversationId = conversation.conversationId)
        dao.insertMessage(message)

        assertEquals(1, dao.updateDeliveryState(message.id, MessageDeliveryState.SENT.name))
        assertEquals(MessageDeliveryState.SENT.name, dao.getMessage(message.id)?.deliveryState)
        assertEquals(0, dao.updateDeliveryState("missing", MessageDeliveryState.SENT.name))
    }

    @Test
    fun markingIncomingRead_countsAndClearsOnlyTheOpenConversation() = runBlocking {
        val open = dao.ensureConversation(conversation("device-b"))
        val other = dao.ensureConversation(conversation("device-c"))
        dao.insertMessage(
            message(id = "incoming-1", conversationId = open.conversationId).copy(outgoing = false),
        )
        dao.insertMessage(
            message(id = "incoming-read", conversationId = open.conversationId)
                .copy(outgoing = false, readLocallyAtEpochMillis = 5_000L),
        )
        dao.insertMessage(message(id = "outgoing-1", conversationId = open.conversationId))
        dao.insertMessage(
            message(id = "incoming-other", conversationId = other.conversationId)
                .copy(outgoing = false),
        )

        suspend fun unread(peerDeviceKeyId: String): Int =
            dao.observeChats(FAMILY_ID).first()
                .first { it.peerDeviceKeyId == peerDeviceKeyId }
                .unreadCount

        assertEquals(1, unread("device-b"))
        assertEquals(1, dao.markIncomingReadUpTo(FAMILY_ID, "device-b", 9_000L))
        assertEquals(0, unread("device-b"))
        assertEquals(1, unread("device-c"))
    }

    @Test
    fun markingOutgoingRead_upgradesSentAndDeliveredOnly() = runBlocking {
        val open = dao.ensureConversation(conversation("device-b"))
        val other = dao.ensureConversation(conversation("device-c"))
        val sent = message(id = "sent-1", conversationId = open.conversationId)
            .copy(deliveryState = MessageDeliveryState.SENT.name, sentAtEpochMillis = 1_700L)
        val delivered = message(id = "delivered-1", conversationId = open.conversationId)
        val queued = message(id = "queued-1", conversationId = open.conversationId)
            .copy(deliveryState = MessageDeliveryState.QUEUED.name)
        val failed = message(id = "failed-1", conversationId = open.conversationId)
            .copy(deliveryState = MessageDeliveryState.FAILED.name)
        val peerSide = message(id = "other-1", conversationId = other.conversationId)
        listOf(sent, delivered, queued, failed, peerSide).forEach { dao.insertMessage(it) }

        assertEquals(2, dao.markOutgoingReadUpTo(FAMILY_ID, "device-b", 9_000L))
        assertEquals(MessageDeliveryState.READ.name, dao.getMessage("sent-1")?.deliveryState)
        assertEquals(MessageDeliveryState.READ.name, dao.getMessage("delivered-1")?.deliveryState)
        assertEquals(MessageDeliveryState.QUEUED.name, dao.getMessage("queued-1")?.deliveryState)
        assertEquals(MessageDeliveryState.FAILED.name, dao.getMessage("failed-1")?.deliveryState)
        // An earlier watermark never reaches messages sent after it.
        assertEquals(0, dao.markOutgoingReadUpTo(FAMILY_ID, "device-b", 1_600L))
        assertEquals(1, dao.markOutgoingReadUpTo(FAMILY_ID, "device-c", 9_000L))
    }

    @Test
    fun agreementKeyRepository_keepsTheFirstVerifiedKey() = runBlocking {
        val repository = RoomPeerAgreementKeyRepository(dao)
        val firstKey = ByteArray(65) { index -> if (index == 0) 0x04.toByte() else 0x21.toByte() }
        val otherKey = ByteArray(65) { index -> if (index == 0) 0x04.toByte() else 0x22.toByte() }

        assertTrue(
            repository.storeVerifiedAgreementKey(
                FAMILY_ID, "device-b", "agreement-b", firstKey, 2_000L,
            )
        )
        assertTrue(
            repository.storeVerifiedAgreementKey(
                FAMILY_ID, "device-b", "agreement-b", firstKey, 3_000L,
            )
        )
        assertFalse(
            repository.storeVerifiedAgreementKey(
                FAMILY_ID, "device-b", "agreement-b", otherKey, 4_000L,
            )
        )

        assertTrue(firstKey.contentEquals(repository.findAgreementKey(FAMILY_ID, "device-b")!!))
        assertNull(repository.findAgreementKey(FAMILY_ID, "device-c"))
    }

    @Test
    fun deletingFamilySpace_cascadesConversationsMessagesAndAgreementKeys() = runBlocking {
        val repository = RoomPeerAgreementKeyRepository(dao)
        val conversation = dao.ensureConversation(conversation("device-b"))
        dao.insertMessage(message(conversationId = conversation.conversationId))
        repository.storeVerifiedAgreementKey(
            FAMILY_ID, "device-b", "agreement-b", ByteArray(65), 2_000L,
        )

        database.familySpaceDao().deleteFamilySpace(FAMILY_ID)

        assertNull(dao.getConversation(FAMILY_ID, "device-b"))
        assertNull(dao.getMessage("message-1"))
        assertNull(dao.getPeerAgreementKey(FAMILY_ID, "device-b"))
    }

    @Test
    fun deletingConversation_cascadesItsMessagesOnly() = runBlocking {
        val kept = dao.ensureConversation(conversation("device-c"))
        val removed = dao.ensureConversation(conversation("device-b"))
        dao.insertMessage(message(conversationId = kept.conversationId))
        dao.insertMessage(message(id = "message-2", conversationId = removed.conversationId))

        dao.deleteConversation(removed.familySpaceId, removed.peerDeviceKeyId)

        assertNull(dao.getMessage("message-2"))
        assertEquals("متن", dao.getMessage("message-1")?.body)
    }

    private fun conversation(peerDeviceKeyId: String) = ConversationEntity(
        conversationId = "conversation-$peerDeviceKeyId",
        familySpaceId = FAMILY_ID,
        peerDeviceKeyId = peerDeviceKeyId,
        createdAtEpochMillis = 1_500L,
    )

    private fun message(
        id: String = "message-1",
        conversationId: String,
    ) = ChatMessageEntity(
        id = id,
        conversationId = conversationId,
        familySpaceId = FAMILY_ID,
        senderDeviceKeyId = "device-a",
        recipientDeviceKeyId = "device-b",
        body = "متن",
        sentAtEpochMillis = 1_700L,
        deliveryState = MessageDeliveryState.DELIVERED.name,
        outgoing = true,
    )

    private companion object {
        const val FAMILY_ID = "family-1"
        const val DATABASE_NAME = "familymesh-messaging-test.db"
    }
}
