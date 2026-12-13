package com.familymesh.core.storage.family

import com.familymesh.core.common.domain.messaging.MessageAttachment
import com.familymesh.core.common.domain.messaging.MessageAttachmentKind
import com.familymesh.core.common.domain.messaging.ChatMessage
import com.familymesh.core.common.domain.messaging.ChatSummary
import com.familymesh.core.common.domain.messaging.Conversation
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import com.familymesh.core.common.domain.messaging.MessageDeletionStore
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import java.util.Base64
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed pairwise conversation and message store. */
class RoomMessagingRepository(
    private val dao: MessagingDao,
) : MessagingRepository, MessageDeletionStore {

    override fun observeConversations(familySpaceId: String): Flow<List<Conversation>> =
        dao.observeConversations(familySpaceId).map { entities ->
            entities.map(ConversationEntity::toDomain)
        }

    override fun observeChats(familySpaceId: String): Flow<List<ChatSummary>> =
        dao.observeChats(familySpaceId).map { rows ->
            rows.map(ChatSummaryEntity::toDomain)
        }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        dao.observeMessages(conversationId).map { entities ->
            entities.map(ChatMessageEntity::toDomain)
        }

    override suspend fun ensureConversation(
        familySpaceId: String,
        peerDeviceKeyId: String,
        createdAtEpochMillis: Long,
    ): Conversation {
        val entity = dao.ensureConversation(
            ConversationEntity(
                conversationId = UUID.randomUUID().toString(),
                familySpaceId = familySpaceId.trim(),
                peerDeviceKeyId = peerDeviceKeyId.trim(),
                createdAtEpochMillis = createdAtEpochMillis,
            )
        )
        return entity.toDomain()
    }

    override suspend fun findMessage(messageId: String): ChatMessage? =
        dao.getMessage(messageId)?.toDomain()

    override suspend fun deleteMessage(messageId: String): Boolean =
        dao.deleteMessage(messageId) > 0

    override suspend fun listConversations(): List<Conversation> =
        dao.listConversations().map(ConversationEntity::toDomain)

    override suspend fun findQueuedMessages(conversationId: String): List<ChatMessage> =
        dao.getQueuedMessages(conversationId).map(ChatMessageEntity::toDomain)

    override suspend fun insertMessage(message: ChatMessage): Boolean =
        dao.insertMessage(
            ChatMessageEntity(
                id = message.id,
                conversationId = message.conversationId,
                familySpaceId = message.familySpaceId,
                senderDeviceKeyId = message.senderDeviceKeyId,
                recipientDeviceKeyId = message.recipientDeviceKeyId,
                body = message.body,
                sentAtEpochMillis = message.sentAtEpochMillis,
                deliveryState = message.deliveryState.name,
                outgoing = message.outgoing,
                attachmentKind = message.attachment?.kind?.name,
                fileName = message.attachment?.fileName,
                attachmentByteCount = message.attachment?.let { it.byteCount.toLong() },
            )
        ) != -1L

    override suspend fun updateDeliveryState(
        messageId: String,
        state: MessageDeliveryState,
    ): Boolean = dao.updateDeliveryState(messageId, state.name) == 1

    override suspend fun markIncomingRead(
        familySpaceId: String,
        peerDeviceKeyId: String,
        readAtEpochMillis: Long,
    ): Int = dao.markIncomingReadUpTo(familySpaceId, peerDeviceKeyId, readAtEpochMillis)

    override suspend fun markOutgoingReadUpTo(
        familySpaceId: String,
        peerDeviceKeyId: String,
        readAtEpochMillis: Long,
    ): Int = dao.markOutgoingReadUpTo(familySpaceId, peerDeviceKeyId, readAtEpochMillis)

    override suspend fun deleteConversation(
        familySpaceId: String,
        peerDeviceKeyId: String,
    ): Boolean = dao.deleteConversation(familySpaceId, peerDeviceKeyId) == 1
}

