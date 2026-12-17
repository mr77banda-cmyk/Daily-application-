package com.example.prayer

import android.icu.util.IslamicCalendar
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

enum class PrayerName(val key: String, val nameAr: String, val nameEn: String) {
    FAJR("FAJR", "الفجر", "Fajr"),
    SUNRISE("SUNRISE", "الشروق", "Sunrise"),
    DHUHR("DHUHR", "الظهر", "Dhuhr"),
    ASR("ASR", "العصر", "Asr"),
    MAGHRIB("MAGHRIB", "المغرب", "Maghrib"),
    ISHA("ISHA", "العشاء", "Isha")
}

data class PrayerTimeEntry(
    val prayer: PrayerName,
    val hour: Int,
    val minute: Int,
    val epochMillis: Long
) {
    fun formattedTime(): String = String.format(Locale.US, "%02d:%02d", hour, minute)
}

data class CityOption(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val countryAr: String,
    val lat: Double,
    val lon: Double,
    val timeZoneId: String,
    val defaultMethod: String
)

data class CalcMethodDef(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null
)

data class DailyPrayerSchedule(
    val prayers: List<PrayerTimeEntry>,
    val nextPrayer: PrayerTimeEntry?,
    val hijriDateAr: String,
    val hijriDateEn: String,
    val qiblaDegrees: Double,
    val timeZoneDisplay: String,
    val isDstActive: Boolean
)

object PrayerTimeCalculator {

    val cities: List<CityOption> = listOf(
        CityOption("cairo", "القاهرة", "Cairo", "مصر", 30.0444, 31.2357, "Africa/Cairo", "EGYPT"),
        CityOption("alexandria", "الإسكندرية", "Alexandria", "مصر", 31.2001, 29.9187, "Africa/Cairo", "EGYPT"),
        CityOption("giza", "الجيزة", "Giza", "مصر", 30.0131, 31.2089, "Africa/Cairo", "EGYPT"),
        CityOption("mansoura", "المنصورة", "Mansoura", "مصر", 31.0409, 31.3785, "Africa/Cairo", "EGYPT"),
        CityOption("aswan", "أسوان", "Aswan", "مصر", 24.0889, 32.8998, "Africa/Cairo", "EGYPT"),
        CityOption("makkah", "مكة المكرمة", "Makkah", "السعودية", 21.4225, 39.8262, "Asia/Riyadh", "UMM_AL_QURA"),
        CityOption("madinah", "المدينة المنورة", "Madinah", "السعودية", 24.5247, 39.5692, "Asia/Riyadh", "UMM_AL_QURA"),
        CityOption("riyadh", "الرياض", "Riyadh", "السعودية", 24.7136, 46.6753, "Asia/Riyadh", "UMM_AL_QURA"),
        CityOption("dubai", "دبي", "Dubai", "الإمارات", 25.2048, 55.2708, "Asia/Dubai", "UMM_AL_QURA"),
        CityOption("amman", "عمّان", "Amman", "الأردن", 31.9454, 35.9284, "Asia/Amman", "MWL"),
        CityOption("baghdad", "بغداد", "Baghdad", "العراق", 33.3152, 44.3661, "Asia/Baghdad", "MWL"),
        CityOption("casablanca", "الدار البيضاء", "Casablanca", "المغرب", 33.5731, -7.5898, "Africa/Casablanca", "MWL"),
        CityOption("istanbul", "إسطنبول", "Istanbul", "تركيا", 41.0082, 28.9784, "Europe/Istanbul", "MWL"),
        CityOption("london", "لندن", "London", "المملكة المتحدة", 51.5072, -0.1276, "Europe/London", "ISNA")
    )

    val methods: List<CalcMethodDef> = listOf(
        CalcMethodDef("EGYPT", "الهيئة المصرية العامة للمساحة", "Egyptian General Authority", 19.5, 17.5),
        CalcMethodDef("UMM_AL_QURA", "أم القرى - مكة المكرمة", "Umm Al-Qura, Makkah", 18.5, 0.0, 90),
        CalcMethodDef("MWL", "رابطة العالم الإسلامي", "Muslim World League", 18.0, 17.0),
        CalcMethodDef("ISNA", "أمريكا الشمالية (ISNA)", "ISNA", 15.0, 15.0),
        CalcMethodDef("KARACHI", "جامعة العلوم الإسلامية بكراتشي", "Karachi", 18.0, 18.0)
    )

