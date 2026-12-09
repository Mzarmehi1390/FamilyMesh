package com.familymesh.core.crypto

import java.nio.ByteBuffer

/**
 * Forward-secret message keys for one direction of one pairwise conversation.
 *
 * Each direction has its own chain, seeded from the pairwise conversation key
 * and labelled with the sender and the recipient, so both devices derive the
 * same chain for the same direction without exchanging anything. A message
 * uses `HKDF(chainKey, "message" | counter)`; the chain then moves to
 * `HKDF(chainKey, "chain" | counter)`, so a used message key is not
 * recoverable from the new chain state.
 *
 * A device may skip forward to open a message with a higher counter, but the
 * skipped message keys are discarded, so a message that arrives later with a
 * lower counter cannot be opened. That trade is recorded in ADR 0025.
 */
object SymmetricRatchet {
    const val MESSAGE_KEY_LENGTH_BYTES = 32
    const val MAX_SKIP_MESSAGES = 256

    /** Chain key for the direction `sender -> recipient` of one conversation. */
    fun directionChainKey(
        conversationKeyBytes: ByteArray,
        senderDeviceKeyId: String,
        recipientDeviceKeyId: String,
    ): ByteArray {
        require(conversationKeyBytes.size == MESSAGE_KEY_LENGTH_BYTES) {
            "Conversation key must be 256 bits."
        }
        require(senderDeviceKeyId.isNotBlank() &&
            senderDeviceKeyId.length <= MAX_IDENTIFIER_LENGTH
        ) { "Sender device key ID is empty or too long." }
        require(recipientDeviceKeyId.isNotBlank() &&
            recipientDeviceKeyId.length <= MAX_IDENTIFIER_LENGTH
        ) { "Recipient device key ID is empty or too long." }
        require(senderDeviceKeyId != recipientDeviceKeyId) {
            "A direction requires two distinct device keys."
        }
        val info = "FamilyMesh:ratchet-direction:v1\u0000" +
            senderDeviceKeyId + "\u0000" + recipientDeviceKeyId
        return HkdfSha256.expand(
            pseudoRandomKey = conversationKeyBytes,
            info = info.toByteArray(Charsets.UTF_8),
            outputLengthBytes = MESSAGE_KEY_LENGTH_BYTES,
        )
    }

    /** Key used to seal or open the message with this counter. */
    fun messageKey(chainKeyBytes: ByteArray, counter: Int): ByteArray {
        requireChainKey(chainKeyBytes)
        require(counter >= 0) { "Counter must not be negative." }
        return HkdfSha256.expand(
            pseudoRandomKey = chainKeyBytes,
            info = labelled("FamilyMesh:ratchet-message:v1\u0000", counter),
            outputLengthBytes = MESSAGE_KEY_LENGTH_BYTES,
        )
    }

    /** The chain state after the message with this counter was used. */
    fun nextChainKey(chainKeyBytes: ByteArray, counter: Int): ByteArray {
        requireChainKey(chainKeyBytes)
        require(counter >= 0) { "Counter must not be negative." }
        return HkdfSha256.expand(
            pseudoRandomKey = chainKeyBytes,
            info = labelled("FamilyMesh:ratchet-chain:v1\u0000", counter),
            outputLengthBytes = MESSAGE_KEY_LENGTH_BYTES,
        )
    }

    /**
     * Advances a chain from [fromCounter] to [toCounter] and returns the
     * message key for [toCounter] with the chain state that follows it.
     */
    fun advance(
        chainKeyBytes: ByteArray,
        fromCounter: Int,
        toCounter: Int,
    ): RatchetStep {
        requireChainKey(chainKeyBytes)
        require(fromCounter >= 0 && toCounter >= fromCounter) {
            "A chain cannot move backwards."
        }
        require(toCounter - fromCounter <= MAX_SKIP_MESSAGES) {
            "Skipping that many messages is not supported."
        }
        var key = chainKeyBytes.copyOf()
        var counter = fromCounter
        while (counter < toCounter) {
            key = nextChainKey(key, counter)
            counter += 1
        }
        return RatchetStep(
            counter = toCounter,
            messageKey = messageKey(key, toCounter),
            nextChainKey = nextChainKey(key, toCounter),
            nextCounter = toCounter + 1,
        )
    }

    private fun requireChainKey(chainKeyBytes: ByteArray) {
        require(chainKeyBytes.size == MESSAGE_KEY_LENGTH_BYTES) {
            "Chain key must be 256 bits."
        }
    }

    private fun labelled(label: String, counter: Int): ByteArray {
        val labelBytes = label.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(labelBytes.size + 4)
            .put(labelBytes)
            .putInt(counter)
            .array()
    }

    private const val MAX_IDENTIFIER_LENGTH = 128
}

/** One step of a chain: the message key, the next chain state, and its counter. */
class RatchetStep(
    val counter: Int,
    messageKey: ByteArray,
    nextChainKey: ByteArray,
    val nextCounter: Int,
) {
    private val messageKeyValue = messageKey.copyOf()
    private val nextChainKeyValue = nextChainKey.copyOf()

    val messageKeyBytes: ByteArray get() = messageKeyValue.copyOf()
    val nextChainKeyBytes: ByteArray get() = nextChainKeyValue.copyOf()
}
