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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ReminderPrefs
import com.example.data.model.BroadcastNotification
import com.example.data.model.UserNotification
import com.example.ui.theme.GoldBright
import com.example.ui.theme.RoyalPurple

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersNotificationsScreen(
    isArabic: Boolean,
    reminderPrefs: ReminderPrefs,
    userNotifications: List<UserNotification>,
    broadcasts: List<BroadcastNotification>,
    onUpdateReminders: ((ReminderPrefs) -> ReminderPrefs) -> Unit,
    onMarkRead: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var tabIndex by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = if (isArabic) "التنبيهات والإشعارات" else "Notifications & Reminders",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        TabRow(selectedTabIndex = tabIndex) {
            Tab(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                text = { Text(if (isArabic) "الإشعارات (${userNotifications.size + broadcasts.size})" else "Inbox") }
            )
            Tab(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                text = { Text(if (isArabic) "إعدادات التذكير" else "Reminder Rules") }
            )
        }

        if (tabIndex == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (broadcasts.isNotEmpty()) {
                    item {
                        Text(if (isArabic) "إشعارات الإدارة العامة" else "Official Broadcasts", fontWeight = FontWeight.Bold, color = GoldBright)
                    }
                    items(broadcasts, key = { it.id }) { bc ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = RoyalPurple.copy(alpha = 0.16f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Default.Campaign, contentDescription = null, tint = GoldBright)
                                Column {
                                    Text(bc.title, fontWeight = FontWeight.Bold)
                                    Text(bc.body, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                item {
                    Text(if (isArabic) "إشعاراتي" else "Personal Notifications", fontWeight = FontWeight.Bold)
                }
                if (userNotifications.isEmpty()) {
                    item {
                        Text(
                            text = if (isArabic) "لا توجد إشعارات شخصية جديدة حاليًا." else "No personal notifications yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(userNotifications, key = { it.id }) { notif ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (notif.readStatus) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Default.Notifications, contentDescription = null, tint = GoldBright)
                                    Column {
                                        Text(notif.title, fontWeight = FontWeight.Bold)
                                        Text(notif.body, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                if (!notif.readStatus) {
                                    IconButton(onClick = { onMarkRead(notif.id) }) {
                                        Icon(Icons.Default.MarkEmailRead, contentDescription = "Mark Read", tint = RoyalPurple)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(if (isArabic) "فئات التنبيه الذكي" else "Smart Reminder Categories", fontWeight = FontWeight.Bold)
                            ReminderToggle(if (isArabic) "تذكير الصلوات" else "Prayer reminders", reminderPrefs.prayerReminders) { v -> onUpdateReminders { it.copy(prayerReminders = v) } }
                            ReminderToggle(if (isArabic) "تذكير المهام اليومية" else "Task reminders", reminderPrefs.taskReminders) { v -> onUpdateReminders { it.copy(taskReminders = v) } }
                            ReminderToggle(if (isArabic) "المهام غير المكتملة قبل انتهاء اليوم" else "Incomplete task alerts", reminderPrefs.incompleteTaskReminders) { v -> onUpdateReminders { it.copy(incompleteTaskReminders = v) } }
                            ReminderToggle(if (isArabic) "مواعيد الدروس" else "Lesson alerts", reminderPrefs.lessonReminders) { v -> onUpdateReminders { it.copy(lessonReminders = v) } }
                            ReminderToggle(if (isArabic) "تذكير الواجبات" else "Homework alerts", reminderPrefs.homeworkReminders) { v -> onUpdateReminders { it.copy(homeworkReminders = v) } }
                            ReminderToggle(if (isArabic) "مواعيد الجدول اليومي" else "Schedule blocks", reminderPrefs.scheduleReminders) { v -> onUpdateReminders { it.copy(scheduleReminders = v) } }
                            ReminderToggle(if (isArabic) "النوم والاستيقاظ المبكر" else "Sleep & wake reminders", reminderPrefs.sleepWakeReminders) { v -> onUpdateReminders { it.copy(sleepWakeReminders = v) } }
                            ReminderToggle(if (isArabic) "الأهداف اليومية والاستمرارية (Streak)" else "Daily goals & streak", reminderPrefs.streakReminders) { v -> onUpdateReminders { it.copy(streakReminders = v) } }
                            ReminderToggle(if (isArabic) "التحديات والمنافسات" else "Challenges & tournaments", reminderPrefs.challengeReminders) { v -> onUpdateReminders { it.copy(challengeReminders = v) } }
                            ReminderToggle(if (isArabic) "طلبات الصداقة ورسائل الأصدقاء" else "Friends & chat messages", reminderPrefs.chatReminders) { v -> onUpdateReminders { it.copy(chatReminders = v, friendRequestReminders = v) } }
                        }
                    }
                }
                item {
                    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (isArabic) "توقيت التذكير المسبق" else "Reminder Lead Time", fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(5, 10, 15, 30).forEach { m ->
                                    FilterChip(
                                        selected = reminderPrefs.reminderLeadMinutes == m,
                                        onClick = { onUpdateReminders { it.copy(reminderLeadMinutes = m) } },
                                        label = { Text(if (isArabic) "قبل $m دقيقة" else "$m min before") }
                                    )
                                }
                            }
                            Text(if (isArabic) "عدد مرات التكرار" else "Repeat Count", fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1, 2, 3).forEach { r ->
                                    FilterChip(
                                        selected = reminderPrefs.repeatCount == r,
                                        onClick = { onUpdateReminders { it.copy(repeatCount = r) } },
                                        label = { Text("$r×") }
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun ReminderToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
