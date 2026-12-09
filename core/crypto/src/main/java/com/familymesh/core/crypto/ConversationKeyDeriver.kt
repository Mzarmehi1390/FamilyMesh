package com.familymesh.core.crypto

/**
 * Static pairwise content key for one family conversation.
 *
 * ADR 0015 selects a per-pairwise-device key derived from one P-256 ECDH
 * secret. It is not a group key, it is not persisted outside the message
 * store that owns it, and it is not a forward-secret ratchet yet.
 */
class ConversationKey internal constructor(contentKeyBytes: ByteArray) {
    private val key = contentKeyBytes.copyOf()

    init {
        require(key.size == ConversationKeyDeriver.CONTENT_KEY_LENGTH_BYTES) {
            "Conversation key has an unsupported length."
        }
    }

    /** Returns a copy so callers cannot mutate this key. */
    fun contentKeyBytes(): ByteArray = key.copyOf()

    override fun equals(other: Any?): Boolean =
        other is ConversationKey && key.contentEquals(other.key)

    override fun hashCode(): Int = key.contentHashCode()

    override fun toString(): String = "ConversationKey(redacted)"
}

/**
 * Derives the pairwise conversation key from an ECDH shared secret.
 *
 * The derivation is symmetric: both devices sort the two device key IDs before
 * building the HKDF info string, so a sender and a recipient that agree on the
 * same ECDH secret derive exactly the same key. The family-space ID is part of
 * the info string so a key cannot be reused across two families.
 */
class ConversationKeyDeriver {
    fun derive(
        sharedSecret: ByteArray,
        familySpaceId: String,
        localDeviceKeyId: String,
        peerDeviceKeyId: String,
    ): ConversationKey {
        require(sharedSecret.isNotEmpty()) { "Shared secret must not be empty." }
        require(familySpaceId.isNotBlank() && familySpaceId.length <= MAX_IDENTIFIER_LENGTH) {
            "Family space ID is empty or too long."
        }
        require(localDeviceKeyId.isNotBlank() && localDeviceKeyId.length <= MAX_IDENTIFIER_LENGTH) {
            "Local device key ID is empty or too long."
        }
        require(peerDeviceKeyId.isNotBlank() && peerDeviceKeyId.length <= MAX_IDENTIFIER_LENGTH) {
            "Peer device key ID is empty or too long."
        }
        require(localDeviceKeyId != peerDeviceKeyId) {
            "A conversation requires two distinct device keys."
        }

        val first = if (localDeviceKeyId < peerDeviceKeyId) localDeviceKeyId else peerDeviceKeyId
        val second = if (localDeviceKeyId < peerDeviceKeyId) peerDeviceKeyId else localDeviceKeyId
        val info = StringBuilder(INFO_LABEL)
            .append('\u0000')
            .append(familySpaceId)
            .append('\u0000')
            .append(first)
            .append('\u0000')
            .append(second)
            .toString()
            .toByteArray(Charsets.UTF_8)

        val pseudoRandomKey = HkdfSha256.extract(SALT_LABEL, sharedSecret)
        return ConversationKey(
            HkdfSha256.expand(pseudoRandomKey, info, CONTENT_KEY_LENGTH_BYTES)
        )
    }

    companion object {
        const val CONTENT_KEY_LENGTH_BYTES = 32
        const val MAX_IDENTIFIER_LENGTH = 128
        private const val INFO_LABEL = "FamilyMesh:conversation-key:v1"
        private val SALT_LABEL = "FamilyMesh:conversation-salt:v1\u0000".toByteArray(Charsets.UTF_8)
    }
}
