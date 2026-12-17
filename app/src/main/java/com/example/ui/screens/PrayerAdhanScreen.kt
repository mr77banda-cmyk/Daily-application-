package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.adhan.AdhanAlarmScheduler
import com.example.adhan.AdhanCatalog
import com.example.core.PrayerAlertMode
import com.example.core.PrayerPrefs
import com.example.prayer.CityOption
import com.example.prayer.DailyPrayerSchedule
import com.example.prayer.PrayerName
import com.example.prayer.PrayerTimeCalculator
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.RoyalPurpleDeep
import com.example.ui.theme.SapphireBlue
import com.google.android.gms.location.LocationServices
import java.util.TimeZone
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrayerAdhanScreen(
    isArabic: Boolean,
    prayerPrefs: PrayerPrefs,
    schedule: DailyPrayerSchedule,
    nowMillis: Long,
    onUpdatePrayerPrefs: ((PrayerPrefs) -> PrayerPrefs) -> Unit,
    onSelectCity: (CityOption) -> Unit,
    onTestAdhan: (String, Boolean) -> Unit,
    onStopAdhanTest: () -> Unit,
    onStatusNotice: (String) -> Unit
) {
    val context = LocalContext.current
    var showCityPicker by remember { mutableStateOf(false) }
    var playingMuezzinId by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { onStopAdhanTest() }
    }

    @SuppressLint("MissingPermission")
    fun fetchCoarseGpsCity() {
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    val tzId = TimeZone.getDefault().id
                    onUpdatePrayerPrefs {
                        it.copy(
                            cityId = "gps",
                            cityNameAr = "موقعك الحالي (GPS)",
                            cityNameEn = "Current GPS Location",
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            timeZoneId = tzId
                        )
                    }
                    onStatusNotice(if (isArabic) "تم تحديد موقعك وتحديث المواقيت والقبلة بدقة" else "GPS location updated!")
                } else {
                    onStatusNotice(if (isArabic) "تعذر قراءة آخر موقع؛ يمكنك اختيار مدينتك يدويًا" else "Location unavailable; pick city manually")
                }
            }
        } catch (_: Exception) {
            onStatusNotice(if (isArabic) "اختر مدينتك يدويًا" else "Select your city manually")
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) fetchCoarseGpsCity()
        else onStatusNotice(if (isArabic) "تم رفض إذن الموقع؛ يمكنك اختيار المدينة يدويًا" else "Location denied; choose city manually")
    }

    val next = schedule.nextPrayer
    val diffSec = if (next != null) ((next.epochMillis - nowMillis) / 1000L).coerceAtLeast(0L) else 0L
    val h = diffSec / 3600L
    val m = (diffSec % 3600L) / 60L
    val s = diffSec % 60L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Prayer Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, GoldBright.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_prayer_bg),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Brush.verticalGradient(listOf(RoyalPurpleDeep.copy(alpha = 0.78f), Color(0xCC0D091A))))
                )
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isArabic) schedule.hijriDateAr else schedule.hijriDateEn,
                                style = MaterialTheme.typography.labelLarge,
                                color = GoldBright,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) "${prayerPrefs.cityNameAr} • ${schedule.timeZoneDisplay}" else "${prayerPrefs.cityNameEn} • ${schedule.timeZoneDisplay}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = SapphireBlue.copy(alpha = 0.35f)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Explore, contentDescription = "Qibla", tint = GoldBright, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isArabic) "القبلة ${schedule.qiblaDegrees.roundToInt()}°" else "Qibla ${schedule.qiblaDegrees.roundToInt()}°",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    if (next != null) {
                        Text(
                            text = if (isArabic) "الصلاة القادمة: ${next.prayer.nameAr} (${next.formattedTime()})" else "Next Prayer: ${next.prayer.nameEn} (${next.formattedTime()})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (isArabic) "متبقي: %02d:%02d:%02d".format(h, m, s) else "Countdown: %02d:%02d:%02d".format(h, m, s),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = GoldBright
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showCityPicker = true },
                            modifier = Modifier.weight(1f).testTag("pick_city_button")
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isArabic) "اختيار المدينة" else "City", color = Color.White)
                        }
                        Button(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                if (granted) fetchCoarseGpsCity()
                                else locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            },
                            modifier = Modifier.weight(1f).testTag("gps_location_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = Color(0xFF231300))
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isArabic) "تحديد GPS" else "Use GPS")
                        }
                    }
                }
            }
        }

        // Exact Alarm Banner if restricted on Android 12+
        if (!AdhanAlarmScheduler.canScheduleExact(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = GoldBright.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "لتشغيل الأذان في الخلفية بالثانية المضبوطة، فعّل إذن المنبهات الدقيقة." else "Enable Exact Alarms for accurate background Adhan.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                        }) {
                            Text(if (isArabic) "تفعيل" else "Allow")
                        }
                    }
                }
            }
        }

        // Daily Prayer Times + Per-Prayer Alert Mode
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isArabic) "مواقيت اليوم وتنبيه كل صلاة" else "Today's Prayers & Alert Modes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    schedule.prayers.forEach { entry ->
                        val isNext = next?.prayer == entry.prayer
                        val currentMode = when (entry.prayer) {
                            PrayerName.FAJR -> prayerPrefs.fajrMode
                            PrayerName.DHUHR -> prayerPrefs.dhuhrMode
                            PrayerName.ASR -> prayerPrefs.asrMode
                            PrayerName.MAGHRIB -> prayerPrefs.maghribMode
                            PrayerName.ISHA -> prayerPrefs.ishaMode
                            PrayerName.SUNRISE -> null
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isNext) RoyalPurple.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isArabic) entry.prayer.nameAr else entry.prayer.nameEn,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isNext) GoldBright else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = entry.formattedTime(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isNext) GoldBright else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (currentMode != null) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(
                                            PrayerAlertMode.FULL_ADHAN to (if (isArabic) "أذان كامل" else "Full"),
                                            PrayerAlertMode.SHORT_ALERT to (if (isArabic) "تكبير" else "Short"),
                                            PrayerAlertMode.SILENT_NOTIFICATION to (if (isArabic) "صامت" else "Silent"),
                                            PrayerAlertMode.MUTED to (if (isArabic) "إيقاف" else "Muted")
                                        ).forEach { (mode, label) ->
                                            FilterChip(
                                                selected = currentMode == mode,
                                                onClick = {
                                                    onUpdatePrayerPrefs { p ->
                                                        when (entry.prayer) {
                                                            PrayerName.FAJR -> p.copy(fajrMode = mode)
                                                            PrayerName.DHUHR -> p.copy(dhuhrMode = mode)
                                                            PrayerName.ASR -> p.copy(asrMode = mode)
                                                            PrayerName.MAGHRIB -> p.copy(maghribMode = mode)
                                                            PrayerName.ISHA -> p.copy(ishaMode = mode)
                                                            PrayerName.SUNRISE -> p
                                                        }
                                                    }
                                                },
                                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5 Offline Muezzin Voices
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = GoldBright)
                        Text(if (isArabic) "أصوات المؤذنين (تعمل أوفلاين)" else "Muezzin Voices (Offline Ready)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    AdhanCatalog.muezzins.forEach { voice ->
                        val selected = prayerPrefs.muezzinId == voice.id
                        val isPlaying = playingMuezzinId == voice.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) EmeraldSuccess.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdatePrayerPrefs { it.copy(muezzinId = voice.id) } }
                                .testTag("muezzin_select_${voice.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (isArabic) voice.nameAr else voice.nameEn, fontWeight = FontWeight.Bold)
                                    Text(if (isArabic) voice.maqamAr else voice.maqamEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = {
                                        if (isPlaying) {
                                            playingMuezzinId = null
                                            onStopAdhanTest()
                                        } else {
                                            playingMuezzinId = voice.id
                                            onTestAdhan(voice.id, false)
                                        }
                                    },
                                    modifier = Modifier.testTag("test_adhan_${voice.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = "Test Adhan",
                                        tint = if (isPlaying) MaterialTheme.colorScheme.error else GoldBright
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Calculation Method, Asr, Pre-reminder & Quiet Sleep
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Alarm, contentDescription = null, tint = SapphireBlue)
                        Text(if (isArabic) "طريقة الحساب والتنبيه المسبق" else "Calculation & Pre-Prayer Alert", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PrayerTimeCalculator.methods.forEach { method ->
                            FilterChip(
                                selected = prayerPrefs.calculationMethod == method.id,
                                onClick = { onUpdatePrayerPrefs { it.copy(calculationMethod = method.id) } },
                                label = { Text(if (isArabic) method.nameAr else method.nameEn, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prayerPrefs.asrMethod == "SHAFI",
                            onClick = { onUpdatePrayerPrefs { it.copy(asrMethod = "SHAFI") } },
                            label = { Text(if (isArabic) "مذهب الشافعي والجمهور" else "Shafi / Majority") }
                        )
                        FilterChip(
                            selected = prayerPrefs.asrMethod == "HANAFI",
                            onClick = { onUpdatePrayerPrefs { it.copy(asrMethod = "HANAFI") } },
                            label = { Text(if (isArabic) "المذهب الحنفي" else "Hanafi") }
                        )
                    }
                    Text(if (isArabic) "تذكير قبل الصلاة (دقائق):" else "Pre-prayer reminder (min):", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 5, 10, 15, 30).forEach { min ->
                            FilterChip(
                                selected = prayerPrefs.preReminderMinutes == min,
                                onClick = { onUpdatePrayerPrefs { it.copy(preReminderMinutes = min) } },
                                label = { Text(if (min == 0) (if (isArabic) "بدون" else "Off") else "$min") }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isArabic) "وضع عدم الإزعاج أثناء النوم" else "Sleep Quiet Hours", fontWeight = FontWeight.SemiBold)
                            Text(if (isArabic) "كتم الصوت التلقائي من ${prayerPrefs.sleepStartHour}:00 إلى ${prayerPrefs.sleepEndHour}:00" else "Mute ${prayerPrefs.sleepStartHour}:00 - ${prayerPrefs.sleepEndHour}:00", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = prayerPrefs.sleepQuietEnabled,
                            onCheckedChange = { enabled -> onUpdatePrayerPrefs { it.copy(sleepQuietEnabled = enabled) } }
                        )
                    }
                    Button(
                        onClick = {
                            AdhanAlarmScheduler.scheduleAllForToday(context, prayerPrefs)
                            onStatusNotice(if (isArabic) "تم جدولة جميع منبهات الأذان والتنبيه المسبق لليوم" else "Scheduled all today's Adhan alarms")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("schedule_adhan_alarms_button")
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isArabic) "تفعيل وجدولة الأذان في الخلفية الآن" else "Schedule Background Adhan Alarms")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showCityPicker) {
        AlertDialog(
            onDismissRequest = { showCityPicker = false },
            title = { Text(if (isArabic) "اختر المدينة" else "Select City") },
            text = {
                LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PrayerTimeCalculator.cities.size) { idx ->
                        val c = PrayerTimeCalculator.cities[idx]
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (prayerPrefs.cityId == c.id) RoyalPurple.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSelectCity(c)
                                showCityPicker = false
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(if (isArabic) "${c.nameAr} (${c.countryAr})" else c.nameEn, fontWeight = FontWeight.SemiBold)
                                Text(c.timeZoneId, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityPicker = false }) { Text(if (isArabic) "إغلاق" else "Close") }
            }
        )
    }
}
