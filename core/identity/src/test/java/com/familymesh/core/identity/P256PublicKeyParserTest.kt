package com.familymesh.core.identity

import java.security.KeyPairGenerator
import java.security.spec.ECGenParameterSpec
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class P256PublicKeyParserTest {
    @Test
    fun acceptsP256PublicKey() {
        val pair = keyPair("secp256r1")
        assertNotNull(P256PublicKeyParser.decode(pair.public.encoded))
    }

    @Test
    fun rejectsP384PublicKey() {
        val pair = keyPair("secp384r1")
        assertNull(P256PublicKeyParser.decode(pair.public.encoded))
    }

    @Test
    fun rejectsP521PublicKey() {
        val pair = keyPair("secp521r1")
        assertNull(P256PublicKeyParser.decode(pair.public.encoded))
    }

    @Test
    fun rejectsEmptyBytes() {
        assertNull(P256PublicKeyParser.decode(byteArrayOf()))
    }

    @Test
    fun rejectsMalformedShortBytes() {
        assertNull(P256PublicKeyParser.decode(byteArrayOf(0x30, 0x00)))
    }

    @Test
    fun rejectsTruncatedP256Spki() {
        val pair = keyPair("secp256r1")
        val encoded = pair.public.encoded
        if (encoded.size > 10) {
            assertNull(P256PublicKeyParser.decode(encoded.copyOf(encoded.size / 2)))
            assertNull(P256PublicKeyParser.decode(encoded.copyOf(encoded.size - 1)))
            assertNull(P256PublicKeyParser.decode(encoded.copyOf(encoded.size - 5)))
        }
    }

    @Test
    fun rejectsNullLikeOrRandomBytes() {
        assertNull(P256PublicKeyParser.decode(ByteArray(64) { it.toByte() }))
        assertNull(P256PublicKeyParser.decode(ByteArray(91) { (it * 3).toByte() }))
    }

    @Test
    fun rejectsNonEcAlgorithmIdentifier() {
        // Minimal invalid DER that is not an EC key
        assertNull(P256PublicKeyParser.decode(byteArrayOf(0x30, 0x0d, 0x06, 0x09, 0x2a, 0x86.toByte(), 0x48, 0x86.toByte(), 0xf7.toByte(), 0x0d, 0x01, 0x01, 0x01, 0x05, 0x00)))
    }

    @Test
    fun rejectsExtraTrailingBytesAfterValidSpki() {
        val pair = keyPair("secp256r1")
        val encoded = pair.public.encoded
        val withTrailing = encoded + byteArrayOf(0x00)
        assertNull(P256PublicKeyParser.decode(withTrailing))
    }

    @Test
    fun rejectsSingleByte() {
        assertNull(P256PublicKeyParser.decode(byteArrayOf(0x30)))
    }

    @Test
    fun rejectsFlippedInternalByteInValidSpki() {
        val pair = keyPair("secp256r1")
        val encoded = pair.public.encoded.copyOf()
        if (encoded.size > 20) {
            encoded[20] = (encoded[20].toInt() xor 0x01).toByte()
            assertNull(P256PublicKeyParser.decode(encoded))
        }
    }

    @Test
    fun rejectsValidSpkiWithLeadingZeroByte() {
        val pair = keyPair("secp256r1")
        val encoded = pair.public.encoded
        val withLeading = byteArrayOf(0x00) + encoded
        assertNull(P256PublicKeyParser.decode(withLeading))
    }

    @Test
    fun rejectsValidSpkiWithInternalZeroInserted() {
        val pair = keyPair("secp256r1")
        val encoded = pair.public.encoded
        if (encoded.size > 10) {
            val mutated = encoded.copyOfRange(0, 10) + byteArrayOf(0x00) + encoded.copyOfRange(10, encoded.size)
            assertNull(P256PublicKeyParser.decode(mutated))
        }
    }

    private fun keyPair(curve: String) = KeyPairGenerator.getInstance("EC").run {
        initialize(ECGenParameterSpec(curve))
        generateKeyPair()
    }
}
