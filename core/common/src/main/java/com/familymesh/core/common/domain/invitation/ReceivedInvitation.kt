package com.familymesh.core.common.domain.invitation

import com.familymesh.core.common.domain.FamilyRole
import kotlinx.coroutines.flow.Flow

/**
 * One invitation this installation received and confirmed out of band.
 *
 * It records what the invitee accepted: the family, the proposed role, the
 * window, the inviting device, the inviter key fingerprint that was compared,
 * and when it was confirmed. It is not membership, it does not enroll a
 * device, and it never grants a role.
 *
 * [invitationText] is the exact signed `FMIV1.` text that was confirmed, so a
 * later invitation claim can present the invitation the applicant actually
 * accepted instead of one re-typed from memory. An empty value means the record
 * predates storing the text (schema v12) and cannot back a claim.
 */
data class ReceivedInvitation(
    val familySpaceId: String,
    val invitationId: String,
    val role: FamilyRole,
    val expiresAtEpochMillis: Long,
    val inviterDeviceKeyId: String,
    val inviterKeyFingerprint: String,
    val confirmedAtEpochMillis: Long,
    val invitationText: String = "",
) {
    init {
        require(familySpaceId.isNotBlank()) { "Family space ID must not be blank." }
        require(invitationId.isNotBlank()) { "Invitation ID must not be blank." }
        require(expiresAtEpochMillis > 0L) { "Invitation expiry must be positive." }
        require(inviterDeviceKeyId.isNotBlank()) { "Inviter device key ID must not be blank." }
        require(inviterKeyFingerprint.isNotBlank()) { "Inviter key fingerprint must not be blank." }
        require(confirmedAtEpochMillis >= 0L) { "Confirmation time must not be negative." }
    }

    /** Whether this received invitation may still be redeemed by this device. */
    fun isInsideWindow(nowEpochMillis: Long): Boolean =
        nowEpochMillis >= 0L && nowEpochMillis < expiresAtEpochMillis
}

/**
 * Persistence boundary for confirmed received invitations.
 *
 * Storing one does not enroll a device and does not create a member record. The
 * entry is what a future enrollment request refers to, and it must be
 * deletable by the user.
 */
interface ReceivedInvitationRepository {
    fun observeReceivedInvitations(): Flow<List<ReceivedInvitation>>

    suspend fun findReceivedInvitation(
        familySpaceId: String,
        invitationId: String,
    ): ReceivedInvitation?

    /** Returns false when a different record already exists for this invitation. */
    suspend fun storeConfirmedInvitation(invitation: ReceivedInvitation): Boolean

    suspend fun deleteReceivedInvitation(
        familySpaceId: String,
        invitationId: String,
    ): Boolean
}
