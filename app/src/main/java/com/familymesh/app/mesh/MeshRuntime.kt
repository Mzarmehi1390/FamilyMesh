package com.familymesh.app.mesh

import android.content.Context
import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.crypto.AgreementKeyBindingTextCodec
import com.familymesh.core.crypto.MessageCipherSuite
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.messaging.AgreementKeyAcceptanceResult
import com.familymesh.core.messaging.AgreementKeyAcceptanceService
import com.familymesh.core.messaging.AgreementKeyRotationResult
import com.familymesh.core.messaging.AgreementKeyRotationService
import com.familymesh.core.messaging.ConversationRatchetService
import com.familymesh.core.messaging.MessageDeliveryService
import com.familymesh.core.messaging.MessageReceiveService
import com.familymesh.core.messaging.MessageReceiptService
import com.familymesh.core.messaging.MessageSendService
import com.familymesh.core.messaging.RekeySendResult
import com.familymesh.core.transport.BleMeshTransport
import com.familymesh.core.transport.MeshTransport
import com.familymesh.core.transport.WifiDirectMeshTransport
import java.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Owns the one radio transport of this installation and the services that run
 * over it.
 *
 * The transport needs the local device key ID, which only exists after the
 * setup flow has provisioned the identity, so it is created on first start
 * rather than in the dependency graph. One radio runs at a time: the caller
 * chooses Bluetooth LE or Wi-Fi Direct, and the first choice is kept for the
 * life of this runtime.
 */
