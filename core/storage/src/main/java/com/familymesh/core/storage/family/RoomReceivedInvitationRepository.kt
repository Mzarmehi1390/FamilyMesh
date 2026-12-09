package com.familymesh.core.storage.family

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.ReceivedInvitation
import com.familymesh.core.common.domain.invitation.ReceivedInvitationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Room-backed store for invitations this installation received and confirmed. */
class RoomReceivedInvitationRepository(
    private val dao: ReceivedInvitationDao,
) : ReceivedInvitationRepository {

    override fun observeReceivedInvitations(): Flow<List<ReceivedInvitation>> =
        dao.observeReceivedInvitations().map { entities ->
            entities.map(ReceivedInvitationEntity::toDomain)
        }

    override suspend fun findReceivedInvitation(
        familySpaceId: String,
        invitationId: String,
    ): ReceivedInvitation? = try {
        dao.getReceivedInvitation(familySpaceId, invitationId)?.toDomain()
    } catch (_: IllegalArgumentException) {
        null
    }

    override suspend fun storeConfirmedInvitation(invitation: ReceivedInvitation): Boolean {
        val existing = dao.getReceivedInvitation(invitation.familySpaceId, invitation.invitationId)
        if (existing != null) {
            return existing.inviterKeyFingerprint == invitation.inviterKeyFingerprint &&
                existing.role == invitation.role.name &&
                existing.expiresAtEpochMillis == invitation.expiresAtEpochMillis
        }
        return dao.insertReceivedInvitation(invitation.toEntity()) != -1L
    }

    override suspend fun deleteReceivedInvitation(
        familySpaceId: String,
        invitationId: String,
    ): Boolean = dao.deleteReceivedInvitation(familySpaceId, invitationId) == 1
}

private fun ReceivedInvitationEntity.toDomain() = ReceivedInvitation(
    familySpaceId = familySpaceId,
    invitationId = invitationId,
    role = FamilyRole.valueOf(role),
    expiresAtEpochMillis = expiresAtEpochMillis,
    inviterDeviceKeyId = inviterDeviceKeyId,
    inviterKeyFingerprint = inviterKeyFingerprint,
    confirmedAtEpochMillis = confirmedAtEpochMillis,
    invitationText = invitationText.orEmpty(),
)

private fun ReceivedInvitation.toEntity() = ReceivedInvitationEntity(
    familySpaceId = familySpaceId,
    invitationId = invitationId,
    role = role.name,
    expiresAtEpochMillis = expiresAtEpochMillis,
    inviterDeviceKeyId = inviterDeviceKeyId,
    inviterKeyFingerprint = inviterKeyFingerprint,
    confirmedAtEpochMillis = confirmedAtEpochMillis,
    invitationText = invitationText.takeIf { it.isNotBlank() },
)
