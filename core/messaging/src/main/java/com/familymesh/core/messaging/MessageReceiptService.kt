package com.familymesh.core.messaging

import com.familymesh.core.crypto.MessageCipherSuite
import com.familymesh.core.crypto.MessageContentType
import com.familymesh.core.crypto.MessageReceipt
import com.familymesh.core.crypto.ReadReceipt
import com.familymesh.core.crypto.SealedMessageTextCodec
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.transport.MeshSendResult
import com.familymesh.core.transport.MeshTransport
import java.util.UUID

/**
 * Sends one sealed receipt for a message that arrived and was stored.
 *
 * A receipt is sealed with the pairwise conversation key, so only the peer can
 * read it or produce one. It reports that this device stored the message; it
 * says nothing about a person reading it, and it does not acknowledge the
 * message to any other device.
 */
class MessageReceiptService(
    private val transport: MeshTransport,
    private val cipherSuite: MessageCipherSuite,
    private val deviceKeyManager: DeviceKeyManager,
    private val ratchet: ConversationRatchetService? = null,
    private val receiptIds: () -> String = { UUID.randomUUID().toString() },
) {
    suspend fun sendReceipt(
        familySpaceId: String,
        peerDeviceKeyId: String,
        peerAgreementPublicKeyBytes: ByteArray,
        messageId: String,
        receivedAtEpochMillis: Long,
    ): ReceiptSendResult {
        if (familySpaceId.isBlank() || peerDeviceKeyId.isBlank() || messageId.isBlank()) {
            return ReceiptSendResult.InvalidRequest
        }
        val identity = try {
            deviceKeyManager.getPublicIdentity()
        } catch (_: Exception) {
            null
        } ?: return ReceiptSendResult.NoDeviceIdentity

        val receipt = try {
            MessageReceipt(
                familySpaceId = familySpaceId,
                messageId = messageId,
                receivedAtEpochMillis = receivedAtEpochMillis,
            )
        } catch (_: IllegalArgumentException) {
            return ReceiptSendResult.InvalidRequest
        }

        val sealed = try {
            val currentRatchet = ratchet
            if (currentRatchet != null) {
                currentRatchet.seal(
                    familySpaceId = familySpaceId,
                    senderDeviceKeyId = identity.keyId,
                    recipientDeviceKeyId = peerDeviceKeyId,
                    peerAgreementPublicKeyBytes = peerAgreementPublicKeyBytes,
                    messageId = receiptIds(),
                    sentAtEpochMillis = receivedAtEpochMillis,
                    plaintext = receipt.encode(),
                    contentType = MessageContentType.RECEIPT,
                )
            } else {
                cipherSuite.seal(
                    familySpaceId = familySpaceId,
                    senderDeviceKeyId = identity.keyId,
                    recipientDeviceKeyId = peerDeviceKeyId,
                    peerAgreementPublicKeyBytes = peerAgreementPublicKeyBytes,
                    messageId = receiptIds(),
                    sentAtEpochMillis = receivedAtEpochMillis,
                    plaintext = receipt.encode(),
                    contentType = MessageContentType.RECEIPT,
                )
            }
        } catch (_: IllegalArgumentException) {
            return ReceiptSendResult.InvalidRequest
        } catch (_: RatchetException) {
            return ReceiptSendResult.KeyUnavailable
        } catch (_: Exception) {
            return ReceiptSendResult.KeyUnavailable
        }

        val payload = SealedMessageTextCodec.encode(sealed).toByteArray(Charsets.UTF_8)
        return when (transport.send(peerDeviceKeyId, payload)) {
            MeshSendResult.Sent -> ReceiptSendResult.Sent
            MeshSendResult.PeerUnavailable -> ReceiptSendResult.PeerUnavailable
            MeshSendResult.PayloadRejected -> ReceiptSendResult.Rejected
        }
    }

    /**
     * Sends one sealed read receipt: the peer may mark every outgoing message
     * sent at or before [readUpToEpochMillis] as READ. Like a delivery
     * receipt, it is sealed with the pairwise key and says nothing to any
     * other device.
     */
    suspend fun sendReadReceipt(
        familySpaceId: String,
        peerDeviceKeyId: String,
        peerAgreementPublicKeyBytes: ByteArray,
        readUpToEpochMillis: Long,
    ): ReceiptSendResult {
        if (familySpaceId.isBlank() || peerDeviceKeyId.isBlank()) {
            return ReceiptSendResult.InvalidRequest
        }
        val identity = try {
            deviceKeyManager.getPublicIdentity()
        } catch (_: Exception) {
            null
        } ?: return ReceiptSendResult.NoDeviceIdentity

        val read = try {
            ReadReceipt(
                familySpaceId = familySpaceId,
                readUpToEpochMillis = readUpToEpochMillis,
            )
        } catch (_: IllegalArgumentException) {
            return ReceiptSendResult.InvalidRequest
        }

        val sealed = try {
            val currentRatchet = ratchet
            if (currentRatchet != null) {
                currentRatchet.seal(
                    familySpaceId = familySpaceId,
                    senderDeviceKeyId = identity.keyId,
                    recipientDeviceKeyId = peerDeviceKeyId,
                    peerAgreementPublicKeyBytes = peerAgreementPublicKeyBytes,
                    messageId = receiptIds(),
                    sentAtEpochMillis = readUpToEpochMillis,
                    plaintext = read.encode(),
                    contentType = MessageContentType.READ,
                )
            } else {
                cipherSuite.seal(
                    familySpaceId = familySpaceId,
                    senderDeviceKeyId = identity.keyId,
                    recipientDeviceKeyId = peerDeviceKeyId,
                    peerAgreementPublicKeyBytes = peerAgreementPublicKeyBytes,
                    messageId = receiptIds(),
                    sentAtEpochMillis = readUpToEpochMillis,
                    plaintext = read.encode(),
                    contentType = MessageContentType.READ,
                )
            }
        } catch (_: IllegalArgumentException) {
            return ReceiptSendResult.InvalidRequest
        } catch (_: RatchetException) {
            return ReceiptSendResult.KeyUnavailable
        } catch (_: Exception) {
            return ReceiptSendResult.KeyUnavailable
        }

        val payload = SealedMessageTextCodec.encode(sealed).toByteArray(Charsets.UTF_8)
        return when (transport.send(peerDeviceKeyId, payload)) {
            MeshSendResult.Sent -> ReceiptSendResult.Sent
            MeshSendResult.PeerUnavailable -> ReceiptSendResult.PeerUnavailable
            MeshSendResult.PayloadRejected -> ReceiptSendResult.Rejected
        }
    }
}

sealed interface ReceiptSendResult {
    data object Sent : ReceiptSendResult

    data object PeerUnavailable : ReceiptSendResult

    data object Rejected : ReceiptSendResult

    data object InvalidRequest : ReceiptSendResult

    data object NoDeviceIdentity : ReceiptSendResult

    data object KeyUnavailable : ReceiptSendResult
}
