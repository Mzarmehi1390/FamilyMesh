package com.familymesh.core.storage.family

import com.familymesh.core.common.domain.DeviceMembershipRepository

/** Room-backed local device membership records used by the removal service. */
class RoomDeviceMembershipRepository(
    private val familySpaceDao: FamilySpaceDao,
    private val enrollmentNonceDao: EnrollmentNonceDao,
) : DeviceMembershipRepository {

    override suspend fun findPinnedOwnerDeviceKeyId(familySpaceId: String): String? =
        familySpaceDao.getTrustedOwner(familySpaceId)?.ownerDeviceKeyId

    override suspend fun removeAuthenticatedDevice(
        familySpaceId: String,
        deviceKeyId: String,
    ): Boolean = enrollmentNonceDao.deleteAuthenticatedDevice(familySpaceId, deviceKeyId) == 1
}
