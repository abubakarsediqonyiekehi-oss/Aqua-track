package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.HydrationFormatters
import com.example.model.HydrationSettings
import com.example.model.WaterIntakeLog
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "PersonalBotVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String
)

sealed interface BotResponseState {
    data object Idle : BotResponseState
    data object Loading : BotResponseState
    data class Streaming(val partialText: String) : BotResponseState
    data class Error(val message: String) : BotResponseState
}

class PersonalBotViewModel : ViewModel() {

    private val systemPrompt: Content = content {
        text(
            "You are AquaBot, a warm, concise, and practical personal hydration and daily wellness assistant built into AquaTrack. " +
                "Help the user stay hydrated, optimize their daily water goal and reminder schedule, and answer personal wellness, " +
                "habit, productivity, and hydration questions clearly. When hydration stats are provided in the prompt context, " +
                "tailor your advice directly to their progress and schedule without sounding robotic. Keep replies well-structured and easy to scan on a phone screen."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires LOW (or higher); MINIMAL throws HTTP 400.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val conversationHistory = mutableListOf<Content>()
    private var messageCounter = 0

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _responseState = MutableStateFlow<BotResponseState>(BotResponseState.Idle)
    val responseState: StateFlow<BotResponseState> = _responseState.asStateFlow()

    private var lastSubmittedUserText: String? = null
    private var lastContextSummary: String = ""

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun sendMessage(
        userText: String,
        settings: HydrationSettings,
        logs: List<WaterIntakeLog>
    ) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return
        if (_responseState.value is BotResponseState.Loading || _responseState.value is BotResponseState.Streaming) {
            return
        }

        val contextSummary = buildHydrationContextSummary(settings, logs)
        lastSubmittedUserText = trimmed
        lastContextSummary = contextSummary

        val userMsg = ChatMessage(
            id = "msg_${++messageCounter}",
            isFromUser = true,
            text = trimmed
        )
        _messages.value = _messages.value + userMsg
        executeBotTurn(userText = trimmed, contextSummary = contextSummary)
    }

    fun retryLastMessage() {
        val lastText = lastSubmittedUserText ?: return
        if (_responseState.value is BotResponseState.Loading || _responseState.value is BotResponseState.Streaming) {
            return
        }
        executeBotTurn(userText = lastText, contextSummary = lastContextSummary)
    }

    fun clearChat() {
        conversationHistory.clear()
        _messages.value = emptyList()
        _responseState.value = BotResponseState.Idle
        lastSubmittedUserText = null
    }

    private fun executeBotTurn(userText: String, contextSummary: String) {
        val promptWithContext = if (conversationHistory.isEmpty()) {
            "[Current AquaTrack Snapshot: $contextSummary]\n\nUser: $userText"
        } else {
            "[Updated Today Snapshot: $contextSummary]\n\n$userText"
        }

        viewModelScope.launch {
            _responseState.value = BotResponseState.Loading
            try {
                val replyText = runWithFallback { model ->
                    val chat = model.startChat(history = conversationHistory.toList())
                    val accumulated = StringBuilder()
                    chat.sendMessageStream(promptWithContext).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _responseState.value = BotResponseState.Streaming(accumulated.toString())
                        }
                    }
                    accumulated.toString()
                }

                if (replyText.isNotBlank()) {
                    conversationHistory.add(content("user") { text(promptWithContext) })
                    conversationHistory.add(content("model") { text(replyText) })
                    _messages.value = _messages.value + ChatMessage(
                        id = "msg_${++messageCounter}",
                        isFromUser = false,
                        text = replyText
                    )
                    _responseState.value = BotResponseState.Idle
                } else {
                    _responseState.value = BotResponseState.Error("AquaBot returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Personal bot response timed out after fallback", e)
                _responseState.value = BotResponseState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Personal bot inference failed", e)
                _responseState.value = BotResponseState.Error(
                    e.localizedMessage ?: "Unable to reach AquaBot right now."
                )
            }
        }
    }

    private fun buildHydrationContextSummary(
        settings: HydrationSettings,
        logs: List<WaterIntakeLog>
    ): String {
        val todayKey = HydrationFormatters.todayDateKey()
        val todayLogs = logs.filter { it.dateKey == todayKey }
        val todayMl = todayLogs.sumOf { it.amountMl }
        val unit = settings.unitEnum
        val start = HydrationFormatters.formatMinutesOfDay(settings.activeStartMinutes.toInt())
        val end = HydrationFormatters.formatMinutesOfDay(settings.activeEndMinutes.toInt())
        val freq = HydrationFormatters.formatIntervalLabel(settings.reminderIntervalMinutes)
        return "Today intake ${HydrationFormatters.formatVolume(todayMl, unit)} / " +
            "Goal ${HydrationFormatters.formatVolume(settings.dailyGoalMl, unit)} " +
            "(${todayLogs.size} drinks logged today); " +
            "Reminders ${if (settings.remindersEnabled) "ON every $freq ($start-$end)" else "PAUSED"}."
    }
}