class MeshRuntime(
    private val context: Context,
    private val deviceKeyManager: DeviceKeyManager,
    private val cipherSuite: MessageCipherSuite,
    private val repository: MessagingRepository,
    private val agreementKeys: PeerAgreementKeyRepository,
    private val agreementKeyAcceptanceService: AgreementKeyAcceptanceService,
    private val ratchet: ConversationRatchetService,
    private val rotationService: AgreementKeyRotationService,
    private val finalization: EnrollmentFinalizationRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var retryJob: Job? = null
    private var transport: MeshTransport? = null
    private var radio: MeshRadio? = null
    private var sendService: MessageSendService? = null
    private var receiveService: MessageReceiveService? = null
    private var deliveryService: MessageDeliveryService? = null
    private var receiptService: MessageReceiptService? = null

    val acceptanceService: AgreementKeyAcceptanceService
        get() = agreementKeyAcceptanceService

    /** The radio this runtime carries, once a transport was created. */
    fun activeRadio(): MeshRadio? = radio

    /** The transport that is already running, whoever started it. */
    fun activeTransport(): MeshTransport? = transport

    /** Returns null when this installation has no device identity yet. */
    suspend fun start(radio: MeshRadio = MeshRadio.BLUETOOTH_LE): MeshTransport? {
        val identity = deviceKeyManager.getPublicIdentity() ?: return null
        // One radio runs until stop(): asking for the other one returns null
        // instead of silently handing back the transport already running.
        val existing = transport
        if (existing != null && this.radio != radio) return null
        val current = existing
            ?: createTransport(radio, identity.keyId).also {
                transport = it
                this.radio = radio
            }
        val sender = MessageSendService(
            transport = current,
            cipherSuite = cipherSuite,
            repository = repository,
            deviceKeyManager = deviceKeyManager,
            ratchet = ratchet,
        )
        sendService = sender
        receiveService = MessageReceiveService(
            cipherSuite = cipherSuite,
            repository = repository,
            agreementKeys = agreementKeys,
            deviceKeyManager = deviceKeyManager,
            ratchet = ratchet,
        )
        deliveryService = MessageDeliveryService(repository, agreementKeys, sender)
        receiptService = MessageReceiptService(
            transport = current,
            cipherSuite = cipherSuite,
            deviceKeyManager = deviceKeyManager,
            ratchet = ratchet,
        )
        current.start()
        if (retryJob == null) {
            retryJob = scope.launch {
                while (isActive) {
                    delay(RETRY_INTERVAL_MILLIS)
                    runCatching { deliveryService?.flushAll() }
                }
            }
        }
        return current
    }

    suspend fun stop() {
        retryJob?.cancel()
        retryJob = null
        transport?.stop()
        // Dropping the transport lets the next start create one for either
        // radio; the services are rebuilt for whatever transport runs next.
        transport = null
        radio = null
        sendService = null
        receiveService = null
        deliveryService = null
        receiptService = null
    }

    fun sendService(): MessageSendService? = sendService

    fun receiveService(): MessageReceiveService? = receiveService

    fun deliveryService(): MessageDeliveryService? = deliveryService

    fun receiptService(): MessageReceiptService? = receiptService

    /**
     * Applies one rotated binding from a `REKEY` message (ADR 0035): verifies
     * it against the sender's trusted device signing key, replaces the stored
     * key, and drops the pair's chains.
     */
    suspend fun applyRekey(
        familySpaceId: String,
        senderDeviceKeyId: String,
        bindingText: String,
        nowEpochMillis: Long,
    ): Boolean {
        val device = runCatching {
            finalization.observeAuthenticatedDevices(familySpaceId)
                .first()
                .firstOrNull { it.deviceKeyId == senderDeviceKeyId }
        }.getOrNull() ?: return false
        val signingKey = runCatching {
            Base64.getDecoder().decode(device.publicKeyBase64)
        }.getOrNull() ?: return false
        val binding = runCatching {
            AgreementKeyBindingTextCodec.decode(bindingText.trim())
        }.getOrNull() ?: return false
        return agreementKeyAcceptanceService.acceptRekey(
            familySpaceId = familySpaceId,
            deviceKeyId = senderDeviceKeyId,
            deviceSigningPublicKeyBytes = signingKey,
            binding = binding,
            nowEpochMillis = nowEpochMillis,
        ) is AgreementKeyAcceptanceResult.Stored
    }

    /**
     * Runs one two-phase rotation and announces it to the remaining devices
     * (ADR 0035). The key is committed only when at least one peer received
     * the binding; with nobody reachable the prepared key is dropped and the
     * old key stays active.
     */
    suspend fun rotateAndBroadcast(familySpaceId: String, nowEpochMillis: Long): Int {
        val prepared = rotationService.prepare(familySpaceId, nowEpochMillis)
        val bindingText = (prepared as? AgreementKeyRotationResult.Prepared)?.bindingText
            ?: return -1
        val sender = sendService()
        if (sender == null) {
            rotationService.discard()
            return -1
        }
        val ownKeyId = deviceKeyManager.getPublicIdentity()?.keyId
        var delivered = 0
        val peers = runCatching {
            finalization.observeAuthenticatedDevices(familySpaceId).first()
        }.getOrDefault(emptyList())
        for (peer in peers) {
            if (peer.deviceKeyId == ownKeyId) continue
            val peerKey = agreementKeys.findAgreementKey(familySpaceId, peer.deviceKeyId)
                ?: continue
            if (sender.sendRekey(
                    familySpaceId = familySpaceId,
                    peerDeviceKeyId = peer.deviceKeyId,
                    peerAgreementPublicKeyBytes = peerKey,
                    bindingText = bindingText,
                    sentAtEpochMillis = nowEpochMillis,
                ) == RekeySendResult.Delivered
            ) {
                delivered += 1
            }
        }
        if (delivered > 0) {
            rotationService.commit(familySpaceId)
        } else {
            rotationService.discard()
        }
        return delivered
    }

    private fun createTransport(radio: MeshRadio, localDeviceKeyId: String): MeshTransport =
        when (radio) {
            MeshRadio.BLUETOOTH_LE -> BleMeshTransport(context, localDeviceKeyId)
            MeshRadio.WIFI_DIRECT -> WifiDirectMeshTransport(context, localDeviceKeyId)
        }

    private companion object {
        const val RETRY_INTERVAL_MILLIS = 30_000L
    }
}

/** The serverless link this installation can carry. */
enum class MeshRadio {
    BLUETOOTH_LE,
    WIFI_DIRECT,
}
