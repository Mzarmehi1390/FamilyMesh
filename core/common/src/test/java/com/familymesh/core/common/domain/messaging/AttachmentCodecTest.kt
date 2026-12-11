package com.familymesh.core.common.domain.messaging

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AttachmentCodecTest {

    private val content = ByteArray(2048) { index -> (index % 251).toByte() }

    @Test
    fun roundTripsKindNameAndContent() {
        val encoded = AttachmentCodec.encode(
            OutgoingAttachment(MessageAttachmentKind.IMAGE, "photo.jpg", content),
        )

        assertTrue(encoded.startsWith(AttachmentCodec.PREFIX))
        val decoded = AttachmentCodec.decode(encoded)

        assertNotNull(decoded)
        assertEquals(MessageAttachmentKind.IMAGE, decoded!!.attachment.kind)
        assertEquals("photo.jpg", decoded.attachment.fileName)
        assertEquals(content.size, decoded.attachment.byteCount)
        assertArrayEquals(content, decoded.content)
    }

    @Test
    fun keepsANameBeyondAscii() {
        val encoded = AttachmentCodec.encode(
            OutgoingAttachment(MessageAttachmentKind.FILE, "گزارش دوره.txt", content),
        )

        assertEquals("گزارش دوره.txt", AttachmentCodec.decode(encoded)!!.attachment.fileName)
    }

    @Test
    fun plainTextBodiesAreNotAttachments() {
        assertNull(AttachmentCodec.decode("سلام، شام آماده است"))
    }

    @Test
    fun anEmptyBodyIsNotAnAttachment() {
        assertNull(AttachmentCodec.decode(""))
    }

    @Test
    fun rejectsContentAboveTheLimit() {
        assertThrows(IllegalArgumentException::class.java) {
            OutgoingAttachment(
                MessageAttachmentKind.FILE,
                "big.bin",
                ByteArray(AttachmentCodec.MAX_CONTENT_BYTES + 1),
            )
        }
    }

    @Test
    fun rejectsEmptyContent() {
        assertThrows(IllegalArgumentException::class.java) {
            OutgoingAttachment(MessageAttachmentKind.FILE, "empty.bin", ByteArray(0))
        }
    }

    @Test
    fun rejectsABlankName() {
        assertThrows(IllegalArgumentException::class.java) {
            OutgoingAttachment(MessageAttachmentKind.FILE, "   ", content)
        }
    }

    @Test
    fun rejectsAnUnknownKindByte() {
        val encoded = AttachmentCodec.encode(
            OutgoingAttachment(MessageAttachmentKind.IMAGE, "photo.jpg", content),
        )
        val record = java.util.Base64.getUrlDecoder().decode(encoded.removePrefix(AttachmentCodec.PREFIX))
        record[0] = 9
        val tampered = AttachmentCodec.PREFIX +
            java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(record)

        assertThrows(IllegalArgumentException::class.java) {
            AttachmentCodec.decode(tampered)
        }
    }

    @Test
    fun rejectsACorruptPayload() {
        val encoded = AttachmentCodec.encode(
            OutgoingAttachment(MessageAttachmentKind.FILE, "file.bin", content),
        )
        val truncated = encoded.substring(0, encoded.length - 10)

        assertThrows(IllegalArgumentException::class.java) {
            AttachmentCodec.decode(truncated)
        }
    }

    @Test
    fun rejectsTrailingDataAfterTheDeclaredContent() {
        val encoded = AttachmentCodec.encode(
            OutgoingAttachment(MessageAttachmentKind.FILE, "file.bin", content),
        )
        val record = java.util.Base64.getUrlDecoder().decode(encoded.removePrefix(AttachmentCodec.PREFIX))
        val padded = AttachmentCodec.PREFIX + java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString(record + byteArrayOf(0x00))

        assertThrows(IllegalArgumentException::class.java) {
            AttachmentCodec.decode(padded)
        }
    }

    @Test
    fun rejectsANameThatIsTooLong() {
        assertThrows(IllegalArgumentException::class.java) {
            OutgoingAttachment(MessageAttachmentKind.FILE, "n".repeat(97), content)
        }
    }

    @Test
    fun theMetadataMatchesTheRecord() {
        val attachment = OutgoingAttachment(MessageAttachmentKind.IMAGE, "photo.jpg", content)

        val metadata = attachment.metadata()

        assertEquals(MessageAttachmentKind.IMAGE, metadata.kind)
        assertEquals("photo.jpg", metadata.fileName)
        assertEquals(content.size, metadata.byteCount)
    }

    @Test
    fun contentIsNotSharedWithTheCaller() {
        val bytes = content.copyOf()
        val attachment = OutgoingAttachment(MessageAttachmentKind.FILE, "file.bin", bytes)
        bytes[0] = 0x7F

        assertFalse(attachment.content[0].toInt() == 0x7F)
    }
}