    fun calculateSchedule(
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        methodId: String,
        asrMethod: String,
        nowMillis: Long = System.currentTimeMillis()
    ): DailyPrayerSchedule {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val tzOffsetHours = tz.getOffset(nowMillis) / 3_600_000.0
        val isDst = tz.inDaylightTime(cal.time)

        val method = methods.firstOrNull { it.id == methodId } ?: methods.first()
        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        val dhuhrTime = midDay(jd + 0.5, tzOffsetHours, longitude)
        val sunriseTime = sunAngleTime(jd + 0.5, 0.833, true, latitude, longitude, tzOffsetHours)
        val sunsetTime = sunAngleTime(jd + 0.5, 0.833, false, latitude, longitude, tzOffsetHours)
        val fajrTime = sunAngleTime(jd + 0.5, method.fajrAngle, true, latitude, longitude, tzOffsetHours)
        val asrFactor = if (asrMethod == "HANAFI") 2.0 else 1.0
        val asrTime = asrTime(jd + 0.5, asrFactor, latitude, longitude, tzOffsetHours)
        val ishaTime = if (method.ishaMinutesAfterMaghrib != null) {
            sunsetTime + method.ishaMinutesAfterMaghrib / 60.0
        } else {
            sunAngleTime(jd + 0.5, method.ishaAngle, false, latitude, longitude, tzOffsetHours)
        }

        val baseCal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        fun makeEntry(name: PrayerName, decimalHours: Double): PrayerTimeEntry {
            val wrapped = ((decimalHours % 24.0) + 24.0) % 24.0
            val totalMinutes = kotlin.math.round(wrapped * 60.0).toInt() % (24 * 60)
            val h = totalMinutes / 60
            val m = totalMinutes % 60
            val entryCal = (baseCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, h)
                set(Calendar.MINUTE, m)
            }
            return PrayerTimeEntry(name, h, m, entryCal.timeInMillis)
        }

        val list = listOf(
            makeEntry(PrayerName.FAJR, fajrTime),
            makeEntry(PrayerName.SUNRISE, sunriseTime),
            makeEntry(PrayerName.DHUHR, dhuhrTime),
            makeEntry(PrayerName.ASR, asrTime),
            makeEntry(PrayerName.MAGHRIB, sunsetTime),
            makeEntry(PrayerName.ISHA, ishaTime)
        )

        val obligatories = list.filter { it.prayer != PrayerName.SUNRISE }
        val nextToday = obligatories.firstOrNull { it.epochMillis > nowMillis }
        val nextPrayer = nextToday ?: run {
            val tomorrow = calculateTomorrowFajr(latitude, longitude, timeZoneId, methodId, asrMethod, nowMillis)
            tomorrow
        }

        val (hijriAr, hijriEn) = getHijriDate(nowMillis, tz)
        val qibla = calculateQiblaBearing(latitude, longitude)

