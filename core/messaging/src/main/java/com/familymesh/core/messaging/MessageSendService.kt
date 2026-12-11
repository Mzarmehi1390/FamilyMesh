package com.familymesh.core.messaging

import com.familymesh.core.common.domain.messaging.AttachmentCodec
import com.familymesh.core.common.domain.messaging.ChatMessage
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.OutgoingAttachment
import com.familymesh.core.crypto.MessageCipherSuite
import com.familymesh.core.crypto.MessageContentType
import com.familymesh.core.crypto.SealedMessage
import com.familymesh.core.crypto.SealedMessageTextCodec
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.transport.MeshSendResult
import com.familymesh.core.transport.MeshTransport
import java.util.UUID

/**
 * Seals one outgoing message, stores it locally, and hands it to the transport.
 *
 * The message is persisted before it is offered to the transport, so a crash
 * or an unreachable peer leaves a `QUEUED` row instead of losing the message.
 * Delivery is not acknowledged by this class; `SENT` means only that the
 * transport accepted the bytes.
 */
class MessageSendService(
    private val transport: MeshTransport,
    private val cipherSuite: MessageCipherSuite,
    private val repository: MessagingRepository,
    private val deviceKeyManager: DeviceKeyManager,
    private val ratchet: ConversationRatchetService? = null,
    private val messageIds: () -> String = { UUID.randomUUID().toString() },
) {
    companion object {
        /** Plain text stays at its own bound; attachments are bounded by the codec. */
        const val MAX_TEXT_BODY_CHARACTERS = 2000
    }
    suspend fun send(
        familySpaceId: String,
        peerDeviceKeyId: String,
        peerAgreementPublicKeyBytes: ByteArray,
        body: String,
        sentAtEpochMillis: Long,
        attachment: OutgoingAttachment? = null,
    ): OutgoingMessageResult {
        val stored = when (attachment) {
            null -> {
                if (body.isBlank() || body.length > MAX_TEXT_BODY_CHARACTERS) {
                    return OutgoingMessageResult.InvalidRequest
                }
                StoredBody(body, attachment = null)
            }
            else -> {
                val encoded = try {
                    AttachmentCodec.encode(attachment)
                } catch (_: IllegalArgumentException) {
                    return OutgoingMessageResult.InvalidRequest
                }
                StoredBody(encoded, attachment.metadata())
            }
        }
        if (sentAtEpochMillis < 0L) return OutgoingMessageResult.InvalidRequest

        val identity = try {
            deviceKeyManager.getPublicIdentity()
        } catch (_: Exception) {
            null
        } ?: return OutgoingMessageResult.NoDeviceIdentity

        val sealed = try {
            sealMessage(
                familySpaceId = familySpaceId,
                senderDeviceKeyId = identity.keyId,
                recipientDeviceKeyId = peerDeviceKeyId,
                peerAgreementPublicKeyBytes = peerAgreementPublicKeyBytes,
                messageId = messageIds(),
                sentAtEpochMillis = sentAtEpochMillis,
                plaintext = stored.body.toByteArray(Charsets.UTF_8),
            )
        } catch (_: IllegalArgumentException) {
            return OutgoingMessageResult.InvalidRequest
        } catch (_: RatchetException) {
            return OutgoingMessageResult.KeyUnavailable
        } catch (_: Exception) {
            return OutgoingMessageResult.KeyUnavailable
        }

        val conversation = try {
            repository.ensureConversation(
                familySpaceId = familySpaceId,
                peerDeviceKeyId = peerDeviceKeyId,
                createdAtEpochMillis = sentAtEpochMillis,
            )
        } catch (_: Exception) {
            return OutgoingMessageResult.InvalidRequest
        }

        val message = try {
            ChatMessage(
                id = sealed.messageId,
                conversationId = conversation.id,
                familySpaceId = familySpaceId,
                senderDeviceKeyId = identity.keyId,
                recipientDeviceKeyId = peerDeviceKeyId,
                body = stored.body,
                sentAtEpochMillis = sentAtEpochMillis,
                deliveryState = MessageDeliveryState.QUEUED,
                outgoing = true,
                attachment = stored.attachment,
            )
        } catch (_: IllegalArgumentException) {
            return OutgoingMessageResult.InvalidRequest
        }
        if (!repository.insertMessage(message)) return OutgoingMessageResult.InvalidRequest

        val payload = SealedMessageTextCodec.encode(sealed).toByteArray(Charsets.UTF_8)
        return when (transport.send(peerDeviceKeyId, payload)) {
            MeshSendResult.Sent -> {
                repository.updateDeliveryState(message.id, MessageDeliveryState.SENT)
                OutgoingMessageResult.Sent(message.copy(deliveryState = MessageDeliveryState.SENT))
            }
            MeshSendResult.PeerUnavailable -> OutgoingMessageResult.Queued(message)
            MeshSendResult.PayloadRejected -> {
                repository.updateDeliveryState(message.id, MessageDeliveryState.FAILED)
                OutgoingMessageResult.Failed(message.copy(deliveryState = MessageDeliveryState.FAILED))
            }
        }
    }
    /**
     * Re-seals and resends one queued message with its existing message ID, so
     * the receiver's dedupe record still matches and the stored timestamp is
     * unchanged. A resend is a new envelope over the same message identity.
     */
    suspend fun resend(
        familySpaceId: String,
        peerDeviceKeyId: String,
        peerAgreementPublicKeyBytes: ByteArray,
        message: ChatMessage,
    ): OutgoingMessageResult {
        if (!message.outgoing) return OutgoingMessageResult.InvalidRequest

        val identity = try {
            deviceKeyManager.getPublicIdentity()
        } catch (_: Exception) {
            null
        } ?: return OutgoingMessageResult.NoDeviceIdentity

        val sealed = try {
            sealMessage(
                familySpaceId = familySpaceId,
                senderDeviceKeyId = identity.keyId,
                recipientDeviceKeyId = peerDeviceKeyId,
                peerAgreementPublicKeyBytes = peerAgreementPublicKeyBytes,
                messageId = message.id,
                sentAtEpochMillis = message.sentAtEpochMillis,
                plaintext = message.body.toByteArray(Charsets.UTF_8),
            )
        } catch (_: IllegalArgumentException) {
            return OutgoingMessageResult.InvalidRequest
        } catch (_: RatchetException) {
            return OutgoingMessageResult.KeyUnavailable
        } catch (_: Exception) {
            return OutgoingMessageResult.KeyUnavailable
        }

        val payload = SealedMessageTextCodec.encode(sealed).toByteArray(Charsets.UTF_8)
        return when (transport.send(peerDeviceKeyId, payload)) {
            MeshSendResult.Sent -> {
                repository.updateDeliveryState(message.id, MessageDeliveryState.SENT)
                OutgoingMessageResult.Sent(message.copy(deliveryState = MessageDeliveryState.SENT))
            }
            MeshSendResult.PeerUnavailable -> OutgoingMessageResult.Queued(message)
            MeshSendResult.PayloadRejected -> {
                repository.updateDeliveryState(message.id, MessageDeliveryState.FAILED)
                OutgoingMessageResult.Failed(message.copy(deliveryState = MessageDeliveryState.FAILED))
            }
        }
    }
    /**
     * Sends one rotated agreement-key binding to one peer (ADR 0035).
     *
     * The binding is sealed with the static conversation key of the current
     * key pair and is deliberately not routed through the ratchet: the
     * receiver has not reset its chains yet, so a ratcheted envelope would
     * not open. It is also not stored as a chat message.
     */
    suspend fun sendRekey(
        familySpaceId: String,
        peerDeviceKeyId: String,
        peerAgreementPublicKeyBytes: ByteArray,
        bindingText: String,
        sentAtEpochMillis: Long,
    ): RekeySendResult {
        if (bindingText.isBlank()) return RekeySendResult.InvalidRequest
        if (sentAtEpochMillis < 0L) return RekeySendResult.InvalidRequest

        val identity = try {
            deviceKeyManager.getPublicIdentity()
        } catch (_: Exception) {
            null
        } ?: return RekeySendResult.NoDeviceIdentity

        val sealed = try {
            cipherSuite.seal(
                familySpaceId = familySpaceId,
                senderDeviceKeyId = identity.keyId,
                recipientDeviceKeyId = peerDeviceKeyId,
                peerAgreementPublicKeyBytes = peerAgreementPublicKeyBytes,
                messageId = messageIds(),
                sentAtEpochMillis = sentAtEpochMillis,
                plaintext = bindingText.toByteArray(Charsets.UTF_8),
                contentType = MessageContentType.REKEY,
            )
        } catch (_: IllegalArgumentException) {
            return RekeySendResult.InvalidRequest
        } catch (_: Exception) {
            return RekeySendResult.KeyUnavailable
        }

        val payload = SealedMessageTextCodec.encode(sealed).toByteArray(Charsets.UTF_8)
        return when (transport.send(peerDeviceKeyId, payload)) {
            MeshSendResult.Sent -> RekeySendResult.Delivered
            MeshSendResult.PeerUnavailable -> RekeySendResult.PeerUnavailable
            MeshSendResult.PayloadRejected -> RekeySendResult.InvalidRequest
        }
    }

    /**
     * Seals with the ratchet chains when they are wired, and with the static
     * conversation key otherwise.
     */
    private suspend fun sealMessage(
        familySpaceId: String,
        senderDeviceKeyId: String,
        recipientDeviceKeyId: String,
        peerAgreementPublicKeyBytes: ByteArray,
        messageId: String,
        sentAtEpochMillis: Long,
        plaintext: ByteArray,
        contentType: MessageContentType = MessageContentType.MESSAGE,
    ): SealedMessage {
        val currentRatchet = ratchet
        return if (currentRatchet != null && contentType == MessageContentType.MESSAGE) {
            currentRatchet.seal(
                familySpaceId = familySpaceId,
                senderDeviceKeyId = senderDeviceKeyId,
                recipientDeviceKeyId = recipientDeviceKeyId,
                peerAgreementPublicKeyBytes = peerAgreementPublicKeyBytes,
                messageId = messageId,
                sentAtEpochMillis = sentAtEpochMillis,
                plaintext = plaintext,
            )
        } else {
            cipherSuite.seal(
                familySpaceId = familySpaceId,
                senderDeviceKeyId = senderDeviceKeyId,
                recipientDeviceKeyId = recipientDeviceKeyId,
                peerAgreementPublicKeyBytes = peerAgreementPublicKeyBytes,
                messageId = messageId,
                sentAtEpochMillis = sentAtEpochMillis,
                plaintext = plaintext,
                contentType = contentType,
            )
        }
    }
}

