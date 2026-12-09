package com.familymesh.core.messaging

import com.familymesh.core.common.domain.messaging.ConversationChainRepository
import com.familymesh.core.common.domain.messaging.ConversationChainState
import com.familymesh.core.common.domain.messaging.RatchetDirection
import com.familymesh.core.crypto.MessageCipherSuite
import com.familymesh.core.crypto.MessageContentType
import com.familymesh.core.crypto.OpenedMessage
import com.familymesh.core.crypto.SealedMessage
import com.familymesh.core.crypto.SymmetricRatchet
import java.util.Base64

/**
 * Seals and opens messages through the persisted ratchet chains.
 *
 * Each conversation has a send chain and a receive chain, both seeded from the
 * pairwise conversation key, so the two devices agree without exchanging
 * anything. A used message key is replaced by the next chain state, which is
 * what makes it unrecoverable.
 *
 * If a chain state is missing or unreadable the service fails instead of
 * falling back to the static key, and a message whose counter is behind the
 * chain is refused rather than rewinding it.
 */
class ConversationRatchetService(
    private val cipherSuite: MessageCipherSuite,
    private val chains: ConversationChainRepository,
) {
    suspend fun seal(
        familySpaceId: String,
        senderDeviceKeyId: String,
        recipientDeviceKeyId: String,
        peerAgreementPublicKeyBytes: ByteArray,
        messageId: String,
        sentAtEpochMillis: Long,
        plaintext: ByteArray,
        contentType: MessageContentType = MessageContentType.MESSAGE,
    ): SealedMessage {
        val state = loadOrCreateChain(
            familySpaceId = familySpaceId,
            peerDeviceKeyId = recipientDeviceKeyId,
            direction = RatchetDirection.SEND,
            senderDeviceKeyId = senderDeviceKeyId,
            recipientDeviceKeyId = recipientDeviceKeyId,
            peerAgreementPublicKeyBytes = peerAgreementPublicKeyBytes,
        )
        val step = SymmetricRatchet.advance(
            chainKeyBytes = decodeChainKey(state),
            fromCounter = state.nextCounter,
            toCounter = state.nextCounter,
        )
        val sealed = cipherSuite.sealWithKey(
            keyBytes = step.messageKeyBytes,
            familySpaceId = familySpaceId,
            senderDeviceKeyId = senderDeviceKeyId,
            recipientDeviceKeyId = recipientDeviceKeyId,
            messageId = messageId,
            sentAtEpochMillis = sentAtEpochMillis,
            ratchetCounter = step.counter,
            plaintext = plaintext,
            contentType = contentType,
        )
        saveChain(state, step)
        return sealed
    }

    suspend fun open(
        message: SealedMessage,
        peerAgreementPublicKeyBytes: ByteArray,
        localDeviceKeyId: String,
    ): OpenedMessage {
        val state = loadOrCreateChain(
            familySpaceId = message.familySpaceId,
            peerDeviceKeyId = message.senderDeviceKeyId,
            direction = RatchetDirection.RECEIVE,
            senderDeviceKeyId = message.senderDeviceKeyId,
            recipientDeviceKeyId = localDeviceKeyId,
            peerAgreementPublicKeyBytes = peerAgreementPublicKeyBytes,
        )
        if (message.ratchetCounter < state.nextCounter) {
            throw RatchetException.MessageKeyDiscarded(message.ratchetCounter)
        }
        val step = SymmetricRatchet.advance(
            chainKeyBytes = decodeChainKey(state),
            fromCounter = state.nextCounter,
            toCounter = message.ratchetCounter,
        )
        val opened = cipherSuite.openWithKey(
            keyBytes = step.messageKeyBytes,
            message = message,
            localDeviceKeyId = localDeviceKeyId,
        )
        saveChain(state, step)
        return opened
    }

    private suspend fun loadOrCreateChain(
        familySpaceId: String,
        peerDeviceKeyId: String,
        direction: RatchetDirection,
        senderDeviceKeyId: String,
        recipientDeviceKeyId: String,
        peerAgreementPublicKeyBytes: ByteArray,
    ): ConversationChainState {
        val existing = chains.findChain(familySpaceId, peerDeviceKeyId, direction)
        if (existing != null) return existing

        val conversationKey = try {
            cipherSuite.conversationKey(
                familySpaceId = familySpaceId,
                localDeviceKeyId = senderDeviceKeyId,
                peerDeviceKeyId = recipientDeviceKeyId,
                peerAgreementPublicKeyBytes = peerAgreementPublicKeyBytes,
            )
        } catch (_: Exception) {
            throw RatchetException.StateUnavailable()
        }
        val chainKey = SymmetricRatchet.directionChainKey(
            conversationKeyBytes = conversationKey,
            senderDeviceKeyId = senderDeviceKeyId,
            recipientDeviceKeyId = recipientDeviceKeyId,
        )
        val created = ConversationChainState(
            familySpaceId = familySpaceId,
            peerDeviceKeyId = peerDeviceKeyId,
            direction = direction,
            chainKeyBase64 = Base64.getEncoder().encodeToString(chainKey),
            nextCounter = 0,
        )
        if (!chains.insertChain(created)) {
            return chains.findChain(familySpaceId, peerDeviceKeyId, direction)
                ?: throw RatchetException.StateUnavailable()
        }
        return created
    }

    private suspend fun saveChain(
        previous: ConversationChainState,
        step: com.familymesh.core.crypto.RatchetStep,
    ) {
        val updated = previous.copy(
            chainKeyBase64 = Base64.getEncoder().encodeToString(step.nextChainKeyBytes),
            nextCounter = step.nextCounter,
        )
        if (!chains.updateChain(updated)) throw RatchetException.StateUnavailable()
    }

    private fun decodeChainKey(state: ConversationChainState): ByteArray = try {
        Base64.getDecoder().decode(state.chainKeyBase64)
    } catch (_: IllegalArgumentException) {
        throw RatchetException.StateUnavailable()
    }
}

/** Typed ratchet refusals; none of them falls back to the static key. */
sealed class RatchetException(
    message: String,
) : Exception(message) {

    /** The chain state could not be loaded or written, so nothing is sent. */
    class StateUnavailable : RatchetException("Ratchet chain state is unavailable")

    /** A message with this counter was already passed; its key is gone. */
    class MessageKeyDiscarded(val counter: Int) :
        RatchetException("The message key for counter $counter was discarded")
}
