package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.yomiDataStore: DataStore<Preferences> by preferencesDataStore(name = "yomi_prefs")

enum class PrayerAlertMode { FULL_ADHAN, SHORT_ALERT, SILENT_NOTIFICATION, MUTED }

data class PrayerPrefs(
    val cityId: String = "cairo",
    val cityNameAr: String = "القاهرة",
    val cityNameEn: String = "Cairo",
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
    val timeZoneId: String = "Africa/Cairo",
    val calculationMethod: String = "EGYPT",
    val asrMethod: String = "SHAFI",
    val muezzinId: String = "makkah",
    val preReminderMinutes: Int = 10,
    val sleepQuietEnabled: Boolean = false,
    val sleepStartHour: Int = 23,
    val sleepEndHour: Int = 4,
    val fajrMode: PrayerAlertMode = PrayerAlertMode.FULL_ADHAN,
    val dhuhrMode: PrayerAlertMode = PrayerAlertMode.FULL_ADHAN,
    val asrMode: PrayerAlertMode = PrayerAlertMode.FULL_ADHAN,
    val maghribMode: PrayerAlertMode = PrayerAlertMode.FULL_ADHAN,
    val ishaMode: PrayerAlertMode = PrayerAlertMode.FULL_ADHAN
)

data class ReminderPrefs(
    val prayerReminders: Boolean = true,
    val taskReminders: Boolean = true,
    val incompleteTaskReminders: Boolean = true,
    val lessonReminders: Boolean = true,
    val homeworkReminders: Boolean = true,
    val scheduleReminders: Boolean = true,
    val sleepWakeReminders: Boolean = true,
    val dailyGoalsReminders: Boolean = true,
    val challengeReminders: Boolean = true,
    val friendRequestReminders: Boolean = true,
    val chatReminders: Boolean = true,
    val streakReminders: Boolean = true,
    val reminderLeadMinutes: Int = 15,
    val repeatCount: Int = 1,
    val reminderTone: String = "takbir"
)

