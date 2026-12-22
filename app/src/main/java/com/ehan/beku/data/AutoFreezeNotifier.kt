package com.ehan.beku.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.ehan.beku.MainActivity
import com.ehan.beku.R

/** Posts a quiet summary after auto-freeze, with an undo action. */
object AutoFreezeNotifier {
    const val NOTIFICATION_ID = 1002
    private const val CHANNEL_ID = "auto_freeze"

    fun notify(context: Context, items: List<AutoFreezeItem>) {
        if (items.isEmpty()) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        ensureChannel(context)
        val labels = items.map { it.label }
        val text = "${items.size} aplikasi dibekukan otomatis"
        val bigText = labels.joinToString("\n")
        val openIntent = PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val undoIntent = PendingIntent.getBroadcast(
            context,
            11,
            Intent(context, AutoFreezeUndoReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_snowflake)
            .setContentTitle("Auto-freeze")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Batalkan", undoIntent)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    fun cancel(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Auto-freeze",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Ringkasan aplikasi yang dibekukan otomatis"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }
}
