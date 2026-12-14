package com.familymesh.app.mesh

import android.Manifest
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import com.familymesh.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/**
 * Keeps the mesh in the foreground and receives while no chat screen is open.
 *
 * The service starts Bluetooth LE through [MeshRuntime] once the Bluetooth
 * permissions are granted. The runtime owns the inbound loop, so a chat screen
 * that opens later shares the same radio and the same messages. Each start of
 * the service asks the runtime again, so a permission granted after the first
 * launch takes effect on the next start.
 */
class MeshService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var inForeground = false

    override fun onCreate() {
        super.onCreate()
        MeshNotifications.ensureChannels(this)
        // Android refuses a connected-device foreground service until a
        // qualifying permission is granted. The app still works from a chat
        // screen in that case, so the service stops instead of crashing.
        inForeground = try {
            startForeground(
                MeshNotifications.SERVICE_NOTIFICATION_ID,
                MeshNotifications.serviceNotification(
                    this,
                    getString(R.string.notification_service_text),
                ),
            )
            true
        } catch (_: Exception) {
            stopSelf()
            false
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!inForeground) return START_NOT_STICKY
        scope.launch {
            runCatching { startRadioIfPermitted() }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun startRadioIfPermitted() {
        if (!hasBluetoothPermission()) return
        val runtime = GlobalContext.get().get<MeshRuntime>()
        // Bluetooth when the adapter is on; the local-network tunnel when it
        // is not, so the app still connects over the shared Wi-Fi on its own.
        if (isBluetoothEnabled(this)) {
            if (runtime.start(MeshRadio.BLUETOOTH_LE) != null) return
        }
        runtime.stop()
        runtime.start(MeshRadio.LAN_TCP)
    }

    private fun hasBluetoothPermission(): Boolean =
        checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
}
