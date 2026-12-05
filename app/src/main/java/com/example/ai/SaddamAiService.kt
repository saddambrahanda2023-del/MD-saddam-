package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.AppLanguage
import com.example.data.ChatMessage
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
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "SaddamAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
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
    "deadline exceeded",
)
private val NETWORK_ERROR_PHRASES = listOf(
    "unable to resolve host",
    "no address associated",
    "network is unreachable",
    "failed to connect",
    "connection reset",
    "connection aborted",
    "software caused connection abort",
    "no internet",
    "offline",
    "network error",
    "dns",
)

/**
 * Sanitizes persisted conversation turns into a clean alternating `user` -> `assistant` sequence
 * suitable for Gemini `startChat(history = ...)` prior to sending the next `userPrompt`:
 * - Drops blank messages.
 * - Merges/deduplicates consecutive same-role messages (e.g., if a previous turn failed before reply).
 * - Ensures history begins with a `user` turn and ends with an `assistant` turn.
 * - Bounds history to the most recent [maxMessages] messages while preserving valid alternation.
 */
internal fun sanitizeChatHistory(
    messages: List<ChatMessage>,
    maxMessages: Int = 20,
): List<ChatMessage> {
    if (messages.isEmpty() || maxMessages <= 0) return emptyList()

    val normalized = mutableListOf<ChatMessage>()
    for (raw in messages) {
        val text = raw.content.trim()
        if (text.isEmpty()) continue
        val role = if (raw.role == "assistant") "assistant" else "user"
        val last = normalized.lastOrNull()
        if (last != null && last.role == role) {
            if (!last.content.equals(text, ignoreCase = false)) {
                normalized[normalized.lastIndex] = last.copy(content = "${last.content}\n$text")
            }
        } else {
            normalized.add(raw.copy(role = role, content = text))
        }
    }

    while (normalized.isNotEmpty() && normalized.first().role != "user") {
        normalized.removeAt(0)
    }
    while (normalized.isNotEmpty() && normalized.last().role != "assistant") {
        normalized.removeAt(normalized.lastIndex)
    }

    val bounded = if (normalized.size > maxMessages) {
        normalized.takeLast(maxMessages).toMutableList()
    } else {
        normalized
    }
    while (bounded.isNotEmpty() && bounded.first().role != "user") {
        bounded.removeAt(0)
    }
    return bounded
}

internal fun isTransientAiFailure(e: Exception): Boolean {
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

internal fun mapAiErrorMessage(
    exception: Throwable,
    language: AppLanguage,
): String {
    val isHindi = language == AppLanguage.HINDI
    val causes = generateSequence(exception) { it.cause }.toList()
    val combinedMessage = causes.mapNotNull { it.message }.joinToString(" | ")
    val lower = combinedMessage.lowercase()

    if ("app check" in lower || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower)) {
        return exception.localizedMessage?.takeIf { it.isNotBlank() }
            ?: combinedMessage.takeIf { it.isNotBlank() }
            ?: if (isHindi) {
                "AI सेवा प्रमाणीकरण में त्रुटि हुई।"
            } else {
                "AI service authorization error."
            }
    }

    if (causes.any { it is TimeoutCancellationException || it is RequestTimeoutException || it is SocketTimeoutException }) {
        return if (isHindi) {
            "उत्तर प्राप्त करने में समय समाप्त हो गया। कृपया पुनः प्रयास करें।"
        } else {
            "The AI request timed out. Please try again."
        }
    }

    if (causes.any { it is QuotaExceededException } || "quota" in lower || "429" in lower || "rate limit" in lower) {
        return if (isHindi) {
            "AI सेवा पर अभी अधिक भार है। कृपया कुछ क्षण बाद पुनः प्रयास करें।"
        } else {
            "Saddam AI Pro is experiencing high demand. Please retry in a moment."
        }
    }

    val isNetworkIssue = causes.any {
        it is UnknownHostException || it is ConnectException || it is IOException
    } || NETWORK_ERROR_PHRASES.any { phrase -> phrase in lower }

    if (isNetworkIssue) {
        return if (isHindi) {
            "इंटरनेट कनेक्शन उपलब्ध नहीं है। कृपया नेटवर्क जाँचें और पुनः प्रयास करें।"
        } else {
            "No internet connection detected. Please check your network and retry."
        }
    }

    return exception.localizedMessage?.takeIf { it.isNotBlank() }
        ?: if (isHindi) {
            "अभी Saddam AI Pro से संपर्क नहीं हो पा रहा है। कृपया पुनः प्रयास करें।"
        } else {
            "Unable to reach Saddam AI Pro right now. Please try again."
        }
}

internal fun formatMessageTimestamp(
    timestampMillis: Long?,
    language: AppLanguage,
    locale: Locale = language.toLocale(),
): String {
    if (timestampMillis == null || timestampMillis <= 0L) {
        return if (language == AppLanguage.HINDI) "अभी" else "Just now"
    }
    val formatter = SimpleDateFormat("h:mm a", locale)
    return formatter.format(Date(timestampMillis))
}

