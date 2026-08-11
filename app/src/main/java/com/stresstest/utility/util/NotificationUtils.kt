package com.stresstest.utility.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.stresstest.utility.MainActivity
import com.stresstest.utility.data.model.StressMetrics

object NotificationUtils {

    const val CHANNEL_ID = "stress_service_channel"
    const val NOTIFICATION_ID = 1001
    const val ACTION_STOP = "com.stresstest.utility.ACTION_STOP_SESSION"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Stress Test Running Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Foreground service notification for active stress session telemetry."
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun buildNotification(context: Context, metrics: StressMetrics): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(ACTION_STOP).apply {
            setPackage(context.packageName)
        }
        val stopPendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = "Bat: ${metrics.batteryPct}% | Temp: ${metrics.batteryTempC}°C | ${metrics.thermalStatus.label}"

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("Stress Session Active (${metrics.activeModulesSummary})")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "STOP", stopPendingIntent)
            .build()
    }
}
