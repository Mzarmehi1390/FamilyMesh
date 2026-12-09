package com.familymesh.core.storage.family

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.common.domain.invitation.InvitationLifecyclePolicy
import com.familymesh.core.common.domain.invitation.InvitationRedemptionResult
import com.familymesh.core.common.domain.invitation.InvitationRepository
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed invitation store with atomic, single-use redemption. */
class RoomInvitationRepository(
    private val dao: InvitationDao,
) : InvitationRepository {

    override fun observeInvitations(familySpaceId: String): Flow<List<FamilyInvitation>> =
        dao.observeInvitations(familySpaceId).map { entities ->
            entities.map(FamilyInvitationEntity::toDomain)
        }

    override suspend fun findInvitation(invitationId: String): FamilyInvitation? =
        try {
            dao.getInvitation(invitationId)?.toDomain()
        } catch (_: IllegalArgumentException) {
            null
        }

    override suspend fun createInvitation(
        familySpaceId: String,
        role: FamilyRole,
        createdAtEpochMillis: Long,
        expiresAtEpochMillis: Long,
    ): FamilyInvitation {
        val invitation = FamilyInvitation(
            id = UUID.randomUUID().toString(),
            familySpaceId = familySpaceId.trim(),
            role = role,
            createdAtEpochMillis = createdAtEpochMillis,
            expiresAtEpochMillis = expiresAtEpochMillis,
        )
        require(expiresAtEpochMillis - createdAtEpochMillis <=
            InvitationLifecyclePolicy.MAX_LIFETIME_MILLIS
        ) { "Invitation lifetime is longer than the accepted seven days." }
        dao.insertInvitation(invitation.toEntity())
        return invitation
    }

    override suspend fun redeemInvitation(
        invitationId: String,
        deviceKeyId: String,
        nowEpochMillis: Long,
    ): InvitationRedemptionResult = when (
        dao.redeemInvitation(invitationId, deviceKeyId, nowEpochMillis)
    ) {
        "REDEEMED" -> InvitationRedemptionResult.REDEEMED
        "ALREADY_REDEEMED" -> InvitationRedemptionResult.ALREADY_REDEEMED
        "REVOKED" -> InvitationRedemptionResult.REVOKED
        "EXPIRED" -> InvitationRedemptionResult.EXPIRED
        "NOT_FOUND" -> InvitationRedemptionResult.NOT_FOUND
        else -> InvitationRedemptionResult.CONFLICT
    }

    override suspend fun revokeInvitation(
        invitationId: String,
        nowEpochMillis: Long,
    ): Boolean = dao.revokeInvitation(invitationId, nowEpochMillis)
}
