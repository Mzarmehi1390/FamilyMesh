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
    suspend fun seal(
        familySpaceId: String,
        senderDeviceKeyId: String,
        recipientDeviceKeyId: String,
        peerAgreementPublicKeyBytes: ByteArray,
        messageId: String,
        sentAtEpochMillis: Long,
        plaintext: ByteArray,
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
        )
    }

    /**
     * Opens one message for the current device.
     *
     * Throws [MessageContentException.AuthenticationFailed] when the header,
     * the ciphertext, or the conversation key does not match.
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

private fun secureRandomNonceSource(): () -> ByteArray = {
    ByteArray(AesGcmContentCipher.NONCE_LENGTH_BYTES).also { nonce ->
        SecureRandom().nextBytes(nonce)
    }
}