/**
 * Result of sending one `REKEY` message; it is never stored as a chat message.
 */
sealed interface RekeySendResult {
    /** The transport accepted the sealed binding. */
    data object Delivered : RekeySendResult

    /** The peer is not reachable right now. */
    data object PeerUnavailable : RekeySendResult

    data object InvalidRequest : RekeySendResult

    data object NoDeviceIdentity : RekeySendResult

    data object KeyUnavailable : RekeySendResult
}

/** The body a message is stored with: plain text or an encoded attachment. */
private data class StoredBody(
    val body: String,
    val attachment: com.familymesh.core.common.domain.messaging.MessageAttachment?,
)

sealed interface OutgoingMessageResult {
    /** The transport accepted the bytes; the peer has not confirmed receipt. */
    data class Sent(val message: ChatMessage) : OutgoingMessageResult

    /** The peer is not reachable; the message stays queued locally. */
    data class Queued(val message: ChatMessage) : OutgoingMessageResult

    /** The transport refused the payload; the message is marked failed. */
    data class Failed(val message: ChatMessage) : OutgoingMessageResult

    data object InvalidRequest : OutgoingMessageResult

    data object NoDeviceIdentity : OutgoingMessageResult

    /** The local agreement key or the peer agreement key is unusable. */
    data object KeyUnavailable : OutgoingMessageResult
}
