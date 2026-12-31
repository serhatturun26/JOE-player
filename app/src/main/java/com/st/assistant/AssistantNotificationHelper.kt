package com.st.assistant

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

object AssistantNotificationHelper {
    const val CHANNEL_ID = "st_assistant_shortcut_channel"
    const val NOTIFICATION_ID = 8787
    const val EXTRA_AUTO_LISTEN = "extra_auto_listen"

    fun showShortcutNotification(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ST Assistant Kısayolu",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Bildirim panelinden ST Assistant'ı hızlı açar"
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_AUTO_LISTEN, false)
        }
        val openPending = PendingIntent.getActivity(
            context,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val listenIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_AUTO_LISTEN, true)
        }
        val listenPending = PendingIntent.getActivity(
            context,
            102,
            listenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("ST Assistant")
            .setContentText("Tek dokunuşla aç veya mikrofonu başlat")
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(0, "Dinle", listenPending)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }
}
