package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.SaddamAiService
import com.example.auth.resendEmailVerification
import com.example.core.AiToolsStrings
import com.example.core.AppLanguage
import com.example.core.AppPreferencesController
import com.example.core.AppStrings
import com.example.core.AppUserPreferences
import com.example.data.SaddamFirestoreRepository
import com.example.data.UiState
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.RoyalBackdrop
import com.example.ui.components.RoyalBrandWordmark
import com.example.ui.screens.AiToolWorkspaceScreen
import com.example.ui.screens.AiToolsDashboardScreen
import com.example.ui.screens.ChatDashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.theme.GoldInk
import com.example.ui.theme.LocalRoyalPalette
import com.example.ui.theme.SaddamAiProTheme
import com.example.viewmodel.AiToolsViewModel
import com.example.viewmodel.DashboardViewModel
import com.example.voice.VoiceAssistantController
import com.example.voice.VoiceForegroundService
import com.example.voice.extractWakeWordCommand
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class DashboardTab(
    val testTagId: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CHAT("nav_tab_chat", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    TOOLS("nav_tab_tools", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    VOICE("nav_tab_voice", Icons.Rounded.Mic, Icons.Outlined.MicNone),
    HISTORY("nav_tab_history", Icons.Rounded.History, Icons.Outlined.History),
    SETTINGS("nav_tab_settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardShell(
    currentUser: FirebaseUser,
    pendingDisplayName: String?,
    pendingLanguage: AppLanguage?,
    appPreferences: AppUserPreferences = AppUserPreferences(),
    preferencesController: AppPreferencesController? = null,
    isSigningOut: Boolean = false,
    onLanguageSynced: (AppLanguage) -> Unit,
    onRequestSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Keyed ViewModel scoped strictly to the authenticated user's UID with named database ID injection.
    val viewModel: DashboardViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DashboardViewModel(
                    repository = SaddamFirestoreRepository(db),
                    aiService = SaddamAiService(),
                    currentUserId = currentUser.uid,
                    pendingDisplayName = pendingDisplayName,
                    pendingLanguage = pendingLanguage,
                    initialLanguage = AppLanguage.fromCode(appPreferences.preferredLanguageCode),
                )
            }
        },
    )

    val aiToolsViewModel: AiToolsViewModel = viewModel(
        key = "tools_${currentUser.uid}",
        factory = viewModelFactory {
            initializer {
                AiToolsViewModel(aiService = SaddamAiService())
            }
        },
    )

    val voiceController = remember(context) { VoiceAssistantController(context) }
    LaunchedEffect(voiceController) {
        withFrameNanos { }
        voiceController.initialize()
    }
    DisposableEffect(voiceController) {
        onDispose { voiceController.destroy() }
    }

    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val activeChatId by viewModel.activeChatId.collectAsStateWithLifecycle()
    val aiStreamState by viewModel.aiStreamState.collectAsStateWithLifecycle()
    val lastVoiceTranscript by viewModel.lastVoiceTranscript.collectAsStateWithLifecycle()
    val lastVoiceReply by viewModel.lastVoiceReply.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val pendingUserMessage by viewModel.pendingUserMessage.collectAsStateWithLifecycle()
    val voiceState by voiceController.state.collectAsStateWithLifecycle()
    val isForegroundVoiceRunning by VoiceForegroundService.isRunning.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val autoSpeakEnabled = profile?.voiceAutoSpeak ?: true
    val displayName = profile?.displayName?.ifBlank { null }
        ?: currentUser.displayName?.ifBlank { null }
        ?: "Royal Member"
    val isGoogleSignIn = remember(currentUser) {
        currentUser.providerData.any { it.providerId == "google.com" }
    }
    val isEmailPasswordUnverified = remember(currentUser) {
        currentUser.providerData.any { it.providerId == "password" } && !currentUser.isEmailVerified
    }

    LaunchedEffect(selectedLanguage) {
        onLanguageSynced(selectedLanguage)
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(DashboardTab.CHAT) }
    var showClearChatDialog by rememberSaveable { mutableStateOf(false) }
    var speakingMessageId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(voiceState.speaking) {
        if (!voiceState.speaking) {
            speakingMessageId = null
        }
    }

    var wasForegroundVoiceRunning by remember { mutableStateOf(false) }
    LaunchedEffect(isForegroundVoiceRunning) {
        if (wasForegroundVoiceRunning && !isForegroundVoiceRunning) {
            preferencesController?.setBackgroundVoiceEnabled(false)
            voiceController.stopListening()
        }
        wasForegroundVoiceRunning = isForegroundVoiceRunning
    }

    val selectedAiTool by aiToolsViewModel.selectedTool.collectAsStateWithLifecycle()
    val aiToolResultState by aiToolsViewModel.resultState.collectAsStateWithLifecycle()
    val selectedToolImage by aiToolsViewModel.selectedImageBitmap.collectAsStateWithLifecycle()
    val isDecodingToolImage by aiToolsViewModel.isDecodingImage.collectAsStateWithLifecycle()

    if (currentTab != DashboardTab.CHAT) {
        BackHandler {
            if (!appPreferences.backgroundVoiceEnabled) {
                voiceController.stopListening()
            }
            if (currentTab == DashboardTab.TOOLS && selectedAiTool != null) {
                voiceController.stopSpeaking()
                aiToolsViewModel.closeTool()
            } else {
                currentTab = DashboardTab.CHAT
            }
        }
    }

    val activeMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val canClearActiveChat = currentTab == DashboardTab.CHAT && (!activeChatId.isNullOrBlank() || activeMessages.isNotEmpty())

    val copy = remember(selectedLanguage) { AppStrings.forLanguage(selectedLanguage) }
    val toolsCopy = remember(selectedLanguage) { AiToolsStrings.forLanguage(selectedLanguage) }
    fun tabLabel(tab: DashboardTab): String = when (tab) {
        DashboardTab.CHAT -> copy.navChat
        DashboardTab.TOOLS -> copy.navTools
        DashboardTab.VOICE -> copy.navVoice
        DashboardTab.HISTORY -> copy.navHistory
        DashboardTab.SETTINGS -> copy.navSettings
    }

    fun selectLanguageEverywhere(language: AppLanguage) {
        preferencesController?.setPreferredLanguage(language)
        viewModel.setLanguage(language)
    }

    fun toggleBackgroundVoiceSession(enable: Boolean) {
        if (enable) {
            val started = VoiceForegroundService.start(context)
            if (started) {
                preferencesController?.setBackgroundVoiceEnabled(true)
            } else {
                preferencesController?.setBackgroundVoiceEnabled(false)
                scope.launch { snackbarHostState.showSnackbar(copy.voicePermissionBody) }
            }
        } else {
            preferencesController?.setBackgroundVoiceEnabled(false)
            VoiceForegroundService.stop(context)
            voiceController.stopListening()
        }
    }

    fun startVoiceStudioTurn() {
        voiceController.clearError()
        viewModel.clearAiError()
        voiceController.startListening(selectedLanguage) { spoken ->
            val filteredPrompt = extractWakeWordCommand(
                transcript = spoken,
                wakeWordEnabled = appPreferences.wakeWordEnabled,
            )
            if (filteredPrompt == null) {
                scope.launch { snackbarHostState.showSnackbar(copy.voiceWakeWordMissedNotice) }
            } else {
                viewModel.sendMessage(
                    prompt = filteredPrompt,
                    source = "voice",
                    onAssistantComplete = { reply ->
                        if (autoSpeakEnabled) {
                            voiceController.speak(reply, selectedLanguage)
                        }
                    },
                )
            }
        }
    }

    SaddamAiProTheme(
        isHindi = selectedLanguage == AppLanguage.HINDI,
        themeMode = appPreferences.themeMode,
        royalPreset = appPreferences.royalPreset,
        fontSize = appPreferences.fontSize,
    ) {
        val palette = LocalRoyalPalette.current
        RoyalBackdrop {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = palette.navBarContainer.copy(alpha = 0.96f),
                            contentColor = palette.goldHighlight,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            DashboardTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab != DashboardTab.VOICE && !appPreferences.backgroundVoiceEnabled) {
                                            voiceController.stopListening()
                                        }
                                        currentTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel(tab),
                                        )
                                    },
                                    label = { Text(tabLabel(tab)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = if (palette.isDark) GoldInk else Color.White,
                                        selectedTextColor = palette.goldHighlight,
                                        indicatorColor = palette.goldAccent,
                                        unselectedIconColor = palette.textSecondary,
                                        unselectedTextColor = palette.textSecondary,
                                    ),
                                    modifier = Modifier.testTag(tab.testTagId),
                                )
                            }
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.statusBars,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        topBar = {
                            TopAppBar(
                                title = { RoyalBrandWordmark(compact = true) },
                                actions = {
                                    LanguageTogglePill(
                                        selectedLanguage = selectedLanguage,
                                        onSelectLanguage = ::selectLanguageEverywhere,
                                    )
                                    if (canClearActiveChat) {
                                        IconButton(
                                            onClick = { showClearChatDialog = true },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("top_clear_chat_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteSweep,
                                                contentDescription = stringResource(id = R.string.cd_clear_chat),
                                                tint = palette.goldHighlight,
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            voiceController.stopListening()
                                            voiceController.stopSpeaking()
                                            speakingMessageId = null
                                            viewModel.startNewChat()
                                            currentTab = DashboardTab.CHAT
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("top_new_chat_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddComment,
                                            contentDescription = stringResource(id = R.string.cd_new_chat),
                                            tint = palette.goldAccent,
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = palette.navBarContainer.copy(alpha = 0.94f),
                                    titleContentColor = palette.goldHighlight,
                                ),
                            )
                        },
                        bottomBar = {
                            if (!useNavRail) {
                                NavigationBar(
                                    containerColor = palette.navBarContainer.copy(alpha = 0.97f),
                                    contentColor = palette.goldHighlight,
                                    windowInsets = WindowInsets.navigationBars,
                                    modifier = Modifier.testTag("bottom_navigation_bar"),
                                ) {
                                    DashboardTab.entries.forEach { tab ->
                                        val selected = tab == currentTab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                if (tab != DashboardTab.VOICE && !appPreferences.backgroundVoiceEnabled) {
                                                    voiceController.stopListening()
                                                }
                                                if (tab == DashboardTab.TOOLS && currentTab == DashboardTab.TOOLS) {
                                                    aiToolsViewModel.closeTool()
                                                }
                                                currentTab = tab
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tabLabel(tab),
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tabLabel(tab),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = if (palette.isDark) GoldInk else Color.White,
                                                selectedTextColor = palette.goldHighlight,
                                                indicatorColor = palette.goldAccent,
                                                unselectedIconColor = palette.textSecondary,
                                                unselectedTextColor = palette.textSecondary,
                                            ),
                                            modifier = Modifier.testTag(tab.testTagId),
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .imePadding(),
                        ) {
                            when (currentTab) {
                                DashboardTab.CHAT -> {
                                    ChatDashboardScreen(
                                        copy = copy,
                                        displayName = displayName,
                                        messagesState = messagesState,
                                        aiStreamState = aiStreamState,
                                        voiceState = voiceState,
                                        speakingMessageId = speakingMessageId,
                                        onSendMessage = { prompt ->
                                            voiceController.stopListening()
                                            viewModel.sendMessage(prompt = prompt, source = "text")
                                        },
                                        onRetryAi = { viewModel.retryLastPrompt() },
                                        onOpenVoiceTab = {
                                            voiceController.stopListening()
                                            currentTab = DashboardTab.VOICE
                                        },
                                        onStartInlineVoice = {
                                            voiceController.clearError()
                                            viewModel.clearAiError()
                                            speakingMessageId = null
                                            voiceController.startListening(selectedLanguage) { spoken ->
                                                viewModel.sendMessage(
                                                    prompt = spoken,
                                                    source = "voice",
                                                    onAssistantComplete = { reply ->
                                                        if (autoSpeakEnabled) {
                                                            speakingMessageId = null
                                                            voiceController.speak(reply, selectedLanguage)
                                                        }
                                                    },
                                                )
                                            }
                                        },
                                        onStopInlineVoice = { voiceController.stopListening() },
                                        onClearVoiceError = { voiceController.clearError() },
                                        onSpeakMessage = { msgId, text ->
                                            speakingMessageId = msgId
                                            voiceController.speak(
                                                text = text,
                                                language = selectedLanguage,
                                                unmuteIfNeeded = true,
                                            )
                                        },
                                        onStopSpeaking = {
                                            speakingMessageId = null
                                            voiceController.stopSpeaking()
                                        },
                                        onShowNotice = { notice ->
                                            scope.launch { snackbarHostState.showSnackbar(notice) }
                                        },
                                        selectedLanguage = selectedLanguage,
                                        pendingUserMessage = pendingUserMessage,
                                        onRegenerateLast = {
                                            voiceController.stopSpeaking()
                                            speakingMessageId = null
                                            viewModel.regenerateLastResponse()
                                        },
                                    )
                                }

                                DashboardTab.TOOLS -> {
                                    val activeTool = selectedAiTool
                                    if (activeTool == null) {
                                        AiToolsDashboardScreen(
                                            toolsCopy = toolsCopy,
                                            onOpenTool = { tool -> aiToolsViewModel.openTool(tool) },
                                        )
                                    } else {
                                        AiToolWorkspaceScreen(
                                            tool = activeTool,
                                            toolsCopy = toolsCopy,
                                            selectedLanguage = selectedLanguage,
                                            resultState = aiToolResultState,
                                            selectedImageBitmap = selectedToolImage,
                                            isDecodingImage = isDecodingToolImage,
                                            isSpeaking = voiceState.speaking,
                                            onBack = { aiToolsViewModel.closeTool() },
                                            onRunTool = { prompt, image ->
                                                voiceController.stopSpeaking()
                                                aiToolsViewModel.runTool(
                                                    prompt = prompt,
                                                    language = selectedLanguage,
                                                    image = image,
                                                )
                                            },
                                            onRetry = { aiToolsViewModel.retryLastRequest() },
                                            onClearResult = { aiToolsViewModel.clearResult() },
                                            onPickImageUri = { uri ->
                                                aiToolsViewModel.loadPickedImage(context, uri, selectedLanguage)
                                            },
                                            onClearImage = { aiToolsViewModel.clearSelectedImage() },
                                            onSpeakResult = { text ->
                                                voiceController.speak(
                                                    text = text,
                                                    language = selectedLanguage,
                                                    unmuteIfNeeded = true,
                                                )
                                            },
                                            onStopSpeaking = { voiceController.stopSpeaking() },
                                            onShowNotice = { notice ->
                                                scope.launch { snackbarHostState.showSnackbar(notice) }
                                            },
                                        )
                                    }
                                }

                                DashboardTab.VOICE -> {
                                    VoiceAssistantScreen(
                                        copy = copy,
                                        selectedLanguage = selectedLanguage,
                                        voiceState = voiceState,
                                        aiStreamState = aiStreamState,
                                        lastTranscript = lastVoiceTranscript,
                                        lastReply = lastVoiceReply,
                                        onStartListening = ::startVoiceStudioTurn,
                                        onStopListening = { voiceController.stopListening() },
                                        onSendVoicePrompt = { promptText ->
                                            voiceController.clearError()
                                            viewModel.sendMessage(
                                                prompt = promptText,
                                                source = "voice",
                                                onAssistantComplete = { reply ->
                                                    if (autoSpeakEnabled) {
                                                        voiceController.speak(reply, selectedLanguage)
                                                    }
                                                },
                                            )
                                        },
                                        onSpeakReply = { reply ->
                                            voiceController.speak(
                                                text = reply,
                                                language = selectedLanguage,
                                                unmuteIfNeeded = true,
                                            )
                                        },
                                        onStopSpeaking = { voiceController.stopSpeaking() },
                                        onContinueInChat = {
                                            if (!appPreferences.backgroundVoiceEnabled) {
                                                voiceController.stopListening()
                                            }
                                            currentTab = DashboardTab.CHAT
                                        },
                                        onSelectLanguage = ::selectLanguageEverywhere,
                                        onVolumeChange = { voiceController.setVolume(it) },
                                        onToggleMute = { voiceController.toggleMute() },
                                        onRetryAi = {
                                            viewModel.retryLastPrompt { reply ->
                                                if (autoSpeakEnabled) {
                                                    voiceController.speak(reply, selectedLanguage)
                                                }
                                            }
                                        },
                                        backgroundVoiceEnabled = appPreferences.backgroundVoiceEnabled,
                                        wakeWordEnabled = appPreferences.wakeWordEnabled,
                                        isForegroundServiceRunning = isForegroundVoiceRunning,
                                        onToggleBackgroundVoice = ::toggleBackgroundVoiceSession,
                                        onToggleWakeWord = { enabled ->
                                            preferencesController?.setWakeWordEnabled(enabled)
                                        },
                                        onInterruptAndRestart = {
                                            voiceController.stopSpeaking()
                                            voiceController.stopListening()
                                            viewModel.stopGeneration()
                                            startVoiceStudioTurn()
                                        },
                                    )
                                }

                                DashboardTab.HISTORY -> {
                                    HistoryScreen(
                                        copy = copy,
                                        chatsState = chatsState,
                                        activeChatId = activeChatId,
                                        onSelectChat = { chatId ->
                                            viewModel.selectChat(chatId)
                                            currentTab = DashboardTab.CHAT
                                        },
                                        onDeleteChat = { chatId ->
                                            viewModel.deleteChat(chatId, copy.historyDeletedNotice)
                                        },
                                        onStartNewChat = {
                                            voiceController.stopListening()
                                            voiceController.stopSpeaking()
                                            speakingMessageId = null
                                            viewModel.startNewChat()
                                            currentTab = DashboardTab.CHAT
                                        },
                                        selectedLanguage = selectedLanguage,
                                        onClearAllHistory = {
                                            voiceController.stopListening()
                                            voiceController.stopSpeaking()
                                            speakingMessageId = null
                                            viewModel.clearAllHistory(copy.historyAllClearedNotice)
                                        },
                                        onRenameChat = { chatId, newTitle ->
                                            viewModel.renameChat(chatId, newTitle, copy.chatRenamedNotice)
                                        },
                                    )
                                }

                                DashboardTab.SETTINGS -> {
                                    SettingsScreen(
                                        copy = copy,
                                        profile = profile,
                                        fallbackName = displayName,
                                        userEmail = currentUser.email,
                                        selectedLanguage = selectedLanguage,
                                        onSelectLanguage = ::selectLanguageEverywhere,
                                        onSaveDisplayName = { newName ->
                                            viewModel.updateDisplayName(newName, copy.profileSavedNotice)
                                        },
                                        onToggleVoiceAutoSpeak = { enabled ->
                                            viewModel.setVoiceAutoSpeak(enabled)
                                        },
                                        appPreferences = appPreferences,
                                        onSelectThemeMode = { mode ->
                                            preferencesController?.setThemeMode(mode)
                                        },
                                        onSelectRoyalPreset = { preset ->
                                            preferencesController?.setRoyalPreset(preset)
                                        },
                                        onSelectFontSize = { size ->
                                            preferencesController?.setFontSize(size)
                                        },
                                        onNotificationsEnabledChange = { enabled ->
                                            preferencesController?.setNotificationsEnabled(enabled)
                                        },
                                        onAiReplyAlertsChange = { enabled ->
                                            preferencesController?.setAiReplyAlerts(enabled)
                                        },
                                        onDailyTipsChange = { enabled ->
                                            preferencesController?.setDailyTipReminders(enabled)
                                        },
                                        onShowNotice = { notice ->
                                            scope.launch { snackbarHostState.showSnackbar(notice) }
                                        },
                                        isSigningOut = isSigningOut,
                                        isGoogleSignIn = isGoogleSignIn,
                                        isEmailPasswordUnverified = isEmailPasswordUnverified,
                                        onResendVerificationEmail = {
                                            resendEmailVerification(
                                                language = selectedLanguage,
                                                scope = scope,
                                                onSuccess = {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(copy.verificationSentNotice)
                                                    }
                                                },
                                                onError = { err ->
                                                    scope.launch { snackbarHostState.showSnackbar(err) }
                                                },
                                            )
                                        },
                                        onToggleBackgroundVoice = ::toggleBackgroundVoiceSession,
                                        onToggleWakeWord = { enabled ->
                                            preferencesController?.setWakeWordEnabled(enabled)
                                        },
                                        onSignOut = {
                                            VoiceForegroundService.stop(context)
                                            preferencesController?.setBackgroundVoiceEnabled(false)
                                            voiceController.stopListening()
                                            voiceController.stopSpeaking()
                                            speakingMessageId = null
                                            onRequestSignOut()
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (showClearChatDialog) {
                        AlertDialog(
                            onDismissRequest = { showClearChatDialog = false },
                            containerColor = palette.surface,
                            titleContentColor = palette.goldHighlight,
                            textContentColor = palette.textPrimary,
                            title = {
                                Text(
                                    text = copy.clearChatDialogTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                )
                            },
                            text = {
                                Text(
                                    text = copy.clearChatDialogBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                )
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = { showClearChatDialog = false },
                                    modifier = Modifier.testTag("clear_chat_cancel"),
                                ) {
                                    Text(text = copy.cancelAction, color = palette.textSecondary)
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        showClearChatDialog = false
                                        voiceController.stopListening()
                                        voiceController.stopSpeaking()
                                        speakingMessageId = null
                                        viewModel.clearCurrentChat(copy.chatClearedNotice)
                                    },
                                    colors = ButtonDefaults.textButtonColors(contentColor = palette.goldAccent),
                                    modifier = Modifier.testTag("clear_chat_confirm"),
                                ) {
                                    Text(text = copy.clearChatConfirm)
                                }
                            },
                            modifier = Modifier.testTag("clear_chat_dialog"),
                        )
                    }
                }
            }
        }
    }
}
