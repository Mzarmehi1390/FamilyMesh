package com.familymesh.core.crypto

import com.familymesh.core.identity.CanonicalBase64Url
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.util.Base64

/**
 * One end-to-end encrypted message addressed to exactly one peer device.
 *
 * The ciphertext is authenticated over the whole header, so changing the
 * family, the sender, the recipient, the message ID, or the send time breaks
 * decryption. The envelope is transport independent: any mesh transport
 * carries it as opaque bytes.
 */
class SealedMessage(
    val familySpaceId: String,
    val senderDeviceKeyId: String,
    val recipientDeviceKeyId: String,
    val messageId: String,
    val sentAtEpochMillis: Long,
    nonce: ByteArray,
    ciphertext: ByteArray,
    val contentType: MessageContentType = MessageContentType.MESSAGE,
    val ratchetCounter: Int = 0,
) {
    private val nonceValue = nonce.copyOf()
    private val ciphertextValue = ciphertext.copyOf()

    val nonce: ByteArray get() = nonceValue.copyOf()
    val ciphertext: ByteArray get() = ciphertextValue.copyOf()

    init {
        require(familySpaceId.isNotBlank() && familySpaceId.length <= MAX_IDENTIFIER_LENGTH) {
            "Family space ID is empty or too long."
        }
        require(senderDeviceKeyId.isNotBlank() &&
            senderDeviceKeyId.length <= MAX_IDENTIFIER_LENGTH
        ) { "Sender device key ID is empty or too long." }
        require(recipientDeviceKeyId.isNotBlank() &&
            recipientDeviceKeyId.length <= MAX_IDENTIFIER_LENGTH
        ) { "Recipient device key ID is empty or too long." }
        require(messageId.isNotBlank() && messageId.length <= MAX_MESSAGE_ID_LENGTH) {
            "Message ID is empty or too long."
        }
        require(senderDeviceKeyId != recipientDeviceKeyId) {
            "Sender and recipient devices must differ."
        }
        require(sentAtEpochMillis >= 0L) { "Send time must not be negative." }
        require(ratchetCounter >= 0) { "Ratchet counter must not be negative." }
        require(nonceValue.size == AesGcmContentCipher.NONCE_LENGTH_BYTES) {
            "Message nonce has an unsupported length."
        }
        require(ciphertextValue.size in MIN_CIPHERTEXT_BYTES..AesGcmContentCipher.MAX_CIPHERTEXT_BYTES) {
            "Message ciphertext is outside the supported range."
        }
    }

    /** Associated data that binds the ciphertext to this exact header. */
    internal fun associatedData(): ByteArray =
        buildAssociatedData(
            familySpaceId = familySpaceId,
            senderDeviceKeyId = senderDeviceKeyId,
            recipientDeviceKeyId = recipientDeviceKeyId,
            messageId = messageId,
            sentAtEpochMillis = sentAtEpochMillis,
            contentType = contentType,
            ratchetCounter = ratchetCounter,
        )

    internal fun writeHeader(output: DataOutputStream) {
        output.write(DOMAIN)
        output.writeInt(VERSION)
        output.writeInt(contentType.ordinal)
        output.writeInt(ratchetCounter)
        output.writeTextField(familySpaceId, MAX_IDENTIFIER_LENGTH)
        output.writeTextField(senderDeviceKeyId, MAX_IDENTIFIER_LENGTH)
        output.writeTextField(recipientDeviceKeyId, MAX_IDENTIFIER_LENGTH)
        output.writeTextField(messageId, MAX_MESSAGE_ID_LENGTH)
        output.writeLong(sentAtEpochMillis)
    }

    companion object {
        const val MAX_IDENTIFIER_LENGTH = 128
        const val MAX_MESSAGE_ID_LENGTH = 64
        internal const val VERSION = 1
        internal val DOMAIN = "FamilyMesh:message-envelope:v1\u0000".toByteArray(Charsets.UTF_8)
        private const val MIN_CIPHERTEXT_BYTES = AesGcmContentCipher.TAG_LENGTH_BYTES + 1

        internal fun buildAssociatedData(
            familySpaceId: String,
            senderDeviceKeyId: String,
            recipientDeviceKeyId: String,
            messageId: String,
            sentAtEpochMillis: Long,
            contentType: MessageContentType = MessageContentType.MESSAGE,
            ratchetCounter: Int = 0,
        ): ByteArray {
            val output = ByteArrayOutputStream()
            DataOutputStream(output).use { data ->
                data.write(DOMAIN)
                data.writeInt(VERSION)
                data.writeInt(contentType.ordinal)
                data.writeInt(ratchetCounter)
                data.writeTextField(familySpaceId, MAX_IDENTIFIER_LENGTH)
                data.writeTextField(senderDeviceKeyId, MAX_IDENTIFIER_LENGTH)
                data.writeTextField(recipientDeviceKeyId, MAX_IDENTIFIER_LENGTH)
                data.writeTextField(messageId, MAX_MESSAGE_ID_LENGTH)
                data.writeLong(sentAtEpochMillis)
            }
            return output.toByteArray()
        }
    }
}

