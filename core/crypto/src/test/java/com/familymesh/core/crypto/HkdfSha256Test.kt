package com.familymesh.core.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class HkdfSha256Test {

    @Test
    fun extractMatchesRfc5869TestCaseOne() {
        val prk = HkdfSha256.extract(
            salt = hex("000102030405060708090a0b0c"),
            inputKeyMaterial = ByteArray(22) { 0x0b.toByte() },
        )

        assertEquals(
            "077709362c2e32df0ddc3f0dc47bba6390b6c73bb50f9c3122ec844ad7c2b3e5",
            prk.toHex(),
        )
    }

    @Test
    fun expandMatchesRfc5869TestCaseOne() {
        val prk = hex("077709362c2e32df0ddc3f0dc47bba6390b6c73bb50f9c3122ec844ad7c2b3e5")
        val okm = HkdfSha256.expand(prk, hex("f0f1f2f3f4f5f6f7f8f9"), 42)

        assertEquals(
            "3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf" +
                "34007208d5b887185865",
            okm.toHex(),
        )
    }

    @Test
    fun expandMatchesRfc5869TestCaseThreeWithZeroLengthSalt() {
        val prk = HkdfSha256.extract(
            salt = ByteArray(0),
            inputKeyMaterial = ByteArray(22) { 0x0b.toByte() },
        )
        val okm = HkdfSha256.expand(prk, ByteArray(0), 42)

        assertEquals(
            "19ef24a32c717b167f33a91d6f648bdf96596776afdb6377ac434c1c293ccb04",
            prk.toHex(),
        )
        assertEquals(
            "8da4e775a563c18f715f802a063c5a31b8a11f5c5ee1879ec3454e5f3c738d2d" +
                "9d201395faa4b61a96c8",
            okm.toHex(),
        )
    }

    @Test
    fun shorterOutputIsAPrefixOfTheLongerOutput() {
        val prk = HkdfSha256.extract(hex("000102030405060708090a0b0c"), ByteArray(22) { 0x0b.toByte() })
        val info = hex("f0f1f2f3f4f5f6f7f8f9")

        val short = HkdfSha256.expand(prk, info, 20)
        val long = HkdfSha256.expand(prk, info, 120)

        assertArrayEquals(short, long.copyOf(20))
    }

    @Test
    fun rejectsEmptyInputKeyMaterial() {
        assertThrows(IllegalArgumentException::class.java) {
            HkdfSha256.extract(ByteArray(0), ByteArray(0))
        }
    }

    @Test
    fun rejectsUnsupportedExpandInputs() {
        val prk = ByteArray(HkdfSha256.HASH_LENGTH_BYTES)

        assertThrows(IllegalArgumentException::class.java) {
            HkdfSha256.expand(ByteArray(HkdfSha256.HASH_LENGTH_BYTES - 1), ByteArray(0), 32)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HkdfSha256.expand(prk, ByteArray(0), 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HkdfSha256.expand(prk, ByteArray(0), HkdfSha256.MAX_OUTPUT_LENGTH_BYTES + 1)
        }
    }

    private fun hex(value: String): ByteArray =
        value.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private fun ByteArray.toHex(): String =
        joinToString(separator = "") { String.format("%02x", it.toInt() and 0xff) }
}
