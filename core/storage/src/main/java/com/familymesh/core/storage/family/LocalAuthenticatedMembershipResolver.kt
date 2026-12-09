package com.familymesh.core.storage.family

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.ResolvedFamilyActor
import com.familymesh.core.common.domain.TrustedFamilyMembershipResolver

/**
 * Membership resolver backed by this installation's own verified records.
 *
 * It answers only from the locally pinned initial owner and the locally
 * finalized authenticated devices. That makes it a **device-local view**: a
 * device removed on another installation, an ownership transfer, or a role
 * change that has not reached this database is invisible here. It never
 * invents a membership, never accepts a caller-supplied role, and returns null
 * when no verified record exists.
 *
 * Do not treat its answer as globally current membership, and do not use it to
 * claim revocation or recovery.
 */
class LocalAuthenticatedMembershipResolver(
    private val familySpaceDao: FamilySpaceDao,
    private val enrollmentNonceDao: EnrollmentNonceDao,
) : TrustedFamilyMembershipResolver {

    override suspend fun resolveActor(
        familySpaceId: String,
        actorDeviceKeyId: String,
    ): ResolvedFamilyActor? {
        if (familySpaceId.isBlank() || actorDeviceKeyId.isBlank()) return null

        val pinnedOwner = familySpaceDao.getTrustedOwner(familySpaceId)
        if (pinnedOwner != null && pinnedOwner.ownerDeviceKeyId == actorDeviceKeyId) {
            return ResolvedFamilyActor(
                familySpaceId = familySpaceId,
                memberId = pinnedOwner.ownerMemberId,
                deviceKeyId = actorDeviceKeyId,
                role = FamilyRole.OWNER,
                membershipVersion = pinnedOwner.pinnedAtEpochMillis,
            )
        }

        val device = enrollmentNonceDao.getAuthenticatedDeviceByDeviceKeyId(
            familySpaceId = familySpaceId,
            deviceKeyId = actorDeviceKeyId,
        ) ?: return null
        val role = try {
            FamilyRole.valueOf(device.role)
        } catch (_: IllegalArgumentException) {
            return null
        }
        return ResolvedFamilyActor(
            familySpaceId = familySpaceId,
            memberId = device.requestId,
            deviceKeyId = device.deviceKeyId,
            role = role,
            membershipVersion = device.joinedAtEpochMillis,
        )
    }
}
