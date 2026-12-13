package com.familymesh.core.identity

import com.familymesh.core.common.domain.OwnerDecisionLedgerRepository
import com.familymesh.core.common.domain.OwnerDecisionRecordResult
import com.familymesh.core.common.domain.OwnerIssuedDecision
import com.familymesh.core.common.domain.PendingEnrollmentRequest

/**
 * Issues one owner decision and records the exact artifact this device signed.
 *
 * ADR 0008: the owner device keeps the exact `FMOD1` text, because the
 * applicant's acceptance binds that text. Issuing therefore has three
 * outcomes: the artifact is signed and recorded now, an artifact for this
 * request is already recorded and is returned instead of signing a second,
 * different statement, or nothing can be issued here.
 *
 * The signer already refuses to sign on a device that is not the locally
 * trusted initial owner and for a request outside its decision window; those
 * refusals are reported here as typed results rather than as exceptions.
 * Recording a decision is not membership: the applicant still accepts it and
 * the owner still finalizes it.
 */
class OwnerDecisionIssuanceService(
    private val signer: EnrollmentDecisionSigner,
    private val ledger: OwnerDecisionLedgerRepository,
) {
    suspend fun issue(
        request: PendingEnrollmentRequest,
        outcome: EnrollmentDecisionOutcome,
        decidedAtEpochMillis: Long,
        recordedAtEpochMillis: Long = decidedAtEpochMillis,
    ): OwnerDecisionIssuanceResult {
        if (decidedAtEpochMillis < 0L || recordedAtEpochMillis < decidedAtEpochMillis) {
            return OwnerDecisionIssuanceResult.InvalidRequest
        }

        val existing = try {
            ledger.findIssuedDecision(request.familySpaceId, request.requestId)
        } catch (_: Exception) {
            return OwnerDecisionIssuanceResult.Unavailable
        }
        if (existing != null) {
            return OwnerDecisionIssuanceResult.AlreadyIssued(
                decisionText = existing.decisionText,
                approved = existing.approved,
            )
        }

        val signed = try {
            signer.sign(request, outcome, decidedAtEpochMillis)
        } catch (_: IllegalArgumentException) {
            return OwnerDecisionIssuanceResult.RequestNotDecidable
        } catch (_: IllegalStateException) {
            return OwnerDecisionIssuanceResult.NoLocalOwner
        } catch (_: Exception) {
            return OwnerDecisionIssuanceResult.Unavailable
        }
        val decisionText = EnrollmentDecisionTextCodec.encode(signed)

        val recorded = try {
            ledger.recordIssuedDecision(
                OwnerIssuedDecision(
                    familySpaceId = signed.familySpaceId,
                    requestId = signed.requestId,
                    applicantDeviceKeyId = signed.applicantDeviceKeyId,
                    ownerDeviceKeyId = signed.ownerDeviceKeyId,
                    outcome = signed.outcome.name,
                    decidedAtEpochMillis = signed.decidedAtEpochMillis,
                    decisionText = decisionText,
                    recordedAtEpochMillis = recordedAtEpochMillis,
                    invitationId = signed.invitationId,
                )
            )
        } catch (_: Exception) {
            return OwnerDecisionIssuanceResult.Unavailable
        }

        return when (recorded) {
            OwnerDecisionRecordResult.RECORDED -> OwnerDecisionIssuanceResult.Issued(
                decisionText = decisionText,
                approved = outcome == EnrollmentDecisionOutcome.APPROVED,
            )
            OwnerDecisionRecordResult.ALREADY_RECORDED -> OwnerDecisionIssuanceResult.AlreadyIssued(
                decisionText = try {
                    ledger.findIssuedDecision(request.familySpaceId, request.requestId)
                        ?.decisionText
                } catch (_: Exception) {
                    null
                } ?: decisionText,
                approved = outcome == EnrollmentDecisionOutcome.APPROVED,
            )
            OwnerDecisionRecordResult.CONFLICT -> {
                val stored = try {
                    ledger.findIssuedDecision(request.familySpaceId, request.requestId)
                } catch (_: Exception) {
                    null
                }
                if (stored == null) {
                    OwnerDecisionIssuanceResult.Unavailable
                } else {
                    OwnerDecisionIssuanceResult.AlreadyIssued(
                        decisionText = stored.decisionText,
                        approved = stored.approved,
                    )
                }
            }
        }
    }
}

sealed interface OwnerDecisionIssuanceResult {
    /** The artifact was signed and recorded here now. */
    data class Issued(
        val decisionText: String,
        val approved: Boolean,
    ) : OwnerDecisionIssuanceResult

    /**
     * An artifact for this request was already recorded, so it is returned
     * instead of signing a second one. [approved] is that artifact's outcome,
     * which may differ from the one just requested.
     */
    data class AlreadyIssued(
        val decisionText: String,
        val approved: Boolean,
    ) : OwnerDecisionIssuanceResult

    /** The request is outside its decision window or no longer decidable. */
    data object RequestNotDecidable : OwnerDecisionIssuanceResult

    /** This device is not the locally trusted initial owner. */
    data object NoLocalOwner : OwnerDecisionIssuanceResult

    /** A blank or inconsistent time was passed. */
    data object InvalidRequest : OwnerDecisionIssuanceResult

    /** Persistence failed, so nothing is reported as issued. */
    data object Unavailable : OwnerDecisionIssuanceResult
}
