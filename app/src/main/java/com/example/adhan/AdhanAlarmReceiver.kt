package com.example.adhan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.core.PrayerAlertMode
import java.util.Calendar

class AdhanAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(EXTRA_TYPE) ?: TYPE_ADHAN
        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"

        if (type == TYPE_PRE_PRAYER) {
            val mins = intent.getIntExtra(EXTRA_PRE_MINUTES, 10)
            YomiNotificationHelper.showNotification(
                context = context,
                channelId = YomiNotificationHelper.CHANNEL_REMINDERS,
                notificationId = 5200 + prayerName.hashCode(),
                title = "اقترب موعد صلاة $prayerName",
                body = "متبقي $mins دقائق على دخول وقت الصلاة — استعد للوضوء."
            )
            return
        }

        val modeRaw = intent.getStringExtra(EXTRA_MODE) ?: PrayerAlertMode.FULL_ADHAN.name
        val mode = PrayerAlertMode.entries.firstOrNull { it.name == modeRaw } ?: PrayerAlertMode.FULL_ADHAN
        val muezzinId = intent.getStringExtra(EXTRA_MUEZZIN_ID) ?: "makkah"
        val sleepQuiet = intent.getBooleanExtra(EXTRA_SLEEP_QUIET, false)
        val sleepStart = intent.getIntExtra(EXTRA_SLEEP_START, 23)
        val sleepEnd = intent.getIntExtra(EXTRA_SLEEP_END, 4)

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val inQuietHours = sleepQuiet && if (sleepStart > sleepEnd) {
            hour >= sleepStart || hour < sleepEnd
        } else {
            hour in sleepStart until sleepEnd
        }

        if (mode == PrayerAlertMode.SILENT_NOTIFICATION || inQuietHours) {
            YomiNotificationHelper.showNotification(
                context = context,
                channelId = YomiNotificationHelper.CHANNEL_ADHAN,
                notificationId = 5300 + prayerName.hashCode(),
                title = "حان الآن موعد صلاة $prayerName",
                body = "تذكير هادئ بدخول وقت الصلاة."
            )
            return
        }

        if (mode == PrayerAlertMode.FULL_ADHAN || mode == PrayerAlertMode.SHORT_ALERT) {
            val serviceIntent = Intent(context, AdhanForegroundService::class.java).apply {
                putExtra(AdhanForegroundService.EXTRA_PRAYER_NAME, prayerName)
                putExtra(AdhanForegroundService.EXTRA_MUEZZIN_ID, muezzinId)
                putExtra(AdhanForegroundService.EXTRA_SHORT_ONLY, mode == PrayerAlertMode.SHORT_ALERT)
            }
            ContextCompat.startForegroundService(context, serviceIntent)
        }
    }

    companion object {
        const val EXTRA_TYPE = "extra_type"
        const val TYPE_ADHAN = "ADHAN"
        const val TYPE_PRE_PRAYER = "PRE_PRAYER"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_PRE_MINUTES = "extra_pre_minutes"
        const val EXTRA_SLEEP_QUIET = "extra_sleep_quiet"
        const val EXTRA_SLEEP_START = "extra_sleep_start"
        const val EXTRA_SLEEP_END = "extra_sleep_end"
    }
}
