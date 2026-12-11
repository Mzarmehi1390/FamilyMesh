package com.familymesh.app.mesh

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.familymesh.app.MainActivity
import com.familymesh.app.R

/**
 * The two channels the app posts on: the running-mesh status and a message.
 *
 * A message is posted only for a message the app stored while the screen that
 * would show it was not open, so the notification never repeats what is on the
 * screen.
 */
object MeshNotifications {
    const val SERVICE_CHANNEL_ID = "familymesh.service"
    const val MESSAGE_CHANNEL_ID = "familymesh.messages"
    const val SERVICE_NOTIFICATION_ID = 1
    private const val MESSAGE_NOTIFICATION_ID_BASE = 1000

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                SERVICE_CHANNEL_ID,
                context.getString(R.string.notification_channel_service),
                NotificationManager.IMPORTANCE_LOW,
            )
        )
        manager.createNotificationChannel(
            NotificationChannel(
                MESSAGE_CHANNEL_ID,
                context.getString(R.string.notification_channel_messages),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
        )
    }

    fun serviceNotification(context: Context, text: String): Notification =
        Notification.Builder(context, SERVICE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_service_title))
            .setContentText(text)
            .setContentIntent(openApp(context))
            .setOngoing(true)
            .build()

    fun notifyMessage(context: Context, peerName: String, body: String) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.notify(
            MESSAGE_NOTIFICATION_ID_BASE + peerName.hashCode(),
            Notification.Builder(context, MESSAGE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(peerName)
                .setContentText(body)
                .setContentIntent(openApp(context))
                .setAutoCancel(true)
                .build(),
        )
    }

    private fun openApp(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