/** Room-backed store for verified peer agreement keys. */
class RoomPeerAgreementKeyRepository(
    private val dao: MessagingDao,
) : PeerAgreementKeyRepository {

    override suspend fun storeVerifiedAgreementKey(
        familySpaceId: String,
        deviceKeyId: String,
        agreementKeyId: String,
        agreementPublicKeyBytes: ByteArray,
        verifiedAtEpochMillis: Long,
    ): Boolean {
        require(agreementPublicKeyBytes.isNotEmpty()) { "Agreement key must not be empty." }
        val encoded = Base64.getEncoder().encodeToString(agreementPublicKeyBytes)
        val existing = dao.getPeerAgreementKey(familySpaceId, deviceKeyId)
        if (existing != null) {
            return existing.agreementKeyId == agreementKeyId &&
                existing.publicKeyBase64 == encoded
        }
        return dao.insertPeerAgreementKey(
            PeerAgreementKeyEntity(
                familySpaceId = familySpaceId,
                deviceKeyId = deviceKeyId,
                agreementKeyId = agreementKeyId,
                publicKeyBase64 = encoded,
                verifiedAtEpochMillis = verifiedAtEpochMillis,
            )
        ) != -1L
    }

    override suspend fun findAgreementKey(
        familySpaceId: String,
        deviceKeyId: String,
    ): ByteArray? = dao.getPeerAgreementKey(familySpaceId, deviceKeyId)?.let { entity ->
        try {
            Base64.getDecoder().decode(entity.publicKeyBase64)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    override suspend fun verifiedAtEpochMillis(
        familySpaceId: String,
        deviceKeyId: String,
    ): Long? = dao.getPeerAgreementKey(familySpaceId, deviceKeyId)?.verifiedAtEpochMillis

    override suspend fun replaceVerifiedAgreementKey(
        familySpaceId: String,
        deviceKeyId: String,
        agreementKeyId: String,
        agreementPublicKeyBytes: ByteArray,
        verifiedAtEpochMillis: Long,
    ): Boolean {
        require(agreementPublicKeyBytes.isNotEmpty()) { "Agreement key must not be empty." }
        val encoded = Base64.getEncoder().encodeToString(agreementPublicKeyBytes)
        return dao.replacePeerAgreementKey(
            PeerAgreementKeyEntity(
                familySpaceId = familySpaceId,
                deviceKeyId = deviceKeyId,
                agreementKeyId = agreementKeyId,
                publicKeyBase64 = encoded,
                verifiedAtEpochMillis = verifiedAtEpochMillis,
            )
        ) != -1L
    }

    override suspend fun deleteAgreementKey(
        familySpaceId: String,
        deviceKeyId: String,
    ): Boolean = dao.deletePeerAgreementKey(familySpaceId, deviceKeyId) == 1
}

private fun ConversationEntity.toDomain() = Conversation(
    id = conversationId,
    familySpaceId = familySpaceId,
    peerDeviceKeyId = peerDeviceKeyId,
    createdAtEpochMillis = createdAtEpochMillis,
)

private fun ChatSummaryEntity.toDomain() = ChatSummary(
    conversationId = conversationId,
    peerDeviceKeyId = peerDeviceKeyId,
    lastBody = lastBody,
    lastSentAtEpochMillis = lastSentAtEpochMillis,
    lastOutgoing = lastOutgoing == 1,
    lastDeliveryState = lastDeliveryState?.let { MessageDeliveryState.valueOf(it) },
    queuedCount = queuedCount,
    unreadCount = unreadCount,
)

private fun ChatMessageEntity.toDomain() = ChatMessage(
    id = id,
    conversationId = conversationId,
    familySpaceId = familySpaceId,
    senderDeviceKeyId = senderDeviceKeyId,
    recipientDeviceKeyId = recipientDeviceKeyId,
    body = body,
    sentAtEpochMillis = sentAtEpochMillis,
    deliveryState = MessageDeliveryState.valueOf(deliveryState),
    outgoing = outgoing,
    attachment = attachmentKind?.let { kind ->
        fileName?.let { name ->
            attachmentByteCount?.let { count ->
                MessageAttachment(MessageAttachmentKind.valueOf(kind), name, count.toInt())
            }
        }
    },
)
