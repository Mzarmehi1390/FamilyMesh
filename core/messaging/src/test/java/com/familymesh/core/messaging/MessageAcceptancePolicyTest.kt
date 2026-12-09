package com.familymesh.core.messaging

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageAcceptancePolicyTest {

    private val now = 1_760_000_000_000L

    @Test
    fun acceptsATimeInsideTheWindow() {
        assertTrue(MessageAcceptancePolicy.isAcceptable(now, now))
        assertTrue(
            MessageAcceptancePolicy.isAcceptable(
                now - MessageAcceptancePolicy.MAX_AGE_MILLIS,
                now,
            )
        )
        assertTrue(
            MessageAcceptancePolicy.isAcceptable(
                now + MessageAcceptancePolicy.MAX_FUTURE_SKEW_MILLIS,
                now,
            )
        )
    }

    @Test
    fun rejectsATimeTooFarInTheFuture() {
        assertFalse(
            MessageAcceptancePolicy.isAcceptable(
                now + MessageAcceptancePolicy.MAX_FUTURE_SKEW_MILLIS + 1,
                now,
            )
        )
    }

    @Test
    fun rejectsATimeOlderThanTheWindow() {
        assertFalse(
            MessageAcceptancePolicy.isAcceptable(
                now - MessageAcceptancePolicy.MAX_AGE_MILLIS - 1,
                now,
            )
        )
    }

    @Test
    fun rejectsNegativeTimestamps() {
        assertFalse(MessageAcceptancePolicy.isAcceptable(-1L, now))
        assertFalse(MessageAcceptancePolicy.isAcceptable(now, -1L))
    }
}
