package com.example.adhan

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object YomiNotificationHelper {
    const val CHANNEL_ADHAN = "yomi_adhan_channel"
    const val CHANNEL_REMINDERS = "yomi_reminders_channel"
    const val CHANNEL_BROADCAST = "yomi_broadcast_channel"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val adhan = NotificationChannel(
                CHANNEL_ADHAN,
                "الأذان ومواقيت الصلاة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات الأذان وأوقات الصلوات الخمس"
                enableVibration(true)
            }

            val reminders = NotificationChannel(
                CHANNEL_REMINDERS,
                "التذكيرات والمهام والدروس",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تذكيرات المواعيد والدروس والواجبات"
                enableVibration(true)
            }

            val broadcast = NotificationChannel(
                CHANNEL_BROADCAST,
                "إشعارات الإدارة والتحديات",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "رسائل وإشعارات جماعية من إدارة يومي"
                enableVibration(true)
            }

            nm.createNotificationChannel(adhan)
            nm.createNotificationChannel(reminders)
            nm.createNotificationChannel(broadcast)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingOpen)

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
        }
    }
}
