package com.example.adhan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.core.PrayerAlertMode
import com.example.core.PrayerPrefs
import com.example.prayer.PrayerName
import com.example.prayer.PrayerTimeCalculator

object AdhanAlarmScheduler {

    fun scheduleAllForToday(context: Context, prefs: PrayerPrefs) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val schedule = PrayerTimeCalculator.calculateSchedule(
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            timeZoneId = prefs.timeZoneId,
            methodId = prefs.calculationMethod,
            asrMethod = prefs.asrMethod
        )
        val now = System.currentTimeMillis()

        schedule.prayers.filter { it.prayer != PrayerName.SUNRISE }.forEachIndexed { idx, entry ->
            val mode = when (entry.prayer) {
                PrayerName.FAJR -> prefs.fajrMode
                PrayerName.DHUHR -> prefs.dhuhrMode
                PrayerName.ASR -> prefs.asrMode
                PrayerName.MAGHRIB -> prefs.maghribMode
                PrayerName.ISHA -> prefs.ishaMode
                PrayerName.SUNRISE -> PrayerAlertMode.MUTED
            }
            if (mode == PrayerAlertMode.MUTED) return@forEachIndexed

            val triggerAt = if (entry.epochMillis > now) {
                entry.epochMillis
            } else {
                entry.epochMillis + 24L * 60L * 60L * 1000L
            }

            // Main Adhan alarm
            val mainIntent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                putExtra(AdhanAlarmReceiver.EXTRA_TYPE, AdhanAlarmReceiver.TYPE_ADHAN)
                putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_NAME, entry.prayer.nameAr)
                putExtra(AdhanAlarmReceiver.EXTRA_MUEZZIN_ID, prefs.muezzinId)
                putExtra(AdhanAlarmReceiver.EXTRA_MODE, mode.name)
                putExtra(AdhanAlarmReceiver.EXTRA_SLEEP_QUIET, prefs.sleepQuietEnabled)
                putExtra(AdhanAlarmReceiver.EXTRA_SLEEP_START, prefs.sleepStartHour)
                putExtra(AdhanAlarmReceiver.EXTRA_SLEEP_END, prefs.sleepEndHour)
            }
            val mainPending = PendingIntent.getBroadcast(
                context,
                5000 + idx,
                mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleExactSafe(alarmManager, triggerAt, mainPending)

            // Pre-prayer reminder alarm
            if (prefs.preReminderMinutes > 0) {
                val preTrigger = triggerAt - prefs.preReminderMinutes * 60_000L
                if (preTrigger > now) {
                    val preIntent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                        putExtra(AdhanAlarmReceiver.EXTRA_TYPE, AdhanAlarmReceiver.TYPE_PRE_PRAYER)
                        putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_NAME, entry.prayer.nameAr)
                        putExtra(AdhanAlarmReceiver.EXTRA_PRE_MINUTES, prefs.preReminderMinutes)
                    }
                    val prePending = PendingIntent.getBroadcast(
                        context,
                        5100 + idx,
                        preIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    scheduleExactSafe(alarmManager, preTrigger, prePending)
                }
            }
        }
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    private fun scheduleExactSafe(am: AlarmManager, triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }
}
