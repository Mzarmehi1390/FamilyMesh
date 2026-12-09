package com.familymesh.core.common.domain.invitation

import com.familymesh.core.common.domain.FamilyRole
import kotlinx.coroutines.flow.Flow

/** Outcome of one redemption attempt. */
enum class InvitationRedemptionResult {
    REDEEMED,
    ALREADY_REDEEMED,
    REVOKED,
    EXPIRED,
    NOT_FOUND,
    CONFLICT,
}

/**
 * Persistence boundary for family invitations.
 *
 * Redemption must be atomic: one invitation may be consumed by exactly one
 * device key, even when two devices redeem at the same moment. A stored
 * invitation is not membership, and redeeming one does not enroll a device.
 */
interface InvitationRepository {
    fun observeInvitations(familySpaceId: String): Flow<List<FamilyInvitation>>

    suspend fun findInvitation(invitationId: String): FamilyInvitation?

    suspend fun createInvitation(
        familySpaceId: String,
        role: FamilyRole,
        createdAtEpochMillis: Long,
        expiresAtEpochMillis: Long,
    ): FamilyInvitation

    suspend fun redeemInvitation(
        invitationId: String,
        deviceKeyId: String,
        nowEpochMillis: Long,
    ): InvitationRedemptionResult

    suspend fun revokeInvitation(
        invitationId: String,
        nowEpochMillis: Long,
    ): Boolean
}
