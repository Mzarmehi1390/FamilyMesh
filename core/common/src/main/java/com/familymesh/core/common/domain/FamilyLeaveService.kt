package com.familymesh.core.common.domain

import com.familymesh.core.common.domain.invitation.ReceivedInvitationRepository
import kotlinx.coroutines.flow.first

/**
 * Leaves one family on this device, after the user types its name.
 *
 * Deleting the family row cascades to this device's local membership, device,
 * conversation, key, chain, invitation, and enrollment rows. The owner pin has
 * no foreign key, so it is dropped explicitly, and so is the record of an
 * invitation this device received for that family, because neither belongs to
 * the family row.
 *
 * This is a local departure only: it does not tell the other devices, it does
 * not revoke this device for them, and it cannot delete data they already hold.
 * The owner of the family decides the rest, and a removal notice is the only
 * path that reaches the other devices.
 */
class FamilyLeaveService(
    private val families: FamilySpaceRepository,
    private val trustedOwners: InitialOwnerPinRepository,
    private val receivedInvitations: ReceivedInvitationRepository,
) {
    suspend fun leave(
        familySpaceId: String,
        confirmedFamilyName: String,
    ): FamilyLeaveResult {
        if (familySpaceId.isBlank()) return FamilyLeaveResult.UnknownFamily

        val family = try {
            families.observeFamilySpaces().first().firstOrNull { it.id == familySpaceId }
        } catch (_: Exception) {
            return FamilyLeaveResult.Unavailable
        } ?: return FamilyLeaveResult.UnknownFamily

        if (confirmedFamilyName.trim() != family.name) {
            return FamilyLeaveResult.ConfirmationMismatch
        }

        val deleted = try {
            families.deleteFamilySpace(familySpaceId)
        } catch (_: Exception) {
            false
        }
        if (!deleted) return FamilyLeaveResult.Unavailable

        // The pin and the received invitations do not cascade, and leaving the
        // family must not leave either behind. A failure here is reported but
        // the departure already happened, so the result stays Left.
        var cleanedUp = true
        cleanedUp = try {
            trustedOwners.deleteTrustedOwner(familySpaceId)
        } catch (_: Exception) {
            false
        } && cleanedUp
        cleanedUp = try {
            receivedInvitations.observeReceivedInvitations().first()
                .filter { it.familySpaceId == familySpaceId }
                .all { received ->
                    receivedInvitations.deleteReceivedInvitation(
                        familySpaceId = received.familySpaceId,
                        invitationId = received.invitationId,
                    )
                }
        } catch (_: Exception) {
            false
        } && cleanedUp

        return FamilyLeaveResult.Left(familySpaceId, cleanedUp)
    }
}

sealed interface FamilyLeaveResult {
    /** The family and this device's local records for it are gone. */
    data class Left(
        val familySpaceId: String,
        /** False when the owner pin or a received invitation could not be dropped. */
        val fullyCleanedUp: Boolean,
    ) : FamilyLeaveResult

    /** No locally known family has that ID. */
    data object UnknownFamily : FamilyLeaveResult

    /** The typed name does not equal the family's name. */
    data object ConfirmationMismatch : FamilyLeaveResult

    /** Persistence failed; the family was not left. */
    data object Unavailable : FamilyLeaveResult
}
