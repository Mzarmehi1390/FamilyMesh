package com.familymesh.core.messaging

import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository

/**
 * Re-offers queued outgoing messages to one peer.
 *
 * A queued message is not lost work: it is stored locally and re-sealed with
 * the same message ID when the peer is reachable again. Flushing stops at the
 * first message the transport still cannot deliver, so ordering is preserved
 * and nothing is marked `SENT` without being handed to the transport.
 */
class MessageDeliveryService(
    private val repository: MessagingRepository,
    private val agreementKeys: PeerAgreementKeyRepository,
    private val sendService: MessageSendService,
) {
    suspend fun flush(
        familySpaceId: String,
        peerDeviceKeyId: String,
        nowEpochMillis: Long,
    ): MessageDeliveryResult {
        val peerAgreementKey = agreementKeys.findAgreementKey(
            familySpaceId = familySpaceId,
            deviceKeyId = peerDeviceKeyId,
        ) ?: return MessageDeliveryResult.MissingPeerKey

        val conversation = repository.ensureConversation(
            familySpaceId = familySpaceId,
            peerDeviceKeyId = peerDeviceKeyId,
            createdAtEpochMillis = nowEpochMillis,
        )
        val queued = repository.findQueuedMessages(conversation.id)
        var sent = 0
        var failed = 0

        for (message in queued) {
            val result = sendService.resend(
                familySpaceId = familySpaceId,
                peerDeviceKeyId = peerDeviceKeyId,
                peerAgreementPublicKeyBytes = peerAgreementKey,
                message = message,
            )
            when (result) {
                is OutgoingMessageResult.Sent -> sent += 1
                is OutgoingMessageResult.Failed -> failed += 1
                is OutgoingMessageResult.Queued -> break
                OutgoingMessageResult.InvalidRequest -> failed += 1
                OutgoingMessageResult.NoDeviceIdentity -> break
                OutgoingMessageResult.KeyUnavailable -> break
            }
        }

        return MessageDeliveryResult.Flushed(
            sent = sent,
            failed = failed,
            remaining = repository.findQueuedMessages(conversation.id).size,
        )
    }
}

sealed interface MessageDeliveryResult {
    /** Result of one flush attempt; delivery is still not confirmed by the peer. */
    data class Flushed(
        val sent: Int,
        val failed: Int,
        val remaining: Int,
    ) : MessageDeliveryResult

    /** The peer agreement key is not stored, so nothing can be sealed for it. */
    data object MissingPeerKey : MessageDeliveryResult
}
