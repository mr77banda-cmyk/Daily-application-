package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ads.AdService
import com.example.data.model.AppSettings
import com.example.data.model.BroadcastNotification
import com.example.data.model.LessonItem
import com.example.data.model.PublicProfile
import com.example.data.model.ScheduleItem
import com.example.data.model.TaskCompletion
import com.example.data.model.TaskItem
import com.example.data.model.UserAccount
import com.example.data.model.UserNotification
import com.example.prayer.DailyPrayerSchedule
import com.example.ui.components.AdMobBannerCard
import com.example.ui.components.OnlineOfflineStatusPill
import com.example.ui.components.RewardedAdDialog
import com.example.ui.components.YomiGradientCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SapphireBlue
import java.util.Locale

@Composable
fun DashboardScreen(
    user: UserAccount,
    isArabic: Boolean,
    isOnline: Boolean,
    isNetworkConnected: Boolean,
    isAdmin: Boolean,
    appSettings: AppSettings,
    prayerSchedule: DailyPrayerSchedule,
    nowMillis: Long,
    cloudTasks: List<TaskItem>,
    completions: List<TaskCompletion>,
    lessons: List<LessonItem>,
    schedules: List<ScheduleItem>,
    leaderboard: List<PublicProfile>,
    userNotifications: List<UserNotification>,
    broadcasts: List<BroadcastNotification>,
    onToggleOffline: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    onQuickCompleteTask: (TaskItem) -> Unit,
    onClaimAdReward: (String, Long) -> Unit
) {
    val adStatus = remember(appSettings) { AdService.resolvePlacementStatus(appSettings) }
    var showRewardDialog by remember { mutableStateOf(false) }

    val unreadCount = userNotifications.count { !it.readStatus } + broadcasts.size
    val dailyGoal = 5
    val completedToday = completions.size.coerceAtMost(dailyGoal)
    val dailyRatio = completedToday.toFloat() / dailyGoal.toFloat()

    val featuredDaily = cloudTasks.firstOrNull { it.featuredDaily } ?: TaskItem(
        id = "featured_daily_default",
        title = if (isArabic) "صلاة الفجر في وقتها + أذكار الصباح" else "Fajr on time + Morning Adhkar",
        description = if (isArabic) "المهمة اليومية المميزة لمضاعفة البركة والإنجاز" else "Featured daily mission for focus and blessing",
        category = "RELIGIOUS",
        points = 50L,
        taskType = "DAILY"
    )
    val weeklyChallenge = cloudTasks.firstOrNull { it.weeklyChallenge } ?: TaskItem(
        id = "weekly_challenge_default",
        title = if (isArabic) "تحدي الأسبوع: 70 صفحة قراءة + 3 تمارين" else "Weekly Challenge: 70 Pages + 3 Workouts",
        description = if (isArabic) "أتم التحدي قبل نهاية الأسبوع واحصد المكافأة" else "Complete before week ends to claim reward",
        category = "CHALLENGE",
        points = 120L,
        taskType = "WEEKLY"
    )

    val nextPrayer = prayerSchedule.nextPrayer
    val remainingMillis = ((nextPrayer?.epochMillis ?: nowMillis) - nowMillis).coerceAtLeast(0L)
    val remH = (remainingMillis / 3_600_000L)
    val remM = (remainingMillis % 3_600_000L) / 60_000L
    val remS = (remainingMillis % 60_000L) / 1000L
    val countdownText = String.format(Locale.US, "%02d:%02d:%02d", remH, remM, remS)

    val topLeader = leaderboard.maxByOrNull { it.totalEarnedPoints }
    val nextLesson = lessons.firstOrNull { !it.completed }
    val nextReminder = schedules.firstOrNull { !it.completed }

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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header: Greeting, Avatar, Online/Offline Pill, Notifications, Admin shortcut
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (user.photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = user.photoUrl,
                            contentDescription = user.displayName,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(2.dp, GoldBright, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_yomi_logo_src),
                            contentDescription = user.displayName,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(2.dp, GoldBright, CircleShape)
                        )
                    }
                    Column {
                        Text(
                            text = if (isArabic) "أهلاً، ${user.displayName}" else "Welcome, ${user.displayName}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${user.publicId} • ${if (isArabic) "المستوى" else "Lvl"} ${user.level}",
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldBright
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OnlineOfflineStatusPill(
                        isOnline = isOnline,
                        isNetworkConnected = isNetworkConnected,
                        isArabic = isArabic,
                        onToggleOffline = onToggleOffline
                    )
                    IconButton(
                        onClick = { onNavigateRoute("reminders") },
                        modifier = Modifier.testTag("dashboard_notifications_btn")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge { Text("$unreadCount") }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                        }
                    }
                    if (isAdmin) {
                        IconButton(
                            onClick = { onNavigateRoute("admin") },
                            modifier = Modifier.testTag("dashboard_admin_btn")
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin Room", tint = GoldBright)
                        }
                    }
                }
            }
        }

        // Points, Level & Daily Progress Hero
        item {
            YomiGradientCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isArabic) "رصيدك المتاح" else "Available Points",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "${user.availablePoints} ${if (isArabic) "نقطة" else "pts"}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = GoldBright,
                                fontWeight = FontWeight.Bold
                            )
                            val egp = (user.availablePoints / 300.0) * 20.0
                            Text(
                                text = String.format(Locale.US, "≈ %.1f %s", egp, if (isArabic) "جنيه مصري" else "EGP"),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isArabic) "نسبة إنجاز اليوم" else "Today's Completion",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "${(dailyRatio * 100).toInt()}% ($completedToday/$dailyGoal)",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) "الإجمالي المكتمل: ${user.completedTasksCount}" else "Total Done: ${user.completedTasksCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { dailyRatio.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = GoldBright,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onNavigateRoute("tasks") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_add_task_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = Color(0xFF1F1200))
                        ) {
                            Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "إضافة مهمة" else "Add Task")
                        }
                        Button(
                            onClick = { onNavigateRoute("ai") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_yomi_ai_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.16f), contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("YOMI AI")
                        }
                        Button(
                            onClick = { onNavigateRoute("wallet") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_wallet_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.16f), contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.Wallet, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "المحفظة" else "Wallet")
                        }
                    }
                }
            }
        }

        // Latest Admin Broadcast Banner (if any)
        if (broadcasts.isNotEmpty()) {
            val latest = broadcasts.first()
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "📢 ${latest.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = latest.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        // Next Prayer & Prayer Times Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateRoute("prayer") }
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Mosque, contentDescription = null, tint = GoldBright)
                            Column {
                                Text(
                                    text = if (isArabic) "أقرب صلاة: ${nextPrayer?.prayer?.nameAr ?: "—"}" else "Next Prayer: ${nextPrayer?.prayer?.nameEn ?: "—"}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isArabic) prayerSchedule.hijriDateAr else prayerSchedule.hijriDateEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RoyalPurple.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = countdownText,
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldBright,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        prayerSchedule.prayers.filter { it.prayer.key != "SUNRISE" }.forEach { p ->
                            val isNext = p.prayer == nextPrayer?.prayer
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isNext) RoyalPurple.copy(alpha = 0.2f) else Color.Transparent)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isArabic) p.prayer.nameAr else p.prayer.nameEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isNext) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = p.formattedTime(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Featured Daily Mission & Weekly Challenge
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = GoldBright)
                        Text(
                            text = if (isArabic) "المهمة اليومية المميزة" else "Featured Daily Mission",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(featuredDaily.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(featuredDaily.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("+${featuredDaily.points} ${if (isArabic) "نقطة" else "pts"}", color = GoldBright, fontWeight = FontWeight.Bold)
                        Button(onClick = { onQuickCompleteTask(featuredDaily) }) {
                            Text(if (isArabic) "إتمام الآن" else "Complete Now")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isArabic) "🔥 تحدي الأسبوع" else "🔥 Weekly Challenge",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SapphireBlue
                    )
                    Text(weeklyChallenge.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("+${weeklyChallenge.points} ${if (isArabic) "نقطة" else "pts"}", color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                        Button(onClick = { onQuickCompleteTask(weeklyChallenge) }) {
                            Text(if (isArabic) "شارك وأتم" else "Complete")
                        }
                    }
                }
            }
        }

        // Nearest Lesson, Today's Reminder & Current Leader Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateRoute("schedule") }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = SapphireBlue)
                        Text(if (isArabic) "أقرب درس / موعد" else "Next Lesson / Event", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = nextLesson?.let { "${it.subject}: ${it.lessonTitle}" }
                                ?: nextReminder?.let { "${it.title} (${it.timeText})" }
                                ?: if (isArabic) "أضف دروسك ومواعيدك" else "Add lessons & events",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateRoute("leaderboard") }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GoldBright)
                        Text(if (isArabic) "المتصدر الحالي" else "Current Leader", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = topLeader?.let { "${it.displayName} • ${it.totalEarnedPoints} pts" }
                                ?: if (isArabic) "ابدأ المنافسة الآن" else "Join the leaderboard",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // AdMob Rewarded Banner
        item {
            AdMobBannerCard(
                adStatus = adStatus,
                isArabic = isArabic,
                onWatchRewardedClick = { showRewardDialog = true }
            )
        }
    }
}
