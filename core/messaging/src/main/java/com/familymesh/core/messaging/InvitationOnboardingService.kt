package com.familymesh.core.messaging

import com.familymesh.core.common.domain.invitation.ReceivedInvitation
import com.familymesh.core.common.domain.invitation.ReceivedInvitationRepository

/**
 * Stores a received invitation only after the user compared its fingerprint
 * out of band.
 *
 * The service first verifies the text, then requires the confirmed
 * fingerprint to equal the one that actually signed, and only then stores the
 * record. It never enrolls a device and never creates a member row: the stored
 * record is what a future enrollment request may refer to.
 */
class InvitationOnboardingService(
    private val acceptanceService: InvitationAcceptanceService,
    private val repository: ReceivedInvitationRepository,
) {
    fun inspect(
        text: String,
        trustedInviterSigningPublicKeyBytes: ByteArray? = null,
        nowEpochMillis: Long,
    ): InvitationAcceptanceResult = acceptanceService.accept(
        text = text,
        expectedFamilySpaceId = null,
        trustedInviterSigningPublicKeyBytes = trustedInviterSigningPublicKeyBytes,
        nowEpochMillis = nowEpochMillis,
    )

    suspend fun confirmAndStore(
        text: String,
        confirmedFingerprint: String,
        nowEpochMillis: Long,
        trustedInviterSigningPublicKeyBytes: ByteArray? = null,
    ): InvitationOnboardingResult {
        val accepted = inspect(
            text = text,
            trustedInviterSigningPublicKeyBytes = trustedInviterSigningPublicKeyBytes,
            nowEpochMillis = nowEpochMillis,
        )
        if (accepted !is InvitationAcceptanceResult.Accepted) {
            return InvitationOnboardingResult.Refused(accepted)
        }
        val normalizedConfirmed = normalize(confirmedFingerprint)
        if (normalizedConfirmed.isEmpty() ||
            !fingerprintsMatch(confirmedFingerprint, accepted.inviterKeyFingerprint)
        ) {
            return InvitationOnboardingResult.FingerprintMismatch
        }

        val invitation = ReceivedInvitation(
            familySpaceId = accepted.invitation.familySpaceId,
            invitationId = accepted.invitation.id,
            role = accepted.invitation.role,
            expiresAtEpochMillis = accepted.invitation.expiresAtEpochMillis,
            inviterDeviceKeyId = accepted.inviterDeviceKeyId,
            inviterKeyFingerprint = accepted.inviterKeyFingerprint,
            confirmedAtEpochMillis = nowEpochMillis,
            invitationText = text.trim(),
        )
        return if (repository.storeConfirmedInvitation(invitation)) {
            InvitationOnboardingResult.Stored(invitation)
        } else {
            InvitationOnboardingResult.Conflict
        }
    }

    private fun normalize(fingerprint: String): String =
        fingerprint.filter { it.isLetterOrDigit() }.lowercase()

    /** Constant-time compare, so a wrong fingerprint reveals nothing. */
    private fun fingerprintsMatch(left: String, right: String): Boolean =
        java.security.MessageDigest.isEqual(
            normalize(left).toByteArray(Charsets.UTF_8),
            normalize(right).toByteArray(Charsets.UTF_8),
        )
}

sealed interface InvitationOnboardingResult {
    /** The confirmed invitation is stored locally for a future enrollment request. */
    data class Stored(val invitation: ReceivedInvitation) : InvitationOnboardingResult

    /** The typed fingerprint does not match the signing key. */
    data object FingerprintMismatch : InvitationOnboardingResult

    /** A different record for this invitation already exists. */
    data object Conflict : InvitationOnboardingResult

    /** The invitation itself was refused; see the nested result. */
    data class Refused(
        val result: InvitationAcceptanceResult,
    ) : InvitationOnboardingResult
}
