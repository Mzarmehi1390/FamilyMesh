package com.familymesh.core.messaging

/**
 * Local acceptance policy for one sealed message.
 *
 * The send time is a signed statement and the local clock is only a local
 * boundary (ADR 0010). A clock error therefore causes a visible rejection; it
 * never changes membership, keys, or permissions.
 */
object MessageAcceptancePolicy {
    /** How far a signed send time may sit in the future. */
    const val MAX_FUTURE_SKEW_MILLIS = 5L * 60L * 1000L

    /** How old a signed send time may be before the message is refused. */
    const val MAX_AGE_MILLIS = 30L * 24L * 60L * 60L * 1000L

    fun isAcceptable(sentAtEpochMillis: Long, nowEpochMillis: Long): Boolean {
        if (sentAtEpochMillis < 0L || nowEpochMillis < 0L) return false
        if (sentAtEpochMillis > nowEpochMillis + MAX_FUTURE_SKEW_MILLIS) return false
        return nowEpochMillis - sentAtEpochMillis <= MAX_AGE_MILLIS
    }
}