        return DailyPrayerSchedule(
            prayers = list,
            nextPrayer = nextPrayer,
            hijriDateAr = hijriAr,
            hijriDateEn = hijriEn,
            qiblaDegrees = qibla,
            timeZoneDisplay = "$timeZoneId (UTC${if (tzOffsetHours >= 0) "+" else ""}${tzOffsetHours.toInt()})",
            isDstActive = isDst
        )
    }

    private fun calculateTomorrowFajr(
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        methodId: String,
        asrMethod: String,
        nowMillis: Long
    ): PrayerTimeEntry {
        val tomorrowMillis = nowMillis + 24L * 60L * 60L * 1000L
        val tz = TimeZone.getTimeZone(timeZoneId)
        val cal = Calendar.getInstance(tz).apply { timeInMillis = tomorrowMillis }
        val jd = julianDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH)) - longitude / (15.0 * 24.0)
        val tzOffsetHours = tz.getOffset(tomorrowMillis) / 3_600_000.0
        val method = methods.firstOrNull { it.id == methodId } ?: methods.first()
        val fajrHours = sunAngleTime(jd + 0.5, method.fajrAngle, true, latitude, longitude, tzOffsetHours)
        val wrapped = ((fajrHours % 24.0) + 24.0) % 24.0
        val totalMinutes = kotlin.math.round(wrapped * 60.0).toInt() % (24 * 60)
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        cal.set(Calendar.HOUR_OF_DAY, h)
        cal.set(Calendar.MINUTE, m)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return PrayerTimeEntry(PrayerName.FAJR, h, m, cal.timeInMillis)
    }

    fun getHijriDate(nowMillis: Long, tz: TimeZone): Pair<String, String> {
        return try {
            val islamic = IslamicCalendar(android.icu.util.TimeZone.getTimeZone(tz.id))
            islamic.timeInMillis = nowMillis
            val day = islamic.get(IslamicCalendar.DAY_OF_MONTH)
            val month = islamic.get(IslamicCalendar.MONTH)
            val year = islamic.get(IslamicCalendar.YEAR)
            val monthsAr = listOf(
                "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
                "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
                "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
            )
            val monthsEn = listOf(
                "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
                "Jumada al-Awwal", "Jumada al-Thani", "Rajab", "Sha'ban",
                "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
            )
            val mAr = monthsAr.getOrElse(month) { "" }
            val mEn = monthsEn.getOrElse(month) { "" }
            "$day $mAr $year هـ" to "$day $mEn $year AH"
        } catch (_: Exception) {
            "—" to "—"
        }
    }

    fun calculateQiblaBearing(latDeg: Double, lonDeg: Double): Double {
        val kaabaLat = Math.toRadians(21.4225)
        val kaabaLon = Math.toRadians(39.8262)
        val lat = Math.toRadians(latDeg)
        val lon = Math.toRadians(lonDeg)
        val dLon = kaabaLon - lon
        val y = sin(dLon) * cos(kaabaLat)
        val x = cos(lat) * sin(kaabaLat) - sin(lat) * cos(kaabaLat) * cos(dLon)
        val bearing = Math.toDegrees(atan2(y, x))
        return (bearing + 360.0) % 360.0
    }

    // --- Astronomical Jean Meeus / PrayTimes Solar Equations ---
    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = darcsin(dsin(e) * dsin(l))
        return decl to eqt
    }

    private fun midDay(jd: Double, tzOffset: Double, lon: Double): Double {
        val (_, eqt) = sunPosition(jd)
        return fixHour(12.0 - eqt + tzOffset - lon / 15.0)
    }

    private fun sunAngleTime(
        jd: Double,
        angle: Double,
        isMorning: Boolean,
        lat: Double,
        lon: Double,
        tzOffset: Double
    ): Double {
        val (decl, _) = sunPosition(jd)
        val noon = midDay(jd, tzOffset, lon)
        val numerator = -dsin(angle) - dsin(decl) * dsin(lat)
        val denominator = dcos(decl) * dcos(lat)
        val ratio = (numerator / denominator).coerceIn(-1.0, 1.0)
        val t = (1.0 / 15.0) * darccos(ratio)
        return noon + if (isMorning) -t else t
    }

    private fun asrTime(
        jd: Double,
        factor: Double,
        lat: Double,
        lon: Double,
        tzOffset: Double
    ): Double {
        val (decl, _) = sunPosition(jd)
        val angle = -darccot(factor + dtan(abs(lat - decl)))
        return sunAngleTime(jd, angle, false, lat, lon, tzOffset)
    }

    private fun dsin(d: Double) = sin(d * PI / 180.0)
    private fun dcos(d: Double) = cos(d * PI / 180.0)
    private fun dtan(d: Double) = tan(d * PI / 180.0)
    private fun darcsin(x: Double) = asin(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun darccos(x: Double) = acos(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun darctan2(y: Double, x: Double) = atan2(y, x) * 180.0 / PI
    private fun darccot(x: Double) = atan2(1.0, x) * 180.0 / PI
    private fun fixAngle(a: Double) = ((a % 360.0) + 360.0) % 360.0
    private fun fixHour(h: Double) = ((h % 24.0) + 24.0) % 24.0
}
