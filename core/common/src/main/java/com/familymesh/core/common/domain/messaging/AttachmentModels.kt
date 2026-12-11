package com.familymesh.core.common.domain.messaging

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.util.Base64

/** What one attachment carries; it decides how a bubble renders it. */
enum class MessageAttachmentKind {
    IMAGE,
    FILE,

    /** A recorded voice note in AMR-NB inside a 3GP-style stream. */
    VOICE,
}

/** The metadata of one attachment, kept on the message row without its bytes. */
data class MessageAttachment(
    val kind: MessageAttachmentKind,
    val fileName: String,
    val byteCount: Int,
) {
    init {
        require(fileName.isNotBlank() && fileName.length <= MAX_NAME_CHARS) {
            "Attachment file name must contain 1..$MAX_NAME_CHARS characters."
        }
        require(byteCount in 1..AttachmentCodec.MAX_CONTENT_BYTES) {
            "Attachment byte count is outside the supported range."
        }
    }

    companion object {
        const val MAX_NAME_CHARS = 96
    }
}

/** One attachment a caller wants to send, with its content in memory. */
class OutgoingAttachment(
    val kind: MessageAttachmentKind,
    val fileName: String,
    content: ByteArray,
) {
    private val contentValue = content.copyOf()

    val content: ByteArray get() = contentValue.copyOf()

    init {
        require(fileName.isNotBlank() && fileName.length <= MessageAttachment.MAX_NAME_CHARS) {
            "Attachment file name must contain 1..${MessageAttachment.MAX_NAME_CHARS} characters."
        }
        require(contentValue.isNotEmpty() && contentValue.size <= AttachmentCodec.MAX_CONTENT_BYTES) {
            "Attachment content is empty or too large."
        }
    }

    /** The row metadata this attachment produces once it is stored. */
    fun metadata(): MessageAttachment = MessageAttachment(kind, fileName, contentValue.size)
}

/**
 * The `FMAK1.` text format that carries one attachment inside a message body.
 *
 * The body of a sealed message is a text string, so the attachment record
 * (kind byte, name length, name, bytes) rides through it unpadded Base64URL.
 * This double encoding is the price of keeping the sealed envelope a text
 * envelope; the content is already end-to-end encrypted before it is encoded.
 */
object AttachmentCodec {
    const val PREFIX = "FMAK1."

    /** Content bytes fit one sealed envelope with its header beside them. */
    const val MAX_CONTENT_BYTES = 48 * 1024

    fun encode(attachment: OutgoingAttachment): String {
        val nameBytes = attachment.fileName.toByteArray(Charsets.UTF_8)
        require(nameBytes.size in 1..MAX_NAME_UTF8_BYTES) {
            "Attachment file name is empty or too long."
        }
        val record = ByteArrayOutputStream()
        DataOutputStream(record).use { output ->
            output.writeByte(attachment.kind.ordinal)
            output.writeByte(nameBytes.size)
            output.write(nameBytes)
            output.writeInt(attachment.content.size)
            output.write(attachment.content)
        }
        return PREFIX + Base64.getUrlEncoder().withoutPadding()
            .encodeToString(record.toByteArray())
    }

    /**
     * Reads one attachment out of a message body.
     *
     * Returns null when the body is a plain text message; throws
     * [IllegalArgumentException] when the body claims to be an attachment but
     * is malformed, so the caller can refuse it instead of storing a fragment.
     */
    fun decode(body: String): DecodedAttachment? {
        if (!body.startsWith(PREFIX)) return null
        val payload = try {
            Base64.getUrlDecoder().decode(body.removePrefix(PREFIX))
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("Attachment body is not valid Base64URL.")
        }
        require(payload.size >= 3) { "Attachment record is truncated." }
        val kind = MessageAttachmentKind.entries.getOrNull(payload[0].toInt())
            ?: throw IllegalArgumentException("Unknown attachment kind.")
        val nameLength = payload[1].toInt() and 0xFF
        require(nameLength in 1..MAX_NAME_UTF8_BYTES) { "Invalid attachment name length." }
        require(payload.size >= 2 + nameLength + 5) { "Attachment record is truncated." }
        val fileName = String(payload, 2, nameLength, Charsets.UTF_8)
        require(fileName.isNotBlank() && fileName.length <= MessageAttachment.MAX_NAME_CHARS) {
            "Attachment file name is empty or too long."
        }
        val contentLength = ((payload[2 + nameLength].toInt() and 0xFF) shl 24) or
            ((payload[2 + nameLength + 1].toInt() and 0xFF) shl 16) or
            ((payload[2 + nameLength + 2].toInt() and 0xFF) shl 8) or
            (payload[2 + nameLength + 3].toInt() and 0xFF)
        require(contentLength in 1..MAX_CONTENT_BYTES) { "Invalid attachment content length." }
        require(payload.size == 2 + nameLength + 4 + contentLength) {
            "Attachment content does not match its declared length."
        }
        val content = payload.copyOfRange(2 + nameLength + 4, payload.size)
        return DecodedAttachment(
            attachment = MessageAttachment(kind, fileName, content.size),
            content = content,
        )
    }

    private const val MAX_NAME_UTF8_BYTES = 192
}

/** One decoded attachment: its row metadata and its raw content bytes. */
class DecodedAttachment(
    val attachment: MessageAttachment,
    content: ByteArray,
) {
    private val contentValue = content.copyOf()

    val content: ByteArray get() = contentValue.copyOf()
}
