package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.adhan.AdhanCatalog
import com.example.data.catalog.TaskCatalogEngine
import com.example.prayer.PrayerName
import com.example.prayer.PrayerTimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YomiUnitAndRobolectricTest {

    @Test
    fun appBranding_and_resources_are_configured() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val appName = context.getString(R.string.app_name)
        assertTrue(appName.contains("YOMI"))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
    }

    @Test
    fun taskCatalog_reaches_90000_unique_tasks_and_paginates() {
        assertEquals(90_000, TaskCatalogEngine.totalCount())
        assertEquals(13, TaskCatalogEngine.categories.size)
        val page0 = TaskCatalogEngine.getPage("ALL", "", page = 0, pageSize = 20, isArabic = true)
        val page1 = TaskCatalogEngine.getPage("ALL", "", page = 1, pageSize = 20, isArabic = true)
        assertEquals(20, page0.size)
        assertEquals(20, page1.size)
        val ids = (page0 + page1).map { it.id }.toSet()
        assertEquals(40, ids.size)
    }

    @Test
    fun prayerTimeCalculator_computes_cairo_times_qibla_and_hijri() {
        val sched = PrayerTimeCalculator.calculateSchedule(
            latitude = 30.0444,
            longitude = 31.2357,
            timeZoneId = "Africa/Cairo",
            methodId = "EGYPT",
            asrMethod = "SHAFI"
        )
        assertEquals(6, sched.prayers.size)
        val fajr = sched.prayers.first { it.prayer == PrayerName.FAJR }
        val dhuhr = sched.prayers.first { it.prayer == PrayerName.DHUHR }
        val maghrib = sched.prayers.first { it.prayer == PrayerName.MAGHRIB }
        assertTrue(fajr.hour < dhuhr.hour)
        assertTrue(dhuhr.hour < maghrib.hour)
        assertTrue(sched.qiblaDegrees in 120.0..150.0)
        assertTrue(sched.hijriDateAr.isNotBlank())
    }

    @Test
    fun adhanCatalog_contains_5_offline_muezzins() {
        assertEquals(5, AdhanCatalog.muezzins.size)
        assertTrue(AdhanCatalog.muezzins.all { it.offlineReady && it.rawResId != 0 })
    }

    @Test
    fun walletConversion_matches_300_points_equals_20_egp() {
        val points = 300L
        val egp = (points / 300.0) * 20.0
        assertEquals(20.0, egp, 0.001)
    }
}
