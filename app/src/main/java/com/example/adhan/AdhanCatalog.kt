package com.example.adhan

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.annotation.RawRes
import com.example.R

data class MuezzinVoice(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val maqamAr: String,
    val maqamEn: String,
    @RawRes val rawResId: Int,
    val offlineReady: Boolean = true
)

object AdhanCatalog {
    val muezzins: List<MuezzinVoice> = listOf(
        MuezzinVoice(
            id = "makkah",
            nameAr = "أذان المسجد الحرام — مكة",
            nameEn = "Masjid Al-Haram — Makkah",
            maqamAr = "مقام رصد حرمي (متاح أوفلاين)",
            maqamEn = "Haramain Rast Maqam (Offline Ready)",
            rawResId = R.raw.adhan_makkah
        ),
        MuezzinVoice(
            id = "alafasy",
            nameAr = "الشيخ مشاري راشد العفاسي",
            nameEn = "Sheikh Mishary Alafasy",
            maqamAr = "مقام حجازي نقي (متاح أوفلاين)",
            maqamEn = "Hijaz Maqam (Offline Ready)",
            rawResId = R.raw.adhan_hijaz
        ),
        MuezzinVoice(
            id = "abdulbasit",
            nameAr = "الشيخ عبد الباسط عبد الصمد",
            nameEn = "Sheikh Abdul Basit",
            maqamAr = "مقام بياتي مصري أصيل (متاح أوفلاين)",
            maqamEn = "Egyptian Bayati Maqam (Offline Ready)",
            rawResId = R.raw.adhan_bayati
        ),
        MuezzinVoice(
            id = "refaat",
            nameAr = "الشيخ محمد رفعت — نداء الفجر",
            nameEn = "Sheikh Mohamed Refaat — Fajr",
            maqamAr = "مقام صبا هادئ للفجر (متاح أوفلاين)",
            maqamEn = "Dawn Saba Maqam (Offline Ready)",
            rawResId = R.raw.adhan_fajr
        ),
        MuezzinVoice(
            id = "takbir",
            nameAr = "تنبيه تكبير مختصر",
            nameEn = "Short Takbir Alert",
            maqamAr = "نغمة هادئة مختصرة (متاح أوفلاين)",
            maqamEn = "Short Melodic Takbir (Offline Ready)",
            rawResId = R.raw.adhan_takbir_short
        )
    )

    fun findById(id: String): MuezzinVoice =
        muezzins.firstOrNull { it.id == id } ?: muezzins.first()

    private var previewPlayer: MediaPlayer? = null

    fun playPreview(context: Context, muezzinId: String, shortMode: Boolean = false, onComplete: () -> Unit = {}) {
        stopPreview()
        val voice = findById(muezzinId)
        val resId = if (shortMode) R.raw.adhan_takbir_short else voice.rawResId
        try {
            val player = MediaPlayer.create(context.applicationContext, resId) ?: return
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            player.setOnCompletionListener {
                stopPreview()
                onComplete()
            }
            player.start()
            previewPlayer = player
        } catch (_: Exception) {
            stopPreview()
        }
    }

    fun stopPreview() {
        try {
            previewPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            previewPlayer = null
        }
    }
}
