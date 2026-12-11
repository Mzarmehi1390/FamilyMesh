package com.familymesh.core.common.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPinPolicyTest {
    private val iterations = 2_000

    @Test
    fun aDerivedPinVerifiesAgainstItsOwnSalt() {
        val salt = AppLockPinPolicy.newSalt()
        val hash = AppLockPinPolicy.derive("123456", salt, iterations)

        assertEquals(AppLockPinPolicy.KEY_LENGTH_BITS / 8, hash.size)
        assertTrue(AppLockPinPolicy.verify("123456", salt, hash, iterations))
    }

    @Test
    fun aDifferentPinIsRefused() {
        val salt = AppLockPinPolicy.newSalt()
        val hash = AppLockPinPolicy.derive("123456", salt, iterations)

        assertFalse(AppLockPinPolicy.verify("123457", salt, hash, iterations))
    }

    @Test
    fun aShortOrNonNumericPinIsRefused() {
        assertFalse(AppLockPinPolicy.isValidPin("12345"))
        assertFalse(AppLockPinPolicy.isValidPin("1234567a"))
        assertFalse(AppLockPinPolicy.isValidPin(""))
        assertTrue(AppLockPinPolicy.isValidPin("123456789012"))
        assertFalse(AppLockPinPolicy.isValidPin("1234567890123"))

        val salt = AppLockPinPolicy.newSalt()
        val hash = AppLockPinPolicy.derive("123456", salt, iterations)
        assertFalse(AppLockPinPolicy.verify("12345", salt, hash, iterations))
    }

    @Test
    fun theSamePinUnderTwoSaltsGivesTwoHashes() {
        val first = AppLockPinPolicy.derive("123456", AppLockPinPolicy.newSalt(), iterations)
        val second = AppLockPinPolicy.derive("123456", AppLockPinPolicy.newSalt(), iterations)

        assertFalse(first.contentEquals(second))
    }

    @Test
    fun aDifferentIterationCountIsRefused() {
        val salt = AppLockPinPolicy.newSalt()
        val hash = AppLockPinPolicy.derive("123456", salt, iterations)

        assertFalse(AppLockPinPolicy.verify("123456", salt, hash, iterations + 1))
    }

    @Test
    fun aSaltOfTheWrongLengthIsRefused() {
        val salt = AppLockPinPolicy.newSalt()
        val hash = AppLockPinPolicy.derive("123456", salt, iterations)

        assertFalse(AppLockPinPolicy.verify("123456", salt.copyOf(8), hash, iterations))
        assertFalse(AppLockPinPolicy.verify("123456", salt, ByteArray(0), iterations))
    }

    @Test
    fun theDerivationIsReproducible() {
        val salt = ByteArray(AppLockPinPolicy.SALT_LENGTH) { it.toByte() }

        assertArrayEquals(
            AppLockPinPolicy.derive("000000", salt, iterations),
            AppLockPinPolicy.derive("000000", salt, iterations),
        )
    }
}
