package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.TaskCatalogEngine
import com.example.data.model.LessonItem
import com.example.data.model.ScheduleItem
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SapphireBlue

@Composable
fun ScheduleLessonsScreen(
    isArabic: Boolean,
    schedules: List<ScheduleItem>,
    lessons: List<LessonItem>,
    onSaveSchedule: (ScheduleItem) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onSaveLesson: (LessonItem) -> Unit,
    onDeleteLesson: (String) -> Unit
) {
    val context = LocalContext.current
    var mainTab by remember { mutableIntStateOf(0) } // 0 = Schedule, 1 = Lessons
    var periodFilter by remember { mutableStateOf("DAILY") } // DAILY, WEEKLY, MONTHLY
    var showAddSchedule by remember { mutableStateOf(false) }
    var showAddLesson by remember { mutableStateOf(false) }
    val todayKey = remember { TaskCatalogEngine.currentDailyPeriodKey() }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (mainTab == 0) showAddSchedule = true else showAddLesson = true },
                containerColor = RoyalPurple,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_schedule_or_lesson_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { inner ->
        Column(modifier = Modifier.fillMaxSize().padding(inner)) {
            TabRow(selectedTabIndex = mainTab) {
                Tab(
                    selected = mainTab == 0,
                    onClick = { mainTab = 0 },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                    text = { Text(if (isArabic) "الجدول اليومي (${schedules.size})" else "Schedule (${schedules.size})") }
                )
                Tab(
                    selected = mainTab == 1,
                    onClick = { mainTab = 1 },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                    text = { Text(if (isArabic) "الدروس (${lessons.size})" else "Lessons (${lessons.size})") }
                )
            }

            if (mainTab == 0) {
                val filteredSchedules = remember(schedules, periodFilter, todayKey) {
                    when (periodFilter) {
                        "DAILY" -> schedules.filter { it.dateKey.isBlank() || it.dateKey == todayKey || it.repeatRule == "DAILY" }
                        "WEEKLY" -> schedules.filter { it.repeatRule == "WEEKLY" || it.dateKey.startsWith(todayKey.take(7)) }
                        else -> schedules
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "DAILY" to (if (isArabic) "يومي" else "Day"),
                                "WEEKLY" to (if (isArabic) "أسبوعي" else "Week"),
                                "MONTHLY" to (if (isArabic) "الكل / شهري" else "All / Month")
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = periodFilter == key,
                                    onClick = { periodFilter = key },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    if (filteredSchedules.isEmpty()) {
                        item {
                            Text(
                                text = if (isArabic) "لا توجد مواعيد مجدولة حاليًا. اضغط + لإضافة موعد أو استخدم YOMI AI." else "No scheduled items yet. Tap + to add.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(filteredSchedules, key = { it.id }) { item ->
                            val accent = try {
                                Color(android.graphics.Color.parseColor(item.colorHex.ifBlank { "#6D28D9" }))
                            } catch (_: Exception) {
                                RoyalPurple
                            }
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(accent))
                                    IconButton(onClick = { onSaveSchedule(item.copy(completed = !item.completed)) }) {
                                        Icon(
                                            imageVector = if (item.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = "Toggle",
                                            tint = if (item.completed) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${item.timeText.ifBlank { "--:--" }} • ${item.dateKey.ifBlank { todayKey }} • ${item.priority}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldBright
                                        )
                                        if (item.description.isNotBlank()) {
                                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteSchedule(item.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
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
                    if (lessons.isEmpty()) {
                        item {
                            Text(
                                text = if (isArabic) "لا توجد دروس مسجلة بعد. اضغط + لإضافة درس وموعده وواجبه." else "No lessons added yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(lessons, key = { it.id }) { lesson ->
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            IconButton(onClick = { onSaveLesson(lesson.copy(completed = !lesson.completed)) }) {
                                                Icon(
                                                    imageVector = if (lesson.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                    contentDescription = "Complete Lesson",
                                                    tint = if (lesson.completed) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Column {
                                                Text("${lesson.subject} — ${lesson.lessonTitle}", fontWeight = FontWeight.Bold)
                                                Text("${lesson.teacherName} • ${lesson.timeText} (${lesson.dateKey})", style = MaterialTheme.typography.labelSmall, color = SapphireBlue)
                                            }
                                        }
                                        IconButton(onClick = { onDeleteLesson(lesson.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    if (lesson.homework.isNotBlank()) {
                                        Surface(shape = RoundedCornerShape(10.dp), color = GoldBright.copy(alpha = 0.14f)) {
                                            Text(
                                                text = (if (isArabic) "الواجب: " else "Homework: ") + lesson.homework,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.fillMaxWidth().padding(8.dp)
                                            )
                                        }
                                    }
                                    if (lesson.lessonUrl.startsWith("http")) {
                                        OutlinedButton(onClick = {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lesson.lessonUrl)))
                                        }) {
                                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isArabic) "فتح رابط الدرس" else "Open Lesson Link")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSchedule) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var timeText by remember { mutableStateOf("09:00") }
        var dateKey by remember { mutableStateOf(todayKey) }
        var priority by remember { mutableStateOf("MEDIUM") }
        var repeatRule by remember { mutableStateOf("DAILY") }
        var shareWithFriends by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddSchedule = false },
            title = { Text(if (isArabic) "إضافة موعد في الجدول" else "Add Schedule Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isArabic) "العنوان" else "Title") }, modifier = Modifier.fillMaxWidth().testTag("schedule_title_input"))
                    OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { Text(if (isArabic) "الوقت (مثال 14:30)" else "Time (e.g. 14:30)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dateKey, onValueChange = { dateKey = it }, label = { Text(if (isArabic) "التاريخ (YYYY-MM-DD)" else "Date") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(if (isArabic) "ملاحظات" else "Notes") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("HIGH", "MEDIUM", "LOW").forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NONE", "DAILY", "WEEKLY").forEach { r ->
                            FilterChip(selected = repeatRule == r, onClick = { repeatRule = r }, label = { Text(r) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = shareWithFriends, onCheckedChange = { shareWithFriends = it })
                        Text(if (isArabic) "مشاركة مع الأصدقاء" else "Share with friends")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveSchedule(
                            ScheduleItem(
                                title = title, description = desc, timeText = timeText,
                                dateKey = dateKey, priority = priority, repeatRule = repeatRule,
                                sharedWithFriends = shareWithFriends
                            )
                        )
                        showAddSchedule = false
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.testTag("save_schedule_button")
                ) { Text(if (isArabic) "حفظ" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddSchedule = false }) { Text(if (isArabic) "إلغاء" else "Cancel") }
            }
        )
    }

    if (showAddLesson) {
        var subject by remember { mutableStateOf("") }
        var lessonTitle by remember { mutableStateOf("") }
        var teacher by remember { mutableStateOf("") }
        var timeText by remember { mutableStateOf("16:00") }
        var url by remember { mutableStateOf("") }
        var homework by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddLesson = false },
            title = { Text(if (isArabic) "إضافة درس جديد" else "Add Lesson") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text(if (isArabic) "المادة" else "Subject") }, modifier = Modifier.fillMaxWidth().testTag("lesson_subject_input"))
                    OutlinedTextField(value = lessonTitle, onValueChange = { lessonTitle = it }, label = { Text(if (isArabic) "عنوان الدرس" else "Lesson Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text(if (isArabic) "اسم المعلم" else "Teacher") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { Text(if (isArabic) "الوقت" else "Time") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = homework, onValueChange = { homework = it }, label = { Text(if (isArabic) "الواجب المطلوب" else "Homework") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text(if (isArabic) "رابط الدرس (اختياري)" else "Lesson Link (optional)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveLesson(
                            LessonItem(
                                subject = subject, lessonTitle = lessonTitle.ifBlank { subject },
                                teacherName = teacher, timeText = timeText, dateKey = todayKey,
                                lessonUrl = url, homework = homework
                            )
                        )
                        showAddLesson = false
                    },
                    enabled = subject.isNotBlank(),
                    modifier = Modifier.testTag("save_lesson_button")
                ) { Text(if (isArabic) "حفظ" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddLesson = false }) { Text(if (isArabic) "إلغاء" else "Cancel") }
            }
        )
    }
}
