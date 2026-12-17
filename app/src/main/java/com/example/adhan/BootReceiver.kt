package com.example.adhan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prefs = SettingsDataStore(context.applicationContext).prefsFlow.first()
                    AdhanAlarmScheduler.scheduleAllForToday(context.applicationContext, prefs.prayer)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
