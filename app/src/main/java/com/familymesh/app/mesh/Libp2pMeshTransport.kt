package com.familymesh.app.mesh

import android.content.Context
import com.familymesh.core.transport.MeshInboundPayload
import com.familymesh.core.transport.MeshPeer
import com.familymesh.core.transport.MeshSendResult
import com.familymesh.core.transport.MeshTransport
import com.familymesh.core.transport.MeshTransportState
import golib.Golib
import golib.MobileConnectionHandler
import golib.MobileMessageHandler
import golib.MobileTopicMessageHandler
import golib.P2PNode
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The serverless internet transport (ADR 0040): the same libp2p build the
 * open-source Zemzeme app ships, wrapped as a [MeshTransport]. Devices find
 * each other through the public DHT bootstrap network — no relay server of
 * our own, nothing to configure — and every family shares one GossipSub
 * topic, so a message reaches a member through the topic mesh even when the
 * two devices are in different countries.
 *
 * The wire payload is `FMW1|<device key ID>|<base64 sealed envelope>`: the
 * device key ID rides outside the sealed bytes, because a libp2p peer ID is
 * not the identity the message layer verifies. The claim stays untrusted —
 * confidentiality and authenticity remain the sealed envelope's alone.
 *
 * One topic exists per family (`fm1-<family space ID>`), read from the
 * family list when the transport starts. An empty-payload announce rides the
 * same topic periodically, so members learn which libp2p peer ID carries
 * which device key ID even before any envelope flows.
 */
