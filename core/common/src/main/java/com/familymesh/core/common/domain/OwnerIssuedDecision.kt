package com.familymesh.core.common.domain

import kotlinx.coroutines.flow.Flow

/**
 * The exact owner decision this installation signed, kept as it was signed.
 *
 * ADR 0008 requires the owner device to store the exact `FMOD1` artifact it
 * issued, not a digest of it, because the applicant's acceptance binds that
 * exact text. Keeping it is what lets the owner show, replay, or re-send the
 * same decision instead of signing a second, different statement for one
 * request.
 *
 * A row here is not membership: the applicant still has to accept the decision
 * and the owner still has to finalize it.
 */
data class OwnerIssuedDecision(
    val familySpaceId: String,
    val requestId: String,
    val applicantDeviceKeyId: String,
    val ownerDeviceKeyId: String,
    val outcome: String,
    val decidedAtEpochMillis: Long,
    val decisionText: String,
    val recordedAtEpochMillis: Long,
    /** The invitation the decision names (ADR 0037); empty when it names none. */
    val invitationId: String = "",
) {
    init {
        require(familySpaceId.isNotBlank() && familySpaceId.length <= MAX_IDENTIFIER_LENGTH)
        require(requestId.isNotBlank() && requestId.length <= MAX_IDENTIFIER_LENGTH)
        require(applicantDeviceKeyId.isNotBlank() &&
            applicantDeviceKeyId.length <= MAX_IDENTIFIER_LENGTH
        )
        require(ownerDeviceKeyId.isNotBlank() &&
            ownerDeviceKeyId.length <= MAX_IDENTIFIER_LENGTH
        )
        require(outcome == "APPROVED" || outcome == "REJECTED") {
            "Outcome must be APPROVED or REJECTED."
        }
        require(decidedAtEpochMillis >= 0L) { "Decision time must not be negative." }
        require(decisionText.isNotBlank() && decisionText.length <= MAX_DECISION_TEXT_LENGTH) {
            "Decision text is empty or too long."
        }
        require(recordedAtEpochMillis >= decidedAtEpochMillis) {
            "Recording time must not be earlier than the decision time."
        }
        require(invitationId.length <= MAX_IDENTIFIER_LENGTH) {
            "Invitation ID is too long."
        }
    }

    val approved: Boolean get() = outcome == "APPROVED"

    companion object {
        const val MAX_IDENTIFIER_LENGTH = 256
        const val MAX_DECISION_TEXT_LENGTH = 4096
    }
}

enum class OwnerDecisionRecordResult {
    RECORDED,
    ALREADY_RECORDED,
    CONFLICT,
}

/**
 * Owner-side ledger of issued decisions, separate from the applicant-side
 * `enrollment_decisions` table.
 *
 * The two tables sit on different trust boundaries: one is what this device
 * signed as the family owner, the other is what it accepted as an applicant.
 * ADR 0008 keeps them apart deliberately.
 */
interface OwnerDecisionLedgerRepository {
    suspend fun findIssuedDecision(
        familySpaceId: String,
        requestId: String,
    ): OwnerIssuedDecision?

    fun observeIssuedDecisions(): Flow<List<OwnerIssuedDecision>>

    /** Records the first exact artifact; a different artifact for the same request is a conflict. */
    suspend fun recordIssuedDecision(decision: OwnerIssuedDecision): OwnerDecisionRecordResult
}
