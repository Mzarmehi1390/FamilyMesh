package com.familymesh.core.identity

import com.familymesh.core.common.domain.AuthenticatedFamilyDevice
import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.EnrollmentFinalizationResult
import com.familymesh.core.common.domain.InitialOwnerTrustRepository
import com.familymesh.core.common.domain.OwnerDecisionLedgerRepository
import com.familymesh.core.common.domain.TrustedInitialOwner
import java.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

sealed interface EnrollmentFinalizationOutcome {
    data object Finalized : EnrollmentFinalizationOutcome
    data object AlreadyFinalized : EnrollmentFinalizationOutcome
    data object InvalidOrUntrusted : EnrollmentFinalizationOutcome
    data object RequestNotPending : EnrollmentFinalizationOutcome
    data object Conflict : EnrollmentFinalizationOutcome
    data object StorageUnavailable : EnrollmentFinalizationOutcome

    /** This owner device kept no record of issuing that exact decision. */
    data object OwnerDecisionNotRecorded : EnrollmentFinalizationOutcome

    /** The acceptance names a decision this owner device did not issue. */
    data object OwnerDecisionMismatch : EnrollmentFinalizationOutcome

    /** The decision answers a different invitation than the request records (ADR 0037). */
    data object InvitationBindingMismatch : EnrollmentFinalizationOutcome
}

/**
 * Owner-side finalization after checking the original request and both
 * signatures.
 *
 * ADR 0008/0029: finalization also requires the exact decision inside the
 * acceptance to equal the artifact this owner device recorded when it issued
 * it. A missing or different record fails closed, so an acceptance of a
 * decision this device never signed cannot create membership even when its
 * signatures happen to verify.
 */
class EnrollmentFinalizationService(
    private val trustRepository: InitialOwnerTrustRepository,
    private val keyManager: DeviceKeyManager,
    private val repository: EnrollmentFinalizationRepository,
    private val ledger: OwnerDecisionLedgerRepository,
) {
    suspend fun finalize(
        acceptance: SignedEnrollmentAcceptance,
        nowEpochMillis: Long,
    ): EnrollmentFinalizationOutcome {
        if (nowEpochMillis < 0L) return EnrollmentFinalizationOutcome.InvalidOrUntrusted
        try {
            val familyId = acceptance.decision.familySpaceId
            val requestId = acceptance.decision.requestId
            val signatureBase64 = Base64.getEncoder().encodeToString(acceptance.signature)
            val request = repository.findPendingRequest(familyId, requestId)
                ?: return mapResult(repository.findFinalized(
                    familyId, requestId, acceptance.applicantDeviceKeyId, signatureBase64,
                ))

            val anchor = trustRepository.observeInitialOwners().first()
                .singleOrNull { it.familySpaceId == request.familySpaceId }
                ?: return EnrollmentFinalizationOutcome.InvalidOrUntrusted
            val identity = keyManager.getPublicIdentity()
                ?: return EnrollmentFinalizationOutcome.InvalidOrUntrusted
            if (identity.keyId != anchor.ownerDeviceKeyId ||
                DeviceKeyFingerprint.fromEncodedPublicKey(identity.publicKeyBytes) != identity.keyId
            ) return EnrollmentFinalizationOutcome.InvalidOrUntrusted

            val trustedOwner = TrustedInitialOwner(
                familySpaceId = anchor.familySpaceId,
                ownerMemberId = anchor.ownerMemberId,
                ownerDeviceKeyId = anchor.ownerDeviceKeyId,
                ownerPublicKeyBase64 = Base64.getEncoder().encodeToString(identity.publicKeyBytes),
                establishedAtEpochMillis = anchor.establishedAtEpochMillis,
                pinnedAtEpochMillis = anchor.establishedAtEpochMillis,
            )
            if (!EnrollmentAcceptanceVerifier.verify(acceptance, request, trustedOwner, nowEpochMillis)) {
                return EnrollmentFinalizationOutcome.InvalidOrUntrusted
            }

            val issued = ledger.findIssuedDecision(request.familySpaceId, request.requestId)
                ?: return EnrollmentFinalizationOutcome.OwnerDecisionNotRecorded
            if (issued.decisionText != EnrollmentDecisionTextCodec.encode(acceptance.decision)) {
                return EnrollmentFinalizationOutcome.OwnerDecisionMismatch
            }
            // ADR 0037: the decision must answer exactly the invitation the
            // request records, and a request that records none must be answered
            // by a decision that names none.
            if (request.invitationId != acceptance.decision.invitationId) {
                return EnrollmentFinalizationOutcome.InvitationBindingMismatch
            }

            return mapResult(repository.finalizeEnrollment(
                AuthenticatedFamilyDevice(
                    familySpaceId = request.familySpaceId,
                    requestId = request.requestId,
                    deviceKeyId = request.deviceKeyId,
                    publicKeyBase64 = Base64.getEncoder().encodeToString(acceptance.applicantPublicKeyBytes),
                    role = request.requestedRole,
                    joinedAtEpochMillis = acceptance.acceptedAtEpochMillis,
                    acceptanceSignatureBase64 = signatureBase64,
                    displayName = request.displayName,
                )
            ))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return EnrollmentFinalizationOutcome.StorageUnavailable
        }
    }

    private fun mapResult(result: EnrollmentFinalizationResult): EnrollmentFinalizationOutcome =
        when (result) {
            EnrollmentFinalizationResult.FINALIZED -> EnrollmentFinalizationOutcome.Finalized
            EnrollmentFinalizationResult.ALREADY_FINALIZED -> EnrollmentFinalizationOutcome.AlreadyFinalized
            EnrollmentFinalizationResult.REQUEST_NOT_PENDING -> EnrollmentFinalizationOutcome.RequestNotPending
            EnrollmentFinalizationResult.CONFLICT -> EnrollmentFinalizationOutcome.Conflict
        }
}
