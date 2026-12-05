package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.core.AppCopy
import com.example.core.AppLanguage
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.RoyalErrorBanner
import com.example.ui.theme.GoldBurnished
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.GoldImperial
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.RoyalBlueCard
import com.example.ui.theme.RoyalBlueSurface
import com.example.ui.theme.RoyalBrushes
import com.example.ui.theme.RoyalIndigoGlow
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SubtleRoyalBorder
import com.example.viewmodel.AiStreamState
import com.example.voice.VoiceControllerState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceAssistantScreen(
    copy: AppCopy,
    selectedLanguage: AppLanguage,
    voiceState: VoiceControllerState,
    aiStreamState: AiStreamState,
    lastTranscript: String,
    lastReply: String,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSendVoicePrompt: (String) -> Unit,
    onSpeakReply: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onContinueInChat: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onVolumeChange: (Float) -> Unit = {},
    onToggleMute: () -> Unit = {},
    onRetryAi: () -> Unit = {},
    backgroundVoiceEnabled: Boolean = false,
    wakeWordEnabled: Boolean = false,
    isForegroundServiceRunning: Boolean = false,
    onToggleBackgroundVoice: (Boolean) -> Unit = {},
    onToggleWakeWord: (Boolean) -> Unit = {},
    onInterruptAndRestart: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionDeniedOnce by rememberSaveable { mutableStateOf(false) }
    var typedQuestion by rememberSaveable { mutableStateOf("") }

    // Refresh permission state when returning from Android Settings and respect explicit opt-in for foreground sessions.
    DisposableEffect(lifecycleOwner, backgroundVoiceEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                hasAudioPermission = grantedNow
                if (grantedNow) {
                    permissionDeniedOnce = false
                }
            } else if (event == Lifecycle.Event.ON_STOP && !backgroundVoiceEnabled) {
                onStopListening()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (!backgroundVoiceEnabled) {
                onStopListening()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            permissionDeniedOnce = false
            onStartListening()
        } else {
            permissionDeniedOnce = true
        }
    }

    val isProcessing = aiStreamState is AiStreamState.Thinking || aiStreamState is AiStreamState.Streaming
    val activeStatusLabel = when {
        voiceState.listening -> copy.voiceListening
        isProcessing -> copy.voiceThinking
        voiceState.speaking -> copy.voiceSpeaking
        else -> copy.voiceTapToSpeak
    }

    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb_anim")
    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "idle_pulse",
    )
    val rippleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "mic_ripple",
    )
    val dynamicScale by animateFloatAsState(
        targetValue = when {
            voiceState.listening -> 1.04f + (voiceState.soundLevel * 0.16f)
            voiceState.speaking -> 1.08f
            isProcessing -> 1.03f
            else -> idlePulse
        },
        animationSpec = tween(durationMillis = 180),
        label = "orb_scale",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("voice_assistant_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = copy.voiceTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = GoldChampagne,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = copy.voiceSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMist,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(12.dp))

            LanguageTogglePill(
                selectedLanguage = selectedLanguage,
                onSelectLanguage = onSelectLanguage,
            )

            // Active Foreground Voice Service Live Indicator Banner
            AnimatedVisibility(visible = isForegroundServiceRunning) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoyalBlueCard.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, GoldImperial),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .testTag("voice_foreground_active_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = GoldImperial,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = copy.voiceBackgroundActiveBanner,
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldChampagne,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { onToggleBackgroundVoice(false) },
                            modifier = Modifier.testTag("voice_foreground_disable_button"),
                        ) {
                            Text(
                                text = copy.voiceBackgroundDisableAction,
                                color = GoldImperial,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Animated Royal Voice Orb + Live Microphone Ripples
            Box(
                modifier = Modifier
                    .size(236.dp)
                    .clickable {
                        when {
                            isProcessing -> onInterruptAndRestart()
                            voiceState.listening -> onStopListening()
                            voiceState.speaking -> onInterruptAndRestart()
                            !hasAudioPermission -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            else -> onStartListening()
                        }
                    }
                    .testTag("voice_orb_button"),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(dynamicScale),
                ) {
                    val glowColor = when {
                        voiceState.listening -> GoldImperial
                        voiceState.speaking -> GoldChampagne
                        isProcessing -> RoyalIndigoGlow
                        else -> GoldBurnished
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowColor.copy(alpha = 0.36f),
                                Color.Transparent,
                            ),
                        ),
                        radius = size.minDimension * 0.5f,
                    )
                    if (voiceState.listening || voiceState.speaking) {
                        val rippleRadius = size.minDimension * (0.38f + 0.12f * rippleProgress)
                        drawCircle(
                            color = glowColor.copy(alpha = (1f - rippleProgress) * 0.6f),
                            radius = rippleRadius,
                            style = Stroke(width = 2.4.dp.toPx()),
                        )
                    }
                    drawCircle(
                        color = glowColor.copy(alpha = 0.55f),
                        radius = size.minDimension * 0.43f,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawCircle(
                        color = GoldChampagne.copy(alpha = 0.28f),
                        radius = size.minDimension * 0.48f,
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .clip(CircleShape)
                        .background(RoyalNavyDeep)
                        .border(
                            width = 2.5.dp,
                            brush = RoyalBrushes.goldShimmerGradient,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_voice_orb_1796291000935),
                        contentDescription = stringResource(id = R.string.cd_voice_orb),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(RoyalNavyDeep.copy(alpha = 0.74f))
                            .border(1.2.dp, GoldImperial, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                color = GoldImperial,
                                strokeWidth = 2.6.dp,
                            )
                        } else {
                            Icon(
                                imageVector = if (voiceState.listening || voiceState.speaking) {
                                    Icons.Rounded.Stop
                                } else {
                                    Icons.Rounded.Mic
                                },
                                contentDescription = stringResource(
                                    id = if (voiceState.listening) R.string.cd_stop_listening else R.string.cd_voice_input,
                                ),
                                tint = GoldChampagne,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Animated Listening / Processing / Speaking Waveform Visualizer
            VoiceWaveformVisualizer(
                listening = voiceState.listening,
                speaking = voiceState.speaking,
                processing = isProcessing,
                soundLevel = voiceState.soundLevel,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Listening / Processing / Speaking Status Pill
            Surface(
                shape = RoundedCornerShape(50),
                color = RoyalBlueCard.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, GoldImperial.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("voice_status_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = GoldImperial,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = activeStatusLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldChampagne,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Interrupt & Restart control whenever actively listening, generating, or speaking
            AnimatedVisibility(visible = voiceState.listening || isProcessing || voiceState.speaking) {
                OutlinedButton(
                    onClick = {
                        if (!hasAudioPermission) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            onInterruptAndRestart()
                        }
                    },
                    border = BorderStroke(1.dp, GoldImperial),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldChampagne),
                    modifier = Modifier
                        .padding(bottom = 10.dp)
                        .testTag("voice_interrupt_restart_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(id = R.string.cd_voice_restart),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = copy.voiceInterruptRestartAction)
                }
            }

            // Transparent Privacy Assurance
            if (hasAudioPermission) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = GoldChampagne.copy(alpha = 0.78f),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = copy.voicePrivacyNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMist.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Explicit Processing Banner while AI generates response
            AnimatedVisibility(visible = isProcessing) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoyalBlueSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, GoldImperial.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("voice_processing_indicator"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = GoldImperial,
                            strokeWidth = 2.2.dp,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = copy.voiceProcessingStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldChampagne,
                        )
                    }
                }
            }

            // Permission Rationale & Denial Recovery Card
            if (!hasAudioPermission) {
                VoicePermissionCard(
                    copy = copy,
                    permissionDenied = permissionDeniedOnce,
                    onGrantPermission = {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onOpenSettings = {
                        val settingsIntent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        context.startActivity(settingsIntent)
                    },
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            } else if (!voiceState.recognitionAvailable) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoyalBlueCard.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, SubtleRoyalBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                ) {
                    Text(
                        text = copy.voiceUnavailableHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverMist,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            val aiError = (aiStreamState as? AiStreamState.Error)?.message
            val displayedError = voiceState.errorMessage ?: aiError
            if (!displayedError.isNullOrBlank()) {
                RoyalErrorBanner(
                    message = displayedError,
                    retryLabel = if (aiError != null) copy.retryAction else null,
                    onRetry = if (aiError != null) onRetryAi else null,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }

            // Dedicated Voice Volume Control Card
            VoiceVolumeControlCard(
                copy = copy,
                volume = voiceState.volume,
                muted = voiceState.muted,
                onVolumeChange = onVolumeChange,
                onToggleMute = onToggleMute,
                modifier = Modifier.padding(bottom = 12.dp),
            )

            // Opt-in Background Foreground Service & Wake-Phrase Filter Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RoyalBlueCard.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, SubtleRoyalBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .testTag("voice_session_controls_card"),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy.voiceBackgroundTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = IvoryWhite,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = copy.voiceBackgroundSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverMist,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = backgroundVoiceEnabled,
                            onCheckedChange = { enable ->
                                if (enable && !hasAudioPermission) {
                                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    onToggleBackgroundVoice(enable)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = RoyalNavyDeep,
                                checkedTrackColor = GoldImperial,
                            ),
                            modifier = Modifier.testTag("voice_background_toggle"),
                        )
                    }

                    HorizontalDivider(
                        color = SubtleRoyalBorder,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = copy.voiceWakeWordTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = IvoryWhite,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = copy.voiceWakeWordSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverMist,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = wakeWordEnabled,
                            onCheckedChange = onToggleWakeWord,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = RoyalNavyDeep,
                                checkedTrackColor = GoldImperial,
                            ),
                            modifier = Modifier.testTag("voice_wake_word_toggle"),
                        )
                    }
                }
            }

            // Type Instead of Speaking Input Bar
            VoiceTypePromptBar(
                value = typedQuestion,
                onValueChange = { typedQuestion = it },
                placeholder = copy.voiceTypePlaceholder,
                isBusy = isProcessing,
                onSend = {
                    val trimmed = typedQuestion.trim()
                    if (trimmed.isNotEmpty() && !isProcessing) {
                        typedQuestion = ""
                        onStopListening()
                        onSendVoicePrompt(trimmed)
                    }
                },
                modifier = Modifier.padding(bottom = 16.dp),
            )

            // Live / Last Transcript + AI Spoken Response with dedicated Play & Stop buttons
            val liveTranscript = voiceState.partialTranscript.ifBlank { lastTranscript }
            if (liveTranscript.isNotBlank() || lastReply.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = RoyalBlueSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, RoyalBrushes.goldBorderGradient),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .testTag("voice_response_card"),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        if (liveTranscript.isNotBlank()) {
                            Text(
                                text = if (selectedLanguage == AppLanguage.HINDI) "आपने कहा:" else "You said:",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldImperial,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = liveTranscript,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = IvoryWhite,
                            )
                        }

                        if (lastReply.isNotBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "SADDAM AI PRO:",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldChampagne,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = lastReply,
                                style = MaterialTheme.typography.bodyLarge,
                                color = IvoryWhite,
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Dedicated Play and Stop buttons
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = { onSpeakReply(lastReply) },
                                    border = BorderStroke(1.dp, GoldImperial),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldChampagne),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("voice_play_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(id = R.string.cd_play_voice_response),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = copy.voicePlayAction, maxLines = 1)
                                }

                                OutlinedButton(
                                    onClick = onStopSpeaking,
                                    enabled = voiceState.speaking,
                                    border = BorderStroke(
                                        1.dp,
                                        if (voiceState.speaking) GoldImperial else SubtleRoyalBorder,
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = GoldChampagne,
                                        disabledContentColor = SilverMist.copy(alpha = 0.45f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("voice_stop_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = stringResource(id = R.string.cd_stop_speaking),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = copy.stopSpeakingAction, maxLines = 1)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = onContinueInChat,
                                border = BorderStroke(1.dp, SubtleRoyalBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = IvoryWhite),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_continue_chat_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                                    contentDescription = null,
                                    tint = GoldImperial,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = copy.voiceOpenInChat, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Quick Bilingual Voice Prompts
            Text(
                text = copy.voiceOrTryPrompt,
                style = MaterialTheme.typography.labelMedium,
                color = SilverMist,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
            )

            val voiceQuickPrompts = remember(selectedLanguage) {
                if (selectedLanguage == AppLanguage.HINDI) {
                    listOf(
                        "आज का प्रेरणादायक विचार सुनाइए",
                        "कृत्रिम बुद्धिमत्ता के 3 लाभ बताइए",
                        "अच्छी नींद के लिए 3 आसान उपाय बताइए",
                    )
                } else {
                    listOf(
                        "Give me a 2-sentence morning motivation",
                        "Summarize how voice AI works simply",
                        "Share 3 quick productivity tips for today",
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                voiceQuickPrompts.forEachIndexed { idx, promptText ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RoyalBlueCard.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, SubtleRoyalBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !isProcessing) {
                                onSendVoicePrompt(promptText)
                            }
                            .testTag("voice_quick_prompt_$idx"),
                    ) {
                        Text(
                            text = promptText,
                            style = MaterialTheme.typography.bodySmall,
                            color = GoldChampagne,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
