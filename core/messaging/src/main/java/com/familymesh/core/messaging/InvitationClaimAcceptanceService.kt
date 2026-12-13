package com.familymesh.core.messaging

import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.FamilyAction
import com.familymesh.core.common.domain.FamilyAuthorizationRequest
import com.familymesh.core.common.domain.FamilyAuthorizationResult
import com.familymesh.core.common.domain.FamilyAuthorizationService
import com.familymesh.core.crypto.InvitationClaimVerifier
import com.familymesh.core.crypto.SignedInvitationClaim
import com.familymesh.core.crypto.VerifiedInvitationClaim
import kotlinx.coroutines.CancellationException

/**
 * Checks an invitation claim on the owner device.
 *
 * The claim is only accepted when it names a request this installation is
 * still reviewing, when its applicant key matches the claimed device key ID and
 * both signatures hold, when the invited role and the requested role agree,
 * when the invitation is inside its window, and when the inviter resolves as a
 * member allowed to create an invitation. The claim still does not approve the
 * request; the owner decision remains the grant.
 */
class InvitationClaimAcceptanceService(
    private val finalization: EnrollmentFinalizationRepository,
    private val authorizationService: FamilyAuthorizationService,
) {
    suspend fun verifyClaim(
        claim: SignedInvitationClaim,
        nowEpochMillis: Long,
        trustedApplicantSigningPublicKeyBytes: ByteArray? = null,
        trustedInviterSigningPublicKeyBytes: ByteArray? = null,
    ): InvitationClaimAcceptanceResult {
        val request = try {
            finalization.findPendingRequest(claim.familySpaceId, claim.requestId)
        } catch (_: Exception) {
            return InvitationClaimAcceptanceResult.Unavailable
        } ?: return InvitationClaimAcceptanceResult.RequestNotFound

        val verified = InvitationClaimVerifier.verify(
            claim = claim,
            request = request,
            nowEpochMillis = nowEpochMillis,
            trustedApplicantSigningPublicKeyBytes = trustedApplicantSigningPublicKeyBytes,
            trustedInviterSigningPublicKeyBytes = trustedInviterSigningPublicKeyBytes,
        ) ?: return InvitationClaimAcceptanceResult.InvalidClaim

        val decision = authorizationService.authorize(
            FamilyAuthorizationRequest(
                familySpaceId = claim.familySpaceId,
                actorDeviceKeyId = verified.inviterDeviceKeyId,
                action = FamilyAction.CREATE_INVITATION,
            )
        )
        return when (decision) {
            is FamilyAuthorizationResult.Authorized -> {
                // ADR 0037: the request keeps the invitation the claim named,
                // so the decision issued for it can be bound to that invitation
                // and finalization can check the two still agree.
                val recorded = try {
                    finalization.recordVerifiedInvitation(
                        familySpaceId = verified.familySpaceId,
                        requestId = verified.requestId,
                        invitationId = verified.invitationId,
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    false
                }
                if (recorded) {
                    InvitationClaimAcceptanceResult.Verified(verified)
                } else {
                    InvitationClaimAcceptanceResult.ClaimNotRecorded
                }
            }
            is FamilyAuthorizationResult.Denied -> InvitationClaimAcceptanceResult.InviterNotAuthorized
            is FamilyAuthorizationResult.ActorNotVerified ->
                InvitationClaimAcceptanceResult.InviterNotAuthorized
            is FamilyAuthorizationResult.ResolverUnavailable ->
                InvitationClaimAcceptanceResult.Unavailable
        }
    }
}

sealed interface InvitationClaimAcceptanceResult {
    /** Both signatures, the window, and the inviter's authority check out. */
    data class Verified(val claim: VerifiedInvitationClaim) : InvitationClaimAcceptanceResult

    /** No pending request with that ID is under review here. */
    data object RequestNotFound : InvitationClaimAcceptanceResult

    /** A signature, the role, the family, or the window failed. */
    data object InvalidClaim : InvitationClaimAcceptanceResult

    /** The inviter does not resolve as a member allowed to invite. */
    data object InviterNotAuthorized : InvitationClaimAcceptanceResult

    /**
     * The claim held, but the request could not keep it (ADR 0037): it is gone,
     * or it already holds another invitation. Nothing is bound.
     */
    data object ClaimNotRecorded : InvitationClaimAcceptanceResult

    /** Persistence or the resolver failed; nothing is granted. */
    data object Unavailable : InvitationClaimAcceptanceResult
}
