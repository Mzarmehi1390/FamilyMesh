package com.familymesh.core.common.domain.invitation

import com.familymesh.core.common.domain.FamilyRole

/** Lifecycle state of one family invitation. */
enum class InvitationState {
    PENDING,
    REDEEMED,
    REVOKED,
    EXPIRED,
}

/**
 * One time-limited invitation to request enrollment in exactly one family.
 *
 * An invitation is a bearer offer, not a membership record. It does not
 * authenticate a person or a device, it does not grant a role by itself, and
 * the inviter's authority must still be verified at redemption time.
 */
data class FamilyInvitation(
    val id: String,
    val familySpaceId: String,
    val role: FamilyRole,
    val createdAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
    val state: InvitationState = InvitationState.PENDING,
    val redeemedByDeviceKeyId: String? = null,
    val redeemedAtEpochMillis: Long? = null,
) {
    init {
        require(id.isNotBlank()) { "Invitation ID must not be blank." }
        require(familySpaceId.isNotBlank()) { "Family space ID must not be blank." }
        require(createdAtEpochMillis >= 0L) { "Creation time must not be negative." }
        require(expiresAtEpochMillis > createdAtEpochMillis) {
            "Invitation expiry must be after its creation."
        }
        require(
            redeemedByDeviceKeyId == null || redeemedByDeviceKeyId.isNotBlank()
        ) { "Redeeming device key ID must not be blank when present." }
        require(redeemedAtEpochMillis == null || redeemedAtEpochMillis >= 0L) {
            "Redemption time must not be negative when present."
        }
        require(
            (state == InvitationState.REDEEMED) ==
                (redeemedByDeviceKeyId != null && redeemedAtEpochMillis != null)
        ) { "Only a redeemed invitation may record a redeeming device." }
    }
}

/**
 * Pure invitation lifecycle: expiry, single use, and revocation.
 *
 * Expiry is evaluated against the caller's clock at the moment of use, so an
 * offline device does not have to run timers. A clock error can make an
 * invitation look expired; it can never make an expired invitation usable.
 */
object InvitationLifecyclePolicy {
    /** Longest accepted invitation lifetime. */
    const val MAX_LIFETIME_MILLIS = 7L * 24L * 60L * 60L * 1000L

    fun isRedeemable(
        invitation: FamilyInvitation,
        nowEpochMillis: Long,
    ): Boolean =
        nowEpochMillis >= 0L &&
            nowEpochMillis < invitation.expiresAtEpochMillis &&
            invitation.state == InvitationState.PENDING

    fun canRevoke(invitation: FamilyInvitation, nowEpochMillis: Long): Boolean =
        isRedeemable(invitation, nowEpochMillis)

    /** The state to display now, without mutating a stored row. */
    fun effectiveState(invitation: FamilyInvitation, nowEpochMillis: Long): InvitationState =
        when {
            invitation.state != InvitationState.PENDING -> invitation.state
            nowEpochMillis >= invitation.expiresAtEpochMillis -> InvitationState.EXPIRED
            else -> InvitationState.PENDING
        }

    /** Returns the redeemed invitation or throws a typed refusal. */
    fun redeem(
        invitation: FamilyInvitation,
        deviceKeyId: String,
        nowEpochMillis: Long,
    ): FamilyInvitation {
        require(deviceKeyId.isNotBlank()) { "Redeeming device key ID must not be blank." }
        return when (effectiveState(invitation, nowEpochMillis)) {
            InvitationState.REDEEMED -> throw InvitationException.AlreadyRedeemed(invitation.id)
            InvitationState.REVOKED -> throw InvitationException.Revoked(invitation.id)
            InvitationState.EXPIRED -> throw InvitationException.Expired(invitation.id)
            InvitationState.PENDING -> invitation.copy(
                state = InvitationState.REDEEMED,
                redeemedByDeviceKeyId = deviceKeyId,
                redeemedAtEpochMillis = nowEpochMillis,
            )
        }
    }

    fun revoke(
        invitation: FamilyInvitation,
        nowEpochMillis: Long,
    ): FamilyInvitation {
        if (!canRevoke(invitation, nowEpochMillis)) {
            throw InvitationException.NotRevocable(invitation.id)
        }
        return invitation.copy(state = InvitationState.REVOKED)
    }
}

/** Typed invitation refusals; none of them grants membership. */
sealed class InvitationException(
    message: String,
) : IllegalStateException(message) {

    class Expired(val invitationId: String) :
        InvitationException("Invitation $invitationId has expired")

    class Revoked(val invitationId: String) :
        InvitationException("Invitation $invitationId was revoked")

    class AlreadyRedeemed(val invitationId: String) :
        InvitationException("Invitation $invitationId was already redeemed")

    class NotRevocable(val invitationId: String) :
        InvitationException("Invitation $invitationId cannot be revoked")
}
