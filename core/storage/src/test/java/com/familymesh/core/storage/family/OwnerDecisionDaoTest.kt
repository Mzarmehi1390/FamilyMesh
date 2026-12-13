package com.familymesh.core.storage.family

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.familymesh.core.common.domain.OwnerDecisionRecordResult
import com.familymesh.core.common.domain.OwnerIssuedDecision
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OwnerDecisionDaoTest {
    private lateinit var context: Context
    private lateinit var database: FamilyMeshDatabase
    private lateinit var repository: RoomOwnerDecisionLedgerRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(
            context,
            FamilyMeshDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = RoomOwnerDecisionLedgerRepository(database.ownerDecisionDao())
        runBlocking {
            database.familySpaceDao().insertFamilySpace(
                FamilySpaceEntity(FAMILY_ID, "Test family", 1_000L)
            )
        }
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun theFirstArtifactIsRecordedAndFoundByRequest() = runBlocking {
        val decision = decision()

        assertEquals(OwnerDecisionRecordResult.RECORDED, repository.recordIssuedDecision(decision))

        val stored = repository.findIssuedDecision(FAMILY_ID, REQUEST_ID)
        assertEquals(decision.decisionText, stored?.decisionText)
        assertEquals("APPROVED", stored?.outcome)
        assertEquals(true, stored?.approved)
        assertEquals(decision.recordedAtEpochMillis, stored?.recordedAtEpochMillis)
    }

    @Test
    fun theSameArtifactRecordedAgainIsIdempotent() = runBlocking {
        val decision = decision()
        repository.recordIssuedDecision(decision)

        assertEquals(
            OwnerDecisionRecordResult.ALREADY_RECORDED,
            repository.recordIssuedDecision(decision.copy(recordedAtEpochMillis = 2_500L)),
        )
    }

    @Test
    fun aDifferentArtifactForTheSameRequestConflictsAndKeepsTheFirst() = runBlocking {
        val decision = decision()
        repository.recordIssuedDecision(decision)

        assertEquals(
            OwnerDecisionRecordResult.CONFLICT,
            repository.recordIssuedDecision(decision.copy(outcome = "REJECTED")),
        )
        assertEquals(
            "FMOD1.first",
            repository.findIssuedDecision(FAMILY_ID, REQUEST_ID)?.decisionText,
        )
    }

    @Test
    fun theInvitationIsRecordedWithTheArtifact() = runBlocking {
        val decision = decision().copy(invitationId = "invitation-1")

        assertEquals(OwnerDecisionRecordResult.RECORDED, repository.recordIssuedDecision(decision))

        val stored = repository.findIssuedDecision(FAMILY_ID, REQUEST_ID)
        assertEquals("invitation-1", stored?.invitationId)
        assertEquals(decision.decisionText, stored?.decisionText)
    }

    @Test
    fun anArtifactForAnotherInvitationConflictsAndKeepsTheFirst() = runBlocking {
        repository.recordIssuedDecision(decision().copy(invitationId = "invitation-1"))

        assertEquals(
            OwnerDecisionRecordResult.CONFLICT,
            repository.recordIssuedDecision(
                decision().copy(invitationId = "invitation-2", decisionText = "FMOD1.second"),
            ),
        )
        assertEquals(
            "invitation-1",
            repository.findIssuedDecision(FAMILY_ID, REQUEST_ID)?.invitationId,
        )
    }

    @Test
    fun theLedgerIsRemovedWithItsFamily() = runBlocking {
        repository.recordIssuedDecision(decision())

        database.familySpaceDao().deleteFamilySpace(FAMILY_ID)

        assertNull(repository.findIssuedDecision(FAMILY_ID, REQUEST_ID))
    }

    @Test
    fun anUnknownRequestHasNoIssuedDecision() = runBlocking {
        assertNull(repository.findIssuedDecision(FAMILY_ID, "other-request"))
    }

    private fun decision() = OwnerIssuedDecision(
        familySpaceId = FAMILY_ID,
        requestId = REQUEST_ID,
        applicantDeviceKeyId = "applicant-device",
        ownerDeviceKeyId = "owner-device",
        outcome = "APPROVED",
        decidedAtEpochMillis = 2_000L,
        decisionText = "FMOD1.first",
        recordedAtEpochMillis = 2_400L,
    )

    private companion object {
        const val FAMILY_ID = "family-1"
        const val REQUEST_ID = "request-1"
        const val DATABASE_NAME = "familymesh-owner-decision-test.db"
    }
}
