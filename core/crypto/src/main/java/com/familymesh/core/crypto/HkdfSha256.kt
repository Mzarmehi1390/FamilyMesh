package com.familymesh.core.crypto

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * HKDF with HMAC-SHA-256 (RFC 5869), used to turn a P-256 ECDH shared secret
 * into one conversation content key.
 *
 * The primitive is fixed by ADR 0015: callers cannot select another hash or
 * another key-derivation function. This is a building block, not an
 * authentication boundary of its own.
 */
object HkdfSha256 {
    const val HASH_LENGTH_BYTES = 32
    const val MAX_OUTPUT_LENGTH_BYTES = 255 * HASH_LENGTH_BYTES

    /** RFC 5869 extract step. An empty salt is replaced with 32 zero bytes. */
    fun extract(salt: ByteArray, inputKeyMaterial: ByteArray): ByteArray {
        require(inputKeyMaterial.isNotEmpty()) { "Input key material must not be empty." }
        val effectiveSalt = if (salt.isEmpty()) ByteArray(HASH_LENGTH_BYTES) else salt
        val mac = Mac.getInstance(HMAC_ALGORITHM)
        mac.init(SecretKeySpec(effectiveSalt, HMAC_ALGORITHM))
        return mac.doFinal(inputKeyMaterial)
    }

    /** RFC 5869 expand step. The output length is bounded to 255 hash blocks. */
    fun expand(
        pseudoRandomKey: ByteArray,
        info: ByteArray,
        outputLengthBytes: Int,
    ): ByteArray {
        require(pseudoRandomKey.size >= HASH_LENGTH_BYTES) {
            "Pseudo-random key is shorter than one SHA-256 block."
        }
        require(outputLengthBytes in 1..MAX_OUTPUT_LENGTH_BYTES) {
            "HKDF output length is outside the supported range."
        }

        val output = ByteArray(outputLengthBytes)
        var previousBlock = ByteArray(0)
        var copied = 0
        var counter = 1
        while (copied < outputLengthBytes) {
            val mac = Mac.getInstance(HMAC_ALGORITHM)
            mac.init(SecretKeySpec(pseudoRandomKey, HMAC_ALGORITHM))
            mac.update(previousBlock)
            mac.update(info)
            mac.update(counter.toByte())
            previousBlock = mac.doFinal()
            val take = minOf(previousBlock.size, outputLengthBytes - copied)
            previousBlock.copyInto(output, copied, 0, take)
            copied += take
            counter += 1
        }
        return output
    }

    private const val HMAC_ALGORITHM = "HmacSHA256"
}
