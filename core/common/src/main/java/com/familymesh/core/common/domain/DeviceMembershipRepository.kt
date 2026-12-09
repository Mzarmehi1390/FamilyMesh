package com.familymesh.core.common.domain

/** Local membership records that a removal operation may change. */
interface DeviceMembershipRepository {
    /**
     * Returns the pinned initial owner's device key ID for this family, or null
     * when no owner has been pinned here.
     */
    suspend fun findPinnedOwnerDeviceKeyId(familySpaceId: String): String?

    /** Removes one finalized authenticated-device record. */
    suspend fun removeAuthenticatedDevice(
        familySpaceId: String,
        deviceKeyId: String,
    ): Boolean
}
