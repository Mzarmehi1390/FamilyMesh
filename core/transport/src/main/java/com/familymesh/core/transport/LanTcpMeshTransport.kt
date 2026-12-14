package com.familymesh.core.transport

import java.io.InputStream
import java.io.OutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.security.SecureRandom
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The serverless local-network transport: two phones on one Wi-Fi find each
 * other by themselves and open a direct TCP tunnel — no server, no relay, no
 * endpoint to configure.
 *
 * Discovery is a small UDP broadcast: every few seconds each device announces
 * its device key ID and its TCP port on the broadcast address, and listens on
 * the discovery port. Every announced device is dialed once; the tunnel that
 * opens carries the same bounded link frames as the BLE and Wi-Fi Direct
 * transports (`LinkFrameStream` over `MeshLinkCodec`), with a hello that binds
 * the stream to a device key ID.
 *
 * When both sides dial at once, two tunnels exist for a moment. The side with
 * the greater device key ID keeps the one it dialed, so both sides close the
 * same tunnel and exactly one survives.
 *
 * The transport is untrusted exactly like the other links: it can drop, delay,
 * duplicate, or reorder a transfer, it is not encrypted, and its peer claim
 * proves nothing. Confidentiality and authenticity come from the sealed
 * envelope alone. Reaching a phone on a different network (mobile data to a
 * home Wi-Fi) is impossible without a rendezvous somewhere, because NAT hides
 * both ends; that is the one case the internet relay still covers (ADR 0038).
 */
