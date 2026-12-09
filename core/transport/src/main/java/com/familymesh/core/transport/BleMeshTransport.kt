package com.familymesh.core.transport

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.ParcelUuid
import java.security.SecureRandom
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Bluetooth Low Energy transport for the mesh.
 *
 * It advertises one GATT service and scans for the same service. The peer
 * identity is read from an identity characteristic before any data is sent, so
 * a link is bound to a device key ID rather than to a Bluetooth address. Data
 * is written as bounded link frames to one writable characteristic.
 *
 * The transport is untrusted: it can drop, delay, duplicate, or reorder a
 * transfer, it is not encrypted, and it proves nothing. Message
 * confidentiality and authenticity come only from the sealed envelope, and the
 * claimed peer identity is checked against the envelope sender.
 *
 * Bluetooth permissions are requested by the caller; without them this
 * transport reports [MeshTransportState.FAILED] instead of crashing.
 */
class BleMeshTransport(
    context: Context,
    private val localDeviceKeyId: String,
) : MeshTransport {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateFlow = MutableStateFlow(MeshTransportState.STOPPED)
    private val peersFlow = MutableStateFlow<List<MeshPeer>>(emptyList())
    private val inboundChannel = Channel<MeshInboundPayload>(capacity = INBOUND_CAPACITY)
    private val assemblers = mutableMapOf<String, MeshFrameAssembler>()
    private val assemblerLock = Mutex()
    private val links = mutableMapOf<String, BlePeerLink>()
    private val connectingAddresses = mutableSetOf<String>()
    private val connectedAddresses = mutableSetOf<String>()
    private val linkLock = Any()
    private val clientCallback = ClientCallback()
    private var gattServer: BluetoothGattServer? = null
    private var advertiser: BluetoothLeAdvertiser? = null
    private var advertiseCallback: AdvertiseCallback? = null
    private var scanner: BluetoothLeScanner? = null
    private var scanCallback: ScanCallback? = null

    override val state: Flow<MeshTransportState> = stateFlow.asStateFlow()

    override fun observePeers(): Flow<List<MeshPeer>> = peersFlow.asStateFlow()

    override fun observeInbound(): Flow<MeshInboundPayload> = inboundChannel.receiveAsFlow()

    override suspend fun start() {
        if (stateFlow.value == MeshTransportState.RUNNING) return
        val adapter = bluetoothAdapter()
        if (adapter == null || !adapter.isEnabled || !hasBluetoothPermissions()) {
            stateFlow.value = MeshTransportState.FAILED
            return
        }
        try {
            startServer()
            startAdvertising(adapter)
            startScanning(adapter)
            stateFlow.value = MeshTransportState.RUNNING
        } catch (_: Exception) {
            stopAdvertisingAndScanning()
            stateFlow.value = MeshTransportState.FAILED
        }
    }

    override suspend fun stop() {
        stopAdvertisingAndScanning()
        val currentLinks = synchronized(linkLock) {
            val snapshot = links.values.toList()
            links.clear()
            connectingAddresses.clear()
            connectedAddresses.clear()
            snapshot
        }
        currentLinks.forEach { it.close() }
        runCatching { gattServer?.close() }
        gattServer = null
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
        MeshFrameCodec.fragment(payload, transferId).forEach { frame ->
            val written = link.write(
                MeshLinkCodec.encode(MeshLinkFrame(localDeviceKeyId, frame))
            )
            if (!written) return MeshSendResult.PeerUnavailable
        }
        return MeshSendResult.Sent
    }

    private fun bluetoothAdapter(): BluetoothAdapter? =
        appContext.getSystemService(BluetoothManager::class.java)?.adapter

    private fun hasBluetoothPermissions(): Boolean =
        appContext.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED &&
            appContext.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) ==
            PackageManager.PERMISSION_GRANTED &&
            appContext.checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) ==
            PackageManager.PERMISSION_GRANTED

    private suspend fun startServer() {
        val manager = appContext.getSystemService(BluetoothManager::class.java)
            ?: throw IllegalStateException("Bluetooth is unavailable")
        val callback = object : BluetoothGattServerCallback() {
            override fun onCharacteristicReadRequest(
                device: BluetoothDevice,
                requestId: Int,
                offset: Int,
                characteristic: BluetoothGattCharacteristic,
            ) {
                val value = if (characteristic.uuid == IDENTITY_CHARACTERISTIC_UUID) {
                    localDeviceKeyId.toByteArray(Charsets.UTF_8)
                } else {
                    null
                }
                gattServer?.sendResponse(
                    device,
                    requestId,
                    if (value == null) BluetoothGatt.GATT_FAILURE else BluetoothGatt.GATT_SUCCESS,
                    offset,
                    value,
                )
            }

            override fun onCharacteristicWriteRequest(
                device: BluetoothDevice,
                requestId: Int,
                characteristic: BluetoothGattCharacteristic,
                preparedWrite: Boolean,
                responseNeeded: Boolean,
                offset: Int,
                value: ByteArray?,
            ) {
                val linkFrame = if (
                    preparedWrite || offset != 0 ||
                    characteristic.uuid != INBOUND_CHARACTERISTIC_UUID || value == null
                ) {
                    null
                } else {
                    try {
                        MeshLinkCodec.decode(value)
                    } catch (_: Exception) {
                        null
                    }
                }
                if (responseNeeded) {
                    gattServer?.sendResponse(
                        device,
                        requestId,
                        if (linkFrame == null) {
                            BluetoothGatt.GATT_FAILURE
                        } else {
                            BluetoothGatt.GATT_SUCCESS
                        },
                        offset,
                        null,
                    )
                }
                if (linkFrame != null) handleLinkFrame(linkFrame)
            }
        }
        val server: BluetoothGattServer = withContext(Dispatchers.IO) {
            manager.openGattServer(appContext, callback)
        } ?: throw IllegalStateException("BLE server is unavailable")
        val service = BluetoothGattService(SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
        service.addCharacteristic(identityCharacteristic())
        service.addCharacteristic(inboundCharacteristic())
        if (!server.addService(service)) {
            server.close()
            throw IllegalStateException("BLE service was refused")
        }
        gattServer = server
    }

    private fun identityCharacteristic() = BluetoothGattCharacteristic(
        IDENTITY_CHARACTERISTIC_UUID,
        BluetoothGattCharacteristic.PROPERTY_READ,
        BluetoothGattCharacteristic.PERMISSION_READ,
    )

    private fun inboundCharacteristic() = BluetoothGattCharacteristic(
        INBOUND_CHARACTERISTIC_UUID,
        BluetoothGattCharacteristic.PROPERTY_WRITE,
        BluetoothGattCharacteristic.PERMISSION_WRITE,
    ).apply {
        writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
    }

    private fun startAdvertising(adapter: BluetoothAdapter) {
        val leAdvertiser = adapter.bluetoothLeAdvertiser
            ?: throw IllegalStateException("BLE advertising is unavailable")
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .setConnectable(true)
            .build()
        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(ParcelUuid(SERVICE_UUID))
            .build()
        val callback = object : AdvertiseCallback() {
            override fun onStartFailure(errorCode: Int) {
                stateFlow.value = MeshTransportState.FAILED
            }
        }
        try {
            leAdvertiser.startAdvertising(settings, data, callback)
        } catch (_: IllegalArgumentException) {
            throw IllegalStateException("BLE advertising was refused")
        }
        advertiser = leAdvertiser
        advertiseCallback = callback
    }

    private fun startScanning(adapter: BluetoothAdapter) {
        val leScanner = adapter.bluetoothLeScanner
            ?: throw IllegalStateException("BLE scanning is unavailable")
        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(SERVICE_UUID))
            .build()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                connectToPeer(result.device)
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach { result -> connectToPeer(result.device) }
            }
        }
        leScanner.startScan(listOf(filter), settings, callback)
        scanner = leScanner
        scanCallback = callback
    }

    private fun stopAdvertisingAndScanning() {
        val currentScanner = scanner
        val currentScanCallback = scanCallback
        if (currentScanner != null && currentScanCallback != null) {
            runCatching { currentScanner.stopScan(currentScanCallback) }
        }
        val currentAdvertiser = advertiser
        val currentAdvertiseCallback = advertiseCallback
        if (currentAdvertiser != null && currentAdvertiseCallback != null) {
            runCatching { currentAdvertiser.stopAdvertising(currentAdvertiseCallback) }
        }
        scanner = null
        scanCallback = null
        advertiser = null
        advertiseCallback = null
    }

    private fun connectToPeer(device: BluetoothDevice) {
        if (stateFlow.value != MeshTransportState.RUNNING) return
        val address = device.address ?: return
        if (address.isBlank()) return
        synchronized(linkLock) {
            if (address in connectingAddresses || address in connectedAddresses) return
            connectingAddresses += address
        }
        scope.launch {
            try {
                val gatt: BluetoothGatt? = device.connectGatt(
                    appContext,
                    false,
                    clientCallback,
                    BluetoothDevice.TRANSPORT_LE,
                )
                if (gatt == null) {
                    synchronized(linkLock) { connectingAddresses.remove(address) }
                }
            } catch (_: Exception) {
                synchronized(linkLock) { connectingAddresses.remove(address) }
            }
        }
    }

    private fun registerLink(link: BlePeerLink) {
        synchronized(linkLock) {
            connectingAddresses.remove(link.address)
            connectedAddresses += link.address
            links[link.deviceKeyId] = link
            publishPeers()
        }
    }

    private fun removeLink(address: String) {
        synchronized(linkLock) {
            connectingAddresses.remove(address)
            connectedAddresses.remove(address)
            val entry = links.entries.firstOrNull { it.value.address == address } ?: return
            links.remove(entry.key)
            entry.value.close()
            publishPeers()
        }
    }

    private fun publishPeers() {
        peersFlow.value = links.values.map { link ->
            MeshPeer(link.deviceKeyId, System.currentTimeMillis())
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

    private inner class ClientCallback : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothGatt.STATE_CONNECTED) {
                if (!gatt.discoverServices()) removeLink(gatt.device.address ?: "")
                return
            }
            if (newState == BluetoothGatt.STATE_DISCONNECTED) {
                removeLink(gatt.device.address ?: "")
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            val identity = gatt.getService(SERVICE_UUID)
                ?.getCharacteristic(IDENTITY_CHARACTERISTIC_UUID)
            if (status != BluetoothGatt.GATT_SUCCESS || identity == null) {
                gatt.disconnect()
                return
            }
            if (!gatt.readCharacteristic(identity)) gatt.disconnect()
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            val value = characteristic.value
            if (status != BluetoothGatt.GATT_SUCCESS ||
                characteristic.uuid != IDENTITY_CHARACTERISTIC_UUID ||
                value == null
            ) {
                gatt.disconnect()
                return
            }
            val peerDeviceKeyId = try {
                String(value, Charsets.UTF_8)
            } catch (_: Exception) {
                null
            }
            val inbound = gatt.getService(SERVICE_UUID)
                ?.getCharacteristic(INBOUND_CHARACTERISTIC_UUID)
            if (peerDeviceKeyId.isNullOrBlank() ||
                peerDeviceKeyId == localDeviceKeyId ||
                inbound == null
            ) {
                gatt.disconnect()
                return
            }
            val address = gatt.device.address
            if (address.isNullOrBlank()) {
                gatt.disconnect()
                return
            }
            registerLink(BlePeerLink(peerDeviceKeyId, address, gatt, inbound))
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            val address = gatt.device.address ?: return
            val link = synchronized(linkLock) {
                links.values.firstOrNull { it.address == address }
            }
            link?.onWriteCompleted(status)
        }
    }

    private class BlePeerLink(
        val deviceKeyId: String,
        val address: String,
        private val gatt: BluetoothGatt,
        private val inboundCharacteristic: BluetoothGattCharacteristic,
    ) {
        private val writeLock = Mutex()
        private var pendingWrite: CompletableDeferred<Boolean>? = null

        suspend fun write(value: ByteArray): Boolean = writeLock.withLock {
            val deferred = CompletableDeferred<Boolean>()
            pendingWrite = deferred
            inboundCharacteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            inboundCharacteristic.value = value
            if (!gatt.writeCharacteristic(inboundCharacteristic)) {
                pendingWrite = null
                return@withLock false
            }
            withTimeoutOrNull(WRITE_TIMEOUT_MILLIS) { deferred.await() } ?: run {
                pendingWrite = null
                false
            }
        }

        fun onWriteCompleted(status: Int) {
            val deferred = pendingWrite
            pendingWrite = null
            deferred?.complete(status == BluetoothGatt.GATT_SUCCESS)
        }

        fun close() {
            runCatching { gatt.disconnect() }
            runCatching { gatt.close() }
        }
    }

    private companion object {
        const val INBOUND_CAPACITY = 64
        const val WRITE_TIMEOUT_MILLIS = 10_000L
        val SERVICE_UUID: UUID = UUID.fromString("6f1d3f0e-2b52-4c6f-9a1e-5b7f0c2a8d31")
        val IDENTITY_CHARACTERISTIC_UUID: UUID =
            UUID.fromString("6f1d3f0e-2b52-4c6f-9a1e-5b7f0c2a8d32")
        val INBOUND_CHARACTERISTIC_UUID: UUID =
            UUID.fromString("6f1d3f0e-2b52-4c6f-9a1e-5b7f0c2a8d33")
    }
}
