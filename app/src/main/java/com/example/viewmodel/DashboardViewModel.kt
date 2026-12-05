package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.SaddamAiService
import com.example.ai.mapAiErrorMessage
import com.example.core.AppLanguage
import com.example.data.ChatMessage
import com.example.data.ChatSession
import com.example.data.SaddamFirestoreRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "DashboardViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Thinking : AiStreamState
    data class Streaming(val partialText: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val repository: SaddamFirestoreRepository,
    private val aiService: SaddamAiService,
    private val currentUserId: String,
    pendingDisplayName: String?,
    pendingLanguage: AppLanguage?,
    initialLanguage: AppLanguage = AppLanguage.ENGLISH,
) : ViewModel() {

    private val _selectedLanguage = MutableStateFlow(pendingLanguage ?: initialLanguage)
    val selectedLanguage: StateFlow<AppLanguage> = _selectedLanguage.asStateFlow()

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    private val _aiStreamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val aiStreamState: StateFlow<AiStreamState> = _aiStreamState.asStateFlow()

    private val _lastVoiceTranscript = MutableStateFlow("")
    val lastVoiceTranscript: StateFlow<String> = _lastVoiceTranscript.asStateFlow()

    private val _lastVoiceReply = MutableStateFlow("")
    val lastVoiceReply: StateFlow<String> = _lastVoiceReply.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _pendingUserMessage = MutableStateFlow<ChatMessage?>(null)
    val pendingUserMessage: StateFlow<ChatMessage?> = _pendingUserMessage.asStateFlow()

    private data class FailedChatTurn(
        val chatId: String?,
        val prompt: String,
        val source: String,
        val userMessageSaved: Boolean,
    )

    private val _lastFailedTurn = MutableStateFlow<FailedChatTurn?>(null)
    private var activeGenerationJob: Job? = null

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { profile ->
            if (profile != null) {
                _selectedLanguage.value = AppLanguage.fromCode(profile.preferredLanguage)
            }
            UiState.Success(profile)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val chatsState: StateFlow<UiState<List<ChatSession>>> = repository.observeChats(currentUserId)
        .map<List<ChatSession>, UiState<List<ChatSession>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing chats", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load chat history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(currentUserId, chatId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing messages", rootError)
                        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load messages"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(emptyList()),
        )

    init {
        viewModelScope.launch {
            val result = repository.ensureUserProfile(
                userId = currentUserId,
                preferredName = pendingDisplayName,
                preferredLanguage = pendingLanguage,
            )
            result.onFailure { error ->
                Log.e(TAG, "Failed to initialize user profile", error)
                _actionMessage.value = error.localizedMessage ?: "Could not sync user profile."
            }
        }
    }

    fun startNewChat() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _activeChatId.value = null
        _pendingUserMessage.value = null
        _aiStreamState.value = AiStreamState.Idle
        _lastFailedTurn.value = null
        _lastVoiceTranscript.value = ""
        _lastVoiceReply.value = ""
    }

    fun selectChat(chatId: String) {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _activeChatId.value = chatId
        _pendingUserMessage.value = null
        _aiStreamState.value = AiStreamState.Idle
        _lastFailedTurn.value = null
    }

    fun clearCurrentChat(clearedNotice: String) {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        val chatId = _activeChatId.value
        _activeChatId.value = null
        _pendingUserMessage.value = null
        _aiStreamState.value = AiStreamState.Idle
        _lastFailedTurn.value = null
        _lastVoiceTranscript.value = ""
        _lastVoiceReply.value = ""

        if (chatId.isNullOrBlank()) {
            _actionMessage.value = clearedNotice
            return
        }

        viewModelScope.launch {
            repository.deleteChat(currentUserId, chatId)
                .onSuccess { _actionMessage.value = clearedNotice }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not clear chat."
                }
        }
    }

    fun clearAiError() {
        if (_aiStreamState.value is AiStreamState.Error) {
            _aiStreamState.value = AiStreamState.Idle
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun setLanguage(language: AppLanguage) {
        _selectedLanguage.value = language
        viewModelScope.launch {
            repository.updateLanguage(currentUserId, language).onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not update language."
            }
        }
    }

    fun updateDisplayName(newName: String, successNotice: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.updateDisplayName(currentUserId, trimmed)
                .onSuccess { _actionMessage.value = successNotice }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not update profile."
                }
        }
    }

    fun setVoiceAutoSpeak(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateVoiceAutoSpeak(currentUserId, enabled).onFailure { error ->
                _actionMessage.value = error.localizedMessage ?: "Could not update voice setting."
            }
        }
    }

    fun deleteChat(chatId: String, deletedNotice: String? = null) {
        viewModelScope.launch {
            if (_activeChatId.value == chatId) {
                activeGenerationJob?.cancel()
                activeGenerationJob = null
                _activeChatId.value = null
                _pendingUserMessage.value = null
                _aiStreamState.value = AiStreamState.Idle
                _lastFailedTurn.value = null
            }
            repository.deleteChat(currentUserId, chatId)
                .onSuccess {
                    if (!deletedNotice.isNullOrBlank()) {
                        _actionMessage.value = deletedNotice
                    }
                }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not delete chat."
                }
        }
    }

    fun clearAllHistory(clearedNotice: String) {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _activeChatId.value = null
        _pendingUserMessage.value = null
        _aiStreamState.value = AiStreamState.Idle
        _lastFailedTurn.value = null
        _lastVoiceTranscript.value = ""
        _lastVoiceReply.value = ""

        viewModelScope.launch {
            repository.deleteAllChats(currentUserId)
                .onSuccess { _actionMessage.value = clearedNotice }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not clear chat history."
                }
        }
    }

    fun renameChat(chatId: String, newTitle: String, renamedNotice: String) {
        val cleanTitle = newTitle.replace('\n', ' ').trim().take(120)
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            repository.renameChat(currentUserId, chatId, cleanTitle)
                .onSuccess { _actionMessage.value = renamedNotice }
                .onFailure { error ->
                    _actionMessage.value = error.localizedMessage ?: "Could not rename conversation."
                }
        }
    }

    fun stopGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _pendingUserMessage.value = null
        if (_aiStreamState.value is AiStreamState.Thinking || _aiStreamState.value is AiStreamState.Streaming) {
            _aiStreamState.value = AiStreamState.Idle
        }
    }

    fun regenerateLastResponse(onAssistantComplete: ((String) -> Unit)? = null) {
        val currentMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val lastUserMessage = currentMessages.lastOrNull { it.role == "user" } ?: return
        val activeId = _activeChatId.value ?: return
        executeTurn(
            prompt = lastUserMessage.content,
            source = lastUserMessage.source,
            reuseChatId = activeId,
            skipUserMessageSave = true,
            onAssistantComplete = onAssistantComplete,
        )
    }

    fun retryLastPrompt(onAssistantComplete: ((String) -> Unit)? = null) {
        val failed = _lastFailedTurn.value ?: return
        executeTurn(
            prompt = failed.prompt,
            source = failed.source,
            reuseChatId = failed.chatId,
            skipUserMessageSave = failed.userMessageSaved,
            onAssistantComplete = onAssistantComplete,
        )
    }

    fun sendMessage(
        prompt: String,
        source: String = "text",
        onAssistantComplete: ((String) -> Unit)? = null,
    ) {
        executeTurn(
            prompt = prompt,
            source = source,
            reuseChatId = null,
            skipUserMessageSave = false,
            onAssistantComplete = onAssistantComplete,
        )
    }

    private fun executeTurn(
        prompt: String,
        source: String,
        reuseChatId: String?,
        skipUserMessageSave: Boolean,
        onAssistantComplete: ((String) -> Unit)?,
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        if (_aiStreamState.value is AiStreamState.Thinking || _aiStreamState.value is AiStreamState.Streaming) {
            return
        }

        val language = _selectedLanguage.value
        val isVoice = source == "voice"
        if (isVoice) {
            _lastVoiceTranscript.value = cleanPrompt
            _lastVoiceReply.value = ""
        }
        _lastFailedTurn.value = FailedChatTurn(
            chatId = reuseChatId ?: _activeChatId.value,
            prompt = cleanPrompt,
            source = source,
            userMessageSaved = skipUserMessageSave,
        )

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            _aiStreamState.value = AiStreamState.Thinking
            if (!skipUserMessageSave) {
                _pendingUserMessage.value = ChatMessage(
                    id = "pending_user_${System.currentTimeMillis()}",
                    userId = currentUserId,
                    chatId = reuseChatId ?: _activeChatId.value.orEmpty(),
                    role = "user",
                    content = cleanPrompt,
                    language = language.code,
                    source = source,
                    createdAt = com.google.firebase.Timestamp.now(),
                )
            }
            try {
                // Capture existing conversation history prior to appending the new turn.
                val priorHistory = (messagesState.value as? UiState.Success)?.data.orEmpty()

                val targetChatId = reuseChatId ?: _activeChatId.value
                val resolvedChatId = if (skipUserMessageSave && !targetChatId.isNullOrBlank()) {
                    targetChatId
                } else if (targetChatId.isNullOrBlank()) {
                    val created = repository.createChatWithFirstMessage(
                        userId = currentUserId,
                        firstMessageContent = cleanPrompt,
                        language = language,
                        source = source,
                    )
                    val newId = created.getOrElse { err ->
                        _pendingUserMessage.value = null
                        _aiStreamState.value = AiStreamState.Error(
                            mapAiErrorMessage(err, language),
                        )
                        return@launch
                    }
                    _activeChatId.value = newId
                    _pendingUserMessage.value = null
                    _lastFailedTurn.value = FailedChatTurn(
                        chatId = newId,
                        prompt = cleanPrompt,
                        source = source,
                        userMessageSaved = true,
                    )
                    newId
                } else {
                    val appended = repository.appendMessage(
                        userId = currentUserId,
                        chatId = targetChatId,
                        role = "user",
                        content = cleanPrompt,
                        language = language,
                        source = source,
                    )
                    appended.onFailure { err ->
                        _pendingUserMessage.value = null
                        _aiStreamState.value = AiStreamState.Error(
                            mapAiErrorMessage(err, language),
                        )
                        return@launch
                    }
                    _pendingUserMessage.value = null
                    _lastFailedTurn.value = FailedChatTurn(
                        chatId = targetChatId,
                        prompt = cleanPrompt,
                        source = source,
                        userMessageSaved = true,
                    )
                    targetChatId
                }

                val replyText = aiService.streamReply(
                    historyMessages = priorHistory,
                    userPrompt = cleanPrompt,
                    language = language,
                    isVoiceMode = isVoice,
                    onAttemptReset = {
                        _aiStreamState.value = AiStreamState.Thinking
                    },
                    onStreamUpdate = { accumulated ->
                        _aiStreamState.value = AiStreamState.Streaming(accumulated)
                        if (isVoice) {
                            _lastVoiceReply.value = accumulated
                        }
                    },
                )

                if (replyText.isBlank()) {
                    _aiStreamState.value = AiStreamState.Error(
                        if (language == AppLanguage.HINDI) {
                            "AI से कोई उत्तर प्राप्त नहीं हुआ। कृपया पुनः प्रयास करें।"
                        } else {
                            "The model returned an empty response. Please try again."
                        },
                    )
                    return@launch
                }

                repository.appendMessage(
                    userId = currentUserId,
                    chatId = resolvedChatId,
                    role = "assistant",
                    content = replyText,
                    language = language,
                    source = source,
                ).onFailure { err ->
                    Log.e(TAG, "Assistant reply generated but failed to persist", err)
                    _actionMessage.value = err.localizedMessage ?: "Reply could not be saved."
                }

                if (isVoice) {
                    _lastVoiceReply.value = replyText
                }
                _lastFailedTurn.value = null
                _aiStreamState.value = AiStreamState.Idle
                onAssistantComplete?.invoke(replyText)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _pendingUserMessage.value = null
                _aiStreamState.value = AiStreamState.Error(mapAiErrorMessage(e, language))
            } catch (e: CancellationException) {
                _pendingUserMessage.value = null
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _pendingUserMessage.value = null
                _aiStreamState.value = AiStreamState.Error(mapAiErrorMessage(e, language))
            }
        }
    }
}
