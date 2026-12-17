package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.AdPlacementStatus
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.RoyalPurpleDeep
import com.example.ui.theme.SapphireBlue
import kotlinx.coroutines.delay

@Composable
fun OnlineOfflineStatusPill(
    isOnline: Boolean,
    isNetworkConnected: Boolean,
    isArabic: Boolean,
    onToggleOffline: () -> Unit
) {
    val label = when {
        isOnline -> if (isArabic) "أونلاين • متزامن" else "Online • Synced"
        isNetworkConnected -> if (isArabic) "وضع أوفلاين" else "Offline Mode"
        else -> if (isArabic) "بدون إنترنت • أوفلاين" else "No Net • Offline"
    }
    val tint = if (isOnline) EmeraldSuccess else GoldBright

    Surface(
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.16f),
        modifier = Modifier
            .testTag("online_offline_toggle")
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onToggleOffline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun YomiGradientCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(RoyalPurpleDeep, RoyalPurple, SapphireBlue)
                )
            )
            .border(1.dp, GoldBright.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) {
        content()
    }
}

@Composable
fun AdMobBannerCard(
    adStatus: AdPlacementStatus,
    isArabic: Boolean,
    onWatchRewardedClick: () -> Unit
) {
    if (!adStatus.adsEnabled) return
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = GoldBright.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = if (isArabic) "إعلان مكافأة" else "Rewarded Ad",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = if (adStatus.isTestUnit) "AdMob Test" else "AdMob Live",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isArabic) "شاهد إعلانًا واربح +${adStatus.rewardPoints} نقطة معتمدة" else "Watch ad to earn +${adStatus.rewardPoints} verified pts",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onWatchRewardedClick,
                modifier = Modifier.testTag("watch_rewarded_ad_button"),
                colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = Color(0xFF1F1200))
            ) {
                Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isArabic) "اربح" else "Earn")
            }
        }
    }
}

@Composable
fun RewardedAdDialog(
    adStatus: AdPlacementStatus,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onClaimVerified: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(5) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Star, contentDescription = null, tint = GoldBright, modifier = Modifier.size(36.dp)) },
        title = { Text(if (isArabic) "إعلان مكافأة AdMob" else "AdMob Rewarded Placement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isArabic) {
                        "الوحدة الإعلانية: ${adStatus.rewardedUnitId}\nسياسة حماية القاصرين مفعّلة."
                    } else {
                        "Ad Unit: ${adStatus.rewardedUnitId}\nChild-safe & policy filter active."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { (5 - secondsLeft) / 5f },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (secondsLeft > 0) {
                        if (isArabic) "جارٍ التحقق من المشاهدة... $secondsLeft ث" else "Verifying ad view... ${secondsLeft}s"
                    } else {
                        if (isArabic) "اكتمل التحقق! يمكنك استلام +${adStatus.rewardPoints} نقطة" else "Verified! Claim +${adStatus.rewardPoints} points"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (secondsLeft == 0) EmeraldSuccess else MaterialTheme.colorScheme.onSurface
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onClaimVerified,
                enabled = secondsLeft == 0,
                modifier = Modifier.testTag("claim_ad_reward_button")
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isArabic) "استلام النقاط" else "Claim Points")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
fun DeveloperAndSupportFooter(
    supportPhone: String,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cleanPhone = supportPhone.ifBlank { "01129962482" }
    val waPhone = if (cleanPhone.startsWith("0") && cleanPhone.length == 11) "2$cleanPhone" else cleanPhone

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, GoldBright.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "تم تطوير بواسطة المبرمج إياد حازم",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = GoldBright
            )
            Text(
                text = "للتواصل والدعم: $cleanPhone",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("support_call_button")
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "اتصال مباشر" else "Call Support")
                }
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waPhone"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("support_whatsapp_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White)
                ) {
                    Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "واتساب" else "WhatsApp")
                }
            }
        }
    }
}
