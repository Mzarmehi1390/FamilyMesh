package com.familymesh.core.common.domain

import com.familymesh.core.common.domain.messaging.ConversationChainRepository
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository

/**
 * Removes one authenticated device from this installation's records.
 *
 * The acting device must resolve as a member allowed to `REVOKE_MEMBER` through
 * [FamilyAuthorizationService]. The pinned initial owner cannot be removed here:
 * ownership transfer is a separate, unimplemented operation. A successful
 * removal drops the device record together with its conversation, messages, and
 * stored agreement key.
 *
 * This is a device-local removal. It does not reach other installations, it is
 * not a distributed revocation, and it must not be presented as one.
 */
class DeviceRemovalService(
    private val authorizationService: FamilyAuthorizationService,
    private val membership: DeviceMembershipRepository,
    private val agreementKeys: PeerAgreementKeyRepository,
    private val messaging: MessagingRepository,
    private val chains: ConversationChainRepository? = null,
) {
    suspend fun remove(
        familySpaceId: String,
        actorDeviceKeyId: String,
        targetDeviceKeyId: String,
    ): DeviceRemovalResult {
        if (familySpaceId.isBlank() ||
            actorDeviceKeyId.isBlank() ||
            targetDeviceKeyId.isBlank()
        ) {
            return DeviceRemovalResult.NotAuthorized
        }
        if (actorDeviceKeyId == targetDeviceKeyId) {
            return DeviceRemovalResult.SelfRemovalRefused
        }

        val decision = authorizationService.authorize(
            FamilyAuthorizationRequest(
                familySpaceId = familySpaceId,
                actorDeviceKeyId = actorDeviceKeyId,
                action = FamilyAction.REVOKE_MEMBER,
            )
        )
        if (decision !is FamilyAuthorizationResult.Authorized) {
            return DeviceRemovalResult.NotAuthorized
        }

        val pinnedOwner = membership.findPinnedOwnerDeviceKeyId(familySpaceId)
        if (pinnedOwner != null && pinnedOwner == targetDeviceKeyId) {
            return DeviceRemovalResult.TargetIsOwner
        }

        if (!membership.removeAuthenticatedDevice(familySpaceId, targetDeviceKeyId)) {
            return DeviceRemovalResult.TargetNotFound
        }

        agreementKeys.deleteAgreementKey(familySpaceId, targetDeviceKeyId)
        messaging.deleteConversation(familySpaceId, targetDeviceKeyId)
        chains?.deleteChains(familySpaceId, targetDeviceKeyId)
        return DeviceRemovalResult.Removed
    }
}

sealed interface DeviceRemovalResult {
    /** The local device record and its message state are gone. */
    data object Removed : DeviceRemovalResult

    /** The actor did not resolve as a member allowed to revoke a member. */
    data object NotAuthorized : DeviceRemovalResult

    /** The pinned initial owner cannot be removed by this operation. */
    data object TargetIsOwner : DeviceRemovalResult

    data object TargetNotFound : DeviceRemovalResult

    data object SelfRemovalRefused : DeviceRemovalResult
}
