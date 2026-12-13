package com.familymesh.core.messaging

import com.familymesh.core.common.domain.messaging.AttachmentCodec
import com.familymesh.core.common.domain.messaging.ChatMessage
import com.familymesh.core.common.domain.messaging.MessageDeliveryState
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.crypto.AgreementKeyBindingTextCodec
import com.familymesh.core.crypto.MessageCipherSuite
import com.familymesh.core.crypto.MessageContentException
import com.familymesh.core.crypto.MessageContentType
import com.familymesh.core.crypto.MessageReceipt
import com.familymesh.core.crypto.OpenedMessage
import com.familymesh.core.crypto.ReadReceipt
import com.familymesh.core.crypto.SealedMessage
import com.familymesh.core.crypto.SealedMessageTextCodec
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.transport.MeshInboundPayload
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/**
 * Decodes, checks, decrypts, and stores one inbound transfer payload.
 *
 * The payload is untrusted: a wrong envelope, a message for another device,
 * a stale or future send time, an unknown peer, a replayed message ID, or a
 * failed authentication is refused with a typed result. Only a successfully
 * authenticated message is decrypted into local plaintext.
 */
class MessageReceiveService(
    private val cipherSuite: MessageCipherSuite,
    private val repository: MessagingRepository,
    private val agreementKeys: PeerAgreementKeyRepository,
    private val deviceKeyManager: DeviceKeyManager,
    private val ratchet: ConversationRatchetService? = null,
) {
    suspend fun receive(
        familySpaceId: String,
        inbound: MeshInboundPayload,
        nowEpochMillis: Long,
    ): IncomingMessageResult {
        val identity = try {
            deviceKeyManager.getPublicIdentity()
        } catch (_: Exception) {
            null
        } ?: return IncomingMessageResult.NoDeviceIdentity

        val text = decodeText(inbound.payload) ?: return IncomingMessageResult.InvalidPayload
        val sealed = try {
            SealedMessageTextCodec.decode(text)
        } catch (_: Exception) {
            return IncomingMessageResult.InvalidPayload
        }

        if (sealed.familySpaceId != familySpaceId) {
            return IncomingMessageResult.OtherFamily
        }
        if (sealed.senderDeviceKeyId != inbound.peerDeviceKeyId) {
            return IncomingMessageResult.InvalidPayload
        }
        if (sealed.recipientDeviceKeyId != identity.keyId) {
            return IncomingMessageResult.NotAddressedToThisDevice
        }
        if (!MessageAcceptancePolicy.isAcceptable(sealed.sentAtEpochMillis, nowEpochMillis)) {
            return IncomingMessageResult.RejectedByPolicy
        }
        if (repository.findMessage(sealed.messageId) != null) {
            return IncomingMessageResult.Duplicate
        }

        val peerAgreementKey = agreementKeys.findAgreementKey(
            familySpaceId = familySpaceId,
            deviceKeyId = sealed.senderDeviceKeyId,
        ) ?: return IncomingMessageResult.UnknownPeer

        val plaintext = if (sealed.contentType == MessageContentType.REKEY) {
            // A rekey announcement is sealed with the key pair it replaces, so
            // it must open with the static derivation, never the ratchet.
            try {
                cipherSuite.openContent(sealed, peerAgreementKey, identity.keyId)
            } catch (_: MessageContentException.AuthenticationFailed) {
                return IncomingMessageResult.AuthenticationFailed
            } catch (_: IllegalArgumentException) {
                return IncomingMessageResult.InvalidPayload
            } catch (_: Exception) {
                return IncomingMessageResult.KeyUnavailable
            }
        } else {
            try {
                openMessage(sealed, peerAgreementKey, identity.keyId)
            } catch (_: MessageContentException.AuthenticationFailed) {
                return IncomingMessageResult.AuthenticationFailed
            } catch (discarded: RatchetException.MessageKeyDiscarded) {
                return IncomingMessageResult.MessageKeyDiscarded(discarded.counter)
            } catch (_: RatchetException) {
                return IncomingMessageResult.KeyUnavailable
            } catch (_: IllegalArgumentException) {
                return IncomingMessageResult.InvalidPayload
            } catch (_: Exception) {
                return IncomingMessageResult.KeyUnavailable
            }
        }

        if (plaintext.contentType == MessageContentType.RECEIPT) {
            val receipt = try {
                MessageReceipt.decode(plaintext.plaintext)
            } catch (_: Exception) {
                return IncomingMessageResult.InvalidPayload
            }
            if (receipt.familySpaceId != familySpaceId) {
                return IncomingMessageResult.OtherFamily
            }
            val target = repository.findMessage(receipt.messageId)
                ?: return IncomingMessageResult.UnknownReceiptTarget
            // READ stays READ: a late delivery receipt never demotes it.
            if (target.outgoing &&
                target.deliveryState != MessageDeliveryState.DELIVERED &&
                target.deliveryState != MessageDeliveryState.READ
            ) {
                repository.updateDeliveryState(receipt.messageId, MessageDeliveryState.DELIVERED)
            }
            return IncomingMessageResult.ReceiptApplied(receipt.messageId)
        }

        if (plaintext.contentType == MessageContentType.READ) {
            val read = try {
                ReadReceipt.decode(plaintext.plaintext)
            } catch (_: Exception) {
                return IncomingMessageResult.InvalidPayload
            }
            if (read.familySpaceId != familySpaceId) {
                return IncomingMessageResult.OtherFamily
            }
            val updated = repository.markOutgoingReadUpTo(
                familySpaceId = familySpaceId,
                peerDeviceKeyId = sealed.senderDeviceKeyId,
                readAtEpochMillis = read.readUpToEpochMillis,
            )
            return IncomingMessageResult.ReadApplied(updated)
        }

        if (plaintext.contentType == MessageContentType.REMOVAL) {
            val noticeText = decodeText(plaintext.plaintext)
                ?: return IncomingMessageResult.InvalidPayload
            return IncomingMessageResult.RemovalNoticeReceived(noticeText)
        }

        if (plaintext.contentType == MessageContentType.REKEY) {
            val bindingText = decodeText(plaintext.plaintext)
                ?: return IncomingMessageResult.InvalidPayload
            val binding = try {
                AgreementKeyBindingTextCodec.decode(bindingText)
            } catch (_: Exception) {
                return IncomingMessageResult.InvalidPayload
            }
            if (binding.deviceKeyId != sealed.senderDeviceKeyId) {
                return IncomingMessageResult.InvalidPayload
            }
            return IncomingMessageResult.RekeyReceived(bindingText)
        }

        val body = decodeText(plaintext.plaintext) ?: return IncomingMessageResult.InvalidPayload
        val attachment = if (body.startsWith(AttachmentCodec.PREFIX)) {
            try {
                AttachmentCodec.decode(body)
            } catch (_: IllegalArgumentException) {
                return IncomingMessageResult.InvalidPayload
            } ?: return IncomingMessageResult.InvalidPayload
        } else {
            null
        }
        val conversation = try {
            repository.ensureConversation(
                familySpaceId = familySpaceId,
                peerDeviceKeyId = sealed.senderDeviceKeyId,
                createdAtEpochMillis = sealed.sentAtEpochMillis,
            )
        } catch (_: Exception) {
            return IncomingMessageResult.InvalidPayload
        }
        val message = try {
            ChatMessage(
                id = sealed.messageId,
                conversationId = conversation.id,
                familySpaceId = familySpaceId,
                senderDeviceKeyId = sealed.senderDeviceKeyId,
                recipientDeviceKeyId = sealed.recipientDeviceKeyId,
                body = body,
                sentAtEpochMillis = sealed.sentAtEpochMillis,
                deliveryState = MessageDeliveryState.DELIVERED,
                outgoing = false,
                attachment = attachment?.attachment,
            )
        } catch (_: IllegalArgumentException) {
            return IncomingMessageResult.InvalidPayload
        }
        if (!repository.insertMessage(message)) return IncomingMessageResult.Duplicate
        return IncomingMessageResult.Stored(message)
    }

    /** Opens through the ratchet chains when they are wired, and with the static key otherwise. */
    private suspend fun openMessage(
        sealed: SealedMessage,
        peerAgreementKey: ByteArray,
        localDeviceKeyId: String,
    ): OpenedMessage {
        val currentRatchet = ratchet
        return if (currentRatchet != null) {
            currentRatchet.open(
                message = sealed,
                peerAgreementPublicKeyBytes = peerAgreementKey,
                localDeviceKeyId = localDeviceKeyId,
            )
        } else {
            cipherSuite.openContent(
                message = sealed,
                peerAgreementPublicKeyBytes = peerAgreementKey,
                localDeviceKeyId = localDeviceKeyId,
            )
        }
    }

    private fun decodeText(bytes: ByteArray): String? = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (_: Exception) {
        null
    }
}

