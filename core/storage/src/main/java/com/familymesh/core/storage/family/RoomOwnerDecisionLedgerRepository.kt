package com.familymesh.core.storage.family

import com.familymesh.core.common.domain.OwnerDecisionLedgerRepository
import com.familymesh.core.common.domain.OwnerDecisionRecordResult
import com.familymesh.core.common.domain.OwnerIssuedDecision
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed owner-side ledger of the exact decisions this installation signed. */
class RoomOwnerDecisionLedgerRepository(
    private val dao: OwnerDecisionDao,
) : OwnerDecisionLedgerRepository {

    override suspend fun findIssuedDecision(
        familySpaceId: String,
        requestId: String,
    ): OwnerIssuedDecision? = try {
        dao.getIssuedDecision(familySpaceId, requestId)?.toDomain()
    } catch (_: IllegalArgumentException) {
        null
    }

    override fun observeIssuedDecisions(): Flow<List<OwnerIssuedDecision>> =
        dao.observeIssuedDecisions().map { rows -> rows.map(OwnerIssuedDecisionEntity::toDomain) }

    override suspend fun recordIssuedDecision(
        decision: OwnerIssuedDecision,
    ): OwnerDecisionRecordResult = when (dao.recordIssuedDecision(decision.toEntity())) {
        "RECORDED" -> OwnerDecisionRecordResult.RECORDED
        "ALREADY_RECORDED" -> OwnerDecisionRecordResult.ALREADY_RECORDED
        else -> OwnerDecisionRecordResult.CONFLICT
    }
}

private fun OwnerIssuedDecisionEntity.toDomain() = OwnerIssuedDecision(
    familySpaceId = familySpaceId,
    requestId = requestId,
    applicantDeviceKeyId = applicantDeviceKeyId,
    ownerDeviceKeyId = ownerDeviceKeyId,
    outcome = outcome,
    decidedAtEpochMillis = decidedAtEpochMillis,
    decisionText = decisionText,
    recordedAtEpochMillis = recordedAtEpochMillis,
    invitationId = invitationId,
)

private fun OwnerIssuedDecision.toEntity() = OwnerIssuedDecisionEntity(
    familySpaceId = familySpaceId,
    requestId = requestId,
    applicantDeviceKeyId = applicantDeviceKeyId,
    ownerDeviceKeyId = ownerDeviceKeyId,
    outcome = outcome,
    decidedAtEpochMillis = decidedAtEpochMillis,
    decisionText = decisionText,
    recordedAtEpochMillis = recordedAtEpochMillis,
    invitationId = invitationId,
)