class Libp2pMeshTransport(
    context: Context,
    private val localDeviceKeyId: String,
    private val topics: suspend () -> List<String>,
) : MeshTransport {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateFlow = MutableStateFlow(MeshTransportState.STOPPED)
    private val peersFlow = MutableStateFlow<List<MeshPeer>>(emptyList())
    private val inboundChannel = Channel<MeshInboundPayload>(capacity = INBOUND_CAPACITY)

    private var node: P2PNode? = null
    private var topicNames: List<String> = emptyList()
    private var announceJob: Job? = null

    /** Device key ID to libp2p peer ID, learned from every inbound wire line. */
    private val keyIdToPeerId = ConcurrentHashMap<String, String>()
    private val lastSeen = ConcurrentHashMap<String, Long>()

    /** Duplicate suppression: gossip can deliver one envelope more than once. */
    private val recentHashes = object : LinkedHashSet<Int>() {
        override fun add(element: Int): Boolean {
            if (size >= RECENT_HASH_CAPACITY) {
                val iterator = iterator()
                if (iterator.hasNext()) {
                    iterator.next()
                    iterator.remove()
                }
            }
            return super.add(element)
        }
    }

    override val state: Flow<MeshTransportState> = stateFlow.asStateFlow()

    override fun observePeers(): Flow<List<MeshPeer>> = peersFlow.asStateFlow()

    override fun observeInbound(): Flow<MeshInboundPayload> = inboundChannel.receiveAsFlow()

    override suspend fun start() {
        if (stateFlow.value == MeshTransportState.RUNNING) return
        stateFlow.value = MeshTransportState.STOPPED
        try {
            val newNode = withContext(Dispatchers.IO) {
                val created = try {
                    Golib.createP2PNodeWithProfileAndMode(obtainKey(), 0, "mobile_client", false)
                } catch (_: Exception) {
                    Golib.newP2PNode(obtainKey(), 0)
                }
                created.setMessageHandler(object : MobileMessageHandler {
                    override fun onMessage(peerID: String?, message: String?) {
                        if (peerID == null || message == null) return
                        scope.launch { handleWire(peerID, message) }
                    }
                })
                created.setTopicMessageHandler(object : MobileTopicMessageHandler {
                    override fun onTopicMessage(
                        topicName: String?,
                        senderID: String?,
                        message: String?,
                        timestamp: Long,
                    ) {
                        if (senderID == null || message == null) return
                        scope.launch { handleWire(senderID, message) }
                    }
                })
                created.setConnectionHandler(object : MobileConnectionHandler {
                    override fun onConnected(peerID: String?) {
                        peerID?.let { markPeerSeen(it) }
                    }

                    override fun onDisconnected(peerID: String?) = Unit
                })
                created.start()
                created
            }
            node = newNode
            // One topic per family; the family list is read once, at start.
            topicNames = topics().map { TOPIC_PREFIX + it }
            withContext(Dispatchers.IO) {
                topicNames.forEach { topic ->
                    runCatching { newNode.subscribeTopic(topic) }
                    runCatching { newNode.refreshTopicPeers(topic) }
                }
            }
            stateFlow.value = MeshTransportState.RUNNING
            startAnnounceLoop()
        } catch (_: Exception) {
            runCatching { node?.stop() }
            node = null
            stateFlow.value = MeshTransportState.FAILED
        }
    }

    override suspend fun stop() {
        announceJob?.cancel()
        announceJob = null
        val current = node
        node = null
        runCatching { current?.stop() }
        topicNames = emptyList()
        keyIdToPeerId.clear()
        lastSeen.clear()
        synchronized(recentHashes) { recentHashes.clear() }
        peersFlow.value = emptyList()
        stateFlow.value = MeshTransportState.STOPPED
    }

    override suspend fun send(peerDeviceKeyId: String, payload: ByteArray): MeshSendResult {
        if (stateFlow.value != MeshTransportState.RUNNING) return MeshSendResult.PeerUnavailable
        if (payload.isEmpty() || payload.size > MAX_PAYLOAD_BYTES) {
            return MeshSendResult.PayloadRejected
        }
        val peerId = keyIdToPeerId[peerDeviceKeyId] ?: return MeshSendResult.PeerUnavailable
        val current = node ?: return MeshSendResult.PeerUnavailable
        val wire = P2pWire.encode(localDeviceKeyId, payload)
        return try {
            withContext(Dispatchers.IO) {
                // connectAndSendMessage discovers the peer through the DHT
                // when no stream is open yet, then sends over it.
                current.connectAndSendMessage(peerId, wire)
            }
            MeshSendResult.Sent
        } catch (_: Exception) {
            MeshSendResult.PeerUnavailable
        }
    }

    private fun obtainKey(): String {
        prefs.getString(KEY_PRIVATE_KEY, null)?.let { return it }
        val generated = Golib.generateNewKey()
        prefs.edit().putString(KEY_PRIVATE_KEY, generated).apply()
        return generated
    }

    private suspend fun handleWire(senderPeerId: String, wire: String) {
        val decoded = try {
            P2pWire.decode(wire.trim())
        } catch (_: Exception) {
            null
        } ?: return
        val (senderKeyId, payload) = decoded
        if (senderKeyId == localDeviceKeyId) return
        keyIdToPeerId[senderKeyId] = senderPeerId
        lastSeen[senderKeyId] = System.currentTimeMillis()
        if (payload.isNotEmpty()) {
            val hash = payload.contentHashCode()
            val fresh = synchronized(recentHashes) { recentHashes.add(hash) }
            if (fresh) {
                inboundChannel.trySend(
                    MeshInboundPayload(peerDeviceKeyId = senderKeyId, payload = payload),
                )
            }
        }
        publishPeers()
    }

    private fun markPeerSeen(peerId: String) {
        // A connection event alone carries no device key ID; the mapping
        // fills in with the first wire line from that peer.
        val claimed = keyIdToPeerId.entries.firstOrNull { it.value == peerId }?.key ?: return
        lastSeen[claimed] = System.currentTimeMillis()
        publishPeers()
    }

    private fun publishPeers() {
        peersFlow.value = keyIdToPeerId.keys
            .mapNotNull { keyId ->
                lastSeen[keyId]?.let { MeshPeer(keyId, it) }
            }
            .sortedBy { it.deviceKeyId }
    }

    private fun startAnnounceLoop() {
        announceJob = scope.launch {
            while (isActive && stateFlow.value == MeshTransportState.RUNNING) {
                val current = node
                if (current != null) {
                    withContext(Dispatchers.IO) {
                        topicNames.forEach { topic ->
                            runCatching { current.subscribeTopic(topic) }
                            runCatching {
                                current.publishToTopic(
                                    topic,
                                    P2pWire.encode(localDeviceKeyId, ByteArray(0)),
                                )
                            }
                            runCatching { current.refreshTopicPeers(topic) }
                        }
                    }
                }
                delay(ANNOUNCE_INTERVAL_MILLIS)
            }
        }
    }

    /** The bounded wire line over a libp2p message: a key ID and a payload. */
    object P2pWire {
        const val VERSION_PREFIX = "FMW1"

        fun encode(deviceKeyId: String, payload: ByteArray): String =
            "$VERSION_PREFIX|$deviceKeyId|" + Base64.getEncoder().encodeToString(payload)

        /** Returns null for any line that is not exactly one wire message. */
        fun decode(wire: String): Pair<String, ByteArray>? {
            val parts = wire.split('|', limit = 3)
            if (parts.size != 3 || parts[0] != VERSION_PREFIX) return null
            val keyId = parts[1]
            if (keyId.isBlank() || keyId.length > MeshPeer.MAX_ID_LENGTH) return null
            val payload = try {
                Base64.getDecoder().decode(parts[2])
            } catch (_: IllegalArgumentException) {
                return null
            }
            if (payload.size > MAX_PAYLOAD_BYTES) return null
            return keyId to payload
        }
    }

    companion object {
        const val TOPIC_PREFIX = "fm1-"
        const val MAX_PAYLOAD_BYTES = 131_072
        private const val PREFS_NAME = "fm_p2p_prefs"
        private const val KEY_PRIVATE_KEY = "p2p_private_key"
        private const val INBOUND_CAPACITY = 64
        private const val ANNOUNCE_INTERVAL_MILLIS = 15_000L
        private const val RECENT_HASH_CAPACITY = 512
    }
}