sealed interface IncomingMessageResult {
    /** The message was authenticated, decrypted, and stored. */
    data class Stored(val message: ChatMessage) : IncomingMessageResult

    /** A sealed receipt confirmed that the peer stored one outgoing message. */
    data class ReceiptApplied(val messageId: String) : IncomingMessageResult

    /**
     * A sealed read receipt confirmed that the peer opened the conversation;
     * [updated] outgoing messages were marked READ.
     */
    data class ReadApplied(val updated: Int) : IncomingMessageResult

    /** A receipt named a message this installation does not know. */
    data object UnknownReceiptTarget : IncomingMessageResult

    /**
     * A sealed removal notice arrived.
     *
     * It is authenticated and decrypted but not applied here: the caller hands
     * the text to `RemovalNoticeAcceptanceService`, which checks the pinned
     * owner and removes the device.
     */
    data class RemovalNoticeReceived(val noticeText: String) : IncomingMessageResult

    /**
     * A rotated agreement-key binding arrived (ADR 0035).
     *
     * It is authenticated and decrypted but not applied here: the caller
     * verifies the binding against the sender's trusted signing key and
     * applies it through `AgreementKeyAcceptanceService.acceptRekey`.
     */
    data class RekeyReceived(val bindingText: String) : IncomingMessageResult

    /** This message ID is already stored; the envelope is a replay. */
    data object Duplicate : IncomingMessageResult

    /** No verified agreement key is stored for the sender device. */
    data object UnknownPeer : IncomingMessageResult

    /** The envelope is addressed to another device key. */
    data object NotAddressedToThisDevice : IncomingMessageResult

    /** The envelope belongs to another family space. */
    data object OtherFamily : IncomingMessageResult

    /** The signed send time is too old or too far in the future. */
    data object RejectedByPolicy : IncomingMessageResult

    /** The envelope, the sender binding, or the plaintext is malformed. */
    data object InvalidPayload : IncomingMessageResult

    /** The content did not authenticate under the derived conversation key. */
    data object AuthenticationFailed : IncomingMessageResult

    /** The ratchet already passed this counter, so its message key is gone. */
    data class MessageKeyDiscarded(val counter: Int) : IncomingMessageResult

    data object NoDeviceIdentity : IncomingMessageResult

    /** The local agreement key is unavailable. */
    data object KeyUnavailable : IncomingMessageResult
}
