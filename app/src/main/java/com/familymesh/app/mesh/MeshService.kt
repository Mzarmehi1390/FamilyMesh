package com.familymesh.app.mesh

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.familymesh.app.R

/**
 * Keeps the app in the foreground while the mesh is in use.
 *
 * The radio itself belongs to the chat screen (`MeshRuntime`), so this service
 * starts none: it holds the process so the radio a chat started is not killed
 * when the screen turns off, and it says so in its own notification.
 */
class MeshService : Service() {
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
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null
}
