package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiGeneratedScheduleBlock
import com.example.ai.AiGeneratedTaskSuggestion
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SapphireBlue
import com.example.ui.viewmodel.AiChatEntry
import com.example.ui.viewmodel.AiUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YomiAiScreen(
    isArabic: Boolean,
    isOnline: Boolean,
    chatHistory: List<AiChatEntry>,
    aiUiState: AiUiState,
    onSendMessage: (String) -> Unit,
    onGenerateDayPlan: (String) -> Unit,
    onAddTaskSuggestion: (AiGeneratedTaskSuggestion) -> Unit,
    onAddScheduleSuggestion: (AiGeneratedScheduleBlock) -> Unit
) {
    var input by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Psychology, contentDescription = null, tint = GoldBright, modifier = Modifier.size(28.dp))
                    Column {
                        Text(if (isArabic) "مساعد يومي الذكي (YOMI AI)" else "YOMI AI Assistant", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isArabic) "تنظيم اليوم، اقتراح مهام، وتحليل التقدم (بدون صلاحية تعديل الرصيد)" else "Smart day planner, tasks & coaching",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { onGenerateDayPlan(if (isArabic) "نظم لي يومي بين العبادة والدراسة والرياضة" else "Organize my balanced daily plan") },
                        leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (isArabic) "خطة يوم متكاملة" else "Build Day Plan") },
                        modifier = Modifier.testTag("ai_generate_plan_chip")
                    )
                    AssistChip(
                        onClick = { onSendMessage(if (isArabic) "اقترح لي 5 مهام تناسب يومي لرفع مستواي" else "Suggest 5 tasks to level up today") },
                        label = { Text(if (isArabic) "اقترح مهام" else "Suggest Tasks") }
                    )
                    AssistChip(
                        onClick = { onSendMessage(if (isArabic) "حلل لي أسباب التسويف وأعطني تحدي أسبوعي" else "Analyze procrastination and propose a weekly challenge") },
                        label = { Text(if (isArabic) "تحدي أسبوعي" else "Weekly Challenge") }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (aiUiState is AiUiState.Loading) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(if (isArabic) "يفكر مساعد YOMI..." else "YOMI AI is thinking...")
                    }
                }
            }

            if (aiUiState is AiUiState.Error) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(aiUiState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
                    }
                }
            }

            if (aiUiState is AiUiState.PlanReady) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalPurple.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (isArabic) "خطة يومك المقترحة من YOMI AI" else "AI Daily Plan", fontWeight = FontWeight.Bold, color = GoldBright)
                            if (aiUiState.summary.isNotBlank()) {
                                Text(aiUiState.summary, style = MaterialTheme.typography.bodyMedium)
                            }
                            aiUiState.tasks.forEach { t ->
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(t.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                            Text("+${t.points} pts • ${t.durationMinutes} min", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                                        }
                                        Button(onClick = { onAddTaskSuggestion(t) }) {
                                            Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isArabic) "أضف" else "Add")
                                        }
                                    }
                                }
                            }
                            aiUiState.blocks.forEach { b ->
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${b.timeText} — ${b.title}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                            Text(b.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        OutlinedButton(onClick = { onAddScheduleSuggestion(b) }) {
                                            Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isArabic) "جدول" else "Schedule")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(chatHistory) { entry ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (entry.isUser) SapphireBlue else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = entry.text,
                        color = if (entry.isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(if (isArabic) "اسأل مساعد يومي الذكي..." else "Ask YOMI AI...") },
                    modifier = Modifier.weight(1f).testTag("ai_prompt_input"),
                    maxLines = 3
                )
                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSendMessage(input)
                            input = ""
                        }
                    },
                    enabled = input.isNotBlank() && aiUiState !is AiUiState.Loading,
                    modifier = Modifier.testTag("ai_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send AI", tint = EmeraldSuccess)
                }
            }
        }
    }
}