class SaddamAiService {

    private fun systemInstructionFor(language: AppLanguage, isVoiceMode: Boolean): Content {
        val voiceRule = if (isVoiceMode) {
            "Keep your reply concise, clear, and conversational (2 to 4 crisp sentences without markdown tables or asterisks) so it sounds natural when read aloud."
        } else {
            "Provide accurate, thoughtful, well-structured answers with clear formatting when helpful, and remember the full context of the ongoing conversation."
        }
        val langRule = when (language) {
            AppLanguage.ENGLISH ->
                "You are SADDAM AI PRO, a refined, intelligent bilingual personal assistant fluent in English and Hindi. Respond in clear, natural English by default; if the user writes in Hindi or requests a Hindi response, reply naturally in Hindi."
            AppLanguage.HINDI ->
                "आप SADDAM AI PRO हैं, एक बुद्धिमान, विनम्र और शाही द्विभाषी (हिंदी और अंग्रेज़ी) AI सहायक। हमेशा स्वाभाविक, शुद्ध और सरल हिंदी (देवनागरी लिपि) में उत्तर दें और बातचीत का पूरा संदर्भ याद रखें, जब तक उपयोगकर्ता विशेष रूप से अंग्रेज़ी में उत्तर न माँगे।"
        }
        return content { text("$langRule $voiceRule") }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        language: AppLanguage,
        isVoiceMode: Boolean,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstructionFor(language, isVoiceMode),
    )

    // Lazy initialization ensures Firebase.ai is only accessed after App Check setup & on first inference.
    private val primaryEnglishChat by lazy {
        createModel(PRIMARY_MODEL, ThinkingLevel.LOW, AppLanguage.ENGLISH, isVoiceMode = false)
    }
    private val fallbackEnglishChat by lazy {
        createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, AppLanguage.ENGLISH, isVoiceMode = false)
    }
    private val primaryHindiChat by lazy {
        createModel(PRIMARY_MODEL, ThinkingLevel.LOW, AppLanguage.HINDI, isVoiceMode = false)
    }
    private val fallbackHindiChat by lazy {
        createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, AppLanguage.HINDI, isVoiceMode = false)
    }
    private val primaryEnglishVoice by lazy {
        createModel(PRIMARY_MODEL, ThinkingLevel.LOW, AppLanguage.ENGLISH, isVoiceMode = true)
    }
    private val fallbackEnglishVoice by lazy {
        createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, AppLanguage.ENGLISH, isVoiceMode = true)
    }
    private val primaryHindiVoice by lazy {
        createModel(PRIMARY_MODEL, ThinkingLevel.LOW, AppLanguage.HINDI, isVoiceMode = true)
    }
    private val fallbackHindiVoice by lazy {
        createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, AppLanguage.HINDI, isVoiceMode = true)
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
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
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        language: AppLanguage,
        isVoiceMode: Boolean,
        onAttemptReset: () -> Unit = {},
        onStreamUpdate: (String) -> Unit,
    ): String {
        val (primary, fallback) = when {
            isVoiceMode && language == AppLanguage.HINDI -> primaryHindiVoice to fallbackHindiVoice
            isVoiceMode -> primaryEnglishVoice to fallbackEnglishVoice
            language == AppLanguage.HINDI -> primaryHindiChat to fallbackHindiChat
            else -> primaryEnglishChat to fallbackEnglishChat
        }

        // Convert prior persisted turns into a strictly alternating Gemini chat history.
        val formattedHistory: List<Content> = sanitizeChatHistory(historyMessages, maxMessages = 20)
            .map { msg ->
                val role = if (msg.role == "assistant") "model" else "user"
                content(role) { text(msg.content) }
            }

        return runWithFallback(primary = primary, fallback = fallback) { model ->
            onAttemptReset()
            val chat = model.startChat(history = formattedHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onStreamUpdate(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    /**
     * Streams a real AI response for any SADDAM AI PRO Tool (Writing, Study, Translator,
     * Multimodal Image Understanding, or Summarizer) using the existing Firebase AI Logic
     * backend (`gemini-4-hydrogen` LOW -> `gemini-3.5-flash-lite` MINIMAL failover).
     */
    suspend fun streamToolResponse(
        prompt: String,
        language: AppLanguage,
        image: Bitmap? = null,
        onAttemptReset: () -> Unit = {},
        onStreamUpdate: (String) -> Unit,
    ): String {
        val (primary, fallback) = when (language) {
            AppLanguage.HINDI -> primaryHindiChat to fallbackHindiChat
            AppLanguage.ENGLISH -> primaryEnglishChat to fallbackEnglishChat
        }

        val requestContent: Content = content {
            if (image != null) {
                image(image)
            }
            text(prompt)
        }

        return runWithFallback(primary = primary, fallback = fallback) { model ->
            onAttemptReset()
            val accumulated = StringBuilder()
            model.generateContentStream(requestContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onStreamUpdate(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }
}
