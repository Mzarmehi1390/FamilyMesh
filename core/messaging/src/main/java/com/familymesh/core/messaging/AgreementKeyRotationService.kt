package com.familymesh.core.messaging

import com.familymesh.core.common.domain.messaging.ConversationChainRepository
import com.familymesh.core.crypto.AgreementKeyBindingIssuer
import com.familymesh.core.crypto.AgreementKeyBindingTextCodec
import com.familymesh.core.crypto.DeviceAgreementKeyManager
import com.familymesh.core.identity.DeviceKeyManager

/**
 * Prepares, commits, and discards a rotation of this installation's agreement
 * key (ADR 0035).
 *
 * Rotation is deliberately two-phase. The announcement of a new key is sealed
 * with the key pair it replaces, so the new key cannot be active while it is
 * being announced — the receiver could not open the announcement at all.
 * `prepare` provisions the new key and issues its signed binding while the
 * old key stays active; the caller sends the binding to the remaining peers;
 * `commit` switches the active key and drops every chain of the family (they
 * were all seeded from the old key); `discard` keeps the old key when no peer
 * could be reached.
 *
 * A peer that never receives the binding keeps its stored old key and its
 * pair falls out of sync; such a pair must be re-established out of band
 * (the existing key screen) or by removal and re-invitation.
 */
class AgreementKeyRotationService(
    private val deviceKeyManager: DeviceKeyManager,
    private val agreementKeyManager: DeviceAgreementKeyManager,
    private val bindingIssuer: AgreementKeyBindingIssuer,
    private val chains: ConversationChainRepository,
) {
    suspend fun prepare(familySpaceId: String, nowEpochMillis: Long): AgreementKeyRotationResult {
        if (familySpaceId.isBlank()) return AgreementKeyRotationResult.InvalidRequest
        val identity = try {
            deviceKeyManager.getPublicIdentity()
        } catch (_: Exception) {
            null
        } ?: return AgreementKeyRotationResult.NoDeviceIdentity

        val prepared = try {
            agreementKeyManager.prepareAgreementKey()
        } catch (_: Exception) {
            return AgreementKeyRotationResult.Unavailable
        }
        val binding = try {
            bindingIssuer.bind(
                deviceKeyId = identity.keyId,
                agreementKey = prepared,
                createdAtEpochMillis = nowEpochMillis,
            )
        } catch (_: Exception) {
            runCatching { agreementKeyManager.discardPreparedAgreementKey() }
            return AgreementKeyRotationResult.Unavailable
        }
        return AgreementKeyRotationResult.Prepared(
            bindingText = AgreementKeyBindingTextCodec.encode(binding),
            agreementKeyId = prepared.keyId,
        )
    }

    suspend fun commit(familySpaceId: String): AgreementKeyRotationResult {
        if (familySpaceId.isBlank()) return AgreementKeyRotationResult.InvalidRequest
        try {
            agreementKeyManager.commitAgreementKey()
        } catch (_: Exception) {
            return AgreementKeyRotationResult.Unavailable
        }
        chains.deleteChainsForFamily(familySpaceId)
        return AgreementKeyRotationResult.Committed
    }

    suspend fun discard(): AgreementKeyRotationResult {
        return try {
            agreementKeyManager.discardPreparedAgreementKey()
            AgreementKeyRotationResult.Discarded
        } catch (_: Exception) {
            AgreementKeyRotationResult.Unavailable
        }
    }
}

sealed interface AgreementKeyRotationResult {
    /** A new key exists, inactive, with its signed binding ready to send. */
    data class Prepared(val bindingText: String, val agreementKeyId: String) : AgreementKeyRotationResult

    /** The prepared key is now active and the family's chains are gone. */
    data object Committed : AgreementKeyRotationResult

    /** The prepared key was dropped; the old key stays active. */
    data object Discarded : AgreementKeyRotationResult

    data object InvalidRequest : AgreementKeyRotationResult

    data object NoDeviceIdentity : AgreementKeyRotationResult

    /** The platform key store or the chain store refused. */
    data object Unavailable : AgreementKeyRotationResult
}
