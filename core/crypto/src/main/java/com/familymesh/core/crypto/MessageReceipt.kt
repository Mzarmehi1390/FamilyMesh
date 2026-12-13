package com.familymesh.core.crypto

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** What one sealed envelope carries. */
enum class MessageContentType {
    /** A chat message body. */
    MESSAGE,

    /** A receipt for a message that arrived and was stored. */
    RECEIPT,

    /**
     * A signed removal notice carried to one remaining device.
     *
     * Appended after the first two values because the envelope serializes the
     * ordinal, so the existing content types keep their numbers.
     */
    REMOVAL,

    /**
     * A signed agreement-key binding announcing a rotated pairwise key
     * (ADR 0035). The plaintext is a `FMAB1.` binding text; the receiving
     * device verifies it against the sender's trusted signing key and resets
     * the pair's ratchet chains. Appended last for the same ordinal reason.
     */
    REKEY,

    /**
     * A read receipt: the peer opened this conversation after a point in time
     * (ADR 0024 extension). The plaintext is a `ReadReceipt`; appended last
     * for the same ordinal reason.
     */
    READ,
}

/**
 * The plaintext of a receipt envelope: which message arrived, in which family,
 * and when it was stored here.
 *
 * A receipt is sealed like any other message, so only the peer that holds the
 * pairwise key can produce or read one. It proves that the receiving device
 * stored the message; it does not prove that a person read it.
 */
class MessageReceipt(
    val familySpaceId: String,
    val messageId: String,
    val receivedAtEpochMillis: Long,
) {
    init {
        require(familySpaceId.isNotBlank() && familySpaceId.length <= MAX_IDENTIFIER_LENGTH) {
            "Family space ID is empty or too long."
        }
        require(messageId.isNotBlank() && messageId.length <= MAX_MESSAGE_ID_LENGTH) {
            "Message ID is empty or too long."
        }
        require(receivedAtEpochMillis >= 0L) { "Receipt time must not be negative." }
    }

    fun encode(): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { data ->
            data.write(DOMAIN)
            data.writeInt(VERSION)
            data.writeTextField(familySpaceId, MAX_IDENTIFIER_LENGTH)
            data.writeTextField(messageId, MAX_MESSAGE_ID_LENGTH)
            data.writeLong(receivedAtEpochMillis)
        }
        return output.toByteArray()
    }

    companion object {
        const val MAX_IDENTIFIER_LENGTH = 128
        const val MAX_MESSAGE_ID_LENGTH = 64
        const val MAX_RECEIPT_BYTES = 256
        internal const val VERSION = 1
        internal val DOMAIN = "FamilyMesh:message-receipt:v1\u0000".toByteArray(Charsets.UTF_8)

        fun decode(bytes: ByteArray): MessageReceipt {
            require(bytes.isNotEmpty() && bytes.size <= MAX_RECEIPT_BYTES) {
                "Receipt is empty or too large."
            }
            val input = DataInputStream(ByteArrayInputStream(bytes))
            val domain = ByteArray(DOMAIN.size)
            input.readFully(domain)
            require(domain.contentEquals(DOMAIN)) { "Unexpected receipt domain." }
            require(input.readInt() == VERSION) { "Unsupported receipt version." }
            val familySpaceId = input.readTextField(MAX_IDENTIFIER_LENGTH)
            val messageId = input.readTextField(MAX_MESSAGE_ID_LENGTH)
            val receivedAt = input.readLong()
            require(input.available() == 0) { "Receipt contains trailing data." }
            return MessageReceipt(familySpaceId, messageId, receivedAt)
        }

        private fun DataInputStream.readTextField(maxBytes: Int): String {
            val length = readInt()
            require(length in 1..maxBytes) { "Invalid receipt field length." }
            val field = ByteArray(length)
            readFully(field)
            return Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(field))
                .toString()
                .also { require(it.isNotBlank()) { "Receipt field must not be blank." } }
        }
    }

    private fun DataOutputStream.writeTextField(value: String, maxBytes: Int) {
        val field = value.toByteArray(Charsets.UTF_8)
        require(field.isNotEmpty() && field.size <= maxBytes) {
            "Receipt field is empty or too large."
        }
        writeInt(field.size)
        write(field)
    }
}
