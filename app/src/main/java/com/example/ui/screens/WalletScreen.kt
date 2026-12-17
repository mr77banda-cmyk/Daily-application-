package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ads.AdService
import com.example.data.model.AppSettings
import com.example.data.model.PointsLedgerEntry
import com.example.data.model.UserAccount
import com.example.data.model.WithdrawalRequest
import com.example.ui.components.AdMobBannerCard
import com.example.ui.components.RewardedAdDialog
import com.example.ui.components.YomiGradientCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import java.util.Locale

@Composable
fun WalletScreen(
    user: UserAccount,
    appSettings: AppSettings,
    isArabic: Boolean,
    isOnline: Boolean,
    withdrawals: List<WithdrawalRequest>,
    pointsLedger: List<PointsLedgerEntry>,
    onSubmitWithdrawal: (Long, String, String) -> Unit,
    onClaimAdReward: (String, Long) -> Unit
) {
    val adStatus = remember(appSettings) { AdService.resolvePlacementStatus(appSettings) }
    var showRewardDialog by remember { mutableStateOf(false) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var pointsText by remember { mutableStateOf("300") }
    var method by remember { mutableStateOf("VODAFONE_CASH") }
    var walletPhone by remember { mutableStateOf("") }

    val parsedPoints = pointsText.toLongOrNull() ?: 0L
    val egpAvailable = (user.availablePoints / 300.0) * 20.0
    val egpRequested = (parsedPoints / 300.0) * 20.0
    val isValidPhone = Regex("^01[0125][0-9]{8}$").matches(walletPhone.trim())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            YomiGradientCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = GoldBright)
                        Text(if (isArabic) "محفظة يومي المالية" else "YOMI Financial Wallet", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(if (isArabic) "الرصيد المتاح" else "Available", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelMedium)
                            Text("${user.availablePoints} ${if (isArabic) "نقطة" else "pts"}", style = MaterialTheme.typography.headlineMedium, color = GoldBright, fontWeight = FontWeight.ExtraBold)
                            Text(String.format(Locale.US, "≈ %.2f EGP", egpAvailable), color = EmeraldSuccess, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(if (isArabic) "نقاط محجوزة للسحب" else "Reserved", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelMedium)
                            Text("${user.reservedPoints}", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(if (isArabic) "300 نقطة = 20 ج.م" else "300 pts = 20 EGP", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        item {
            AdMobBannerCard(
                adStatus = adStatus,
                isArabic = isArabic,
                onWatchRewardedClick = { showRewardDialog = true }
            )
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isArabic) "طلب سحب أرباح" else "Request Withdrawal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = method == "VODAFONE_CASH",
                            onClick = { method = "VODAFONE_CASH" },
                            label = { Text(if (isArabic) "فودافون كاش" else "Vodafone Cash") }
                        )
                        FilterChip(
                            selected = method == "ETISALAT_CASH",
                            onClick = { method = "ETISALAT_CASH" },
                            label = { Text(if (isArabic) "اتصالات كاش" else "Etisalat Cash") }
                        )
                    }
                    OutlinedTextField(
                        value = pointsText,
                        onValueChange = { pointsText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(if (isArabic) "النقاط المطلوبة (الحد الأدنى 300)" else "Points (Min 300)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = {
                            Text(String.format(Locale.US, if (isArabic) "القيمة المعادلة: %.2f جنيه مصري" else "Value: %.2f EGP", egpRequested))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("withdraw_points_input")
                    )
                    OutlinedTextField(
                        value = walletPhone,
                        onValueChange = { walletPhone = it.filter { ch -> ch.isDigit() }.take(11) },
                        label = { Text(if (isArabic) "رقم المحفظة المصري (11 رقم)" else "Egyptian Wallet Phone (11 digits)") },
                        placeholder = { Text("01XXXXXXXXX") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        isError = walletPhone.isNotEmpty() && !isValidPhone,
                        modifier = Modifier.fillMaxWidth().testTag("withdraw_phone_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isArabic) "يتم حجز النقاط ومراجعة الطلب يدويًا بواسطة الإدارة (التحويل الآلي المباشر يتطلب ربط بوابة دفع مرخصة)." else "Points are reserved safely and verified by Admin before transfer.",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Button(
                        onClick = { onSubmitWithdrawal(parsedPoints, method, walletPhone) },
                        enabled = isOnline && parsedPoints >= 300L && user.availablePoints >= parsedPoints && isValidPhone,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = Color(0xFF231300)),
                        modifier = Modifier.fillMaxWidth().testTag("submit_withdrawal_button")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "إرسال طلب السحب وحجز النقاط" else "Submit Withdrawal Request")
                    }
                }
            }
        }

        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(if (isArabic) "طلبات السحب (${withdrawals.size})" else "Withdrawals") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(if (isArabic) "سجل النقاط (${pointsLedger.size})" else "Points Ledger") })
            }
        }

        if (selectedTab == 0) {
            if (withdrawals.isEmpty()) {
                item {
                    Text(if (isArabic) "لا توجد طلبات سحب حتى الآن." else "No withdrawal requests yet.", style = MaterialTheme.typography.bodySmall)
                }
            } else {
                items(withdrawals, key = { it.id }) { wd ->
                    val statusColor = when (wd.status) {
                        "Paid", "Approved" -> EmeraldSuccess
                        "Rejected" -> MaterialTheme.colorScheme.error
                        else -> GoldBright
                    }
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${wd.method.replace("_", " ")} • ${wd.walletPhone}", fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${wd.pointsRequested} pts • ${String.format(Locale.US, "%.2f EGP", wd.amountEgp)} • ${wd.referenceCode}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (wd.transferRef.isNotBlank()) {
                                    Text(if (isArabic) "مرجع التحويل: ${wd.transferRef}" else "Ref: ${wd.transferRef}", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                                }
                            }
                            Surface(shape = RoundedCornerShape(50), color = statusColor.copy(alpha = 0.16f)) {
                                Text(wd.status, color = statusColor, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            items(pointsLedger, key = { it.id }) { entry ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.reason, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text(entry.entryType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = if (entry.delta >= 0) "+${entry.delta}" else "${entry.delta}",
                            color = if (entry.delta >= 0) EmeraldSuccess else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showRewardDialog) {
        RewardedAdDialog(
            adStatus = adStatus,
            isArabic = isArabic,
            onDismiss = { showRewardDialog = false },
            onClaimVerified = {
                showRewardDialog = false
                onClaimAdReward(adStatus.rewardedUnitId, adStatus.rewardPoints)
            }
        )
    }
}
