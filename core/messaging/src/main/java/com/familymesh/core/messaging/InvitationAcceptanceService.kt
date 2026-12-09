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
 * A device that wants to join a family has none of that family's records, so
 * the text carries the inviter's signing key. The service always checks that
 * the key matches the claimed device key ID and that the signature holds. When
 * the caller already trusts a key for that device, it must pass it in and the
 * embedded key must equal it. Otherwise the result asks for out-of-band
 * fingerprint confirmation before the invitation may be relied on.
 *
 * Acceptance proves only that some key signed this offer. It does not prove
 * current membership, does not prove authority to invite, and does not enroll
 * a device.
 */
class InvitationAcceptanceService {
    fun accept(
        text: String,
        expectedFamilySpaceId: String? = null,
        trustedInviterSigningPublicKeyBytes: ByteArray? = null,
        nowEpochMillis: Long,
    ): InvitationAcceptanceResult {
        val signed = try {
            SignedFamilyInvitationTextCodec.decode(text.trim())
        } catch (_: Exception) {
            return InvitationAcceptanceResult.InvalidText
        }

        if (!FamilyInvitationVerifier.verifySelfConsistent(signed)) {
            return InvitationAcceptanceResult.AuthenticationFailed
        }
        if (trustedInviterSigningPublicKeyBytes != null &&
            !FamilyInvitationVerifier.verify(signed, trustedInviterSigningPublicKeyBytes)
        ) {
            return InvitationAcceptanceResult.AuthenticationFailed
        }
        if (expectedFamilySpaceId != null && signed.familySpaceId != expectedFamilySpaceId) {
            return InvitationAcceptanceResult.OtherFamily
        }

        val invitation = signed.toInvitation()
        return when (InvitationLifecyclePolicy.effectiveState(invitation, nowEpochMillis)) {
            InvitationState.PENDING -> InvitationAcceptanceResult.Accepted(
                invitation = invitation,
                inviterDeviceKeyId = signed.inviterDeviceKeyId,
                inviterKeyFingerprint = signed.inviterKeyFingerprint(),
                requiresFingerprintConfirmation = trustedInviterSigningPublicKeyBytes == null,
            )
            InvitationState.EXPIRED -> InvitationAcceptanceResult.Expired
            InvitationState.REVOKED -> InvitationAcceptanceResult.Revoked
            InvitationState.REDEEMED -> InvitationAcceptanceResult.AlreadyRedeemed
        }
    }
}

sealed interface InvitationAcceptanceResult {
    /**
     * The offer is authentic, for this family, and inside its window. When
     * [requiresFingerprintConfirmation] is true the receiver still has to
     * compare [inviterKeyFingerprint] with the inviter out of band.
     */
    data class Accepted(
        val invitation: FamilyInvitation,
        val inviterDeviceKeyId: String,
        val inviterKeyFingerprint: String,
        val requiresFingerprintConfirmation: Boolean,
    ) : InvitationAcceptanceResult

    /** The text is not a bounded, canonical `FMIV1.` envelope. */
    data object InvalidText : InvitationAcceptanceResult

    /** The embedded key does not match its device key ID, or the signature fails. */
    data object AuthenticationFailed : InvitationAcceptanceResult

    /** The offer belongs to another family space. */
    data object OtherFamily : InvitationAcceptanceResult

    data object Expired : InvitationAcceptanceResult

    data object Revoked : InvitationAcceptanceResult

    data object AlreadyRedeemed : InvitationAcceptanceResult
}
