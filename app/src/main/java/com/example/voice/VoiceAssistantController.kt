package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.core.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "VoiceController"

internal fun computeEffectiveSpeechVolume(volume: Float, muted: Boolean): Float =
    if (muted) 0f else volume.coerceIn(0f, 1f)

internal fun sanitizeTextForSpeech(text: String): String = text
    .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
    .replace("**", "")
    .replace("###", "")
    .replace("##", "")
    .replace("#", "")
    .replace("*", "")
    .replace("`", "")
    .replace(Regex("\\s+"), " ")
    .trim()

data class VoiceControllerState(
    val recognitionAvailable: Boolean = false,
    val ttsReady: Boolean = false,
    val listening: Boolean = false,
    val speaking: Boolean = false,
    val partialTranscript: String = "",
    val soundLevel: Float = 0f,
    val volume: Float = 0.85f,
    val muted: Boolean = false,
    val errorMessage: String? = null,
)

class VoiceAssistantController(
    context: Context,
) {
    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var pendingSpeakRequest: Pair<String, AppLanguage>? = null

    private val _state = MutableStateFlow(VoiceControllerState())
    val state: StateFlow<VoiceControllerState> = _state.asStateFlow()

    @Volatile
    private var initialized = false

    /**
     * Performs SpeechRecognizer availability lookup off the main thread and binds TextToSpeech
     * after the first Compose frame commits so Activity window sync never stalls.
     */
    suspend fun initialize() {
        if (initialized) return
        initialized = true
        val available = withContext(Dispatchers.IO) {
            try {
                SpeechRecognizer.isRecognitionAvailable(appContext)
            } catch (e: Exception) {
                Log.w(TAG, "SpeechRecognizer availability check failed", e)
                false
            }
        }
        _state.value = _state.value.copy(recognitionAvailable = available)
        withContext(Dispatchers.Main.immediate) {
            if (textToSpeech == null) {
                initTts()
            }
        }
    }

    private fun initTts() {
        try {
            textToSpeech = TextToSpeech(appContext) { status ->
                val ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    textToSpeech?.setOnUtteranceProgressListener(
                        object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _state.value = _state.value.copy(speaking = true)
                            }

                            override fun onDone(utteranceId: String?) {
                                _state.value = _state.value.copy(speaking = false)
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _state.value = _state.value.copy(speaking = false)
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                _state.value = _state.value.copy(speaking = false)
                            }
                        },
                    )
                }
                _state.value = _state.value.copy(ttsReady = ready)
                if (ready) {
                    val queued = pendingSpeakRequest
                    pendingSpeakRequest = null
                    if (queued != null) {
                        speak(queued.first, queued.second)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
            _state.value = _state.value.copy(ttsReady = false)
        }
    }

    fun setVolume(newVolume: Float) {
        val clamped = newVolume.coerceIn(0f, 1f)
        _state.value = _state.value.copy(
            volume = clamped,
            muted = clamped <= 0.01f,
        )
        if (clamped <= 0.01f && _state.value.speaking) {
            stopSpeaking()
        }
    }

    fun toggleMute() {
        val current = _state.value
        val nextMuted = !current.muted
        val restoredVolume = if (!nextMuted && current.volume <= 0.01f) 0.75f else current.volume
        _state.value = current.copy(
            muted = nextMuted,
            volume = restoredVolume,
        )
        if (nextMuted && current.speaking) {
            stopSpeaking()
        }
    }

    fun startListening(language: AppLanguage, onFinalTranscript: (String) -> Unit) {
        stopSpeaking()
        onFinalResultCallback = onFinalTranscript

        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = _state.value.copy(
                recognitionAvailable = false,
                listening = false,
                errorMessage = if (language == AppLanguage.HINDI) {
                    "इस डिवाइस पर स्पीच रिकग्निशन सेवा उपलब्ध नहीं है।"
                } else {
                    "Speech recognition service is unavailable on this device."
                },
            )
            return
        }

        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(
                    object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _state.value = _state.value.copy(
                                listening = true,
                                partialTranscript = "",
                                errorMessage = null,
                            )
                        }

                        override fun onBeginningOfSpeech() {
                            _state.value = _state.value.copy(listening = true)
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                            _state.value = _state.value.copy(soundLevel = normalized)
                        }

                        override fun onBufferReceived(buffer: ByteArray?) = Unit

                        override fun onEndOfSpeech() {
                            _state.value = _state.value.copy(listening = false, soundLevel = 0f)
                        }

                        override fun onError(error: Int) {
                            val friendlyError = mapSpeechError(error, language)
                            _state.value = _state.value.copy(
                                listening = false,
                                soundLevel = 0f,
                                errorMessage = friendlyError,
                            )
                        }

                        override fun onResults(results: Bundle?) {
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val spoken = matches?.firstOrNull()?.trim().orEmpty()
                            _state.value = _state.value.copy(
                                listening = false,
                                soundLevel = 0f,
                                partialTranscript = spoken,
                                errorMessage = null,
                            )
                            if (spoken.isNotBlank()) {
                                onFinalResultCallback?.invoke(spoken)
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                ?.trim()
                                .orEmpty()
                            if (partial.isNotBlank()) {
                                _state.value = _state.value.copy(partialTranscript = partial)
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    },
                )
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.toSpeechLocaleTag())
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.toSpeechLocaleTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            _state.value = _state.value.copy(listening = true, errorMessage = null, partialTranscript = "")
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to start SpeechRecognizer", e)
            _state.value = _state.value.copy(
                listening = false,
                errorMessage = e.localizedMessage ?: "Unable to start microphone listening.",
            )
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            Log.w(TAG, "stopListening ignored", e)
        }
        _state.value = _state.value.copy(listening = false, soundLevel = 0f)
    }

    fun speak(
        text: String,
        language: AppLanguage,
        unmuteIfNeeded: Boolean = false,
    ) {
        if (text.isBlank()) return
        if (unmuteIfNeeded && _state.value.muted) {
            val restored = if (_state.value.volume <= 0.01f) 0.85f else _state.value.volume
            _state.value = _state.value.copy(muted = false, volume = restored)
        }
        val effectiveVolume = computeEffectiveSpeechVolume(_state.value.volume, _state.value.muted)
        if (effectiveVolume <= 0.001f) return

        if (textToSpeech == null) {
            pendingSpeakRequest = text to language
            initTts()
            return
        }
        val tts = textToSpeech ?: return
        if (!_state.value.ttsReady) {
            pendingSpeakRequest = text to language
            return
        }
        try {
            val cleaned = sanitizeTextForSpeech(text)
            if (cleaned.isEmpty()) return
            val locale = language.toLocale()
            val langResult = tts.setLanguage(locale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(java.util.Locale.US)
            }
            tts.setSpeechRate(1.0f)
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, effectiveVolume)
            }
            _state.value = _state.value.copy(speaking = true)
            tts.speak(cleaned, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
        } catch (e: Exception) {
            Log.e(TAG, "TTS speak failed", e)
            _state.value = _state.value.copy(speaking = false)
        }
    }

    fun stopSpeaking() {
        pendingSpeakRequest = null
        try {
            textToSpeech?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "TTS stop ignored", e)
        }
        _state.value = _state.value.copy(speaking = false)
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun destroy() {
        pendingSpeakRequest = null
        stopListening()
        stopSpeaking()
        try {
            speechRecognizer?.destroy()
            speechRecognizer = null
        } catch (e: Exception) {
            Log.w(TAG, "SpeechRecognizer destroy error", e)
        }
        try {
            textToSpeech?.shutdown()
            textToSpeech = null
        } catch (e: Exception) {
            Log.w(TAG, "TTS shutdown error", e)
        }
    }

    private fun mapSpeechError(errorCode: Int, language: AppLanguage): String {
        val isHindi = language == AppLanguage.HINDI
        return when (errorCode) {
            SpeechRecognizer.ERROR_NO_MATCH ->
                if (isHindi) "आवाज़ स्पष्ट नहीं सुनाई दी। कृपया फिर से बोलें।" else "I didn't catch that. Tap the orb and speak again."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                if (isHindi) "कोई आवाज़ नहीं मिली। फिर से प्रयास करें।" else "No speech detected. Tap the orb to try again."
            SpeechRecognizer.ERROR_AUDIO ->
                if (isHindi) "ऑडियो रिकॉर्डिंग में समस्या आई।" else "Audio recording error. Check microphone input."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                if (isHindi) "माइक्रोफ़ोन की अनुमति आवश्यक है।" else "Microphone permission is required."
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                if (isHindi) "नेटवर्क त्रुटि। कृपया इंटरनेट कनेक्शन जाँचें।" else "Network error during speech recognition."
            else ->
                if (isHindi) "वॉइस इनपुट रोक दिया गया। कृपया पुनः प्रयास करें।" else "Voice input interrupted. Tap to speak again."
        }
    }
}
