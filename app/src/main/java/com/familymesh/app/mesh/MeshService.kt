package com.familymesh.app.mesh

import android.Manifest
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import com.familymesh.app.R
import com.familymesh.core.common.domain.FamilySpaceRepository
import com.familymesh.core.common.domain.messaging.PeerAgreementKeyRepository
import com.familymesh.core.messaging.IncomingMessageResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/**
 * Keeps the mesh in the foreground and receives while no chat screen is open.
 *
 * The service starts the radio itself when Bluetooth is permitted, stores every
 * frame it receives, sends the sealed receipt back, and posts a notification for
 * a stored message. A chat screen that opens later reuses the transport it finds
 * running (`MeshRuntime.activeTransport`) instead of asking for a second radio,
 * so both can receive: a duplicate frame is refused by the message pipeline and
 * stores nothing twice.
 */
class MeshService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        MeshNotifications.ensureChannels(this)
        startForeground(
            MeshNotifications.SERVICE_NOTIFICATION_ID,
            MeshNotifications.serviceNotification(
                this,
                getString(R.string.notification_service_text),
            ),
        )
        scope.launch { receiveWhileRunning() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun receiveWhileRunning() {
        if (!hasBluetoothPermission()) return
        val runtime = GlobalContext.get().get<MeshRuntime>()
        val transport = runtime.start(MeshRadio.BLUETOOTH_LE)
            ?: runtime.activeTransport()
            ?: return
        val receiver = runtime.receiveService() ?: return
        val receipts = runtime.receiptService()
        val agreementKeys = GlobalContext.get().get<PeerAgreementKeyRepository>()
        val familySpaceId = GlobalContext.get().get<FamilySpaceRepository>()
            .observeFamilySpaces()
            .first()
            .firstOrNull()
            ?.id
            ?: return

        transport.observeInbound().collect { inbound ->
            val receivedAt = System.currentTimeMillis()
            val result = receiver.receive(
                familySpaceId = familySpaceId,
                inbound = inbound,
                nowEpochMillis = receivedAt,
            )
            when (result) {
                is IncomingMessageResult.Stored -> {
                    val sender = result.message.senderDeviceKeyId
                    val peerKey = agreementKeys.findAgreementKey(
                        familySpaceId = familySpaceId,
                        deviceKeyId = sender,
                    )
                    if (peerKey != null && receipts != null) {
                        receipts.sendReceipt(
                            familySpaceId = familySpaceId,
                            peerDeviceKeyId = sender,
                            peerAgreementPublicKeyBytes = peerKey,
                            messageId = result.message.id,
                            receivedAtEpochMillis = receivedAt,
                        )
                    }
                    MeshNotifications.notifyMessage(
                        context = this,
                        peerName = sender.take(12) + "…",
                        body = getString(R.string.notification_message_text),
                    )
                }
                is IncomingMessageResult.RekeyReceived -> runtime.applyRekey(
                    familySpaceId = familySpaceId,
                    senderDeviceKeyId = inbound.peerDeviceKeyId,
                    bindingText = result.bindingText,
                    nowEpochMillis = receivedAt,
                )
                else -> Unit
            }
        }
    }

    private fun hasBluetoothPermission(): Boolean =
        checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
}
