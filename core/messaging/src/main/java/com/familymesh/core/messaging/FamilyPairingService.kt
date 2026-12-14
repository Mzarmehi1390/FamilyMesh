package com.familymesh.core.messaging

import com.familymesh.core.common.domain.DeviceEnrollmentRequest
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.crypto.PairingBundleCodec
import com.familymesh.core.crypto.SignedInvitationClaimTextCodec
import com.familymesh.core.identity.DeviceEnrollmentProofAcceptanceService
import com.familymesh.core.identity.DeviceEnrollmentProofSigner
import com.familymesh.core.identity.DeviceKeyFingerprint
import com.familymesh.core.identity.DeviceMessageSigner
import com.familymesh.core.identity.DevicePublicIdentity
import com.familymesh.core.identity.EnrollmentProofAcceptanceResult
import com.familymesh.core.identity.EnrollmentProofTextCodec
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * The pairing service: the whole membership ceremony in the fewest moves that
 * stay signed and verified.
 *
 * Applicant side — [buildJoinCode] turns a confirmed invitation into one
 * `FMJOIN1.` code that bundles the signed enrollment request and the invitation
 * claim, so the owner device scans once and reads "who wants in, and who
 * invited them" from a single artifact.
 *
 * Owner side — [receiveJoinCode] stores the request through the same
 * acceptance path the manual screen uses and verifies the claim against the
 * inviter's authority. Nothing here approves: the owner still taps accept, the
 * decision is still signed by [OwnerDecisionIssuanceService], and
 * finalization still checks every signature exactly as ADRs 0029 and 0037
 * require.
 */
