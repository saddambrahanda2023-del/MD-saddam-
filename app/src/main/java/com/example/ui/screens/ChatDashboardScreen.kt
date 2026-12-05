package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.formatMessageTimestamp
import com.example.core.AppCopy
import com.example.core.AppLanguage
import com.example.core.QuickPromptItem
import com.example.data.ChatMessage
import com.example.data.UiState
import com.example.ui.components.RoyalEmblemBadge
import com.example.ui.components.RoyalErrorBanner
import com.example.ui.theme.GoldBurnished
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.GoldImperial
import com.example.ui.theme.GoldInk
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.RoyalBlueCard
import com.example.ui.theme.RoyalBlueSurface
import com.example.ui.theme.RoyalBrushes
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SubtleRoyalBorder
import com.example.viewmodel.AiStreamState
import com.example.voice.VoiceControllerState
import kotlinx.coroutines.launch

@Composable
fun ChatDashboardScreen(
    copy: AppCopy,
    displayName: String,
    messagesState: UiState<List<ChatMessage>>,
    aiStreamState: AiStreamState,
    voiceState: VoiceControllerState,
    speakingMessageId: String?,
    onSendMessage: (String) -> Unit,
    onRetryAi: () -> Unit,
    onOpenVoiceTab: () -> Unit,
    onStartInlineVoice: () -> Unit,
    onStopInlineVoice: () -> Unit,
    onClearVoiceError: () -> Unit,
    onSpeakMessage: (messageId: String, text: String) -> Unit,
    onStopSpeaking: () -> Unit,
    onShowNotice: (String) -> Unit,
    onRegenerateLast: () -> Unit = {},
    selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    pendingUserMessage: ChatMessage? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var inputText by rememberSaveable { mutableStateOf("") }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            onStartInlineVoice()
        } else {
            onShowNotice(copy.micPermissionDeniedNotice)
        }
    }

    val persistedMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val messages = remember(persistedMessages, pendingUserMessage) {
        val pending = pendingUserMessage
        if (pending == null) {
            persistedMessages
        } else {
            val alreadyPersisted = persistedMessages.lastOrNull()?.let { last ->
                last.role == "user" && last.content == pending.content
            } == true
            if (alreadyPersisted) persistedMessages else persistedMessages + pending
        }
    }
    val isBusy = aiStreamState is AiStreamState.Thinking || aiStreamState is AiStreamState.Streaming
    val streamingLength = (aiStreamState as? AiStreamState.Streaming)?.partialText?.length ?: 0

    val isNearBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total == 0) return@derivedStateOf true
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= total - 2
        }
    }

    val showScrollToBottom by remember(messages.size, isBusy) {
        derivedStateOf {
            (messages.isNotEmpty() || isBusy) && !isNearBottom
        }
    }

    LaunchedEffect(messages.size, isBusy) {
        val totalItems = messages.size + if (isBusy) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    LaunchedEffect(streamingLength) {
        if (streamingLength > 0 && isNearBottom) {
            val totalItems = messages.size + if (isBusy) 1 else 0
            if (totalItems > 0) {
                listState.scrollToItem(totalItems - 1, scrollOffset = Int.MAX_VALUE / 2)
            }
        }
    }

    LaunchedEffect(voiceState.errorMessage) {
        val err = voiceState.errorMessage
        if (!err.isNullOrBlank()) {
            onShowNotice(err)
            onClearVoiceError()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("chat_dashboard_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 760.dp),
        ) {
            when (messagesState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = GoldImperial)
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        RoyalErrorBanner(message = messagesState.message)
                    }
                }

                is UiState.Success -> {
                    if (messages.isEmpty() && !isBusy) {
                        WelcomeDashboardContent(
                            copy = copy,
                            displayName = displayName,
                            onPromptClick = onSendMessage,
                            onOpenVoiceTab = onOpenVoiceTab,
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            val lastAssistantId = messages.lastOrNull { it.role == "assistant" }?.id
                            items(
                                items = messages,
                                key = { it.id.ifBlank { "${it.role}_${it.content.hashCode()}" } },
                            ) { message ->
                                val msgKey = message.id.ifBlank { "${message.role}_${message.content.hashCode()}" }
                                val isThisMessageSpeaking = voiceState.speaking && speakingMessageId == msgKey
                                val canRegenerate = message.role == "assistant" &&
                                    !isBusy &&
                                    message.id == lastAssistantId
                                ChatMessageBubble(
                                    message = message,
                                    copy = copy,
                                    selectedLanguage = selectedLanguage,
                                    isSpeaking = isThisMessageSpeaking,
                                    showRegenerate = canRegenerate,
                                    onCopy = {
                                        clipboardManager.setText(AnnotatedString(message.content))
                                        onShowNotice(copy.copiedNotice)
                                    },
                                    onShare = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, message.content)
                                        }
                                        runCatching {
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, copy.shareChooserTitle),
                                            )
                                        }
                                    },
                                    onRegenerate = onRegenerateLast,
                                    onSpeak = { onSpeakMessage(msgKey, message.content) },
                                    onStopSpeaking = onStopSpeaking,
                                )
                            }

                            if (aiStreamState is AiStreamState.Thinking) {
                                item(key = "thinking_indicator") {
                                    ThinkingBubble(label = copy.thinkingLabel)
                                }
                            } else if (aiStreamState is AiStreamState.Streaming) {
                                item(key = "streaming_bubble") {
                                    StreamingAssistantBubble(text = aiStreamState.partialText)
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = showScrollToBottom,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 16.dp, bottom = 10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RoyalBlueSurface.copy(alpha = 0.95f),
                                border = BorderStroke(1.dp, GoldImperial.copy(alpha = 0.7f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        scope.launch {
                                            val totalItems = messages.size + if (isBusy) 1 else 0
                                            if (totalItems > 0) {
                                                listState.animateScrollToItem(totalItems - 1)
                                            }
                                        }
                                    }
                                    .testTag("scroll_to_bottom_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = stringResource(id = R.string.cd_scroll_to_bottom),
                                        tint = GoldChampagne,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = copy.scrollToBottomAction,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldChampagne,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = voiceState.listening) {
            InlineVoiceStatusBar(
                icon = Icons.Rounded.Mic,
                title = voiceState.partialTranscript.ifBlank { copy.chatListeningBanner },
                actionLabel = copy.chatTapToStopListening,
                actionContentDescription = stringResource(id = R.string.cd_stop_listening),
                onActionClick = onStopInlineVoice,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("chat_listening_bar"),
            )
        }

        AnimatedVisibility(visible = voiceState.speaking && !voiceState.listening) {
            InlineVoiceStatusBar(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = copy.speakingBannerTitle,
                actionLabel = copy.stopSpeakingAction,
                actionContentDescription = stringResource(id = R.string.cd_stop_speaking),
                onActionClick = onStopSpeaking,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("chat_stop_speaking_bar"),
            )
        }

        AnimatedVisibility(visible = aiStreamState is AiStreamState.Error) {
            val errorMsg = (aiStreamState as? AiStreamState.Error)?.message.orEmpty()
            RoyalErrorBanner(
                message = errorMsg,
                retryLabel = copy.retryAction,
                onRetry = onRetryAi,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        ChatComposerBar(
            value = inputText,
            onValueChange = { inputText = it },
            placeholder = copy.chatInputPlaceholder,
            isBusy = isBusy,
            isListening = voiceState.listening,
            onVoiceClick = {
                if (voiceState.listening) {
                    onStopInlineVoice()
                } else if (hasAudioPermission) {
                    onStartInlineVoice()
                } else {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onSend = {
                val trimmed = inputText.trim()
                if (trimmed.isNotEmpty() && !isBusy) {
                    inputText = ""
                    onSendMessage(trimmed)
                }
            },
            modifier = Modifier
                .widthIn(max = 760.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun InlineVoiceStatusBar(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    actionLabel: String,
    actionContentDescription: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "voice_bar_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RoyalSapphire.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, GoldImperial.copy(alpha = 0.65f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GoldImperial,
                modifier = Modifier
                    .size(18.dp)
                    .alpha(pulseAlpha),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = GoldChampagne,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = RoyalNavyDeep.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, GoldImperial.copy(alpha = 0.65f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onActionClick),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = actionContentDescription,
                        tint = GoldChampagne,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldChampagne,
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeDashboardContent(
    copy: AppCopy,
    displayName: String,
    onPromptClick: (String) -> Unit,
    onOpenVoiceTab: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = RoyalBlueSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, RoyalBrushes.goldBorderGradient),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RoyalEmblemBadge(size = 52.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${copy.chatGreetingPrefix} $displayName",
                                style = MaterialTheme.typography.headlineSmall,
                                color = GoldChampagne,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = copy.chatWelcomeSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverMist,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RoyalSapphire.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, GoldImperial.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenVoiceTab)
                            .testTag("dashboard_voice_shortcut"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(RoyalBrushes.goldShimmerGradient),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = GoldInk,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = copy.voiceTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GoldChampagne,
                                )
                                Text(
                                    text = copy.voiceSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SilverMist,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = GoldImperial,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        items(copy.quickPrompts.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEachIndexed { idx, prompt ->
                    QuickPromptCard(
                        item = prompt,
                        onClick = { onPromptClick(prompt.prompt) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_prompt_${prompt.title.hashCode()}_$idx"),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun QuickPromptCard(
    item: QuickPromptItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = RoyalBlueCard.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, SubtleRoyalBorder),
        modifier = modifier
            .heightIn(min = 114.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = GoldImperial,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = IvoryWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverMist,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    copy: AppCopy,
    selectedLanguage: AppLanguage,
    isSpeaking: Boolean,
    showRegenerate: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onRegenerate: () -> Unit,
    onSpeak: () -> Unit,
    onStopSpeaking: () -> Unit,
) {
    val isUser = message.role == "user"
    val formattedTime = remember(message.createdAt, selectedLanguage) {
        formatMessageTimestamp(
            timestampMillis = message.createdAt?.toDate()?.time,
            language = selectedLanguage,
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!isUser) {
            RoyalEmblemBadge(
                size = 30.dp,
                modifier = Modifier.padding(top = 2.dp, end = 8.dp),
            )
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = if (isUser) 20.dp else 6.dp,
                topEnd = if (isUser) 6.dp else 20.dp,
                bottomStart = 20.dp,
                bottomEnd = 20.dp,
            ),
            color = if (isUser) RoyalSapphire else RoyalBlueCard.copy(alpha = 0.94f),
            border = BorderStroke(
                width = 1.dp,
                color = if (isUser) GoldImperial.copy(alpha = 0.5f) else SubtleRoyalBorder,
            ),
            modifier = Modifier.widthIn(max = 540.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                if (message.source == "voice") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = GoldChampagne,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = copy.navVoice,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldChampagne,
                        )
                    }
                }

                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = IvoryWhite,
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (!isUser) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SmallMessageActionChip(
                            icon = Icons.Rounded.ContentCopy,
                            label = copy.copyAction,
                            contentDescription = stringResource(id = R.string.cd_copy_message),
                            onClick = onCopy,
                        )
                        SmallMessageActionChip(
                            icon = Icons.Rounded.Share,
                            label = copy.shareAction,
                            contentDescription = stringResource(id = R.string.cd_share_message),
                            onClick = onShare,
                            testTagId = "share_message_chip",
                        )
                        SmallMessageActionChip(
                            icon = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            label = if (isSpeaking) copy.stopSpeakingAction else copy.speakAction,
                            contentDescription = stringResource(
                                id = if (isSpeaking) R.string.cd_stop_speaking else R.string.cd_speak_message,
                            ),
                            highlighted = isSpeaking,
                            onClick = if (isSpeaking) onStopSpeaking else onSpeak,
                        )
                        if (showRegenerate) {
                            SmallMessageActionChip(
                                icon = Icons.Rounded.Refresh,
                                label = copy.regenerateAction,
                                contentDescription = stringResource(id = R.string.cd_regenerate_message),
                                onClick = onRegenerate,
                                testTagId = "regenerate_message_chip",
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMist.copy(alpha = 0.72f),
                        modifier = Modifier.testTag("message_timestamp"),
                    )
                } else {
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldChampagne.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("message_timestamp"),
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallMessageActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    highlighted: Boolean = false,
    testTagId: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (highlighted) GoldImperial.copy(alpha = 0.22f) else RoyalNavyDeep.copy(alpha = 0.75f),
        border = BorderStroke(
            width = 0.8.dp,
            color = if (highlighted) GoldImperial else GoldBurnished.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .then(if (testTagId != null) Modifier.testTag(testTagId) else Modifier),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = GoldChampagne,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = GoldChampagne,
            )
        }
    }
}

@Composable
private fun ThinkingBubble(label: String) {
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val dot1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, delayMillis = 0, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dot1",
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, delayMillis = 160, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dot2",
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, delayMillis = 320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dot3",
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        RoyalEmblemBadge(size = 30.dp, modifier = Modifier.padding(end = 8.dp))
        Surface(
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            color = RoyalBlueCard.copy(alpha = 0.9f),
            border = BorderStroke(1.dp, GoldImperial.copy(alpha = 0.45f)),
            modifier = Modifier.testTag("ai_thinking_indicator"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(15.dp),
                    color = GoldImperial,
                    strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(3.dp))
                listOf(dot1, dot2, dot3).forEach { alpha ->
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(alpha)
                            .clip(CircleShape)
                            .background(GoldImperial),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldChampagne,
                )
            }
        }
    }
}

@Composable
private fun StreamingAssistantBubble(text: String) {
    val cursorTransition = rememberInfiniteTransition(label = "stream_cursor")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "cursor_alpha",
    )

    Row(verticalAlignment = Alignment.Top) {
        RoyalEmblemBadge(size = 30.dp, modifier = Modifier.padding(top = 2.dp, end = 8.dp))
        Surface(
            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            color = RoyalBlueCard.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, GoldImperial.copy(alpha = 0.55f)),
            modifier = Modifier
                .widthIn(max = 540.dp)
                .testTag("ai_streaming_bubble"),
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = IvoryWhite,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(cursorAlpha)
                        .clip(CircleShape)
                        .background(GoldImperial),
                )
            }
        }
    }
}

@Composable
private fun ChatComposerBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isBusy: Boolean,
    isListening: Boolean,
    onVoiceClick: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = RoyalBlueSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, RoyalBrushes.goldBorderGradient),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            IconButton(
                onClick = onVoiceClick,
                enabled = !isBusy || isListening,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isListening) RoyalBrushes.goldShimmerGradient
                        else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
                    )
                    .testTag("composer_voice_button"),
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = stringResource(
                        id = if (isListening) R.string.cd_stop_listening else R.string.cd_voice_input,
                    ),
                    tint = if (isListening) GoldInk else GoldChampagne,
                )
            }

            OutlinedTextField(
                value = value,
                onValueChange = { if (it.length <= 4000) onValueChange(it) },
                placeholder = {
                    Text(
                        text = placeholder,
                        color = SilverMist.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = IvoryWhite,
                    unfocusedTextColor = IvoryWhite,
                    cursorColor = GoldImperial,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input"),
            )

            val canSend = value.isNotBlank() && !isBusy
            Box(
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        brush = if (canSend) RoyalBrushes.goldShimmerGradient
                        else Brush.linearGradient(listOf(RoyalBlueCard, RoyalBlueCard)),
                    )
                    .border(
                        width = 1.dp,
                        color = if (canSend) GoldChampagne else SubtleRoyalBorder,
                        shape = CircleShape,
                    )
                    .clickable(enabled = canSend, onClick = onSend)
                    .testTag("chat_send_button"),
                contentAlignment = Alignment.Center,
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = GoldImperial,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(id = R.string.cd_send_message),
                        tint = if (canSend) GoldInk else SilverMist.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