data class AppUserPrefs(
    val language: String = "ar",
    val themeMode: String = "DARK",
    val forceOfflineMode: Boolean = false,
    val offlineWorkspaceActive: Boolean = false,
    val offlineDisplayName: String = "ضيف يومي",
    val lastBroadcastSeenId: String = "",
    val prayer: PrayerPrefs = PrayerPrefs(),
    val reminders: ReminderPrefs = ReminderPrefs()
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FORCE_OFFLINE = booleanPreferencesKey("force_offline")
        val OFFLINE_WORKSPACE = booleanPreferencesKey("offline_workspace")
        val OFFLINE_NAME = stringPreferencesKey("offline_display_name")
        val LAST_BROADCAST_ID = stringPreferencesKey("last_broadcast_id")

        val CITY_ID = stringPreferencesKey("prayer_city_id")
        val CITY_NAME_AR = stringPreferencesKey("prayer_city_ar")
        val CITY_NAME_EN = stringPreferencesKey("prayer_city_en")
        val LAT = doublePreferencesKey("prayer_lat")
        val LON = doublePreferencesKey("prayer_lon")
        val TZ = stringPreferencesKey("prayer_tz")
        val CALC_METHOD = stringPreferencesKey("prayer_calc_method")
        val ASR_METHOD = stringPreferencesKey("prayer_asr_method")
        val MUEZZIN_ID = stringPreferencesKey("prayer_muezzin_id")
        val PRE_MIN = intPreferencesKey("prayer_pre_min")
        val SLEEP_QUIET = booleanPreferencesKey("sleep_quiet_enabled")
        val SLEEP_START = intPreferencesKey("sleep_start_hour")
        val SLEEP_END = intPreferencesKey("sleep_end_hour")

        val FAJR_MODE = stringPreferencesKey("fajr_mode")
        val DHUHR_MODE = stringPreferencesKey("dhuhr_mode")
        val ASR_MODE = stringPreferencesKey("asr_mode")
        val MAGHRIB_MODE = stringPreferencesKey("maghrib_mode")
        val ISHA_MODE = stringPreferencesKey("isha_mode")

        val REM_PRAYER = booleanPreferencesKey("rem_prayer")
        val REM_TASK = booleanPreferencesKey("rem_task")
        val REM_INCOMPLETE = booleanPreferencesKey("rem_incomplete")
        val REM_LESSON = booleanPreferencesKey("rem_lesson")
        val REM_HOMEWORK = booleanPreferencesKey("rem_homework")
        val REM_SCHEDULE = booleanPreferencesKey("rem_schedule")
        val REM_SLEEP = booleanPreferencesKey("rem_sleep")
        val REM_GOALS = booleanPreferencesKey("rem_goals")
        val REM_CHALLENGE = booleanPreferencesKey("rem_challenge")
        val REM_FRIEND = booleanPreferencesKey("rem_friend")
        val REM_CHAT = booleanPreferencesKey("rem_chat")
        val REM_STREAK = booleanPreferencesKey("rem_streak")
        val REM_LEAD = intPreferencesKey("rem_lead_min")
        val REM_REPEAT = intPreferencesKey("rem_repeat_count")
        val REM_TONE = stringPreferencesKey("rem_tone")
    }

    val prefsFlow: Flow<AppUserPrefs> = context.yomiDataStore.data.map { p ->
        fun parseMode(raw: String?): PrayerAlertMode =
            PrayerAlertMode.entries.firstOrNull { it.name == raw } ?: PrayerAlertMode.FULL_ADHAN

        AppUserPrefs(
            language = p[Keys.LANGUAGE] ?: "ar",
            themeMode = p[Keys.THEME_MODE] ?: "DARK",
            forceOfflineMode = p[Keys.FORCE_OFFLINE] ?: false,
            offlineWorkspaceActive = p[Keys.OFFLINE_WORKSPACE] ?: false,
            offlineDisplayName = p[Keys.OFFLINE_NAME] ?: "ضيف يومي",
            lastBroadcastSeenId = p[Keys.LAST_BROADCAST_ID] ?: "",
            prayer = PrayerPrefs(
                cityId = p[Keys.CITY_ID] ?: "cairo",
                cityNameAr = p[Keys.CITY_NAME_AR] ?: "القاهرة",
                cityNameEn = p[Keys.CITY_NAME_EN] ?: "Cairo",
                latitude = p[Keys.LAT] ?: 30.0444,
                longitude = p[Keys.LON] ?: 31.2357,
                timeZoneId = p[Keys.TZ] ?: "Africa/Cairo",
                calculationMethod = p[Keys.CALC_METHOD] ?: "EGYPT",
                asrMethod = p[Keys.ASR_METHOD] ?: "SHAFI",
                muezzinId = p[Keys.MUEZZIN_ID] ?: "makkah",
                preReminderMinutes = p[Keys.PRE_MIN] ?: 10,
                sleepQuietEnabled = p[Keys.SLEEP_QUIET] ?: false,
                sleepStartHour = p[Keys.SLEEP_START] ?: 23,
                sleepEndHour = p[Keys.SLEEP_END] ?: 4,
                fajrMode = parseMode(p[Keys.FAJR_MODE]),
                dhuhrMode = parseMode(p[Keys.DHUHR_MODE]),
                asrMode = parseMode(p[Keys.ASR_MODE]),
                maghribMode = parseMode(p[Keys.MAGHRIB_MODE]),
                ishaMode = parseMode(p[Keys.ISHA_MODE])
            ),
            reminders = ReminderPrefs(
                prayerReminders = p[Keys.REM_PRAYER] ?: true,
                taskReminders = p[Keys.REM_TASK] ?: true,
                incompleteTaskReminders = p[Keys.REM_INCOMPLETE] ?: true,
                lessonReminders = p[Keys.REM_LESSON] ?: true,
                homeworkReminders = p[Keys.REM_HOMEWORK] ?: true,
                scheduleReminders = p[Keys.REM_SCHEDULE] ?: true,
                sleepWakeReminders = p[Keys.REM_SLEEP] ?: true,
                dailyGoalsReminders = p[Keys.REM_GOALS] ?: true,
                challengeReminders = p[Keys.REM_CHALLENGE] ?: true,
                friendRequestReminders = p[Keys.REM_FRIEND] ?: true,
                chatReminders = p[Keys.REM_CHAT] ?: true,
                streakReminders = p[Keys.REM_STREAK] ?: true,
                reminderLeadMinutes = p[Keys.REM_LEAD] ?: 15,
                repeatCount = p[Keys.REM_REPEAT] ?: 1,
                reminderTone = p[Keys.REM_TONE] ?: "takbir"
            )
        )
    }

    suspend fun setLanguage(lang: String) {
        context.yomiDataStore.edit { it[Keys.LANGUAGE] = lang }
    }

    suspend fun setThemeMode(mode: String) {
        context.yomiDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setForceOfflineMode(offline: Boolean) {
        context.yomiDataStore.edit { it[Keys.FORCE_OFFLINE] = offline }
    }

    suspend fun setOfflineWorkspaceActive(active: Boolean, displayName: String? = null) {
        context.yomiDataStore.edit {
            it[Keys.OFFLINE_WORKSPACE] = active
            if (!displayName.isNullOrBlank()) it[Keys.OFFLINE_NAME] = displayName
        }
    }

    suspend fun setLastBroadcastSeenId(id: String) {
        context.yomiDataStore.edit { it[Keys.LAST_BROADCAST_ID] = id }
    }

    suspend fun updatePrayerPrefs(transform: (PrayerPrefs) -> PrayerPrefs) {
        context.yomiDataStore.edit { p ->
            val current = PrayerPrefs(
                cityId = p[Keys.CITY_ID] ?: "cairo",
                cityNameAr = p[Keys.CITY_NAME_AR] ?: "القاهرة",
                cityNameEn = p[Keys.CITY_NAME_EN] ?: "Cairo",
                latitude = p[Keys.LAT] ?: 30.0444,
                longitude = p[Keys.LON] ?: 31.2357,
                timeZoneId = p[Keys.TZ] ?: "Africa/Cairo",
                calculationMethod = p[Keys.CALC_METHOD] ?: "EGYPT",
                asrMethod = p[Keys.ASR_METHOD] ?: "SHAFI",
                muezzinId = p[Keys.MUEZZIN_ID] ?: "makkah",
                preReminderMinutes = p[Keys.PRE_MIN] ?: 10,
                sleepQuietEnabled = p[Keys.SLEEP_QUIET] ?: false,
                sleepStartHour = p[Keys.SLEEP_START] ?: 23,
                sleepEndHour = p[Keys.SLEEP_END] ?: 4,
                fajrMode = PrayerAlertMode.entries.firstOrNull { it.name == p[Keys.FAJR_MODE] } ?: PrayerAlertMode.FULL_ADHAN,
                dhuhrMode = PrayerAlertMode.entries.firstOrNull { it.name == p[Keys.DHUHR_MODE] } ?: PrayerAlertMode.FULL_ADHAN,
                asrMode = PrayerAlertMode.entries.firstOrNull { it.name == p[Keys.ASR_MODE] } ?: PrayerAlertMode.FULL_ADHAN,
                maghribMode = PrayerAlertMode.entries.firstOrNull { it.name == p[Keys.MAGHRIB_MODE] } ?: PrayerAlertMode.FULL_ADHAN,
                ishaMode = PrayerAlertMode.entries.firstOrNull { it.name == p[Keys.ISHA_MODE] } ?: PrayerAlertMode.FULL_ADHAN
            )
            val next = transform(current)
            p[Keys.CITY_ID] = next.cityId
            p[Keys.CITY_NAME_AR] = next.cityNameAr
            p[Keys.CITY_NAME_EN] = next.cityNameEn
            p[Keys.LAT] = next.latitude
            p[Keys.LON] = next.longitude
            p[Keys.TZ] = next.timeZoneId
            p[Keys.CALC_METHOD] = next.calculationMethod
            p[Keys.ASR_METHOD] = next.asrMethod
            p[Keys.MUEZZIN_ID] = next.muezzinId
            p[Keys.PRE_MIN] = next.preReminderMinutes
            p[Keys.SLEEP_QUIET] = next.sleepQuietEnabled
            p[Keys.SLEEP_START] = next.sleepStartHour
            p[Keys.SLEEP_END] = next.sleepEndHour
            p[Keys.FAJR_MODE] = next.fajrMode.name
            p[Keys.DHUHR_MODE] = next.dhuhrMode.name
            p[Keys.ASR_MODE] = next.asrMode.name
            p[Keys.MAGHRIB_MODE] = next.maghribMode.name
            p[Keys.ISHA_MODE] = next.ishaMode.name
        }
    }

    suspend fun updateReminderPrefs(transform: (ReminderPrefs) -> ReminderPrefs) {
        context.yomiDataStore.edit { p ->
            val current = ReminderPrefs(
                prayerReminders = p[Keys.REM_PRAYER] ?: true,
                taskReminders = p[Keys.REM_TASK] ?: true,
                incompleteTaskReminders = p[Keys.REM_INCOMPLETE] ?: true,
                lessonReminders = p[Keys.REM_LESSON] ?: true,
                homeworkReminders = p[Keys.REM_HOMEWORK] ?: true,
                scheduleReminders = p[Keys.REM_SCHEDULE] ?: true,
                sleepWakeReminders = p[Keys.REM_SLEEP] ?: true,
                dailyGoalsReminders = p[Keys.REM_GOALS] ?: true,
                challengeReminders = p[Keys.REM_CHALLENGE] ?: true,
                friendRequestReminders = p[Keys.REM_FRIEND] ?: true,
                chatReminders = p[Keys.REM_CHAT] ?: true,
                streakReminders = p[Keys.REM_STREAK] ?: true,
                reminderLeadMinutes = p[Keys.REM_LEAD] ?: 15,
                repeatCount = p[Keys.REM_REPEAT] ?: 1,
                reminderTone = p[Keys.REM_TONE] ?: "takbir"
            )
            val next = transform(current)
            p[Keys.REM_PRAYER] = next.prayerReminders
            p[Keys.REM_TASK] = next.taskReminders
            p[Keys.REM_INCOMPLETE] = next.incompleteTaskReminders
            p[Keys.REM_LESSON] = next.lessonReminders
            p[Keys.REM_HOMEWORK] = next.homeworkReminders
            p[Keys.REM_SCHEDULE] = next.scheduleReminders
            p[Keys.REM_SLEEP] = next.sleepWakeReminders
            p[Keys.REM_GOALS] = next.dailyGoalsReminders
            p[Keys.REM_CHALLENGE] = next.challengeReminders
            p[Keys.REM_FRIEND] = next.friendRequestReminders
            p[Keys.REM_CHAT] = next.chatReminders
            p[Keys.REM_STREAK] = next.streakReminders
            p[Keys.REM_LEAD] = next.reminderLeadMinutes
            p[Keys.REM_REPEAT] = next.repeatCount
            p[Keys.REM_TONE] = next.reminderTone
        }
    }
}
