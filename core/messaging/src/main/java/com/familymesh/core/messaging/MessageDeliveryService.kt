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
    private val now: () -> Long = { System.currentTimeMillis() },
) {
    /**
     * Re-offers the queued messages of every known conversation.
     *
     * This is what the background retry loop calls; it never sends anything
     * for a peer whose agreement key is unknown, and it never blocks on a
     * peer that is unreachable.
     */
    suspend fun flushAll(): QueuedFlushSummary {
        val conversations = try {
            repository.listConversations()
        } catch (_: Exception) {
            return QueuedFlushSummary(sent = 0, failed = 0, remaining = 0)
        }
        var sent = 0
        var failed = 0
        var remaining = 0
        for (conversation in conversations) {
            when (
                val result = flush(
                    familySpaceId = conversation.familySpaceId,
                    peerDeviceKeyId = conversation.peerDeviceKeyId,
                    nowEpochMillis = now(),
                )
            ) {
                is MessageDeliveryResult.Flushed -> {
                    sent += result.sent
                    failed += result.failed
                    remaining += result.remaining
                }
                MessageDeliveryResult.MissingPeerKey -> Unit
            }
        }
        return QueuedFlushSummary(sent = sent, failed = failed, remaining = remaining)
    }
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

/** Totals from one background retry pass. */
data class QueuedFlushSummary(
    val sent: Int,
    val failed: Int,
    val remaining: Int,
)
