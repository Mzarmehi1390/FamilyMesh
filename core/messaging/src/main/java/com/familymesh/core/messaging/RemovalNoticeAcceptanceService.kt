package com.familymesh.core.messaging

import com.familymesh.core.common.domain.DeviceRemovalResult
import com.familymesh.core.common.domain.DeviceRemovalService
import com.familymesh.core.common.domain.InitialOwnerPinRepository
import com.familymesh.core.common.domain.InitialOwnerTrustRepository
import com.familymesh.core.crypto.DeviceRemovalNoticeVerifier
import com.familymesh.core.crypto.SignedDeviceRemovalNotice
import java.util.Base64
import kotlinx.coroutines.flow.first

/**
 * Applies one removal notice to this installation's records.
 *
 * The notice is accepted only when this device already pinned an initial owner
 * for that family, when the notice was signed by exactly that owner, when the
 * pinned owner key agrees if one is stored, and when the notice is inside its
 * window. The removal then runs through [DeviceRemovalService], which re-checks
 * the actor's authority and drops the device record together with its
 * conversation, keys, and chains.
 *
 * A notice for a device this installation does not know is
 * [RemovalNoticeAcceptanceResult.AlreadyRemoved] rather than an error, so a
 * replayed or repeated notice changes nothing. This is still not a distributed
 * revocation: a device that never receives the notice keeps its old records.
 */
class RemovalNoticeAcceptanceService(
    private val initialOwners: InitialOwnerTrustRepository,
    private val trustedOwners: InitialOwnerPinRepository,
    private val removal: DeviceRemovalService,
) {
    suspend fun accept(
        notice: SignedDeviceRemovalNotice,
        nowEpochMillis: Long,
    ): RemovalNoticeAcceptanceResult {
        val pinnedOwner = try {
            initialOwners.observeInitialOwners().first()
                .firstOrNull { it.familySpaceId == notice.familySpaceId }
        } catch (_: Exception) {
            return RemovalNoticeAcceptanceResult.Unavailable
        } ?: return RemovalNoticeAcceptanceResult.UnknownFamily

        if (!DeviceRemovalNoticeVerifier.verifySelfConsistent(notice)) {
            return RemovalNoticeAcceptanceResult.InvalidNotice
        }
        if (notice.ownerDeviceKeyId != pinnedOwner.ownerDeviceKeyId) {
            return RemovalNoticeAcceptanceResult.SignerIsNotThePinnedOwner
        }

        val pinnedKey = try {
            trustedOwners.observeTrustedOwners().first()
                .firstOrNull { it.familySpaceId == notice.familySpaceId }
        } catch (_: Exception) {
            return RemovalNoticeAcceptanceResult.Unavailable
        }
        if (pinnedKey != null) {
            val pinnedKeyBytes = try {
                Base64.getDecoder().decode(pinnedKey.ownerPublicKeyBase64)
            } catch (_: IllegalArgumentException) {
                return RemovalNoticeAcceptanceResult.Unavailable
            }
            if (!DeviceRemovalNoticeVerifier.verify(notice, pinnedKeyBytes)) {
                return RemovalNoticeAcceptanceResult.InvalidNotice
            }
        }

        if (!DeviceRemovalNoticeVerifier.isInsideWindow(notice, nowEpochMillis)) {
            return RemovalNoticeAcceptanceResult.NoticeExpired
        }

        return when (
            removal.remove(
                familySpaceId = notice.familySpaceId,
                actorDeviceKeyId = notice.ownerDeviceKeyId,
                targetDeviceKeyId = notice.removedDeviceKeyId,
            )
        ) {
            DeviceRemovalResult.Removed -> RemovalNoticeAcceptanceResult.Removed(
                removalId = notice.removalId,
                removedDeviceKeyId = notice.removedDeviceKeyId,
            )
            DeviceRemovalResult.TargetNotFound -> RemovalNoticeAcceptanceResult.AlreadyRemoved(
                removedDeviceKeyId = notice.removedDeviceKeyId,
            )
            DeviceRemovalResult.NotAuthorized,
            DeviceRemovalResult.TargetIsOwner,
            DeviceRemovalResult.SelfRemovalRefused,
            -> RemovalNoticeAcceptanceResult.Refused
        }
    }
}

sealed interface RemovalNoticeAcceptanceResult {
    /** The device record and its message state were removed here. */
    data class Removed(
        val removalId: String,
        val removedDeviceKeyId: String,
    ) : RemovalNoticeAcceptanceResult

    /** This installation had no record of that device; nothing changed. */
    data class AlreadyRemoved(
        val removedDeviceKeyId: String,
    ) : RemovalNoticeAcceptanceResult

    /** This installation never pinned an initial owner for that family. */
    data object UnknownFamily : RemovalNoticeAcceptanceResult

    /** The signature, the embedded key, or a field did not verify. */
    data object InvalidNotice : RemovalNoticeAcceptanceResult

    /** A different device is the pinned initial owner here. */
    data object SignerIsNotThePinnedOwner : RemovalNoticeAcceptanceResult

    /** The notice is outside its window now. */
    data object NoticeExpired : RemovalNoticeAcceptanceResult

    /** The owner's local authority check refused the removal. */
    data object Refused : RemovalNoticeAcceptanceResult

    /** Persistence failed; nothing changed. */
    data object Unavailable : RemovalNoticeAcceptanceResult
}