/**
 * Bounded, versioned `FMM1.` text envelope for manual transfer of one sealed
 * message.
 *
 * It follows the same canonical unpadded Base64URL rules as the enrollment
 * envelopes. It is a transfer envelope, not a transport and not a trust
 * decision: the receiving device must still verify the sender device identity
 * and decrypt with the derived conversation key.
 */
object SealedMessageTextCodec {
    private const val PREFIX = "FMM1."

    /**
     * The envelope carries an attachment through one text transfer, so its
     * bounds cover a 64 KiB plaintext plus the header, not just one sentence.
     * A full envelope stays far below the transport's own transfer limit.
     */
    private const val MAX_TEXT_LENGTH = 120000
    private const val MAX_PAYLOAD_BYTES = 98304

    fun encode(message: SealedMessage): String {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            message.writeHeader(output)
            output.writeBinaryField(message.nonce, AesGcmContentCipher.NONCE_LENGTH_BYTES)
            output.writeBinaryField(message.ciphertext, AesGcmContentCipher.MAX_CIPHERTEXT_BYTES)
        }
        val payload = bytes.toByteArray()
        require(payload.size <= MAX_PAYLOAD_BYTES) { "Sealed message is too large." }
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(payload)
    }

    fun decode(text: String): SealedMessage {
        require(text.length <= MAX_TEXT_LENGTH) { "Sealed message text is too long." }
        require(text.startsWith(PREFIX)) { "Unsupported sealed message format." }
        val payloadText = text.substring(PREFIX.length)
        require(payloadText.isNotEmpty()) { "Sealed message is empty." }
        val payload = try {
            CanonicalBase64Url.decode(payloadText)
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("Sealed message is not valid Base64URL.")
        }
        require(payload.isNotEmpty() && payload.size <= MAX_PAYLOAD_BYTES) {
            "Sealed message payload is outside the supported range."
        }

        val input = DataInputStream(ByteArrayInputStream(payload))
        val domain = ByteArray(SealedMessage.DOMAIN.size)
        input.readFully(domain)
        require(domain.contentEquals(SealedMessage.DOMAIN)) { "Unexpected sealed message domain." }
        require(input.readInt() == SealedMessage.VERSION) { "Unsupported sealed message version." }
        val contentTypeOrdinal = input.readInt()
        val contentType = MessageContentType.entries.getOrNull(contentTypeOrdinal)
            ?: throw IllegalArgumentException("Unknown message content type.")
        val ratchetCounter = input.readInt()
        require(ratchetCounter >= 0) { "Invalid ratchet counter." }
        val familySpaceId = input.readTextField(SealedMessage.MAX_IDENTIFIER_LENGTH)
        val senderDeviceKeyId = input.readTextField(SealedMessage.MAX_IDENTIFIER_LENGTH)
        val recipientDeviceKeyId = input.readTextField(SealedMessage.MAX_IDENTIFIER_LENGTH)
        val messageId = input.readTextField(SealedMessage.MAX_MESSAGE_ID_LENGTH)
        val sentAtEpochMillis = input.readLong()
        val nonce = input.readBinaryField(AesGcmContentCipher.NONCE_LENGTH_BYTES)
        val ciphertext = input.readBinaryField(AesGcmContentCipher.MAX_CIPHERTEXT_BYTES)
        require(input.available() == 0) { "Sealed message contains trailing data." }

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
}

private fun DataOutputStream.writeTextField(value: String, maxBytes: Int) {
    writeBinaryField(value.toByteArray(Charsets.UTF_8), maxBytes)
}

private fun DataOutputStream.writeBinaryField(value: ByteArray, maxBytes: Int) {
    require(value.isNotEmpty() && value.size <= maxBytes) { "Binary field is empty or too large." }
    writeInt(value.size)
    write(value)
}

private fun DataInputStream.readTextField(maxBytes: Int): String {
    val bytes = readBinaryField(maxBytes)
    return Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
        .decode(ByteBuffer.wrap(bytes))
        .toString()
        .also { require(it.isNotBlank()) { "Text field must not be blank." } }
}

private fun DataInputStream.readBinaryField(maxBytes: Int): ByteArray {
    val length = readInt()
    require(length in 1..maxBytes) { "Invalid field length." }
    val bytes = ByteArray(length)
    readFully(bytes)
    return bytes
}
