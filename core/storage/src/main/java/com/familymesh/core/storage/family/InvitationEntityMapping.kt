package com.familymesh.core.storage.family

import com.familymesh.core.common.domain.FamilyRole
import com.familymesh.core.common.domain.invitation.FamilyInvitation
import com.familymesh.core.common.domain.invitation.InvitationState

internal fun FamilyInvitationEntity.toDomain() = FamilyInvitation(
    id = id,
    familySpaceId = familySpaceId,
    role = FamilyRole.valueOf(role),
    createdAtEpochMillis = createdAtEpochMillis,
    expiresAtEpochMillis = expiresAtEpochMillis,
    state = InvitationState.valueOf(state),
    redeemedByDeviceKeyId = redeemedByDeviceKeyId,
    redeemedAtEpochMillis = redeemedAtEpochMillis,
)

internal fun FamilyInvitation.toEntity() = FamilyInvitationEntity(
    id = id,
    familySpaceId = familySpaceId,
    role = role.name,
    createdAtEpochMillis = createdAtEpochMillis,
    expiresAtEpochMillis = expiresAtEpochMillis,
    state = state.name,
    redeemedByDeviceKeyId = redeemedByDeviceKeyId,
    redeemedAtEpochMillis = redeemedAtEpochMillis,
)
