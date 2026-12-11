package com.familymesh.core.messaging

import com.familymesh.core.common.domain.messaging.ConversationChainRepository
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
    private val chains: ConversationChainRepository,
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

    /**
     * Applies one rotated binding carried by a `REKEY` message (ADR 0035).
     *
     * The binding must verify against the same trusted signing key, must be
     * strictly newer than the stored key's verified time, and must name a
     * different key; a replayed or downgraded binding is refused. On success
     * the stored key is replaced and both ratchet chains of the pair are
     * dropped, because every chain was seeded from the old key material.
     */
    suspend fun acceptRekey(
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
        val current = repository.findAgreementKey(familySpaceId, deviceKeyId)
        if (current != null && current.contentEquals(binding.agreementPublicKeyBytes)) {
            return AgreementKeyAcceptanceResult.AlreadyCurrent
        }
        val verifiedAt = repository.verifiedAtEpochMillis(familySpaceId, deviceKeyId)
        if (verifiedAt != null && binding.createdAtEpochMillis <= verifiedAt) {
            return AgreementKeyAcceptanceResult.Rejected
        }
        val replaced = repository.replaceVerifiedAgreementKey(
            familySpaceId = familySpaceId,
            deviceKeyId = deviceKeyId,
            agreementKeyId = binding.agreementKeyId,
            agreementPublicKeyBytes = binding.agreementPublicKeyBytes,
            verifiedAtEpochMillis = nowEpochMillis,
        )
        if (!replaced) {
            return AgreementKeyAcceptanceResult.Conflict
        }
        chains.deleteChains(familySpaceId, deviceKeyId)
        return AgreementKeyAcceptanceResult.Stored
    }
}

sealed interface AgreementKeyAcceptanceResult {
    /** The verified key is now the stored key for this peer. */
    data object Stored : AgreementKeyAcceptanceResult

    /** The binding named the key already stored for this peer. */
    data object AlreadyCurrent : AgreementKeyAcceptanceResult

    /** A different key is already stored for this peer; it was not replaced. */
    data object Conflict : AgreementKeyAcceptanceResult

    /** The binding signature did not verify against the peer signing key. */
    data object AuthenticationFailed : AgreementKeyAcceptanceResult

    /** The binding is addressed to another device, dated in the future, or older than the stored key. */
    data object Rejected : AgreementKeyAcceptanceResult
}
