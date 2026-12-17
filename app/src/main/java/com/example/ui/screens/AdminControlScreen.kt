package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import com.example.data.model.AbuseReport
import com.example.data.model.AdReward
import com.example.data.model.AdminLog
import com.example.data.model.AppSettings
import com.example.data.model.TaskItem
import com.example.data.model.Tournament
import com.example.data.model.UserAccount
import com.example.data.model.WithdrawalRequest
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import com.example.ui.theme.RoyalPurple

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminControlScreen(
    isAdmin: Boolean,
    isArabic: Boolean,
    appSettings: AppSettings,
    users: List<UserAccount>,
    withdrawals: List<WithdrawalRequest>,
    reports: List<AbuseReport>,
    adRewards: List<AdReward>,
    adminLogs: List<AdminLog>,
    tournaments: List<Tournament>,
    onBroadcast: (String, String, Boolean) -> Unit,
    onAdjustPoints: (String, Long, String) -> Unit,
    onToggleBan: (String, Boolean) -> Unit,
    onProcessWithdrawal: (WithdrawalRequest, String, String) -> Unit,
    onPublishTask: (TaskItem) -> Unit,
    onCreateTournament: (String, String, Long) -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onResolveReport: (String, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    if (!isAdmin) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (isArabic) "هذه الصفحة مخصصة لحساب الإدارة المعتمد فقط." else "Admin access restricted.", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text(if (isArabic) "رجوع" else "Back") }
        }
        return
    }

    var section by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        if (isArabic) "نظرة عامة وإشعارات" else "Overview & Broadcast",
        if (isArabic) "المستخدمون" else "Users",
        if (isArabic) "السحوبات" else "Withdrawals",
        if (isArabic) "المهام والبطولات" else "Tasks & Events",
        if (isArabic) "الإعلانات والدعم" else "Ads & Support",
        if (isArabic) "البلاغات والسجل" else "Reports & Logs"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = GoldBright)
            Text(if (isArabic) "غرفة تحكم الإدارة" else "Admin Control Room", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        ScrollableTabRow(selectedTabIndex = section) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = section == idx, onClick = { section = idx }, text = { Text(title) })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (section) {
                0 -> {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(if (isArabic) "إحصائيات المنصة الحية" else "Live Platform Stats", fontWeight = FontWeight.Bold, color = GoldBright)
                                Text("${if (isArabic) "إجمالي المستخدمين:" else "Users:"} ${users.size}")
                                Text("${if (isArabic) "طلبات سحب قيد الانتظار:" else "Pending Withdrawals:"} ${withdrawals.count { it.status == "Pending" }}")
                                Text("${if (isArabic) "بلاغات مفتوحة:" else "Open Reports:"} ${reports.count { it.status == "OPEN" }}")
                                Text("${if (isArabic) "مشاهدات إعلانات المكافأة:" else "Verified Ad Rewards:"} ${adRewards.size}")
                            }
                        }
                    }
                    item {
                        var bcTitle by remember { mutableStateOf("") }
                        var bcBody by remember { mutableStateOf("") }
                        var highPrio by remember { mutableStateOf(true) }
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Campaign, contentDescription = null, tint = GoldBright)
                                    Text(if (isArabic) "إرسال إشعار جماعي لكل المستخدمين" else "Broadcast Notification to All Users", fontWeight = FontWeight.Bold)
                                }
                                OutlinedTextField(value = bcTitle, onValueChange = { bcTitle = it }, label = { Text(if (isArabic) "عنوان الإشعار" else "Title") }, modifier = Modifier.fillMaxWidth().testTag("admin_broadcast_title"))
                                OutlinedTextField(value = bcBody, onValueChange = { bcBody = it }, label = { Text(if (isArabic) "نص الإشعار" else "Message Body") }, maxLines = 3, modifier = Modifier.fillMaxWidth().testTag("admin_broadcast_body"))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = highPrio, onCheckedChange = { highPrio = it })
                                    Text(if (isArabic) "أولوية قصوى (يظهر فورًا)" else "High Priority")
                                }
                                Button(
                                    onClick = {
                                        onBroadcast(bcTitle, bcBody, highPrio)
                                        bcTitle = ""
                                        bcBody = ""
                                    },
                                    enabled = bcTitle.isNotBlank() && bcBody.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth().testTag("admin_send_broadcast_button")
                                ) {
                                    Text(if (isArabic) "إرسال الإشعار الآن للجميع" else "Send Broadcast Now")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        var search by remember { mutableStateOf("") }
                        OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text(if (isArabic) "بحث بالاسم أو ID" else "Search name or ID") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        users.filter {
                            search.isBlank() || it.displayName.contains(search, true) || it.publicId.contains(search, true)
                        }.forEach { u ->
                            var deltaText by remember(u.userId) { mutableStateOf("50") }
                            var reason by remember(u.userId) { mutableStateOf("") }
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("${u.displayName} (${u.publicId})", fontWeight = FontWeight.Bold)
                                            Text("Pts: ${u.availablePoints} • Reserved: ${u.reservedPoints} • Lv.${u.level}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(onClick = { onToggleBan(u.userId, !u.banned) }) {
                                            Text(if (u.banned) (if (isArabic) "رفع الحظر" else "Unban") else (if (isArabic) "حظر" else "Ban"))
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = deltaText,
                                            onValueChange = { deltaText = it },
                                            label = { Text("+/-") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.width(88.dp)
                                        )
                                        OutlinedTextField(
                                            value = reason,
                                            onValueChange = { reason = it },
                                            label = { Text(if (isArabic) "سبب التعديل الإلزامي" else "Mandatory Reason") },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Button(
                                        onClick = { onAdjustPoints(u.userId, deltaText.toLongOrNull() ?: 0L, reason) },
                                        enabled = reason.isNotBlank() && (deltaText.toLongOrNull() ?: 0L) != 0L
                                    ) {
                                        Text(if (isArabic) "تعديل النقاط وتوثيق السجل" else "Apply Points Adjustment")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    items(withdrawals, key = { it.id }) { wd ->
                        var transferRef by remember(wd.id) { mutableStateOf(wd.transferRef) }
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${wd.userName} • ${wd.method} • ${wd.walletPhone}", fontWeight = FontWeight.Bold)
                                Text("${wd.pointsRequested} pts (${wd.amountEgp} EGP) • ${wd.status} • ${wd.referenceCode}", color = GoldBright, style = MaterialTheme.typography.labelMedium)
                                if (wd.status == "Pending" || wd.status == "Approved") {
                                    OutlinedTextField(
                                        value = transferRef,
                                        onValueChange = { transferRef = it },
                                        label = { Text(if (isArabic) "رقم مرجع التحويل" else "Transfer Ref") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onProcessWithdrawal(wd, "Approved", transferRef) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text(if (isArabic) "موافقة" else "Approve") }
                                        Button(
                                            onClick = { onProcessWithdrawal(wd, "Paid", transferRef) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                                            modifier = Modifier.weight(1f)
                                        ) { Text(if (isArabic) "تم الدفع" else "Paid") }
                                        OutlinedButton(
                                            onClick = { onProcessWithdrawal(wd, "Rejected", transferRef) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text(if (isArabic) "رفض" else "Reject") }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        var title by remember { mutableStateOf("") }
                        var desc by remember { mutableStateOf("") }
                        var pts by remember { mutableStateOf("50") }
                        var isDaily by remember { mutableStateOf(true) }
                        var isWeekly by remember { mutableStateOf(false) }

                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(if (isArabic) "نشر مهمة مميزة أو تحدي أسبوع" else "Publish Featured Task / Challenge", fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isArabic) "عنوان المهمة" else "Task Title") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(if (isArabic) "الوصف" else "Description") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = pts, onValueChange = { pts = it.filter { c -> c.isDigit() } }, label = { Text(if (isArabic) "النقاط" else "Points") }, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = isDaily, onClick = { isDaily = !isDaily }, label = { Text(if (isArabic) "مهمة اليوم" else "Daily Featured") })
                                    FilterChip(selected = isWeekly, onClick = { isWeekly = !isWeekly }, label = { Text(if (isArabic) "تحدي الأسبوع" else "Weekly Challenge") })
                                }
                                Button(
                                    onClick = {
                                        onPublishTask(
                                            TaskItem(
                                                title = title, description = desc, category = "CHALLENGE",
                                                points = pts.toLongOrNull() ?: 50L,
                                                featuredDaily = isDaily, weeklyChallenge = isWeekly,
                                                taskType = if (isWeekly) "WEEKLY" else "DAILY"
                                            )
                                        )
                                        title = ""; desc = ""
                                    },
                                    enabled = title.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(if (isArabic) "نشر للجميع" else "Publish Task") }
                            }
                        }
                    }
                    item {
                        var tTitle by remember { mutableStateOf("") }
                        var tDesc by remember { mutableStateOf("") }
                        var tReward by remember { mutableStateOf("500") }
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(if (isArabic) "إنشاء بطولة شهرية (${tournaments.size})" else "Create Monthly Tournament", fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = tTitle, onValueChange = { tTitle = it }, label = { Text(if (isArabic) "اسم البطولة" else "Title") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = tDesc, onValueChange = { tDesc = it }, label = { Text(if (isArabic) "الوصف" else "Description") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = tReward, onValueChange = { tReward = it.filter { c -> c.isDigit() } }, label = { Text(if (isArabic) "الجائزة (نقاط)" else "Reward Points") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        onCreateTournament(tTitle, tDesc, tReward.toLongOrNull() ?: 500L)
                                        tTitle = ""; tDesc = ""
                                    },
                                    enabled = tTitle.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(if (isArabic) "إطلاق البطولة" else "Launch Tournament") }
                            }
                        }
                    }
                }

                4 -> {
                    item {
                        var supportPhone by remember(appSettings.supportPhone) { mutableStateOf(appSettings.supportPhone) }
                        var adsEnabled by remember(appSettings.adsEnabled) { mutableStateOf(appSettings.adsEnabled) }
                        var rewardPts by remember(appSettings.rewardAdPoints) { mutableStateOf(appSettings.rewardAdPoints.toString()) }
                        var bannerId by remember(appSettings.admobBannerId) { mutableStateOf(appSettings.admobBannerId) }
                        var rewardedId by remember(appSettings.admobRewardedId) { mutableStateOf(appSettings.admobRewardedId) }

                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (isArabic) "إدارة الدعم الفني والإعلانات" else "Support Phone & Ads Management", fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = supportPhone,
                                    onValueChange = { supportPhone = it },
                                    label = { Text(if (isArabic) "رقم الدعم الفني (يظهر في الإعدادات وحول التطبيق)" else "Dynamic Support Phone") },
                                    modifier = Modifier.fillMaxWidth().testTag("admin_support_phone_input")
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (isArabic) "تفعيل إعلانات AdMob" else "Enable AdMob Ads")
                                    Switch(checked = adsEnabled, onCheckedChange = { adsEnabled = it })
                                }
                                OutlinedTextField(value = rewardPts, onValueChange = { rewardPts = it.filter { c -> c.isDigit() } }, label = { Text(if (isArabic) "نقاط مكافأة الإعلان" else "Reward Ad Points") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = bannerId, onValueChange = { bannerId = it }, label = { Text("AdMob Banner Unit ID") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = rewardedId, onValueChange = { rewardedId = it }, label = { Text("AdMob Rewarded Unit ID") }, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        onSaveSettings(
                                            appSettings.copy(
                                                supportPhone = supportPhone.ifBlank { "01129962482" },
                                                adsEnabled = adsEnabled,
                                                rewardAdPoints = rewardPts.toLongOrNull() ?: 15L,
                                                admobBannerId = bannerId,
                                                admobRewardedId = rewardedId
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("admin_save_settings_button")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isArabic) "حفظ الإعدادات السحابية" else "Save Cloud Settings")
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        Text(if (isArabic) "البلاغات (${reports.size})" else "Abuse Reports (${reports.size})", fontWeight = FontWeight.Bold)
                    }
                    items(reports, key = { it.id }) { rep ->
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Target: ${rep.targetUid} • Status: ${rep.status}", fontWeight = FontWeight.Bold)
                                Text(rep.reason, style = MaterialTheme.typography.bodySmall)
                                if (rep.status == "OPEN") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onResolveReport(rep.id, "RESOLVED") }) { Text(if (isArabic) "إغلاق وحل" else "Resolve") }
                                        OutlinedButton(onClick = { onToggleBan(rep.targetUid, true); onResolveReport(rep.id, "RESOLVED") }) { Text(if (isArabic) "حظر المُبلغ عنه" else "Ban User") }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text(if (isArabic) "سجل مراجعة الإدارة (${adminLogs.size})" else "Admin Audit Logs", fontWeight = FontWeight.Bold)
                    }
                    items(adminLogs, key = { it.id }) { log ->
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${log.action} • ${log.targetId}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                Text("${log.details} (${log.adminEmail})", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
