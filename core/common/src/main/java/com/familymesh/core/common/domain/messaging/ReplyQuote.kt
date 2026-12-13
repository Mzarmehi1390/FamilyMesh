package com.familymesh.core.common.domain.messaging

/**
 * The `FMR1.` text format that carries a reply's quote at the top of a message
 * body.
 *
 * A reply rides as plain text — record, then the reply — so the sealed
 * envelope, the message row, and search need no change at all. The quoted
 * sender name is unverified display text, shown with the message and never
 * trusted by itself (ADR 0032); a malformed record is not an error, it simply
 * renders as the plain text it is.
 */
object ReplyQuoteCodec {
    const val PREFIX = "FMR1.\n"

    const val MAX_NAME_CHARS = 96
    const val MAX_EXCERPT_CHARS = 160

    /**
     * The composed body stays inside the send service's plain-text bound; a
     * quote adds at most name and excerpt, so the reply text the user types
     * keeps most of the room.
     */
    const val MAX_TOTAL_BODY_CHARS = 2000

    /** The quoted message's sender as shown to the replying device, and an excerpt. */
    data class Quote(val senderName: String, val excerpt: String)

    fun encode(quote: Quote, reply: String): String {
        val name = singleLine(quote.senderName, MAX_NAME_CHARS, "sender name")
        val excerpt = singleLine(quote.excerpt, MAX_EXCERPT_CHARS, "excerpt")
        require(reply.isNotBlank()) { "Reply text must not be blank." }
        return PREFIX + name + "\n" + excerpt + "\n\n" + reply
    }

    /**
     * Splits a body into its quote and reply text, or null when the body is
     * not a reply — which is also how a malformed record reads: as plain text.
     */
    fun split(body: String): Pair<Quote, String>? {
        if (!body.startsWith(PREFIX)) return null
        val rest = body.removePrefix(PREFIX)
        val firstBreak = rest.indexOf('\n')
        if (firstBreak <= 0) return null
        val name = rest.take(firstBreak)
        if (name.isBlank() || name.length > MAX_NAME_CHARS) return null
        val afterName = rest.removePrefix(name + "\n")
        val secondBreak = afterName.indexOf('\n')
        if (secondBreak < 0) return null
        val excerpt = afterName.take(secondBreak)
        if (excerpt.length > MAX_EXCERPT_CHARS) return null
        val reply = afterName.removePrefix(excerpt + "\n\n")
        if (reply.isBlank()) return null
        return Quote(name, excerpt) to reply
    }

    private fun singleLine(value: String, max: Int, field: String): String =
        value.replace("\r", " ").replace("\n", " ").trim().also { cleaned ->
            require(cleaned.isNotBlank() && cleaned.length <= max) {
                "Reply quote $field is empty or too long."
            }
        }
}
