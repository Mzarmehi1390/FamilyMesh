package com.familymesh.app.mesh

import android.content.Context
import com.familymesh.app.R
import com.familymesh.core.common.domain.EnrollmentFinalizationRepository
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.messaging.MessagingRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.crypto.AgreementKeyBindingTextCodec
import com.familymesh.core.crypto.MessageCipherSuite
import com.familymesh.core.crypto.SignedDeviceRemovalNoticeTextCodec
import com.familymesh.core.identity.DeviceKeyManager
import com.familymesh.core.crypto.SealedMessageTextCodec
import com.familymesh.core.messaging.AgreementKeyAcceptanceResult
import com.familymesh.core.messaging.AgreementKeyAcceptanceService
import com.familymesh.core.messaging.AgreementKeyRotationResult
import com.familymesh.core.messaging.AgreementKeyRotationService
import com.familymesh.core.messaging.ConversationRatchetService
import com.familymesh.core.messaging.IncomingMessageResult
import com.familymesh.core.messaging.MeshRelayFrame
import com.familymesh.core.messaging.MessageDeliveryService
import com.familymesh.core.messaging.MessageReceiveService
import com.familymesh.core.messaging.MessageReceiptService
import com.familymesh.core.messaging.MessageSendService
import com.familymesh.core.messaging.ReceiptSendResult
import com.familymesh.core.messaging.RekeySendResult
import com.familymesh.core.messaging.RemovalNoticeAcceptanceResult
import com.familymesh.core.messaging.RemovalNoticeAcceptanceService
import com.familymesh.core.transport.BleMeshTransport
import com.familymesh.core.transport.InternetRelayTransport
import com.familymesh.core.transport.LanTcpMeshTransport
import com.familymesh.core.transport.MeshInboundPayload
import com.familymesh.core.transport.MeshSendResult
import com.familymesh.core.transport.MeshTransport
import com.familymesh.core.transport.MeshTransportState
import com.familymesh.app.mesh.Libp2pMeshTransport
import com.familymesh.core.transport.WifiDirectMeshTransport
import java.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Owns the one radio transport of this installation and the services that run
 * over it.
 *
 * The transport needs the local device key ID, which only exists after the
 * setup flow has provisioned the identity, so it is created on first start
 * rather than in the dependency graph. One radio runs at a time: the caller
 * chooses Bluetooth LE or Wi-Fi Direct, and the first choice is kept for the
 * life of this runtime.
 *
 * This class is the only consumer of the transport's inbound flow. The
 * foreground service and an open chat screen both reach the same loop here, so
 * every payload is handled exactly once, and a screen learns what happened from
 * [events] instead of reading the wire itself.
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
    private val familySpaces: FamilySpaceRepository,
    private val noticeAcceptance: RemovalNoticeAcceptanceService,
    /** The relay endpoint source; a blank or absent endpoint fails closed. */
    private val relayEndpointSource: RelayEndpointSource,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val eventFlow = MutableSharedFlow<MeshEvent>(extraBufferCapacity = EVENT_BUFFER)
    private val pairingFlow = MutableSharedFlow<PairingArtifact>(extraBufferCapacity = EVENT_BUFFER)
    private val seenRelays = LinkedHashSet<String>()
    private var inboundJob: Job? = null
    private var retryJob: Job? = null
    private var transport: MeshTransport? = null
    private var radio: MeshRadio? = null
    private var sendService: MessageSendService? = null
    private var receiveService: MessageReceiveService? = null
    private var deliveryService: MessageDeliveryService? = null
    private var receiptService: MessageReceiptService? = null

    /** What the inbound loop did with a payload, for a screen that is open. */
    val events: SharedFlow<MeshEvent> = eventFlow.asSharedFlow()

    /**
     * Signed pairing artifacts arriving on a link, dispatched to the pairing
     * UI instead of the message pipeline (ADR 0042): a join code, an owner
     * decision, or an acceptance — each a signed public text that verifies
     * itself, so it travels unsealed by design.
     */
    val pairingMessages: SharedFlow<PairingArtifact> = pairingFlow.asSharedFlow()

    /**
     * Sends one signed pairing artifact to one peer over the active link.
     * False means the peer's link is not up yet; the caller retries.
     */
    suspend fun sendPairingArtifact(peerDeviceKeyId: String, text: String): Boolean {
        val current = transport ?: return false
        return current.send(peerDeviceKeyId, text.toByteArray(Charsets.UTF_8)) ==
            MeshSendResult.Sent
    }

    /** The peer whose chat is on screen: a message from it raises no notification. */
    @Volatile
    var viewedPeerDeviceKeyId: String? = null

    val acceptanceService: AgreementKeyAcceptanceService
        get() = agreementKeyAcceptanceService

    /** The radio this runtime carries, once a transport was created. */
    fun activeRadio(): MeshRadio? = radio

    /** The transport that is already running, whoever started it. */
    fun activeTransport(): MeshTransport? = transport

    /**
     * Starts the radio and the inbound loop, or reuses the ones already running.
     *
     * Returns null when this installation has no device identity, the other
     * radio already runs, or this radio did not come up. A transport that failed
     * is kept, so a later call retries the same radio.
     */
    suspend fun start(radio: MeshRadio = MeshRadio.BLUETOOTH_LE): MeshTransport? = lock.withLock {
        val identity = deviceKeyManager.getPublicIdentity() ?: return@withLock null
        // One radio runs until stop(): asking for the other one returns null
        // instead of silently handing back the transport already running.
        val existing = transport
        if (existing != null && this.radio != radio) return@withLock null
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
        if (current.state.first() != MeshTransportState.RUNNING) return@withLock null
        if (inboundJob?.isActive != true) {
            inboundJob = scope.launch { receiveInbound(current) }
        }
        if (retryJob == null) {
            retryJob = scope.launch {
                while (isActive) {
                    delay(RETRY_INTERVAL_MILLIS)
                    runCatching { deliveryService?.flushAll() }
                }
            }
        }
        current
    }

    suspend fun stop() {
        lock.withLock {
            retryJob?.cancel()
            retryJob = null
            inboundJob?.cancel()
            inboundJob = null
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
    }

    fun sendService(): MessageSendService? = sendService

    fun receiveService(): MessageReceiveService? = receiveService

    fun deliveryService(): MessageDeliveryService? = deliveryService

    fun receiptService(): MessageReceiptService? = receiptService

    /**
     * Sends one sealed read receipt to the peer (ADR 0024 extension): the peer
     * may mark the outgoing messages sent at or before the watermark READ.
     * Best effort, like every receipt — an unreachable peer misses it, and the
     * next time this chat opens the receipt is sent again.
     */
    suspend fun sendReadReceipt(
        familySpaceId: String,
        peerDeviceKeyId: String,
        readUpToEpochMillis: Long,
    ): Boolean {
        val service = receiptService ?: return false
        if (peerDeviceKeyId.isBlank()) return false
        val peerKey = agreementKeys.findAgreementKey(familySpaceId, peerDeviceKeyId)
            ?: return false
        return service.sendReadReceipt(
            familySpaceId = familySpaceId,
            peerDeviceKeyId = peerDeviceKeyId,
            peerAgreementPublicKeyBytes = peerKey,
            readUpToEpochMillis = readUpToEpochMillis,
        ) is ReceiptSendResult.Sent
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

    /**
     * The one loop that reads the transport. Every payload is routed first
     * (ADR 0041): a relay record or an envelope whose header names another
     * member rides onward through the remaining links; only a record for
     * this device reaches the decrypt loop. Each family is tried in turn;
     * a family that does not match returns [IncomingMessageResult.OtherFamily]
     * before anything is decrypted.
     */
    private suspend fun receiveInbound(current: MeshTransport) {
        current.observeInbound().collect { inbound ->
            val receivedAt = System.currentTimeMillis()
            when (val route = route(inbound)) {
                is Route.ForSelf -> handleForSelf(route, receivedAt)
                is Route.Forward -> forward(current, inbound.peerDeviceKeyId, route)
                Route.Drop -> Unit
            }
        }
    }

    /** What this device does with one inbound payload. */
    private sealed interface Route {
        /** The envelope is addressed to this device; it enters the decrypt loop. */
        data class ForSelf(val inbound: MeshInboundPayload) : Route

        /** The envelope is for another member; the record rides onward. */
        data class Forward(val record: ByteArray, val recipientKeyId: String) : Route

        /** The journey is over, the copy is a repeat, or the record is malformed. */
        data object Drop : Route
    }

    private suspend fun route(inbound: MeshInboundPayload): Route {
        val localKeyId = runCatching { deviceKeyManager.getPublicIdentity()?.keyId }
            .getOrNull() ?: return Route.Drop
        var payload = inbound.payload
        var ttl = DEFAULT_HOP_TTL
        var relayed = false
        if (MeshRelayFrame.isRelayRecord(payload)) {
            val record = MeshRelayFrame.decode(payload) ?: return Route.Drop
            payload = record.payloadBytes
            ttl = record.ttl
            relayed = true
        }
        val header = try {
            SealedMessageTextCodec.decode(String(payload, Charsets.UTF_8))
        } catch (_: Exception) {
            null
        }
        if (header == null) {
            // A signed pairing artifact rides the link unsealed on purpose
            // (ADR 0042): it verifies itself, so it goes to the pairing UI.
            val text = String(payload, Charsets.UTF_8).trim()
            if (text.startsWith("FMJOIN1.") ||
                text.startsWith("FMOD1.") ||
                text.startsWith("FMJA1.")
            ) {
                pairingFlow.tryEmit(PairingArtifact(inbound.peerDeviceKeyId, text))
                return Route.Drop
            }
            // Not a sealed envelope this device can route: the decrypt loop
            // reports it, exactly as it did before relaying existed.
            return Route.ForSelf(inbound)
        }
        if (header.recipientDeviceKeyId == localKeyId) {
            // A relay record arrives through the relayer's link, so its claim
            // cannot be the author; the envelope's own binding is what the
            // receive loop verifies, and that binding names the author.
            val claim = if (relayed) {
                header.senderDeviceKeyId
            } else {
                inbound.peerDeviceKeyId
            }
            return Route.ForSelf(MeshInboundPayload(claim, payload))
        }
        if (ttl <= 0) return Route.Drop
        val marker = header.recipientDeviceKeyId + "|" + header.messageId
        if (!markRelayed(marker)) return Route.Drop
        return Route.Forward(
            MeshRelayFrame.encode(ttl - 1, payload),
            header.recipientDeviceKeyId,
        )
    }

    private suspend fun handleForSelf(
        route: Route.ForSelf,
        receivedAt: Long,
    ) {
        val receiver = receiveService ?: return
        val claim = route.inbound.peerDeviceKeyId
        for (familySpaceId in familyIds()) {
            val result = receiver.receive(
                familySpaceId = familySpaceId,
                inbound = route.inbound,
                nowEpochMillis = receivedAt,
            )
            if (result is IncomingMessageResult.OtherFamily) continue
            handle(familySpaceId, claim, result, receivedAt)
            return
        }
    }

    /** Sends one relayed copy to every link except the one it came from. */
    private suspend fun forward(
        current: MeshTransport,
        lastHopDeviceKeyId: String,
        route: Route.Forward,
    ) {
        val peers = runCatching { current.observePeers().first() }.getOrDefault(emptyList())
        for (peer in peers) {
            if (peer.deviceKeyId == lastHopDeviceKeyId) continue
            current.send(peer.deviceKeyId, route.record)
        }
    }

    private fun markRelayed(marker: String): Boolean = synchronized(seenRelays) {
        if (!seenRelays.add(marker)) return false
        if (seenRelays.size > SEEN_RELAY_CAPACITY) {
            val iterator = seenRelays.iterator()
            if (iterator.hasNext()) {
                iterator.next()
                iterator.remove()
            }
        }
        return true
    }

    private suspend fun familyIds(): List<String> =
        runCatching { familySpaces.observeFamilySpaces().first() }
            .getOrDefault(emptyList())
            .map { it.id }

    private suspend fun handle(
        familySpaceId: String,
        peerDeviceKeyId: String,
        result: IncomingMessageResult,
        receivedAt: Long,
    ) {
        when (result) {
            is IncomingMessageResult.Stored -> {
                val sender = result.message.senderDeviceKeyId
                if (sender != viewedPeerDeviceKeyId) notifyMessage(familySpaceId, sender)
                val peerKey = agreementKeys.findAgreementKey(familySpaceId, sender)
                if (peerKey != null) {
                    receiptService?.sendReceipt(
                        familySpaceId = familySpaceId,
                        peerDeviceKeyId = sender,
                        peerAgreementPublicKeyBytes = peerKey,
                        messageId = result.message.id,
                        receivedAtEpochMillis = System.currentTimeMillis(),
                    )
                }
                eventFlow.emit(MeshEvent.MessageStored)
            }
            is IncomingMessageResult.ReceiptApplied ->
                eventFlow.emit(MeshEvent.ReceiptApplied)
            is IncomingMessageResult.ReadApplied ->
                eventFlow.emit(MeshEvent.ReceiptApplied)
            is IncomingMessageResult.RekeyReceived ->
                eventFlow.emit(
                    MeshEvent.RekeyApplied(
                        applyRekey(familySpaceId, peerDeviceKeyId, result.bindingText, receivedAt),
                    ),
                )
            is IncomingMessageResult.RemovalNoticeReceived ->
                eventFlow.emit(
                    MeshEvent.RemovalHandled(acceptRemoval(familySpaceId, result.noticeText, receivedAt)),
                )
            else -> Unit
        }
    }

    /**
     * Applies one rotated binding from a `REKEY` message (ADR 0035): verifies
     * it against the sender's trusted device signing key, replaces the stored
     * key, and drops the pair's chains.
     */
    private suspend fun applyRekey(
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
     * Applies a removal notice from the pinned owner. When this device is the
     * one removed, the remaining pairs are rekeyed off the loop, so the next
     * payload is not held up by the sends.
     */
    private suspend fun acceptRemoval(
        familySpaceId: String,
        noticeText: String,
        nowEpochMillis: Long,
    ): RemovalNoticeAcceptanceResult? {
        val notice = runCatching { SignedDeviceRemovalNoticeTextCodec.decode(noticeText) }
            .getOrNull() ?: return null
        val result = noticeAcceptance.accept(notice = notice, nowEpochMillis = nowEpochMillis)
        if (result is RemovalNoticeAcceptanceResult.Removed) {
            scope.launch { rotateAndBroadcast(familySpaceId, System.currentTimeMillis()) }
        }
        return result
    }

    private suspend fun notifyMessage(familySpaceId: String, senderDeviceKeyId: String) {
        val devices = runCatching {
            finalization.observeAuthenticatedDevices(familySpaceId).first()
        }.getOrDefault(emptyList())
        val name = devices.firstOrNull { it.deviceKeyId == senderDeviceKeyId }
            ?.displayName
            ?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.notification_message_unknown)
        MeshNotifications.notifyMessage(
            context = context,
            peerName = name,
            body = context.getString(R.string.notification_message_text),
        )
    }

    private suspend fun createTransport(radio: MeshRadio, localDeviceKeyId: String): MeshTransport =
        when (radio) {
            MeshRadio.BLUETOOTH_LE -> BleMeshTransport(context, localDeviceKeyId)
            MeshRadio.WIFI_DIRECT -> WifiDirectMeshTransport(context, localDeviceKeyId)
            MeshRadio.LAN_TCP -> LanTcpMeshTransport(localDeviceKeyId)
            MeshRadio.P2P -> Libp2pMeshTransport(context, localDeviceKeyId) { familyIds() }
            MeshRadio.INTERNET_RELAY -> {
                val endpoint = relayEndpointSource.invoke()
                    ?: throw IllegalStateException("No relay endpoint is configured.")
                InternetRelayTransport(endpoint, localDeviceKeyId)
            }
    }

    private companion object {
        const val RETRY_INTERVAL_MILLIS = 30_000L
        const val EVENT_BUFFER = 16
        const val DEFAULT_HOP_TTL = 3
        const val SEEN_RELAY_CAPACITY = 512
    }
}

/** One signed pairing artifact that arrived on a link (ADR 0042). */
data class PairingArtifact(
    val senderDeviceKeyId: String,
    val text: String,
)

/** The serverless link this installation can carry. */
enum class MeshRadio {
    BLUETOOTH_LE,
    WIFI_DIRECT,

    /**
     * The direct local-network tunnel (ADR 0039): UDP discovery on one
     * Wi-Fi and a TCP tunnel per found device. No server, no configuration;
     * it reaches only devices on the same network.
     */
    LAN_TCP,

    /**
     * The direct internet path (ADR 0040): libp2p DHT discovery on public
     * bootstrap nodes and one GossipSub topic per family. No relay server of
     * our own, nothing to configure.
     */
    P2P,

    /**
     * The internet relay (ADR 0038). Requires a configured endpoint; without
     * one, `start()` fails closed and the other radios stay the way to talk.
     */
    INTERNET_RELAY,
}

/** What the inbound loop did with one payload, for an open screen to show. */
sealed interface MeshEvent {
    /** A message was authenticated and stored. */
    data object MessageStored : MeshEvent

    /** A sealed receipt confirmed one outgoing message. */
    data object ReceiptApplied : MeshEvent

    /** A rotated key was applied (true) or refused (false). */
    data class RekeyApplied(val applied: Boolean) : MeshEvent

    /** A removal notice was handled; null means it could not be decoded. */
    data class RemovalHandled(val result: RemovalNoticeAcceptanceResult?) : MeshEvent
}
