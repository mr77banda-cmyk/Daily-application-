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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.catalog.TaskCatalogEngine
import com.example.data.model.TaskCompletion
import com.example.data.model.TaskItem
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import com.example.ui.theme.RoyalPurple

@Composable
fun TasksScreen(
    isArabic: Boolean,
    selectedCategory: String,
    searchQuery: String,
    catalogPage: Int,
    catalogTasks: List<TaskItem>,
    cloudTasks: List<TaskItem>,
    completions: List<TaskCompletion>,
    onSelectCategory: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onNextPage: () -> Unit,
    onPrevPage: () -> Unit,
    onCompleteTask: (TaskItem, String) -> Unit,
    onCreatePersonalTask: (String, String, String, Long, Long) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var proofDialogTask by remember { mutableStateOf<TaskItem?>(null) }

    val completedTaskIds = remember(completions) { completions.map { it.taskId }.toSet() }

    if (showCreateDialog) {
        CreateTaskDialog(
            isArabic = isArabic,
            onDismiss = { showCreateDialog = false },
            onSave = { title, desc, cat, pts, dur ->
                onCreatePersonalTask(title, desc, cat, pts, dur)
                showCreateDialog = false
            }
        )
    }

    proofDialogTask?.let { task ->
        var proofNote by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { proofDialogTask = null },
            title = { Text(if (isArabic) "توثيق إتمام المهمة" else "Verify Task Completion") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(task.title, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = proofNote,
                        onValueChange = { proofNote = it },
                        label = { Text(if (isArabic) "ملاحظة الإنجاز (اختياري)" else "Completion note (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCompleteTask(task, proofNote)
                    proofDialogTask = null
                }) {
                    Text(if (isArabic) "تأكيد الإنجاز" else "Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { proofDialogTask = null }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = GoldBright,
                modifier = Modifier.testTag("add_personal_task_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = if (isArabic) "مهمة جديدة" else "New Task")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = tabIndex) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text(if (isArabic) "مكتبة 90,000 مهمة" else "90,000 Task Library") }
                )
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text(if (isArabic) "المهام المعتمدة والخاصة (${cloudTasks.size})" else "Cloud & Personal (${cloudTasks.size})") }
                )
            }

            if (tabIndex == 0) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        placeholder = { Text(if (isArabic) "ابحث في 90,000 مهمة..." else "Search 90,000 tasks...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_search_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == "ALL",
                                onClick = { onSelectCategory("ALL") },
                                label = { Text(if (isArabic) "الكل (90,000)" else "All (90,000)") }
                            )
                        }
                        items(TaskCatalogEngine.categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat.id,
                                onClick = { onSelectCategory(cat.id) },
                                label = { Text(if (isArabic) cat.nameAr else cat.nameEn) }
                            )
                        }
                    }
                }
            }

            val displayed = if (tabIndex == 0) catalogTasks else cloudTasks
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(displayed, key = { it.id }) { task ->
                    val alreadyDone = task.id in completedTaskIds
                    TaskRowCard(
                        task = task,
                        alreadyDone = alreadyDone,
                        isArabic = isArabic,
                        onCompleteClick = {
                            if (task.proofType == "TEXT" || task.proofType == "PHOTO") {
                                proofDialogTask = task
                            } else {
                                onCompleteTask(task, "")
                            }
                        }
                    )
                }

                if (tabIndex == 0) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(onClick = onPrevPage, enabled = catalogPage > 0) {
                                Text(if (isArabic) "السابق" else "Previous")
                            }
                            Text(
                                text = if (isArabic) {
                                    "صفحة ${catalogPage + 1} من ${TaskCatalogEngine.categoryCount(selectedCategory) / 20}"
                                } else {
                                    "Page ${catalogPage + 1} / ${TaskCatalogEngine.categoryCount(selectedCategory) / 20}"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                            OutlinedButton(onClick = onNextPage, enabled = displayed.size >= 20) {
                                Text(if (isArabic) "التالي" else "Next")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRowCard(
    task: TaskItem,
    alreadyDone: Boolean,
    isArabic: Boolean,
    onCompleteClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = RoyalPurple.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${task.category} • ${task.durationMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "+${task.points} ${if (isArabic) "نقطة" else "pts"}",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldBright,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(task.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${task.taskType} • ${task.difficulty}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onCompleteClick,
                    enabled = !alreadyDone,
                    modifier = Modifier.testTag("complete_task_${task.id}")
                ) {
                    if (alreadyDone) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "مكتملة" else "Done")
                    } else {
                        Text(if (isArabic) "إتمام المهمة" else "Complete")
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateTaskDialog(
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var points by remember { mutableStateOf("25") }
    var duration by remember { mutableStateOf("20") }
    var category by remember { mutableStateOf("SELF_DEV") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isArabic) "إضافة مهمة جديدة" else "Create New Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isArabic) "عنوان المهمة" else "Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(if (isArabic) "الوصف" else "Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = points,
                        onValueChange = { points = it.filter { ch -> ch.isDigit() } },
                        label = { Text(if (isArabic) "النقاط" else "Points") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it.filter { ch -> ch.isDigit() } },
                        label = { Text(if (isArabic) "المدة (د)" else "Min") },
                        modifier = Modifier.weight(1f)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskCatalogEngine.categories) { cat ->
                        FilterChip(
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            label = { Text(if (isArabic) cat.nameAr else cat.nameEn) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            title,
                            desc.ifBlank { title },
                            category,
                            points.toLongOrNull() ?: 25L,
                            duration.toLongOrNull() ?: 20L
                        )
                    }
                }
            ) {
                Text(if (isArabic) "حفظ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}
