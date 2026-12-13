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
    /**
     * The invitation this request was verified against (ADR 0037), or empty when
     * no claim was recorded. It is bound once and signed into the decision.
     */
    val invitationId: String = "",
) {
    init {
        require(requestId.isNotBlank())
        require(familySpaceId.isNotBlank())
        require(deviceKeyId.isNotBlank())
        require(createdAtEpochMillis >= 0L)
        require(expiresAtEpochMillis > createdAtEpochMillis)
        require(receivedAtEpochMillis >= 0L)
        require(displayName.length <= DeviceEnrollmentRequest.MAX_DISPLAY_NAME_LENGTH)
        require(invitationId.length <= MAX_INVITATION_ID_LENGTH)
    }

    companion object {
        const val MAX_INVITATION_ID_LENGTH = 128
    }
}
