package com.familymesh.core.crypto

/**
 * Expected content-cipher failures. They are distinct so callers can tell an
 * authenticated decryption failure apart from an unavailable platform cipher.
 */
sealed class MessageContentException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {

    class AuthenticationFailed(cause: Throwable? = null) :
        MessageContentException("Message content failed authentication", cause)

    class CipherUnavailable(cause: Throwable? = null) :
        MessageContentException("The content cipher is unavailable", cause)
}
