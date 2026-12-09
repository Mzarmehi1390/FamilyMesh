package com.familymesh.core.storage.family

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.ReceivedInvitation
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReceivedInvitationDaoTest {
    private lateinit var context: Context
    private lateinit var database: FamilyMeshDatabase
    private lateinit var repository: RoomReceivedInvitationRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(
            context,
            FamilyMeshDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = RoomReceivedInvitationRepository(database.receivedInvitationDao())
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun aConfirmedInvitationIsStoredWithoutAFamilyRow() = runBlocking {
        val invitation = receivedInvitation()

        assertTrue(repository.storeConfirmedInvitation(invitation))

        val stored = repository.findReceivedInvitation(FAMILY_ID, INVITATION_ID)
        assertEquals(FAMILY_ID, stored?.familySpaceId)
        assertEquals(FamilyRole.MEMBER, stored?.role)
        assertEquals("fingerprint-1", stored?.inviterKeyFingerprint)
        assertEquals("FMIV1.c2VlZGVk", stored?.invitationText)
        assertNull(database.familySpaceDao().getTrustedOwner(FAMILY_ID))
    }

    @Test
    fun anIdenticalReplayIsIdempotentAndADifferentOneConflicts() = runBlocking {
        val invitation = receivedInvitation()
        assertTrue(repository.storeConfirmedInvitation(invitation))
        assertTrue(repository.storeConfirmedInvitation(invitation.copy(confirmedAtEpochMillis = 9_000L)))

        assertFalse(
            repository.storeConfirmedInvitation(
                invitation.copy(inviterKeyFingerprint = "fingerprint-2")
            )
        )
        assertFalse(
            repository.storeConfirmedInvitation(invitation.copy(role = FamilyRole.ADMIN))
        )
    }

    @Test
    fun aReceivedInvitationCanBeDeleted() = runBlocking {
        val invitation = receivedInvitation()
        repository.storeConfirmedInvitation(invitation)

        assertTrue(repository.deleteReceivedInvitation(FAMILY_ID, INVITATION_ID))
        assertNull(repository.findReceivedInvitation(FAMILY_ID, INVITATION_ID))
        assertFalse(repository.deleteReceivedInvitation(FAMILY_ID, INVITATION_ID))
    }

    @Test
    fun aReceivedInvitationSurvivesFamilyDeletion() = runBlocking {
        repository.storeConfirmedInvitation(receivedInvitation())
        runBlocking {
            database.familySpaceDao().insertFamilySpace(
                FamilySpaceEntity(FAMILY_ID, "Test family", 1_000L)
            )
        }

        database.familySpaceDao().deleteFamilySpace(FAMILY_ID)

        assertEquals(
            "fingerprint-1",
            repository.findReceivedInvitation(FAMILY_ID, INVITATION_ID)?.inviterKeyFingerprint,
        )
    }

    private fun receivedInvitation() = ReceivedInvitation(
        familySpaceId = FAMILY_ID,
        invitationId = INVITATION_ID,
        role = FamilyRole.MEMBER,
        expiresAtEpochMillis = 61_000L,
        inviterDeviceKeyId = "device-owner",
        inviterKeyFingerprint = "fingerprint-1",
        confirmedAtEpochMillis = 2_000L,
        invitationText = "FMIV1.c2VlZGVk",
    )

    private companion object {
        const val FAMILY_ID = "family-1"
        const val INVITATION_ID = "invitation-1"
        const val DATABASE_NAME = "familymesh-received-invitation-test.db"
    }
}
