package com.familymesh.core.storage.family

import com.familymesh.core.common.domain.messaging.ConversationChainRepository
import com.familymesh.core.common.domain.messaging.ConversationChainState
import com.familymesh.core.common.domain.messaging.RatchetDirection

/** Room-backed store for the two ratchet chains of each conversation. */
class RoomConversationChainRepository(
    private val dao: ConversationChainDao,
) : ConversationChainRepository {

    override suspend fun findChain(
        familySpaceId: String,
        peerDeviceKeyId: String,
        direction: RatchetDirection,
    ): ConversationChainState? = dao.getChain(
        familySpaceId = familySpaceId,
        peerDeviceKeyId = peerDeviceKeyId,
        direction = direction.name,
    )?.let { entity ->
        try {
            ConversationChainState(
                familySpaceId = entity.familySpaceId,
                peerDeviceKeyId = entity.peerDeviceKeyId,
                direction = RatchetDirection.valueOf(entity.direction),
                chainKeyBase64 = entity.chainKeyBase64,
                nextCounter = entity.nextCounter,
            )
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    override suspend fun insertChain(state: ConversationChainState): Boolean =
        dao.insertChain(
            ConversationChainEntity(
                familySpaceId = state.familySpaceId,
                peerDeviceKeyId = state.peerDeviceKeyId,
                direction = state.direction.name,
                chainKeyBase64 = state.chainKeyBase64,
                nextCounter = state.nextCounter,
            )
        ) != -1L

    override suspend fun updateChain(state: ConversationChainState): Boolean =
        dao.updateChain(
            familySpaceId = state.familySpaceId,
            peerDeviceKeyId = state.peerDeviceKeyId,
            direction = state.direction.name,
            chainKeyBase64 = state.chainKeyBase64,
            nextCounter = state.nextCounter,
        ) == 1

    override suspend fun deleteChains(
        familySpaceId: String,
        peerDeviceKeyId: String,
    ): Boolean = dao.deleteChains(familySpaceId, peerDeviceKeyId) > 0

    override suspend fun deleteChainsForFamily(familySpaceId: String): Boolean =
        dao.deleteChainsForFamily(familySpaceId) > 0
}
