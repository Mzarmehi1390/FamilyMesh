package com.familymesh.core.storage.family

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.InvitationRedemptionResult
import com.familymesh.core.common.domain.invitation.InvitationState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class InvitationDaoTest {
    private lateinit var context: Context
    private lateinit var database: FamilyMeshDatabase
    private lateinit var repository: RoomInvitationRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(
            context,
            FamilyMeshDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = RoomInvitationRepository(database.invitationDao())
        runBlocking {
            database.familySpaceDao().insertFamilySpace(
                FamilySpaceEntity(
                    id = FAMILY_ID,
                    name = "Test family",
                    createdAtEpochMillis = 1_000L,
                )
            )
        }
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun anInvitationIsRedeemedExactlyOnce() = runBlocking {
        val invitation = repository.createInvitation(
            familySpaceId = FAMILY_ID,
            role = FamilyRole.MEMBER,
            createdAtEpochMillis = 2_000L,
            expiresAtEpochMillis = 62_000L,
        )

        assertEquals(
            InvitationRedemptionResult.REDEEMED,
            repository.redeemInvitation(invitation.id, "device-a", nowEpochMillis = 3_000L),
        )
        assertEquals(
            InvitationRedemptionResult.ALREADY_REDEEMED,
            repository.redeemInvitation(invitation.id, "device-b", nowEpochMillis = 3_000L),
        )

        val stored = repository.findInvitation(invitation.id)
        assertEquals(InvitationState.REDEEMED, stored?.state)
        assertEquals("device-a", stored?.redeemedByDeviceKeyId)
    }

    @Test
    fun anExpiredInvitationCannotBeRedeemedOrRevoked() = runBlocking {
        val invitation = repository.createInvitation(
            FAMILY_ID, FamilyRole.MEMBER, 2_000L, 62_000L,
        )

        assertEquals(
            InvitationRedemptionResult.EXPIRED,
            repository.redeemInvitation(invitation.id, "device-a", nowEpochMillis = 62_000L),
        )
        assertFalse(repository.revokeInvitation(invitation.id, nowEpochMillis = 62_000L))
        assertEquals(InvitationState.PENDING, repository.findInvitation(invitation.id)?.state)
    }

    @Test
    fun aRevokedInvitationCannotBeRedeemed() = runBlocking {
        val invitation = repository.createInvitation(
            FAMILY_ID, FamilyRole.MEMBER, 2_000L, 62_000L,
        )

        assertTrue(repository.revokeInvitation(invitation.id, nowEpochMillis = 3_000L))
        assertEquals(
            InvitationRedemptionResult.REVOKED,
            repository.redeemInvitation(invitation.id, "device-a", nowEpochMillis = 3_000L),
        )
    }

    @Test
    fun anUnknownInvitationIsReportedAsMissing() = runBlocking {
        assertEquals(
            InvitationRedemptionResult.NOT_FOUND,
            repository.redeemInvitation("missing", "device-a", nowEpochMillis = 3_000L),
        )
        assertNull(repository.findInvitation("missing"))
    }

    @Test
    fun anOversizedLifetimeIsRefused() = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.createInvitation(
                    familySpaceId = FAMILY_ID,
                    role = FamilyRole.ADMIN,
                    createdAtEpochMillis = 2_000L,
                    expiresAtEpochMillis = 2_000L + 8L * 24L * 60L * 60L * 1000L,
                )
            }
        }
        Unit
    }

    @Test
    fun deletingFamilySpaceCascadesItsInvitations() = runBlocking {
        val invitation = repository.createInvitation(
            FAMILY_ID, FamilyRole.MEMBER, 2_000L, 62_000L,
        )

        database.familySpaceDao().deleteFamilySpace(FAMILY_ID)

        assertNull(repository.findInvitation(invitation.id))
    }

    private companion object {
        const val FAMILY_ID = "family-1"
        const val DATABASE_NAME = "familymesh-invitation-test.db"
    }
}
