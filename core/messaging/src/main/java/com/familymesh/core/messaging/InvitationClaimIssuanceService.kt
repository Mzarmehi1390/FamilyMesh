package com.familymesh.core.messaging

import com.familymesh.core.common.domain.invitation.ReceivedInvitation
import com.familymesh.core.common.domain.invitation.ReceivedInvitationRepository
import com.familymesh.core.crypto.FamilyInvitationVerifier
import com.familymesh.core.crypto.InvitationClaimSigner
import com.familymesh.core.crypto.SignedFamilyInvitation
import com.familymesh.core.crypto.SignedFamilyInvitationTextCodec
import com.familymesh.core.crypto.SignedInvitationClaim
import com.familymesh.core.crypto.SignedInvitationClaimTextCodec
import com.familymesh.core.identity.DevicePublicIdentity

/**
 * Issues the applicant half of the invitation ceremony: an `FMRC1.` claim that
 * says "this enrollment request of mine was invited".
 *
 * The applicant may only claim an invitation it already confirmed out of band:
 * the claim is built from the text stored with that confirmation, so a claim
 * can never carry an invitation this device did not accept. The stored text also
 * matches the stored record field by field, so a tampered or replaced text
 * cannot be claimed.
 *
 * Issuing a claim grants nothing. The owner still checks the claim, the
 * inviter's authority and the pending request, and the owner decision remains
 * the only grant.
 */
class InvitationClaimIssuanceService(
    private val receivedInvitations: ReceivedInvitationRepository,
    private val claimSigner: InvitationClaimSigner,
) {
    suspend fun issue(
        familySpaceId: String,
        invitationId: String,
        requestId: String,
        applicantIdentity: DevicePublicIdentity,
        nowEpochMillis: Long,
    ): InvitationClaimIssuanceResult {
        val normalizedRequestId = requestId.trim()
        if (normalizedRequestId.isEmpty() ||
            normalizedRequestId.length > SignedInvitationClaim.MAX_IDENTIFIER_LENGTH
        ) {
            return InvitationClaimIssuanceResult.RequestNotSpecified
        }

        val confirmed = try {
            receivedInvitations.findReceivedInvitation(
                familySpaceId = familySpaceId,
                invitationId = invitationId,
            )
        } catch (_: Exception) {
            return InvitationClaimIssuanceResult.Unavailable
        } ?: return InvitationClaimIssuanceResult.InvitationNotConfirmed

        if (confirmed.invitationText.isBlank()) {
            return InvitationClaimIssuanceResult.InvitationTextMissing
        }

        val invitation = try {
            SignedFamilyInvitationTextCodec.decode(confirmed.invitationText)
        } catch (_: Exception) {
            return InvitationClaimIssuanceResult.MalformedInvitation
        }
        if (!FamilyInvitationVerifier.verifySelfConsistent(invitation)) {
            return InvitationClaimIssuanceResult.MalformedInvitation
        }
        if (!agreesWith(confirmed, invitation)) {
            return InvitationClaimIssuanceResult.ConfirmedInvitationMismatch
        }
        if (nowEpochMillis < 0L ||
            !confirmed.isInsideWindow(nowEpochMillis) ||
            nowEpochMillis >= invitation.expiresAtEpochMillis
        ) {
            return InvitationClaimIssuanceResult.InvitationExpired
        }

        return try {
            val claim = claimSigner.sign(
                familySpaceId = invitation.familySpaceId,
                requestId = normalizedRequestId,
                applicantIdentity = applicantIdentity,
                invitation = invitation,
            )
            InvitationClaimIssuanceResult.Issued(
                claim = claim,
                claimText = SignedInvitationClaimTextCodec.encode(claim),
                confirmedInvitation = confirmed,
            )
        } catch (_: Exception) {
            InvitationClaimIssuanceResult.Unavailable
        }
    }

    private fun agreesWith(
        confirmed: ReceivedInvitation,
        invitation: SignedFamilyInvitation,
    ): Boolean = confirmed.familySpaceId == invitation.familySpaceId &&
        confirmed.invitationId == invitation.invitationId &&
        confirmed.role == invitation.role &&
        confirmed.expiresAtEpochMillis == invitation.expiresAtEpochMillis &&
        confirmed.inviterDeviceKeyId == invitation.inviterDeviceKeyId &&
        fingerprintsMatch(confirmed.inviterKeyFingerprint, invitation.inviterKeyFingerprint())

    private fun normalize(fingerprint: String): String =
        fingerprint.filter { it.isLetterOrDigit() }.lowercase()

    /** Constant-time compare, so a tampered fingerprint reveals nothing. */
    private fun fingerprintsMatch(left: String, right: String): Boolean =
        java.security.MessageDigest.isEqual(
            normalize(left).toByteArray(Charsets.UTF_8),
            normalize(right).toByteArray(Charsets.UTF_8),
        )
}

sealed interface InvitationClaimIssuanceResult {
    /** The signed claim text to hand to the owner device. */
    data class Issued(
        val claim: SignedInvitationClaim,
        val claimText: String,
        val confirmedInvitation: ReceivedInvitation,
    ) : InvitationClaimIssuanceResult

    /** No request ID was given, so the claim cannot name a request. */
    data object RequestNotSpecified : InvitationClaimIssuanceResult

    /** This device never confirmed an invitation with that ID. */
    data object InvitationNotConfirmed : InvitationClaimIssuanceResult

    /** The confirmed record predates storing the text, so it cannot back a claim. */
    data object InvitationTextMissing : InvitationClaimIssuanceResult

    /** The stored text is not a self-consistent signed invitation. */
    data object MalformedInvitation : InvitationClaimIssuanceResult

    /** A record exists but describes a different invitation. */
    data object ConfirmedInvitationMismatch : InvitationClaimIssuanceResult

    /** The invitation is outside its window now. */
    data object InvitationExpired : InvitationClaimIssuanceResult

    /** Persistence or signing failed; nothing was issued. */
    data object Unavailable : InvitationClaimIssuanceResult
}
