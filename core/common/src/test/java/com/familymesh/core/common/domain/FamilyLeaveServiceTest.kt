package com.familymesh.core.common.domain

import com.familymesh.core.common.domain.invitation.ReceivedInvitation
import com.familymesh.core.common.domain.invitation.ReceivedInvitationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyLeaveServiceTest {

    @Test
    fun leavesTheFamilyAndDropsItsPinAndReceivedInvitation() = runBlocking {
        val families = FakeFamilies()
        val pins = FakePins()
        val received = FakeReceivedInvitations(
            listOf(
                receivedInvitation(familySpaceId = FAMILY_ID, invitationId = "invitation-1"),
                receivedInvitation(familySpaceId = "family-2", invitationId = "invitation-2"),
            )
        )

        val result = service(families, pins, received).leave(FAMILY_ID, " $FAMILY_NAME ")

        assertEquals(FamilyLeaveResult.Left(FAMILY_ID, fullyCleanedUp = true), result)
        assertTrue(FAMILY_ID in families.deleted)
        assertEquals(listOf("family-2"), received.remainingFamilies())
        assertTrue(pins.deleted)
    }

    @Test
    fun aTypedNameThatDoesNotMatchLeavesEverythingInPlace() = runBlocking {
        val families = FakeFamilies()
        val pins = FakePins()
        val received = FakeReceivedInvitations(
            listOf(receivedInvitation(familySpaceId = FAMILY_ID, invitationId = "invitation-1"))
        )

        val result = service(families, pins, received).leave(FAMILY_ID, "another family")

        assertEquals(FamilyLeaveResult.ConfirmationMismatch, result)
        assertTrue(families.deleted.isEmpty())
        assertFalse(pins.deleted)
        assertEquals(1, received.remainingFamilies().size)
    }

    @Test
    fun anUnknownFamilyIsRefused() = runBlocking {
        val families = FakeFamilies()

        assertEquals(
            FamilyLeaveResult.UnknownFamily,
            service(families, FakePins(), FakeReceivedInvitations(emptyList()))
                .leave("family-3", FAMILY_NAME),
        )
        assertTrue(families.deleted.isEmpty())
    }

    @Test
    fun aCleanupFailureIsReportedAfterTheFamilyIsGone() = runBlocking {
        val families = FakeFamilies()
        val pins = FakePins(deleteResult = false)

        val result = service(families, pins, FakeReceivedInvitations(emptyList()))
            .leave(FAMILY_ID, FAMILY_NAME)

        assertEquals(FamilyLeaveResult.Left(FAMILY_ID, fullyCleanedUp = false), result)
        assertTrue(FAMILY_ID in families.deleted)
    }

    @Test
    fun aFailedDeletionReportsThatNothingHappened() = runBlocking {
        val families = FakeFamilies(deleteFails = true)
        val pins = FakePins()

        assertEquals(
            FamilyLeaveResult.Unavailable,
            service(families, pins, FakeReceivedInvitations(emptyList()))
                .leave(FAMILY_ID, FAMILY_NAME),
        )
        assertFalse(pins.deleted)
    }

    private fun service(
        families: FakeFamilies,
        pins: FakePins,
        received: FakeReceivedInvitations,
    ) = FamilyLeaveService(families, pins, received)

    private fun receivedInvitation(familySpaceId: String, invitationId: String) =
        ReceivedInvitation(
            familySpaceId = familySpaceId,
            invitationId = invitationId,
            role = FamilyRole.MEMBER,
            expiresAtEpochMillis = 61_000L,
            inviterDeviceKeyId = "inviter-device",
            inviterKeyFingerprint = "fingerprint",
            confirmedAtEpochMillis = 1_000L,
        )

    private class FakeFamilies(
        private val deleteFails: Boolean = false,
    ) : FamilySpaceRepository {
        val deleted = mutableListOf<String>()

        override fun observeFamilySpaces(): Flow<List<FamilySpace>> = flowOf(
            listOf(FamilySpace(FAMILY_ID, FAMILY_NAME, 1_000L))
        )

        override fun observeMembers(familySpaceId: String): Flow<List<FamilyMember>> =
            flowOf(emptyList())

        override suspend fun createFamilySpace(
            name: String,
            createdAtEpochMillis: Long,
        ): FamilySpace = throw UnsupportedOperationException("Not used by this test.")

        override suspend fun renameFamilySpace(
            familySpaceId: String,
            name: String,
        ): Boolean = throw UnsupportedOperationException("Not used by this test.")

        override suspend fun addLocalMember(
            familySpaceId: String,
            displayName: String,
            joinedAtEpochMillis: Long,
        ): FamilyMember = throw UnsupportedOperationException("Not used by this test.")

        override suspend fun deleteFamilySpace(familySpaceId: String): Boolean {
            if (deleteFails) return false
            deleted += familySpaceId
            return true
        }
    }

    private class FakePins(
        private val deleteResult: Boolean = true,
    ) : InitialOwnerPinRepository {
        var deleted = false

        override fun observeTrustedOwners(): Flow<List<TrustedInitialOwner>> = flowOf(emptyList())

        override suspend fun pinInitialOwner(
            familySpaceId: String,
            ownerMemberId: String,
            ownerDeviceKeyId: String,
            ownerPublicKeyBase64: String,
            establishedAtEpochMillis: Long,
            confirmedFingerprint: String,
            pinnedAtEpochMillis: Long,
        ): InitialOwnerPinResult = InitialOwnerPinResult.CONFLICT

        override suspend fun deleteTrustedOwner(familySpaceId: String): Boolean {
            deleted = deleteResult
            return deleteResult
        }
    }

    private class FakeReceivedInvitations(
        private val stored: List<ReceivedInvitation>,
    ) : ReceivedInvitationRepository {
        private val remaining = stored.toMutableList()

        fun remainingFamilies(): List<String> = remaining.map { it.familySpaceId }

        override fun observeReceivedInvitations(): Flow<List<ReceivedInvitation>> =
            flowOf(remaining.toList())

        override suspend fun findReceivedInvitation(
            familySpaceId: String,
            invitationId: String,
        ): ReceivedInvitation? = remaining.firstOrNull {
            it.familySpaceId == familySpaceId && it.invitationId == invitationId
        }

        override suspend fun storeConfirmedInvitation(invitation: ReceivedInvitation): Boolean {
            remaining += invitation
            return true
        }

        override suspend fun deleteReceivedInvitation(
            familySpaceId: String,
            invitationId: String,
        ): Boolean = remaining.removeAll {
            it.familySpaceId == familySpaceId && it.invitationId == invitationId
        }
    }

    private companion object {
        const val FAMILY_ID = "family-1"
        const val FAMILY_NAME = "Preserved family"
    }
}
