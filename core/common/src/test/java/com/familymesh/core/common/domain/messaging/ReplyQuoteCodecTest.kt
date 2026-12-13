package com.familymesh.core.common.domain.messaging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * The reply record: what one device composes, the other renders, byte for byte
 * — and a malformed record is plain text, never a refused message.
 */
class ReplyQuoteCodecTest {
    @Test
    fun encodeAndSplitRoundTripsTheQuote() {
        val reply = "سلام\nاین جواب پیام توی روزنامه است"
        val body = ReplyQuoteCodec.encode(
            ReplyQuoteCodec.Quote(senderName = "مامان‌بزرگ", excerpt = "قره‌قوروت آوردم تو یخچال"),
            reply,
        )

        val (quote, text) = ReplyQuoteCodec.split(body)!!

        assertEquals("مامان‌بزرگ", quote.senderName)
        assertEquals("قره‌قوروت آوردم تو یخچال", quote.excerpt)
        assertEquals(reply, text)
    }

    @Test
    fun newlineAndCarriageReturnCollapseToSpacesInOneLineFields() {
        val body = ReplyQuoteCodec.encode(
            ReplyQuoteCodec.Quote(senderName = "پدر\nکبیر", excerpt = "یک\r\nدو"),
            "باشه",
        )
        val (quote, _) = ReplyQuoteCodec.split(body)!!

        assertEquals("پدر کبیر", quote.senderName)
        assertEquals("یک دو", quote.excerpt)
    }

    @Test
    fun aPlainMessageIsNotAReply() {
        assertNull(ReplyQuoteCodec.split("سلام فقط"))
    }

    @Test
    fun aMalformedRecordIsPlainTextNotAnError() {
        assertNull(ReplyQuoteCodec.split(ReplyQuoteCodec.PREFIX))
        assertNull(ReplyQuoteCodec.split(ReplyQuoteCodec.PREFIX + "نام\nبدون متن"))
    }

    @Test
    fun oversizedFieldsAreRefusedOnEncode() {
        assertThrows(IllegalArgumentException::class.java) {
            ReplyQuoteCodec.encode(
                ReplyQuoteCodec.Quote(
                    senderName = "a".repeat(ReplyQuoteCodec.MAX_NAME_CHARS + 1),
                    excerpt = "کوتاه",
                ),
                "reply",
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            ReplyQuoteCodec.encode(
                ReplyQuoteCodec.Quote(senderName = "نام", excerpt = "b".repeat(ReplyQuoteCodec.MAX_EXCERPT_CHARS + 1)),
                "reply",
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            ReplyQuoteCodec.encode(ReplyQuoteCodec.Quote(senderName = "نام", excerpt = "نقل"), "  ")
        }
    }
}
