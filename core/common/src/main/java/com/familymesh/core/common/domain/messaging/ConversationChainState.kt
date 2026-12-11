package com.familymesh.core.common.domain.messaging

/**
 * Which chain of one conversation a row holds.
 *
 * Each direction has its own chain, so a send chain is never used to open an
 * incoming message and the two directions never share a message key.
 */
enum class RatchetDirection {
    SEND,
    RECEIVE,
}

/**
 * The persisted state of one chain: the current chain key and the counter of
 * the next message that may use it.
 *
 * The chain key is one-way, so replacing it with the next value is what makes
 * an earlier message key unrecoverable. Losing this row means the device can
 * no longer open or seal with that chain, and it must fail instead of falling
 * back to the static conversation key.
 */
data class ConversationChainState(
    val familySpaceId: String,
    val peerDeviceKeyId: String,
    val direction: RatchetDirection,
    val chainKeyBase64: String,
    val nextCounter: Int,
) {
    init {
        require(familySpaceId.isNotBlank()) { "Family space ID must not be blank." }
        require(peerDeviceKeyId.isNotBlank()) { "Peer device key ID must not be blank." }
        require(chainKeyBase64.isNotBlank()) { "Chain key must not be blank." }
        require(nextCounter >= 0) { "Chain counter must not be negative." }
    }
}

/** Persistence boundary for the two chains of each pairwise conversation. */
interface ConversationChainRepository {
    suspend fun findChain(
        familySpaceId: String,
        peerDeviceKeyId: String,
        direction: RatchetDirection,
    ): ConversationChainState?

    /** Writes the state only when no chain exists yet. */
    suspend fun insertChain(state: ConversationChainState): Boolean

    /** Replaces an existing chain state; returns false when the row is gone. */
    suspend fun updateChain(state: ConversationChainState): Boolean

    suspend fun deleteChains(familySpaceId: String, peerDeviceKeyId: String): Boolean

    /**
     * Drops both chains of every peer in one family (ADR 0035): a rotation of
     * the local agreement key invalidates every chain seeded from the old key.
     */
    suspend fun deleteChainsForFamily(familySpaceId: String): Boolean =
        throw UnsupportedOperationException("This store cannot clear a family's chains.")
}
