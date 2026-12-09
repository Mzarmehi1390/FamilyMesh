package com.familymesh.core.transport

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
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
 * Wi-Fi Direct transport for the mesh, over the platform's P2P groups.
 *
 * It discovers and joins one Wi-Fi Direct group, then carries the same bounded
 * link frames as the BLE transport over TCP: the group owner listens on
 * [port] and every member connects to it. Each side announces its device key
 * ID in one link frame as the stream opens, so a link is bound to a device key
 * ID rather than to a MAC address or a group role.
 *
 * The transport is untrusted in exactly the same way as the BLE one: it can
 * drop, delay, duplicate, or reorder a transfer, it is not encrypted, and its
 * peer claim proves nothing. Message confidentiality and authenticity come
 * only from the sealed envelope.
 *
 * Wi-Fi Direct permissions are requested by the caller; without them this
 * transport reports [MeshTransportState.FAILED] instead of crashing.
 */
class WifiDirectMeshTransport(
    context: Context,
    private val localDeviceKeyId: String,
    private val port: Int = DEFAULT_PORT,
) : MeshTransport {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateFlow = MutableStateFlow(MeshTransportState.STOPPED)
    private val peersFlow = MutableStateFlow<List<MeshPeer>>(emptyList())
    private val inboundChannel = Channel<MeshInboundPayload>(capacity = INBOUND_CAPACITY)
    private val assemblers = mutableMapOf<String, MeshFrameAssembler>()
    private val assemblerLock = Mutex()
    private val links = mutableMapOf<String, StreamLink>()
    private val linkLock = Any()
    private val connectingAddresses = mutableSetOf<String>()
    private val connectedAddresses = mutableSetOf<String>()
    private var manager: WifiP2pManager? = null
    private var channel: WifiP2pManager.Channel? = null
    private var receiver: BroadcastReceiver? = null
    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var connectionJob: Job? = null

    override val state: Flow<MeshTransportState> = stateFlow.asStateFlow()

    override fun observePeers(): Flow<List<MeshPeer>> = peersFlow.asStateFlow()

    override fun observeInbound(): Flow<MeshInboundPayload> = inboundChannel.receiveAsFlow()

    override suspend fun start() {
        if (stateFlow.value == MeshTransportState.RUNNING) return
        if (!hasWifiDirectPermissions()) {
            stateFlow.value = MeshTransportState.FAILED
            return
        }
        val p2pManager = appContext.getSystemService(Context.WIFI_P2P_SERVICE)
            as? WifiP2pManager
        if (p2pManager == null ||
            !appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)
        ) {
            stateFlow.value = MeshTransportState.FAILED
            return
        }
        try {
            val newChannel = p2pManager.initialize(appContext, appContext.mainLooper) {
                stateFlow.value = MeshTransportState.FAILED
            } ?: throw IllegalStateException("Wi-Fi Direct is unavailable")
            manager = p2pManager
            channel = newChannel
            registerReceiver()
            stateFlow.value = MeshTransportState.RUNNING
            p2pManager.discoverPeers(newChannel, object : WifiP2pManager.ActionListener {
                override fun onSuccess() = Unit
                override fun onFailure(reason: Int) {
                    if (reason == WifiP2pManager.P2P_UNSUPPORTED) {
                        stateFlow.value = MeshTransportState.FAILED
                    }
                }
            })
        } catch (_: Exception) {
            stop()
            stateFlow.value = MeshTransportState.FAILED
        }
    }

    override suspend fun stop() {
        connectionJob?.cancel()
        connectionJob = null
        serverJob?.cancel()
        serverJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        unregisterReceiver()
        val currentLinks = synchronized(linkLock) {
            val snapshot = links.values.toList()
            links.clear()
            connectingAddresses.clear()
            connectedAddresses.clear()
            snapshot
        }
        currentLinks.forEach { it.close() }
        val currentManager = manager
        val currentChannel = channel
        if (currentManager != null && currentChannel != null) {
            runCatching { currentManager.removeGroup(currentChannel, null) }
        }
        manager = null
        channel = null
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

    private fun hasWifiDirectPermissions(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            appContext.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }

    private fun registerReceiver() {
        val p2pReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> requestPeers()
                    WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> requestConnectionInfo()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(p2pReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            appContext.registerReceiver(p2pReceiver, filter)
        }
        receiver = p2pReceiver
    }

    private fun unregisterReceiver() {
        val current = receiver ?: return
        runCatching { appContext.unregisterReceiver(current) }
        receiver = null
    }

    private fun requestPeers() {
        val currentManager = manager ?: return
        val currentChannel = channel ?: return
        if (stateFlow.value != MeshTransportState.RUNNING) return
        currentManager.requestPeers(currentChannel) { peers ->
            peers.deviceList.forEach { device -> connectToPeer(device) }
        }
    }

    private fun connectToPeer(device: WifiP2pDevice) {
        if (stateFlow.value != MeshTransportState.RUNNING) return
        val address = device.deviceAddress ?: return
        if (address.isBlank()) return
        synchronized(linkLock) {
            if (address in connectingAddresses || address in connectedAddresses) return
            connectingAddresses += address
        }
        val currentManager = manager ?: return
        val currentChannel = channel ?: return
        val config = WifiP2pConfig().apply {
            deviceAddress = address
            wps.setup = android.net.wifi.WpsInfo.PBC
        }
        runCatching {
            currentManager.connect(currentChannel, config, object : WifiP2pManager.ActionListener {
                override fun onSuccess() = Unit
                override fun onFailure(reason: Int) {
                    synchronized(linkLock) { connectingAddresses.remove(address) }
                }
            })
        }.onFailure {
            synchronized(linkLock) { connectingAddresses.remove(address) }
        }
    }

    private fun requestConnectionInfo() {
        val currentManager = manager ?: return
        val currentChannel = channel ?: return
        currentManager.requestConnectionInfo(currentChannel) { info ->
            handleConnectionInfo(info)
        }
    }

    private fun handleConnectionInfo(info: WifiP2pInfo) {
        if (stateFlow.value != MeshTransportState.RUNNING) return
        if (!info.groupFormed) return
        if (info.isGroupOwner) {
            startServer()
        } else {
            connectToGroupOwner(info)
        }
    }

    private fun startServer() {
        if (serverSocket != null) return
        val socket = try {
            ServerSocket(port)
        } catch (_: Exception) {
            stateFlow.value = MeshTransportState.FAILED
            return
        }
        serverSocket = socket
        serverJob = scope.launch {
            while (isActive && stateFlow.value == MeshTransportState.RUNNING) {
                val accepted = try {
                    socket.accept()
                } catch (_: Exception) {
                    break
                }
                registerSocket(accepted)
            }
        }
    }

    private fun connectToGroupOwner(info: WifiP2pInfo) {
        if (connectionJob?.isActive == true) return
        val host = info.groupOwnerAddress?.hostAddress ?: return
        connectionJob = scope.launch {
            repeat(CONNECT_ATTEMPTS) {
                if (stateFlow.value != MeshTransportState.RUNNING) return@launch
                val socket = Socket()
                try {
                    socket.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MILLIS)
                    registerSocket(socket)
                    return@launch
                } catch (_: Exception) {
                    runCatching { socket.close() }
                    delay(CONNECT_RETRY_MILLIS)
                }
            }
        }
    }

    private fun registerSocket(socket: Socket) {
        val link = StreamLink(socket)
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
                // A dropped or malformed link simply disappears.
            } finally {
                removeLink(link)
            }
        }
    }

    private fun registerLink(link: StreamLink, deviceKeyId: String) {
        synchronized(linkLock) {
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
     * One TCP stream to one group member.
     *
     * The claimed identity is filled in from the first link frame, so a stream
     * that never claims an identity is dropped without being used.
     */
    private class StreamLink(private val socket: Socket) {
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

    private companion object {
        const val DEFAULT_PORT = 8988
        const val INBOUND_CAPACITY = 64
        const val CONNECT_ATTEMPTS = 5
        const val CONNECT_TIMEOUT_MILLIS = 5_000
        const val CONNECT_RETRY_MILLIS = 1_000L

        /**
         * One frame that only announces the sender identity.
         *
         * Its transfer ID and one-byte payload are reserved, so a real
         * transfer is never mistaken for it.
         */
        val HELLO_FRAME = MeshFrame(
            transferId = ByteArray(MeshFrameCodec.TRANSFER_ID_LENGTH_BYTES) { index ->
                (0xa0 + index).toByte()
            },
            index = 0,
            totalChunks = 1,
            payload = byteArrayOf(0x00),
        )
    }
}
