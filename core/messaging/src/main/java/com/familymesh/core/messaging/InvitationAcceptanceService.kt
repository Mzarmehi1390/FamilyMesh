package com.familymesh.core.messaging

import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.common.domain.invitation.InvitationLifecyclePolicy
import com.familymesh.core.common.domain.invitation.InvitationState
import com.familymesh.core.crypto.FamilyInvitationVerifier
import com.familymesh.core.crypto.SignedFamilyInvitationTextCodec

/**
 * Verifies a received `FMIV1.` invitation text before anything is shown or
 * stored.
 *
 * The caller must supply the inviter's signing public key from a record it
 * already trusts. Acceptance proves only that the inviting device signed this
 * offer for this family inside this window. It does not prove current
 * membership, does not prove authority to invite, and does not enroll a
 * device.
 */
class InvitationAcceptanceService {
    fun accept(
        text: String,
        expectedFamilySpaceId: String,
        inviterSigningPublicKeyBytes: ByteArray,
        nowEpochMillis: Long,
    ): InvitationAcceptanceResult {
        val signed = try {
            SignedFamilyInvitationTextCodec.decode(text.trim())
        } catch (_: IllegalArgumentException) {
            return InvitationAcceptanceResult.InvalidText
        } catch (_: Exception) {
            return InvitationAcceptanceResult.InvalidText
        }

        if (!FamilyInvitationVerifier.verify(signed, inviterSigningPublicKeyBytes)) {
            return InvitationAcceptanceResult.AuthenticationFailed
        }
        if (signed.familySpaceId != expectedFamilySpaceId) {
            return InvitationAcceptanceResult.OtherFamily
        }

        val invitation = signed.toInvitation()
        return when (InvitationLifecyclePolicy.effectiveState(invitation, nowEpochMillis)) {
            InvitationState.PENDING -> InvitationAcceptanceResult.Accepted(invitation)
            InvitationState.EXPIRED -> InvitationAcceptanceResult.Expired
            InvitationState.REVOKED -> InvitationAcceptanceResult.Revoked
            InvitationState.REDEEMED -> InvitationAcceptanceResult.AlreadyRedeemed
        }
    }
}

sealed interface InvitationAcceptanceResult {
    /** The offer is authentic, for this family, and inside its window. */
    data class Accepted(val invitation: FamilyInvitation) : InvitationAcceptanceResult

    /** The text is not a bounded, canonical `FMIV1.` envelope. */
    data object InvalidText : InvitationAcceptanceResult

    /** The signature does not verify against the inviter's trusted key. */
    data object AuthenticationFailed : InvitationAcceptanceResult

    /** The offer belongs to another family space. */
    data object OtherFamily : InvitationAcceptanceResult

    data object Expired : InvitationAcceptanceResult

    data object Revoked : InvitationAcceptanceResult

    data object AlreadyRedeemed : InvitationAcceptanceResult
}
