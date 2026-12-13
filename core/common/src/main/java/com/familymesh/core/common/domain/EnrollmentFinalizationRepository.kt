package com.familymesh.core.common.domain

import kotlinx.coroutines.flow.Flow

/** Verified applicant device key accepted by the locally anchored family owner. */
data class AuthenticatedFamilyDevice(
    val familySpaceId: String,
    val requestId: String,
    val deviceKeyId: String,
    val publicKeyBase64: String,
    val role: FamilyRole,
    val joinedAtEpochMillis: Long,
    val acceptanceSignatureBase64: String,
    /** The name the owner approved with the request (ADR 0032); it may be empty. */
    val displayName: String = "",
) {
    init {
        require(familySpaceId.isNotBlank() && requestId.isNotBlank() && deviceKeyId.isNotBlank())
        require(publicKeyBase64.isNotBlank() && acceptanceSignatureBase64.isNotBlank())
        require(joinedAtEpochMillis >= 0L)
    }
}

enum class EnrollmentFinalizationResult { FINALIZED, ALREADY_FINALIZED, REQUEST_NOT_PENDING, CONFLICT }

/** Atomic owner-side membership credential insertion and pending-request consumption. */
interface EnrollmentFinalizationRepository {
    fun observeAuthenticatedDevices(familySpaceId: String): Flow<List<AuthenticatedFamilyDevice>>
    suspend fun findPendingRequest(familySpaceId: String, requestId: String): PendingEnrollmentRequest?

    /**
     * Binds the invitation a verified claim named to the pending request
     * (ADR 0037), and only when the request is still pending.
     *
     * The first binding wins: the same invitation again is `true` and writes
     * nothing, a different invitation is `false` and writes nothing, and a
     * request that is gone or a failed write is `false`.
     */
    suspend fun recordVerifiedInvitation(
        familySpaceId: String,
        requestId: String,
        invitationId: String,
    ): Boolean

    suspend fun findFinalized(
        familySpaceId: String,
        requestId: String,
        deviceKeyId: String,
        acceptanceSignatureBase64: String,
    ): EnrollmentFinalizationResult
    suspend fun finalizeEnrollment(device: AuthenticatedFamilyDevice): EnrollmentFinalizationResult
}
