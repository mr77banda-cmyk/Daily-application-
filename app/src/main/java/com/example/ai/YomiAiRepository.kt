package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiGeneratedTaskSuggestion(
    val title: String,
    val description: String,
    val category: String,
    val points: Long,
    val durationMinutes: Long
)

data class AiGeneratedScheduleBlock(
    val title: String,
    val timeText: String,
    val priority: String,
    val description: String
)

class YomiAiRepository {

    private val systemPrompt = content {
        text(
            """
            You are YOMI AI (مساعد يومي الذكي), a helpful, uplifting Arabic & English productivity, study, worship, and wellness coach inside the YOMI app.
            Rules:
            - Respond in the user's language (Arabic by default if user writes Arabic, concise & structured).
            - Help organize days, build schedules, suggest tasks, analyze achievements, summarize activity, encourage streaks, and suggest weekly goals.
            - STRICT SECURITY RULE: You CANNOT grant points, edit user balances, approve withdrawals, or change admin permissions. If asked, politely explain that points and withdrawals are verified solely by the YOMI server & admin review.
            """.trimIndent()
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = systemPrompt
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val taskPlanSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Short encouraging summary"),
            "tasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "description" to Schema.string(),
                        "category" to Schema.string(),
                        "points" to Schema.integer(),
                        "durationMinutes" to Schema.integer()
                    )
                )
            ),
            "scheduleBlocks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "timeText" to Schema.string(),
                        "priority" to Schema.string(),
                        "description" to Schema.string()
                    )
                )
            )
        )
    )

    private fun createPlanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = taskPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = systemPrompt
        )

    private val primaryPlanModel by lazy { createPlanModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackPlanModel by lazy { createPlanModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamChatReply(
        historyPairs: List<Pair<String, String>>,
        userMessage: String
    ): Flow<String> = flow {
        val history: List<Content> = historyPairs.flatMap { (userText, modelText) ->
            listOf(
                content("user") { text(userText) },
                content("model") { text(modelText) }
            )
        }
        val reply = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
        if (reply.isBlank()) {
            throw IllegalStateException("لم يُرجع المساعد استجابة. حاول مرة أخرى.")
        }
        emit(reply)
    }

    suspend fun generateStructuredDayPlan(
        goalPrompt: String,
        completedCount: Long,
        points: Long,
        isArabic: Boolean
    ): Result<Triple<String, List<AiGeneratedTaskSuggestion>, List<AiGeneratedScheduleBlock>>> {
        return try {
            val langNote = if (isArabic) "Respond strictly in Arabic." else "Respond in English."
            val fullPrompt = """
                $langNote
                User goal: $goalPrompt
                User stats: $completedCount completed tasks, $points points.
                Generate 3 actionable personal tasks (category from: STUDY, SPORTS, HEALTH, READING, PROGRAMMING, SELF_DEV, WORK, TIME_MGMT, CHALLENGE, RELIGIOUS; points between 15 and 60) and 3 timed schedule blocks (timeText like 09:00, 14:30, 20:00; priority HIGH, MEDIUM, or LOW).
            """.trimIndent()

            val jsonString = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(fullPrompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Empty structured response"))
            }
            val json = JSONObject(jsonString)
            val summary = json.optString("summary", "")
            val tasksArr = json.optJSONArray("tasks")
            val tasks = buildList {
                if (tasksArr != null) {
                    for (i in 0 until tasksArr.length()) {
                        val obj = tasksArr.getJSONObject(i)
                        add(
                            AiGeneratedTaskSuggestion(
                                title = obj.optString("title", "").take(120),
                                description = obj.optString("description", "").take(400),
                                category = obj.optString("category", "SELF_DEV"),
                                points = obj.optLong("points", 25L).coerceIn(10L, 100L),
                                durationMinutes = obj.optLong("durationMinutes", 20L).coerceIn(5L, 180L)
                            )
                        )
                    }
                }
            }
            val schedArr = json.optJSONArray("scheduleBlocks")
            val blocks = buildList {
                if (schedArr != null) {
                    for (i in 0 until schedArr.length()) {
                        val obj = schedArr.getJSONObject(i)
                        add(
                            AiGeneratedScheduleBlock(
                                title = obj.optString("title", "").take(120),
                                timeText = obj.optString("timeText", "09:00").take(20),
                                priority = obj.optString("priority", "MEDIUM"),
                                description = obj.optString("description", "").take(300)
                            )
                        )
                    }
                }
            }
            Result.success(Triple(summary, tasks, blocks))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI structured plan timed out", e)
            Result.failure(Exception("انتهت مهلة الذكاء الاصطناعي. تأكد من الاتصال وحاول مجددًا."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI structured plan failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "YomiAiRepo"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable", "overloaded", "high demand",
            "resource exhausted", "resource_exhausted", "quota",
            "rate limit", "too many requests", "deadline exceeded"
        )
    }
}
