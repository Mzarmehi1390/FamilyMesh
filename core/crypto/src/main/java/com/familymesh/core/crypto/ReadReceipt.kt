package com.familymesh.core.crypto

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/**
 * The plaintext of a read-receipt envelope: the peer reports that it opened
 * this conversation after [readUpToEpochMillis], so every outgoing message
 * this device sent at or before that time may be marked READ (ADR 0024
 * extension).
 *
 * It is sealed like any other message, so only the peer that holds the
 * pairwise key can produce or read one. One receipt covers the conversation:
 * opening a chat again later simply sends another one with a later mark.
 */
class ReadReceipt(
    val familySpaceId: String,
    val readUpToEpochMillis: Long,
) {
    init {
        require(familySpaceId.isNotBlank() && familySpaceId.length <= MAX_IDENTIFIER_LENGTH) {
            "Family space ID is empty or too long."
        }
        require(readUpToEpochMillis >= 0L) { "Read time must not be negative." }
    }

    fun encode(): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { data ->
            data.write(DOMAIN)
            data.writeInt(VERSION)
            data.writeTextField(familySpaceId, MAX_IDENTIFIER_LENGTH)
            data.writeLong(readUpToEpochMillis)
        }
        return output.toByteArray()
    }

    companion object {
        const val MAX_IDENTIFIER_LENGTH = 128
        const val MAX_READ_BYTES = 192
        internal const val VERSION = 1
        internal val DOMAIN = "FamilyMesh:read-receipt:v1\u0000".toByteArray(Charsets.UTF_8)

        fun decode(bytes: ByteArray): ReadReceipt {
            require(bytes.isNotEmpty() && bytes.size <= MAX_READ_BYTES) {
                "Read receipt is empty or too large."
            }
            val input = DataInputStream(ByteArrayInputStream(bytes))
            val domain = ByteArray(DOMAIN.size)
            input.readFully(domain)
            require(domain.contentEquals(DOMAIN)) { "Unexpected read-receipt domain." }
            require(input.readInt() == VERSION) { "Unsupported read-receipt version." }
            val familySpaceId = input.readTextField(MAX_IDENTIFIER_LENGTH)
            val readUpTo = input.readLong()
            require(input.available() == 0) { "Read receipt contains trailing data." }
            return ReadReceipt(familySpaceId, readUpTo)
        }

        private fun DataInputStream.readTextField(maxBytes: Int): String {
            val length = readInt()
            require(length in 1..maxBytes) { "Invalid read-receipt field length." }
            val field = ByteArray(length)
            readFully(field)
            return Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(field))
                .toString()
                .also { require(it.isNotBlank()) { "Read-receipt field must not be blank." } }
        }
    }

    private fun DataOutputStream.writeTextField(value: String, maxBytes: Int) {
        val field = value.toByteArray(Charsets.UTF_8)
        require(field.isNotEmpty() && field.size <= maxBytes) {
            "Read-receipt field is empty or too large."
        }
        writeInt(field.size)
        write(field)
    }
}
