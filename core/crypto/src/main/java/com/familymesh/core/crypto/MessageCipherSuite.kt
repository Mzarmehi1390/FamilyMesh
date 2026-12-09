package com.familymesh.core.crypto

import java.security.SecureRandom

/**
 * Seals and opens pairwise end-to-end encrypted message content.
 *
 * The suite combines the local agreement key, the peer agreement key, the
 * conversation-key derivation, and the AEAD content cipher. It deliberately
 * does not decide who may talk to whom: the caller must resolve the peer from
 * a verified authenticated-device record before calling it.
 */
class MessageCipherSuite(
    private val agreementKeyManager: DeviceAgreementKeyManager,
    private val keyDeriver: ConversationKeyDeriver = ConversationKeyDeriver(),
    private val contentCipher: AesGcmContentCipher = AesGcmContentCipher(),
    private val nonceSource: () -> ByteArray = secureRandomNonceSource(),
) {
    /**
     * Derives the pairwise conversation key for one peer, so a caller can
     * seed a ratchet chain from it.
     */
    suspend fun conversationKey(
        familySpaceId: String,
        localDeviceKeyId: String,
        peerDeviceKeyId: String,
        peerAgreementPublicKeyBytes: ByteArray,
    ): ByteArray {
        val sharedSecret = agreementKeyManager.agreeWith(peerAgreementPublicKeyBytes)
        return keyDeriver.derive(
            sharedSecret = sharedSecret,
            familySpaceId = familySpaceId,
            localDeviceKeyId = localDeviceKeyId,
            peerDeviceKeyId = peerDeviceKeyId,
        ).contentKeyBytes()
    }

    /**
     * Seals one message with a caller-supplied message key, such as a ratchet
     * message key, and records the counter in the authenticated header.
     */
    suspend fun sealWithKey(
        keyBytes: ByteArray,
        familySpaceId: String,
        senderDeviceKeyId: String,
        recipientDeviceKeyId: String,
        messageId: String,
        sentAtEpochMillis: Long,
        ratchetCounter: Int,
        plaintext: ByteArray,
        contentType: MessageContentType = MessageContentType.MESSAGE,
    ): SealedMessage {
        require(plaintext.isNotEmpty() &&
            plaintext.size <= AesGcmContentCipher.MAX_PLAINTEXT_BYTES
        ) { "Plaintext is empty or too large." }
        require(keyBytes.size == AesGcmContentCipher.KEY_LENGTH_BYTES) {
            "Message key must be 256 bits."
        }
        require(ratchetCounter >= 0) { "Ratchet counter must not be negative." }

        val nonce = nonceSource()
        require(nonce.size == AesGcmContentCipher.NONCE_LENGTH_BYTES) {
            "Nonce source returned an unsupported nonce."
        }
        val associatedData = SealedMessage.buildAssociatedData(
            familySpaceId = familySpaceId,
            senderDeviceKeyId = senderDeviceKeyId,
            recipientDeviceKeyId = recipientDeviceKeyId,
            messageId = messageId,
            sentAtEpochMillis = sentAtEpochMillis,
            contentType = contentType,
            ratchetCounter = ratchetCounter,
        )
        val ciphertext = contentCipher.seal(
            key = keyBytes,
            nonce = nonce,
            plaintext = plaintext,
            associatedData = associatedData,
        )
        return SealedMessage(
            familySpaceId = familySpaceId,
            senderDeviceKeyId = senderDeviceKeyId,
            recipientDeviceKeyId = recipientDeviceKeyId,
            messageId = messageId,
            sentAtEpochMillis = sentAtEpochMillis,
            nonce = nonce,
            ciphertext = ciphertext,
            contentType = contentType,
            ratchetCounter = ratchetCounter,
        )
    }

    /** Opens one envelope sealed with a caller-supplied message key. */
    suspend fun openWithKey(
        keyBytes: ByteArray,
        message: SealedMessage,
        localDeviceKeyId: String,
    ): OpenedMessage {
        require(localDeviceKeyId.isNotBlank()) { "Local device key ID must not be blank." }
        require(message.recipientDeviceKeyId == localDeviceKeyId) {
            "The message is not addressed to this device."
        }
        require(keyBytes.size == AesGcmContentCipher.KEY_LENGTH_BYTES) {
            "Message key must be 256 bits."
        }
        val plaintext = contentCipher.open(
            key = keyBytes,
            nonce = message.nonce,
            ciphertext = message.ciphertext,
            associatedData = message.associatedData(),
        )
        return OpenedMessage(message.contentType, plaintext)
    }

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
        require(plaintext.isNotEmpty() &&
            plaintext.size <= AesGcmContentCipher.MAX_PLAINTEXT_BYTES
        ) { "Plaintext is empty or too large." }

        val sharedSecret = agreementKeyManager.agreeWith(peerAgreementPublicKeyBytes)
        val key = keyDeriver.derive(
            sharedSecret = sharedSecret,
            familySpaceId = familySpaceId,
            localDeviceKeyId = senderDeviceKeyId,
            peerDeviceKeyId = recipientDeviceKeyId,
        )
        val nonce = nonceSource()
        require(nonce.size == AesGcmContentCipher.NONCE_LENGTH_BYTES) {
            "Nonce source returned an unsupported nonce."
        }
        val associatedData = SealedMessage.buildAssociatedData(
            familySpaceId = familySpaceId,
            senderDeviceKeyId = senderDeviceKeyId,
            recipientDeviceKeyId = recipientDeviceKeyId,
            messageId = messageId,
            sentAtEpochMillis = sentAtEpochMillis,
            contentType = contentType,
        )
        val ciphertext = contentCipher.seal(
            key = key.contentKeyBytes(),
            nonce = nonce,
            plaintext = plaintext,
            associatedData = associatedData,
        )
        return SealedMessage(
            familySpaceId = familySpaceId,
            senderDeviceKeyId = senderDeviceKeyId,
            recipientDeviceKeyId = recipientDeviceKeyId,
            messageId = messageId,
            sentAtEpochMillis = sentAtEpochMillis,
            nonce = nonce,
            ciphertext = ciphertext,
            contentType = contentType,
        )
    }

    /**
     * Opens one envelope and reports what it carries.
     *
     * Throws [MessageContentException.AuthenticationFailed] when the header,
     * the ciphertext, or the conversation key does not match.
     */
    suspend fun openContent(
        message: SealedMessage,
        peerAgreementPublicKeyBytes: ByteArray,
        localDeviceKeyId: String,
    ): OpenedMessage {
        val plaintext = open(message, peerAgreementPublicKeyBytes, localDeviceKeyId)
        return OpenedMessage(message.contentType, plaintext)
    }

    /**
     * Opens one message for the current device and returns its plaintext.
     */
    suspend fun open(
        message: SealedMessage,
        peerAgreementPublicKeyBytes: ByteArray,
        localDeviceKeyId: String,
    ): ByteArray {
        require(localDeviceKeyId.isNotBlank()) { "Local device key ID must not be blank." }
        require(message.recipientDeviceKeyId == localDeviceKeyId) {
            "The message is not addressed to this device."
        }
        val sharedSecret = agreementKeyManager.agreeWith(peerAgreementPublicKeyBytes)
        val key = keyDeriver.derive(
            sharedSecret = sharedSecret,
            familySpaceId = message.familySpaceId,
            localDeviceKeyId = message.senderDeviceKeyId,
            peerDeviceKeyId = message.recipientDeviceKeyId,
        )
        return contentCipher.open(
            key = key.contentKeyBytes(),
            nonce = message.nonce,
            ciphertext = message.ciphertext,
            associatedData = message.associatedData(),
        )
    }
}

/** One opened envelope: what it carries and its plaintext. */
class OpenedMessage(
    val contentType: MessageContentType,
    plaintext: ByteArray,
) {
    private val bytes = plaintext.copyOf()

    val plaintext: ByteArray get() = bytes.copyOf()
}

private fun secureRandomNonceSource(): () -> ByteArray = {
    ByteArray(AesGcmContentCipher.NONCE_LENGTH_BYTES).also { nonce ->
        SecureRandom().nextBytes(nonce)
    }
}
