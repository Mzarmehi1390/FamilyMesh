package com.familymesh.core.messaging

import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.InitialOwnerTrustRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.crypto.DeviceRemovalNoticeSigner
import com.familymesh.core.crypto.MessageContentType
import com.familymesh.core.crypto.SealedMessageTextCodec
import com.familymesh.core.crypto.SignedDeviceRemovalNoticeTextCodec
import com.familymesh.core.identity.DeviceKeyManager
import java.util.UUID
import kotlinx.coroutines.flow.first

/**
 * Seals one signed removal notice to each remaining device of a family.
 *
 * Only the device that this installation pinned as the initial owner may send a
 * notice, so this refuses on any other device. Each remaining device gets one
 * envelope sealed through its own ratchet chain, so a notice cannot be read by
 * the removed device and cannot be replayed to another one.
 *
 * A peer whose agreement key is not stored here is skipped instead of blocking
 * the others; [RemovalPropagationResult.Propagated.skippedPeers] counts them
 * and the owner can send again later. This is delivery over one reachable mesh
 * link, not a distributed revocation ledger: a device that never receives a
 * notice keeps its old records.
 */
class RemovalPropagationService(
    private val deviceKeyManager: DeviceKeyManager,
    private val signer: DeviceRemovalNoticeSigner,
    private val initialOwners: InitialOwnerTrustRepository,
    private val finalization: EnrollmentFinalizationRepository,
    private val agreementKeys: PeerAgreementKeyRepository,
    private val ratchet: ConversationRatchetService,
) {
    suspend fun propagate(
        familySpaceId: String,
        removedDeviceKeyId: String,
        nowEpochMillis: Long,
        lifetimeMillis: Long = DEFAULT_LIFETIME_MILLIS,
    ): RemovalPropagationResult {
        if (familySpaceId.isBlank() || removedDeviceKeyId.isBlank() || lifetimeMillis <= 0L) {
            return RemovalPropagationResult.InvalidRequest
        }
        if (nowEpochMillis < 0L) return RemovalPropagationResult.InvalidRequest

        val identity = try {
            deviceKeyManager.getPublicIdentity()
        } catch (_: Exception) {
            return RemovalPropagationResult.Unavailable
        } ?: return RemovalPropagationResult.NoDeviceIdentity

        val pinnedOwner = try {
            initialOwners.observeInitialOwners().first()
                .firstOrNull { it.familySpaceId == familySpaceId }
        } catch (_: Exception) {
            return RemovalPropagationResult.Unavailable
        } ?: return RemovalPropagationResult.NotTheOwner
        if (pinnedOwner.ownerDeviceKeyId != identity.keyId) {
            return RemovalPropagationResult.NotTheOwner
        }

        val recipients = try {
            finalization.observeAuthenticatedDevices(familySpaceId).first()
                .map { it.deviceKeyId }
                .filter { it != removedDeviceKeyId && it != identity.keyId }
                .distinct()
        } catch (_: Exception) {
            return RemovalPropagationResult.Unavailable
        }
        if (recipients.isEmpty()) return RemovalPropagationResult.NoRecipients

        val notice = try {
            signer.sign(
                familySpaceId = familySpaceId,
                removalId = UUID.randomUUID().toString(),
                removedDeviceKeyId = removedDeviceKeyId,
                ownerIdentity = identity,
                issuedAtEpochMillis = nowEpochMillis,
                expiresAtEpochMillis = nowEpochMillis + lifetimeMillis,
            )
        } catch (_: Exception) {
            return RemovalPropagationResult.Unavailable
        }
        val noticeText = SignedDeviceRemovalNoticeTextCodec.encode(notice)
        val plaintext = noticeText.toByteArray(Charsets.UTF_8)

        var skipped = 0
        val envelopes = recipients.mapNotNull { recipient ->
            val peerAgreementKey = agreementKeys.findAgreementKey(familySpaceId, recipient)
            if (peerAgreementKey == null) {
                skipped += 1
                return@mapNotNull null
            }
            try {
                val sealed = ratchet.seal(
                    familySpaceId = familySpaceId,
                    senderDeviceKeyId = identity.keyId,
                    recipientDeviceKeyId = recipient,
                    peerAgreementPublicKeyBytes = peerAgreementKey,
                    messageId = UUID.randomUUID().toString(),
                    sentAtEpochMillis = nowEpochMillis,
                    plaintext = plaintext,
                    contentType = MessageContentType.REMOVAL,
                )
                RemovalEnvelope(
                    peerDeviceKeyId = recipient,
                    sealedText = SealedMessageTextCodec.encode(sealed),
                )
            } catch (_: Exception) {
                skipped += 1
                null
            }
        }

        return RemovalPropagationResult.Propagated(
            removalId = notice.removalId,
            noticeText = noticeText,
            envelopes = envelopes,
            skippedPeers = skipped,
        )
    }

    companion object {
        /** Seven days, so an offline device can still receive the notice. */
        const val DEFAULT_LIFETIME_MILLIS = 7L * 24L * 60L * 60L * 1000L
    }
}

/** One sealed envelope for one remaining device. */
data class RemovalEnvelope(
    val peerDeviceKeyId: String,
    val sealedText: String,
)

sealed interface RemovalPropagationResult {
    /** One signed notice, sealed separately for every reachable remaining device. */
    data class Propagated(
        val removalId: String,
        val noticeText: String,
        val envelopes: List<RemovalEnvelope>,
        val skippedPeers: Int,
    ) : RemovalPropagationResult

    /** A blank family, device, lifetime, or time was passed. */
    data object InvalidRequest : RemovalPropagationResult

    /** This installation has no device identity yet. */
    data object NoDeviceIdentity : RemovalPropagationResult

    /** This device is not the pinned initial owner, so it may not send a notice. */
    data object NotTheOwner : RemovalPropagationResult

    /** No other device of this family is recorded here, so nothing was sent. */
    data object NoRecipients : RemovalPropagationResult

    /** Signing, sealing, or persistence failed; nothing was sent. */
    data object Unavailable : RemovalPropagationResult
}
