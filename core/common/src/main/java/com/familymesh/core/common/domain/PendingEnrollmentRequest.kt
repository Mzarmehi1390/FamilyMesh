package com.familymesh.core.common.domain

/** A verified device-key request awaiting a separate trusted-owner decision. */
data class PendingEnrollmentRequest(
    val requestId: String,
    val familySpaceId: String,
    val deviceKeyId: String,
    val requestedRole: FamilyRole,
    val createdAtEpochMillis: Long,
    val expiresAtEpochMillis: Long,
    val receivedAtEpochMillis: Long,
    /** The name the applicant signed with the request (ADR 0032); it may be empty. */
    val displayName: String = "",
) {
    init {
        require(requestId.isNotBlank())
        require(familySpaceId.isNotBlank())
        require(deviceKeyId.isNotBlank())
        require(createdAtEpochMillis >= 0L)
        require(expiresAtEpochMillis > createdAtEpochMillis)
        require(receivedAtEpochMillis >= 0L)
        require(displayName.length <= DeviceEnrollmentRequest.MAX_DISPLAY_NAME_LENGTH)
    }
}