class LanTcpMeshTransport(
    private val localDeviceKeyId: String,
    private val tcpPort: Int = DEFAULT_TCP_PORT,
    private val discoveryPort: Int = DEFAULT_DISCOVERY_PORT,
) : MeshTransport {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateFlow = MutableStateFlow(MeshTransportState.STOPPED)
    private val peersFlow = MutableStateFlow<List<MeshPeer>>(emptyList())
    private val inboundChannel = Channel<MeshInboundPayload>(capacity = INBOUND_CAPACITY)
    private val assemblers = mutableMapOf<String, MeshFrameAssembler>()
    private val assemblerLock = Mutex()
    private val links = mutableMapOf<String, StreamLink>()
    private val linkLock = Any()
    private val connectingAddresses = mutableSetOf<String>()
    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var announceSocket: DatagramSocket? = null
    private var announceJob: Job? = null
    private var listenerSocket: DatagramSocket? = null
    private var listenerJob: Job? = null

    override val state: Flow<MeshTransportState> = stateFlow.asStateFlow()

    override fun observePeers(): Flow<List<MeshPeer>> = peersFlow.asStateFlow()

    override fun observeInbound(): Flow<MeshInboundPayload> = inboundChannel.receiveAsFlow()

    /** The TCP port the server accepted; visible so tests dial it directly. */
    fun localTcpPort(): Int = serverSocket?.localPort ?: 0

    override suspend fun start() {
        if (stateFlow.value == MeshTransportState.RUNNING) return
        val server = try {
            ServerSocket(tcpPort)
        } catch (_: Exception) {
            stateFlow.value = MeshTransportState.FAILED
            return
        }
        val listener = try {
            DatagramSocket(null).apply {
                bind(InetSocketAddress(discoveryPort))
            }
        } catch (_: Exception) {
            runCatching { server.close() }
            stateFlow.value = MeshTransportState.FAILED
            return
        }
        val announcer = DatagramSocket(null).apply {
            bind(InetSocketAddress(0))
            broadcast = true
        }
        serverSocket = server
        listenerSocket = listener
        announceSocket = announcer
        stateFlow.value = MeshTransportState.RUNNING
        serverJob = scope.launch {
            while (isActive && stateFlow.value == MeshTransportState.RUNNING) {
                val accepted = try {
                    server.accept()
                } catch (_: Exception) {
                    break
                }
                registerSocket(accepted, outbound = false)
            }
        }
        announceJob = scope.launch {
            // Announce fast until the first link exists, slower once the mesh
            // is up: the listener is passive, discovery is what costs battery.
            var interval = ANNOUNCE_FAST_MILLIS
            while (isActive && stateFlow.value == MeshTransportState.RUNNING) {
                broadcastAnnounce(announcer)
                delay(interval)
                interval = if (synchronized(linkLock) { links.isNotEmpty() }) {
                    ANNOUNCE_SLOW_MILLIS
                } else {
                    ANNOUNCE_FAST_MILLIS
                }
            }
        }
        listenerJob = scope.launch {
            val buffer = ByteArray(LanTcpAnnounce.MAX_ANNOUNCE_BYTES)
            while (isActive && stateFlow.value == MeshTransportState.RUNNING) {
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    listener.receive(packet)
                } catch (_: Exception) {
                    break
                }
                handleAnnounce(buffer, packet.length, packet.address)
            }
        }
    }

    override suspend fun stop() {
        announceJob?.cancel()
        announceJob = null
        listenerJob?.cancel()
        listenerJob = null
        serverJob?.cancel()
        serverJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { listenerSocket?.close() }
        listenerSocket = null
        runCatching { announceSocket?.close() }
        announceSocket = null
        val currentLinks = synchronized(linkLock) {
            val snapshot = links.values.toList()
            links.clear()
            connectingAddresses.clear()
            snapshot
        }
        currentLinks.forEach { it.close() }
        peersFlow.value = emptyList()
        stateFlow.value = MeshTransportState.STOPPED
    }

    override suspend fun send(peerDeviceKeyId: String, payload: ByteArray): MeshSendResult {
        if (stateFlow.value != MeshTransportState.RUNNING) return MeshSendResult.PeerUnavailable
        if (payload.isEmpty() || payload.size > MeshFrameCodec.MAX_PAYLOAD_BYTES) {
            return MeshSendResult.PayloadRejected
        }
        val link = synchronized(linkLock) { links[peerDeviceKeyId] }
            ?: return MeshSendResult.PeerUnavailable
        val transferId = ByteArray(MeshFrameCodec.TRANSFER_ID_LENGTH_BYTES)
        SecureRandom().nextBytes(transferId)
        return try {
            MeshFrameCodec.fragment(payload, transferId).forEach { frame ->
                link.write(MeshLinkFrame(localDeviceKeyId, frame))
            }
            MeshSendResult.Sent
        } catch (_: Exception) {
            MeshSendResult.PeerUnavailable
        }
    }

    /**
     * Dials one host directly — what the discovery listener does with every
     * announce. Visible so tests can join two transports without UDP.
     */
    fun connectPeer(host: String, port: Int) {
        if (stateFlow.value != MeshTransportState.RUNNING) return
        if (host.isBlank() || port !in 1..65535) return
        val address = "$host:$port"
        synchronized(linkLock) {
            if (address in connectingAddresses) return
            connectingAddresses += address
        }
        scope.launch {
            try {
                repeat(DIAL_ATTEMPTS) {
                    if (stateFlow.value != MeshTransportState.RUNNING) return@launch
                    val socket = Socket()
                    try {
                        socket.connect(InetSocketAddress(host, port), DIAL_TIMEOUT_MILLIS)
                        registerSocket(socket, outbound = true)
                        return@launch
                    } catch (_: Exception) {
                        runCatching { socket.close() }
                        delay(DIAL_RETRY_MILLIS)
                    }
                }
            } finally {
                synchronized(linkLock) { connectingAddresses.remove(address) }
            }
        }
    }

    private fun broadcastAnnounce(announcer: DatagramSocket) {
        try {
            val bytes = LanTcpAnnounce.encode(localDeviceKeyId, serverSocket?.localPort ?: 0)
            val address = InetAddress.getByName(BROADCAST_ADDRESS)
            announcer.send(DatagramPacket(bytes, bytes.size, address, discoveryPort))
        } catch (_: Exception) {
            // One lost announce is retried by the loop; a broadcast that the
            // network refuses says so on the next round.
        }
    }

    private fun handleAnnounce(bytes: ByteArray, length: Int, from: InetAddress) {
        if (stateFlow.value != MeshTransportState.RUNNING) return
        val announce = try {
            LanTcpAnnounce.decode(bytes.copyOfRange(0, length))
        } catch (_: Exception) {
            null
        } ?: return
        if (announce.deviceKeyId == localDeviceKeyId) return
        if (announce.tcpPort !in 1..65535) return
        val host = from.hostAddress ?: return
        synchronized(linkLock) {
            if (announce.deviceKeyId in links) return
        }
        connectPeer(host, announce.tcpPort)
    }

    private fun registerSocket(socket: Socket, outbound: Boolean) {
        val link = StreamLink(socket, outbound)
        scope.launch {
            try {
                link.write(MeshLinkFrame(localDeviceKeyId, HELLO_FRAME))
                while (stateFlow.value == MeshTransportState.RUNNING) {
                    val frame = withContext(Dispatchers.IO) {
                        LinkFrameStream.read(link.inputStream())
                    } ?: break
                    if (frame.peerDeviceKeyId == localDeviceKeyId) break
                    if (link.deviceKeyId == null) {
                        registerLink(link, frame.peerDeviceKeyId)
                    }
                    if (link.deviceKeyId != frame.peerDeviceKeyId) break
                    if (isHello(frame)) continue
                    handleLinkFrame(frame)
                }
            } catch (_: Exception) {
                // A dropped or malformed tunnel simply disappears.
            } finally {
                removeLink(link)
            }
        }
    }

    private fun registerLink(link: StreamLink, deviceKeyId: String) {
        synchronized(linkLock) {
            val existing = links[deviceKeyId]
            if (existing != null && existing !== link) {
                // Both sides dialed at once: the greater key ID keeps the
                // tunnel it dialed, so both devices close the same one.
                val keepNew = link.outbound == (localDeviceKeyId > deviceKeyId)
                if (keepNew) {
                    existing.close()
                    link.deviceKeyId = deviceKeyId
                    links[deviceKeyId] = link
                } else {
                    link.close()
                }
                publishPeers()
                return
            }
            link.deviceKeyId = deviceKeyId
            links[deviceKeyId] = link
            publishPeers()
        }
    }

    private fun removeLink(link: StreamLink) {
        synchronized(linkLock) {
            link.close()
            val claimed = link.deviceKeyId ?: run {
                publishPeers()
                return
            }
            if (links[claimed] === link) links.remove(claimed)
            publishPeers()
        }
    }

    private fun publishPeers() {
        peersFlow.value = links.values.mapNotNull { link ->
            link.deviceKeyId?.let { deviceKeyId ->
                MeshPeer(deviceKeyId, System.currentTimeMillis())
            }
        }
    }

    private fun handleLinkFrame(linkFrame: MeshLinkFrame) {
        scope.launch {
            val assembled = try {
                assemblerLock.withLock {
                    val key = linkFrame.frame.transferId.joinToString(separator = "") { byte ->
                        String.format("%02x", byte.toInt() and 0xff)
                    }
                    val assembler = assemblers.getOrPut(key) {
                        MeshFrameAssembler(linkFrame.frame.transferId)
                    }
                    val payload = assembler.accept(linkFrame.frame)
                    if (payload != null) assemblers.remove(key)
                    payload
                }
            } catch (_: Exception) {
                null
            } ?: return@launch

            inboundChannel.send(
                MeshInboundPayload(
                    peerDeviceKeyId = linkFrame.peerDeviceKeyId,
                    payload = assembled,
                )
            )
        }
    }

    private fun isHello(frame: MeshLinkFrame): Boolean =
        frame.frame.transferId.contentEquals(HELLO_FRAME.transferId) &&
            frame.frame.payload.contentEquals(HELLO_FRAME.payload)

    /**
     * One TCP tunnel to one device. The claimed identity is filled in from
     * the first link frame, so a tunnel that never claims an identity is
     * dropped without being used.
     */
    private class StreamLink(
        private val socket: Socket,
        /** True when this device opened the tunnel, false when it accepted it. */
        val outbound: Boolean,
    ) {
        private val output: OutputStream = socket.getOutputStream()
        private val input: InputStream = socket.getInputStream()
        private val writeLock = Mutex()

        var deviceKeyId: String? = null

        fun inputStream(): InputStream = input

        suspend fun write(linkFrame: MeshLinkFrame) = writeLock.withLock {
            LinkFrameStream.write(output, linkFrame)
        }

        fun close() {
            runCatching { socket.close() }
        }
    }

    /** The bounded UDP discovery packet: a device key ID and a TCP port. */
    object LanTcpAnnounce {
        const val VERSION = 1
        const val MAX_ID_BYTES = MeshLinkCodec.MAX_PEER_ID_BYTES
        const val MAX_ANNOUNCE_BYTES = 4 + 1 + 2 + MAX_ID_BYTES + 2
        val MAGIC = byteArrayOf(0x46, 0x4D, 0x4C, 0x4E)

        class Announce(val deviceKeyId: String, val tcpPort: Int)

        fun encode(deviceKeyId: String, tcpPort: Int): ByteArray {
            val id = deviceKeyId.toByteArray(Charsets.UTF_8)
            require(id.isNotEmpty() && id.size <= MAX_ID_BYTES) {
                "Announce device key ID is empty or too long."
            }
            require(tcpPort in 1..65535) { "Announce TCP port is out of range." }
            val out = ByteArray(4 + 1 + 2 + id.size + 2)
            var offset = 0
            MAGIC.copyInto(out, offset); offset += MAGIC.size
            out[offset++] = VERSION.toByte()
            out[offset++] = (id.size shr 8).toByte()
            out[offset++] = id.size.toByte()
            id.copyInto(out, offset); offset += id.size
            out[offset++] = (tcpPort shr 8).toByte()
            out[offset] = tcpPort.toByte()
            return out
        }

        /** Returns null for any packet that is not exactly one announce. */
        fun decode(bytes: ByteArray): Announce? {
            if (bytes.size < 4 + 1 + 2 + 2) return null
            if (bytes.size > MAX_ANNOUNCE_BYTES) return null
            for (index in MAGIC.indices) {
                if (bytes[index] != MAGIC[index]) return null
            }
            if (bytes[4] != VERSION.toByte()) return null
            val buffer = ByteBuffer.wrap(bytes, 5, bytes.size - 5)
            val idLength = (buffer.get().toInt() and 0xFF) shl 8 or (buffer.get().toInt() and 0xFF)
            if (idLength !in 1..MAX_ID_BYTES) return null
            if (bytes.size != 4 + 1 + 2 + idLength + 2) return null
            val id = ByteArray(idLength)
            buffer.get(id)
            val keyId = String(id, Charsets.UTF_8)
            if (keyId.isBlank()) return null
            val tcpPort = (buffer.get().toInt() and 0xFF) shl 8 or (buffer.get().toInt() and 0xFF)
            return Announce(keyId, tcpPort)
        }
    }

    companion object {
        const val DEFAULT_TCP_PORT = 8992
        const val DEFAULT_DISCOVERY_PORT = 8993
        const val BROADCAST_ADDRESS = "255.255.255.255"
        private const val INBOUND_CAPACITY = 64
        private const val ANNOUNCE_FAST_MILLIS = 4_000L
        private const val ANNOUNCE_SLOW_MILLIS = 15_000L
        private const val DIAL_ATTEMPTS = 3
        private const val DIAL_TIMEOUT_MILLIS = 3_000
        private const val DIAL_RETRY_MILLIS = 1_000L

        /**
         * One frame that only announces the sender identity, with the same
         * reserved transfer ID and payload the Wi-Fi Direct transport uses,
         * so a real transfer is never mistaken for it.
         */
        private val HELLO_FRAME = MeshFrame(
            transferId = ByteArray(MeshFrameCodec.TRANSFER_ID_LENGTH_BYTES) { index ->
                (0xa0 + index).toByte()
            },
            index = 0,
            totalChunks = 1,
            payload = byteArrayOf(0x00),
        )
    }
}
