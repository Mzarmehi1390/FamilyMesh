package com.familymesh.core.messaging

import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.crypto.AgreementKeyBindingVerifier
import com.familymesh.core.crypto.SignedAgreementKeyBinding

/**
 * Verifies a peer's signed agreement-key binding before its key is stored.
 *
 * The caller must supply the signing public key of the peer's
 * authenticated-device record. A stored agreement key is still not proof of
 * current membership, and this service does not grant any permission.
 */
class AgreementKeyAcceptanceService(
    private val repository: PeerAgreementKeyRepository,
) {
    suspend fun accept(
        familySpaceId: String,
        deviceKeyId: String,
        deviceSigningPublicKeyBytes: ByteArray,
        binding: SignedAgreementKeyBinding,
        nowEpochMillis: Long,
    ): AgreementKeyAcceptanceResult {
        if (binding.deviceKeyId != deviceKeyId) {
            return AgreementKeyAcceptanceResult.Rejected
        }
        if (binding.createdAtEpochMillis >
            nowEpochMillis + MessageAcceptancePolicy.MAX_FUTURE_SKEW_MILLIS
        ) {
            return AgreementKeyAcceptanceResult.Rejected
        }
        if (!AgreementKeyBindingVerifier.verify(binding, deviceSigningPublicKeyBytes)) {
            return AgreementKeyAcceptanceResult.AuthenticationFailed
        }
        val stored = repository.storeVerifiedAgreementKey(
            familySpaceId = familySpaceId,
            deviceKeyId = deviceKeyId,
            agreementKeyId = binding.agreementKeyId,
            agreementPublicKeyBytes = binding.agreementPublicKeyBytes,
            verifiedAtEpochMillis = nowEpochMillis,
        )
        return if (stored) {
            AgreementKeyAcceptanceResult.Stored
        } else {
            AgreementKeyAcceptanceResult.Conflict
        }
    }
}

sealed interface AgreementKeyAcceptanceResult {
    /** The verified key is now the stored key for this peer. */
    data object Stored : AgreementKeyAcceptanceResult

    /** A different key is already stored for this peer; it was not replaced. */
    data object Conflict : AgreementKeyAcceptanceResult

    /** The binding signature did not verify against the peer signing key. */
    data object AuthenticationFailed : AgreementKeyAcceptanceResult

    /** The binding is addressed to another device or is dated in the future. */
    data object Rejected : AgreementKeyAcceptanceResult
}
