package com.familymesh.core.identity

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.OwnerDecisionLedgerRepository
import com.familymesh.core.common.domain.OwnerDecisionRecordResult
import com.familymesh.core.common.domain.OwnerIssuedDecision
import com.familymesh.core.common.domain.PendingEnrollmentRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnerInboxServiceTest {

    private val request = PendingEnrollmentRequest(
        requestId = "request-1",
        familySpaceId = "family-1",
        deviceKeyId = "applicant-device",
        requestedRole = FamilyRole.MEMBER,
        createdAtEpochMillis = 200L,
        expiresAtEpochMillis = 1_000L,
        receivedAtEpochMillis = 250L,
    )

    @Test
    fun aRequestWithoutARecordedDecisionAwaitReview() = runBlocking {
        val result = OwnerInboxService(FakeLedger()).entries(listOf(request))

        assertTrue(result.toString(), result is OwnerInboxResult.Available)
        val entry = (result as OwnerInboxResult.Available).entries.single()
        assertEquals(OwnerInboxState.PENDING_REVIEW, entry.state)
        assertNull(entry.decisionText)
        assertFalse(entry.isTerminal)
    }

    @Test
    fun aRecordedApprovalWaitsForTheApplicant() = runBlocking {
        val ledger = FakeLedger(recorded = decision("APPROVED", "FMOD1.approved"))

        val entry = (OwnerInboxService(ledger).entries(listOf(request))
            as OwnerInboxResult.Available).entries.single()

        assertEquals(OwnerInboxState.APPROVED_WAITING_ACCEPTANCE, entry.state)
        assertEquals("FMOD1.approved", entry.decisionText)
        assertFalse(entry.isTerminal)
    }

    @Test
    fun aRecordedRejectionIsTerminal() = runBlocking {
        val ledger = FakeLedger(recorded = decision("REJECTED", "FMOD1.rejected"))

        val entry = (OwnerInboxService(ledger).entries(listOf(request))
            as OwnerInboxResult.Available).entries.single()

        assertEquals(OwnerInboxState.REJECTED, entry.state)
        assertEquals("FMOD1.rejected", entry.decisionText)
        assertTrue(entry.isTerminal)
    }

    @Test
    fun anUnreadableLedgerReportsNoState() = runBlocking {
        val ledger = FakeLedger(failing = true)

        assertEquals(OwnerInboxResult.Unavailable, OwnerInboxService(ledger).entries(listOf(request)))
    }

    private fun decision(outcome: String, text: String) = OwnerIssuedDecision(
        familySpaceId = "family-1",
        requestId = "request-1",
        applicantDeviceKeyId = "applicant-device",
        ownerDeviceKeyId = "owner-device",
        outcome = outcome,
        decidedAtEpochMillis = 300L,
        decisionText = text,
        recordedAtEpochMillis = 350L,
    )

    private class FakeLedger(
        private val recorded: OwnerIssuedDecision? = null,
        private val failing: Boolean = false,
    ) : OwnerDecisionLedgerRepository {
        override suspend fun findIssuedDecision(
            familySpaceId: String,
            requestId: String,
        ): OwnerIssuedDecision? {
            if (failing) throw IllegalStateException("ledger unavailable")
            return recorded?.takeIf {
                it.familySpaceId == familySpaceId && it.requestId == requestId
            }
        }

        override fun observeIssuedDecisions(): Flow<List<OwnerIssuedDecision>> =
            MutableStateFlow(listOfNotNull(recorded))

        override suspend fun recordIssuedDecision(
            decision: OwnerIssuedDecision,
        ): OwnerDecisionRecordResult = OwnerDecisionRecordResult.CONFLICT
    }
}