class FamilyPairingService(
    private val messageSigner: DeviceMessageSigner,
    private val claimIssuance: InvitationClaimIssuanceService,
    private val proofAcceptance: DeviceEnrollmentProofAcceptanceService,
    private val claimAcceptance: InvitationClaimAcceptanceService,
    private val familySpaces: FamilySpaceRepository,
) {
    /**
     * Builds the applicant's single join code for a confirmed invitation.
     *
     * Every failure is typed, and none of them grants anything.
     */
    suspend fun buildJoinCode(
        familySpaceId: String,
        invitationId: String,
        displayName: String,
        applicantIdentity: DevicePublicIdentity,
        nowEpochMillis: Long,
    ): JoinCodeResult {
        if (nowEpochMillis < 0L) return JoinCodeResult.Unavailable
        val requestId = UUID.randomUUID().toString()
        val request = DeviceEnrollmentRequest(
            id = requestId,
            familySpaceId = familySpaceId,
            deviceKeyId = applicantIdentity.keyId,
            requestedRole = FamilyRole.MEMBER,
            createdAtEpochMillis = nowEpochMillis,
            expiresAtEpochMillis = nowEpochMillis + REQUEST_VALIDITY_MILLIS,
            displayName = displayName.trim().take(DeviceEnrollmentRequest.MAX_DISPLAY_NAME_LENGTH),
        )
        val issued = when (
            val claim = claimIssuance.issue(
                familySpaceId = familySpaceId,
                invitationId = invitationId,
                requestId = requestId,
                applicantIdentity = applicantIdentity,
                nowEpochMillis = nowEpochMillis,
            )
        ) {
            is InvitationClaimIssuanceResult.Issued -> claim
            else -> return JoinCodeResult.Refused
        }
        return try {
            val proof = DeviceEnrollmentProofSigner(messageSigner).sign(request, applicantIdentity)
            val requestText = EnrollmentProofTextCodec.encode(proof, applicantIdentity)
            val code = PairingBundleCodec.encodeApplicantBundle(
                requestText = requestText,
                claimText = issued.claimText,
            )
            JoinCodeResult.Built(
                joinCodeText = code,
                inviterKeyFingerprint = issued.confirmedInvitation.inviterKeyFingerprint,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            JoinCodeResult.Unavailable
        }
    }

    /**
     * The owner device reads one scanned join code: the request is stored for
     * review exactly as the manual screen stores it, then the claim is checked
     * against the pending request and the inviter's authority. A refusal at
     * either half refuses the whole code.
     */
    suspend fun receiveJoinCode(
        joinCodeText: String,
        nowEpochMillis: Long,
    ): ReceivedJoinCodeResult {
        val bundle = try {
            PairingBundleCodec.decodeApplicantBundle(joinCodeText)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return ReceivedJoinCodeResult.Malformed
        }
        val decoded = try {
            EnrollmentProofTextCodec.decode(bundle.requestText)
        } catch (_: Exception) {
            return ReceivedJoinCodeResult.Malformed
        }
        val claim = try {
            SignedInvitationClaimTextCodec.decode(bundle.claimText)
        } catch (_: Exception) {
            return ReceivedJoinCodeResult.Malformed
        }

        val familyKnown = try {
            familySpaces.observeFamilySpaces().first().any { it.id == decoded.proof.familySpaceId }
        } catch (_: Exception) {
            return ReceivedJoinCodeResult.Unavailable
        }
        if (!familyKnown) return ReceivedJoinCodeResult.UnknownFamily

        return when (
            proofAcceptance.accept(
                proof = decoded.proof,
                identity = decoded.identity,
                nowEpochMillis = nowEpochMillis,
            )
        ) {
            EnrollmentProofAcceptanceResult.Accepted -> Unit
            EnrollmentProofAcceptanceResult.InvalidOrExpired ->
                return ReceivedJoinCodeResult.RequestInvalid
            EnrollmentProofAcceptanceResult.ReplayDetected ->
                return ReceivedJoinCodeResult.RequestReplay
            EnrollmentProofAcceptanceResult.NonceStoreUnavailable ->
                return ReceivedJoinCodeResult.Unavailable
        }
        return when (
            val verified = claimAcceptance.verifyClaim(
                claim = claim,
                nowEpochMillis = nowEpochMillis,
            )
        ) {
            is InvitationClaimAcceptanceResult.Verified ->
                ReceivedJoinCodeResult.Ready(
                    requestId = decoded.proof.requestId,
                    familySpaceId = decoded.proof.familySpaceId,
                    displayName = decoded.proof.displayName,
                    applicantKeyFingerprint = DeviceKeyFingerprint.fromEncodedPublicKey(
                        decoded.identity.publicKeyBytes,
                    ),
                    invitationId = verified.claim.invitationId,
                )
            InvitationClaimAcceptanceResult.RequestNotFound ->
                ReceivedJoinCodeResult.RequestInvalid
            InvitationClaimAcceptanceResult.InvalidClaim ->
                ReceivedJoinCodeResult.ClaimInvalid
            InvitationClaimAcceptanceResult.InviterNotAuthorized ->
                ReceivedJoinCodeResult.InviterNotAuthorized
            InvitationClaimAcceptanceResult.ClaimNotRecorded ->
                ReceivedJoinCodeResult.ClaimNotRecorded
            InvitationClaimAcceptanceResult.Unavailable ->
                ReceivedJoinCodeResult.Unavailable
        }
    }

    companion object {
        /** The request window: short, because the ceremony happens in one sitting. */
        const val REQUEST_VALIDITY_MILLIS = 15L * 60L * 1000L
    }
}

sealed interface JoinCodeResult {
    /** The single code the applicant shows the owner. */
    data class Built(
        val joinCodeText: String,
        val inviterKeyFingerprint: String,
    ) : JoinCodeResult

    /** The confirmed invitation refused the claim; nothing was built. */
    data object Refused : JoinCodeResult

    /** Signing or persistence failed. */
    data object Unavailable : JoinCodeResult
}

/** What the owner device learned from one scanned join code. */
sealed interface ReceivedJoinCodeResult {
    /** The request is under review and its claim held; the owner can approve. */
    data class Ready(
        val requestId: String,
        val familySpaceId: String,
        val displayName: String,
        val applicantKeyFingerprint: String,
        val invitationId: String,
    ) : ReceivedJoinCodeResult

    /** The code is not a readable join code. */
    data object Malformed : ReceivedJoinCodeResult

    /** The code names a family this installation does not hold. */
    data object UnknownFamily : ReceivedJoinCodeResult

    /** The request failed its signature, window, or nonce check. */
    data object RequestInvalid : ReceivedJoinCodeResult

    /** This request code was already consumed. */
    data object RequestReplay : ReceivedJoinCodeResult

    /** The invitation claim failed its own checks. */
    data object ClaimInvalid : ReceivedJoinCodeResult

    /** The inviter does not resolve as a member allowed to invite. */
    data object InviterNotAuthorized : ReceivedJoinCodeResult

    /** The claim held but could not be bound to the request (ADR 0037). */
    data object ClaimNotRecorded : ReceivedJoinCodeResult

    /** Persistence or the resolver failed. */
    data object Unavailable : ReceivedJoinCodeResult
}
