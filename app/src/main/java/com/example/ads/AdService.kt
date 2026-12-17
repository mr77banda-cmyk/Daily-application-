package com.example.ads

import com.example.data.model.AppSettings

data class AdPlacementStatus(
    val adsEnabled: Boolean,
    val bannerUnitId: String,
    val interstitialUnitId: String,
    val rewardedUnitId: String,
    val rewardPoints: Long,
    val isTestUnit: Boolean,
    val childSafeMode: Boolean = true,
    val dailyRewardCap: Int = 5
)

object AdService {
    private const val GOOGLE_SAMPLE_APP_PUB_PREFIX = "ca-app-pub-3940256099942544"

    fun resolvePlacementStatus(settings: AppSettings): AdPlacementStatus {
        val banner = settings.admobBannerId.ifBlank { "ca-app-pub-3940256099942544/6300978111" }
        val interstitial = settings.admobInterstitialId.ifBlank { "ca-app-pub-3940256099942544/1033173712" }
        val rewarded = settings.admobRewardedId.ifBlank { "ca-app-pub-3940256099942544/5224354917" }
        val isTest = banner.startsWith(GOOGLE_SAMPLE_APP_PUB_PREFIX) &&
            rewarded.startsWith(GOOGLE_SAMPLE_APP_PUB_PREFIX)

        return AdPlacementStatus(
            adsEnabled = settings.adsEnabled,
            bannerUnitId = banner,
            interstitialUnitId = interstitial,
            rewardedUnitId = rewarded,
            rewardPoints = settings.rewardAdPoints.coerceIn(0L, 50L),
            isTestUnit = isTest,
            childSafeMode = true,
            dailyRewardCap = 5
        )
    }
}
