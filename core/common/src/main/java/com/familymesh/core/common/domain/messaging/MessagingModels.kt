package com.familymesh.core.common.domain.messaging

import kotlinx.coroutines.flow.Flow

/**
 * One pairwise device conversation inside one family space.
 *
 * A conversation exists between two device identities, not between two people:
 * one family member with two devices has two pairwise conversations with a
 * peer. Display names are never part of the conversation identity.
 */
data class Conversation(
    val id: String,
    val familySpaceId: String,
    val peerDeviceKeyId: String,
    val createdAtEpochMillis: Long,
) {
    init {
        require(id.isNotBlank()) { "Conversation ID must not be blank." }
        require(familySpaceId.isNotBlank()) { "Family space ID must not be blank." }
        require(peerDeviceKeyId.isNotBlank()) { "Peer device key ID must not be blank." }
        require(createdAtEpochMillis >= 0L) { "Creation time must not be negative." }
    }
}

/** Local delivery state of one message; READ is only what the peer reported. */
enum class MessageDeliveryState {
    QUEUED,
    SENT,
    DELIVERED,
    FAILED,

    /**
     * The peer reported, in a sealed read receipt, that it opened this
     * conversation after this message was sent. It is the peer's word over the
     * pairwise key, never a proof a person looked at it.
     *
     * Appended last so the stored ordinals keep their meaning.
     */
    READ,
}

/**
 * A decrypted message kept on this device only.
 *
 * The body is local plaintext: it must never be written to a transport, a log,
 * or a remote service. Only the sealed envelope crosses the network.
 */
data class ChatMessage(
    val id: String,
    val conversationId: String,
    val familySpaceId: String,
    val senderDeviceKeyId: String,
    val recipientDeviceKeyId: String,
    val body: String,
    val sentAtEpochMillis: Long,
    val deliveryState: MessageDeliveryState,
    val outgoing: Boolean,
    /** Present when the body carries an encoded `FMAK1.` attachment record. */
    val attachment: MessageAttachment? = null,
) {
    init {
        require(id.isNotBlank()) { "Message ID must not be blank." }
        require(conversationId.isNotBlank()) { "Conversation ID must not be blank." }
        require(familySpaceId.isNotBlank()) { "Family space ID must not be blank." }
        require(senderDeviceKeyId.isNotBlank()) { "Sender device key ID must not be blank." }
        require(recipientDeviceKeyId.isNotBlank()) { "Recipient device key ID must not be blank." }
        require(body.isNotBlank() && body.length <= MAX_BODY_CHARACTERS) {
            "Message body must contain 1..$MAX_BODY_CHARACTERS characters."
        }
        require(sentAtEpochMillis >= 0L) { "Send time must not be negative." }
    }

    companion object {
        /**
         * One encoded `FMAK1.` attachment can reach this size; plain text stays
         * far under it and is bounded again on the send path.
         */
        const val MAX_BODY_CHARACTERS = 120000
    }
}

/**
 * One row of the chat list: a peer and its latest message.
 *
 * The row is derived from the local conversation and message store, so it never
 * proves that the peer is reachable, that the message left this device, or that
 * anything was delivered.
 */
data class ChatSummary(
    val conversationId: String,
    val peerDeviceKeyId: String,
    val lastBody: String?,
    val lastSentAtEpochMillis: Long?,
    val lastOutgoing: Boolean,
    val lastDeliveryState: MessageDeliveryState?,
    val queuedCount: Int,
    val unreadCount: Int,
) {
    init {
        require(conversationId.isNotBlank()) { "Conversation ID must not be blank." }
        require(peerDeviceKeyId.isNotBlank()) { "Peer device key ID must not be blank." }
        require((lastBody == null) == (lastSentAtEpochMillis == null)) {
            "A last message needs both its body and its time."
        }
        require(queuedCount >= 0) { "Queued count must not be negative." }
        require(unreadCount >= 0) { "Unread count must not be negative." }
    }

    val hasMessages: Boolean get() = lastBody != null
}

/**
 * Local message persistence boundary.
 *
 * Implementing it does not create membership, authorization, delivery
 * confirmation, or cross-device synchronization. A message ID must be unique
 * per device so a replayed envelope cannot create a second message.
 */
interface MessagingRepository {
    fun observeConversations(familySpaceId: String): Flow<List<Conversation>>

    /** One row per conversation, newest message first, for the chat list. */
    fun observeChats(familySpaceId: String): Flow<List<ChatSummary>>

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>>

    /** Returns the existing conversation when the peer is already known. */
    suspend fun ensureConversation(
        familySpaceId: String,
        peerDeviceKeyId: String,
        createdAtEpochMillis: Long,
    ): Conversation

    /** Every known conversation, across all families. */
    suspend fun listConversations(): List<Conversation>

    suspend fun findMessage(messageId: String): ChatMessage?

    /** Outgoing messages still waiting for a reachable peer, oldest first. */
    suspend fun findQueuedMessages(conversationId: String): List<ChatMessage>

    /** Returns false when a message with this ID already exists. */
    suspend fun insertMessage(message: ChatMessage): Boolean

    /** Returns false when the message is unknown. */
    suspend fun updateDeliveryState(messageId: String, state: MessageDeliveryState): Boolean

    /**
     * Marks every incoming message of one conversation as read on this device,
     * which is what opening the chat means locally; returns how many rows the
     * mark cleared. This is a local view change and tells the peer nothing.
     *
     * The body is only a default so test doubles that do not model reads stay
     * valid; a real store overrides it.
     */
    suspend fun markIncomingRead(
        familySpaceId: String,
        peerDeviceKeyId: String,
        readAtEpochMillis: Long,
    ): Int = 0

    /**
     * Applies the peer's sealed read receipt: every outgoing message of this
     * conversation sent at or before [readAtEpochMillis] — sent or delivered,
     * never queued or failed — becomes READ. Returns how many rows changed.
     *
     * The body is only a default so test doubles that do not model reads stay
     * valid; a real store overrides it.
     */
    suspend fun markOutgoingReadUpTo(
        familySpaceId: String,
        peerDeviceKeyId: String,
        readAtEpochMillis: Long,
    ): Int = 0

    /** Removes one conversation and every message in it. */
    suspend fun deleteConversation(familySpaceId: String, peerDeviceKeyId: String): Boolean
}

/**
 * Deletes one stored message from this installation only.
 *
 * It is a local view change, not a recall: the peer keeps its own copy, no
 * artifact is sent, and the message ID stays spent, so a replayed envelope
 * cannot restore the row.
 */
interface MessageDeletionStore {
    /** Returns false when the message is unknown. */
    suspend fun deleteMessage(messageId: String): Boolean
}
