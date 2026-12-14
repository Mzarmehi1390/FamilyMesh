package com.familymesh.core.common.domain

import kotlinx.coroutines.flow.Flow

/**
 * Persistence boundary for family-space domain records.
 *
 * Implementations belong in a data module. This contract does not imply that
 * remote enrollment, authorization, invitations, or synchronization exist.
 */
interface FamilySpaceRepository {
    fun observeFamilySpaces(): Flow<List<FamilySpace>>
    fun observeMembers(familySpaceId: String): Flow<List<FamilyMember>>

    suspend fun createFamilySpace(name: String, createdAtEpochMillis: Long): FamilySpace

    /** Renames one family space on this device; it tells no other device. */
    suspend fun renameFamilySpace(familySpaceId: String, name: String): Boolean

    /** Adds a local member-list entry only; this does not authenticate or authorize a device. */
    suspend fun addLocalMember(
        familySpaceId: String,
        displayName: String,
        joinedAtEpochMillis: Long
    ): FamilyMember

    /**
     * Deletes one family space and everything the database cascades from it.
     *
     * This is a local deletion: it removes this device's members, devices,
     * conversations, keys, chains, invitations, and enrollment rows for that
     * family. It does not tell any other device, and it does not grant or deny
     * anything on their side.
     */
    suspend fun deleteFamilySpace(familySpaceId: String): Boolean
}
