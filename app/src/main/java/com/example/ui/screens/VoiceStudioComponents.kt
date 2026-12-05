package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppCopy
import com.example.ui.components.RoyalGoldButton
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.GoldImperial
import com.example.ui.theme.GoldInk
import com.example.ui.theme.IvoryWhite
import com.example.ui.theme.RoyalBlueCard
import com.example.ui.theme.RoyalBlueSurface
import com.example.ui.theme.RoyalBrushes
import com.example.ui.theme.RoyalIndigoGlow
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SubtleRoyalBorder
import kotlin.math.roundToInt

/**
 * Animated Royal Gold audio waveform bars for Listening, Processing, and Speaking states.
 */
@Composable
internal fun VoiceWaveformVisualizer(
    listening: Boolean,
    speaking: Boolean,
    processing: Boolean,
    soundLevel: Float,
    modifier: Modifier = Modifier,
) {
    val active = listening || speaking || processing
    val transition = rememberInfiniteTransition(label = "voice_waveform")
    val barWeights = listOf(0.35f, 0.65f, 0.9f, 1.0f, 0.78f, 1.0f, 0.85f, 0.6f, 0.35f)
    val animatedHeights = barWeights.mapIndexed { index, weight ->
        val anim by transition.animateFloat(
            initialValue = 0.22f,
            targetValue = if (active) (0.55f + 0.45f * weight) else 0.28f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when {
                        listening -> 320 + (index * 35)
                        speaking -> 400 + (index * 45)
                        processing -> 620 + (index * 55)
                        else -> 1200
                    },
                    easing = FastOutSlowInEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "wave_bar_$index",
        )
        if (listening) {
            (0.22f + anim * (0.45f + soundLevel.coerceIn(0f, 1f) * 0.55f)).coerceIn(0.18f, 1f)
        } else if (active) {
            anim
        } else {
            0.2f * weight + 0.12f
        }
    }

    val barColor = when {
        listening -> GoldImperial
        speaking -> GoldChampagne
        processing -> RoyalIndigoGlow
        else -> SubtleRoyalBorder
    }

    Row(
        modifier = modifier
            .height(34.dp)
            .testTag("voice_waveform_visualizer"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        animatedHeights.forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((32.dp * fraction).coerceAtLeast(6.dp))
                    .clip(RoundedCornerShape(50))
                    .background(barColor),
            )
        }
    }
}

/**
 * Dedicated Voice Volume control card with Mute/Unmute toggle and Royal Gold Slider.
 */
@Composable
internal fun VoiceVolumeControlCard(
    copy: AppCopy,
    volume: Float,
    muted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectivePercent = if (muted) 0 else (volume.coerceIn(0f, 1f) * 100f).roundToInt()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = RoyalBlueSurface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, SubtleRoyalBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_volume_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("voice_mute_button"),
            ) {
                Icon(
                    imageVector = if (muted || effectivePercent == 0) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = stringResource(
                        id = if (muted || effectivePercent == 0) {
                            R.string.cd_unmute_volume
                        } else {
                            R.string.cd_mute_volume
                        },
                    ),
                    tint = if (muted || effectivePercent == 0) SilverMist else GoldImperial,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = copy.voiceVolumeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldChampagne,
                    )
                    Text(
                        text = if (muted || effectivePercent == 0) copy.voiceMutedLabel else "$effectivePercent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMist,
                    )
                }
                Slider(
                    value = if (muted) 0f else volume.coerceIn(0f, 1f),
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = GoldImperial,
                        activeTrackColor = GoldImperial,
                        inactiveTrackColor = RoyalBlueCard,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_volume_slider"),
                )
            }
        }
    }
}

/**
 * Type-instead-of-speaking composer inside Voice Studio that sends directly to the real AI backend.
 */
@Composable
internal fun VoiceTypePromptBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isBusy: Boolean,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = RoyalBlueSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, RoyalBrushes.goldBorderGradient),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = { if (it.length <= 2000) onValueChange(it) },
                placeholder = {
                    Text(
                        text = placeholder,
                        color = SilverMist.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                singleLine = true,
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
                    .testTag("voice_type_input"),
            )

            val canSend = value.isNotBlank() && !isBusy
            Box(
                modifier = Modifier
                    .padding(start = 6.dp)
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
                    .testTag("voice_type_send_button"),
                contentAlignment = Alignment.Center,
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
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

/**
 * Transparent microphone permission explanation and graceful denial recovery card.
 */
@Composable
internal fun VoicePermissionCard(
    copy: AppCopy,
    permissionDenied: Boolean,
    onGrantPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = RoyalBlueSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, GoldImperial.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_permission_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = GoldImperial,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = copy.voicePermissionTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldChampagne,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (permissionDenied) copy.voicePermissionDeniedBody else copy.voicePermissionBody,
                style = MaterialTheme.typography.bodySmall,
                color = SilverMist,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RoyalSapphire.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = GoldChampagne,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = copy.voicePrivacyNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldChampagne.copy(alpha = 0.9f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            RoyalGoldButton(
                text = copy.voiceGrantPermission,
                onClick = onGrantPermission,
                modifier = Modifier.testTag("grant_mic_permission_button"),
            )
            if (permissionDenied) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenSettings,
                    border = BorderStroke(1.dp, SubtleRoyalBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldChampagne),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_mic_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(id = R.string.cd_open_settings),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = copy.voiceOpenSettingsAction)
                }
            }
        }
    }
}
