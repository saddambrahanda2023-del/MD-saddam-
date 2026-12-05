package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppCopy
import com.example.core.AppFontSize
import com.example.core.AppThemeMode
import com.example.core.AppUserPreferences
import com.example.core.RoyalThemePreset
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.GoldImperial
import com.example.ui.theme.GoldInk
import com.example.ui.theme.LocalRoyalPalette
import com.example.ui.theme.RegalBronzeGold
import com.example.ui.theme.RegalObsidianBg
import com.example.ui.theme.RoyalNavyDeep
import com.example.ui.theme.RoyalObsidianBlack
import com.example.ui.theme.SapphireBrightBg
import com.example.ui.theme.SapphireGlowAccent

@Composable
internal fun SettingsCardContainer(
    modifier: Modifier = Modifier,
    highlightBorder: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalRoyalPalette.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surface.copy(alpha = if (palette.isDark) 0.94f else 0.98f),
        border = BorderStroke(
            width = 1.dp,
            color = if (highlightBorder) palette.goldAccent.copy(alpha = 0.65f) else palette.borderSubtle,
        ),
        shadowElevation = if (palette.isDark) 0.dp else 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content,
        )
    }
}

@Composable
internal fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRoyalPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.goldAccent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.goldAccent,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.goldHighlight,
        )
    }
}

@Composable
internal fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTagId: String,
    trailingBadge: String? = null,
    contentDescription: String? = null,
) {
    val palette = LocalRoyalPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp)
            .testTag(testTagId),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(palette.card),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = palette.goldAccent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!trailingBadge.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.goldAccent.copy(alpha = 0.16f),
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.goldAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
internal fun AppearanceSettingsCard(
    copy: AppCopy,
    preferences: AppUserPreferences,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectRoyalPreset: (RoyalThemePreset) -> Unit,
    onSelectFontSize: (AppFontSize) -> Unit,
) {
    val palette = LocalRoyalPalette.current
    SettingsCardContainer(modifier = Modifier.testTag("settings_appearance_card")) {
        SettingsSectionHeader(
            icon = Icons.Rounded.Palette,
            title = copy.appearanceSection,
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Display Mode (Dark / Light)
        Text(
            text = copy.themeModeLabel,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ThemeModeOptionTile(
                label = copy.darkModeLabel,
                icon = Icons.Rounded.DarkMode,
                selected = preferences.themeMode == AppThemeMode.DARK,
                onClick = { onSelectThemeMode(AppThemeMode.DARK) },
                testTagId = "settings_theme_dark",
                modifier = Modifier.weight(1f),
            )
            ThemeModeOptionTile(
                label = copy.lightModeLabel,
                icon = Icons.Rounded.LightMode,
                selected = preferences.themeMode == AppThemeMode.LIGHT,
                onClick = { onSelectThemeMode(AppThemeMode.LIGHT) },
                testTagId = "settings_theme_light",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Royal Blue & Gold Theme Customization Presets
        Text(
            text = copy.royalThemeLabel,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RoyalThemePreset.entries.forEach { preset ->
                val selected = preferences.royalPreset == preset
                val presetLabel = when (preset) {
                    RoyalThemePreset.IMPERIAL_GOLD -> copy.presetImperialGold
                    RoyalThemePreset.SAPPHIRE_CROWN -> copy.presetSapphireCrown
                    RoyalThemePreset.REGAL_BRONZE -> copy.presetRegalBronze
                    RoyalThemePreset.ROYAL_BLACK_GOLD -> copy.presetRoyalBlackGold
                }
                val (swatchBlue, swatchGold) = when (preset) {
                    RoyalThemePreset.IMPERIAL_GOLD -> RoyalNavyDeep to GoldImperial
                    RoyalThemePreset.SAPPHIRE_CROWN -> SapphireBrightBg to SapphireGlowAccent
                    RoyalThemePreset.REGAL_BRONZE -> RegalObsidianBg to RegalBronzeGold
                    RoyalThemePreset.ROYAL_BLACK_GOLD -> RoyalObsidianBlack to GoldImperial
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) palette.selectedCard else palette.card.copy(alpha = 0.72f),
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) palette.goldAccent else palette.borderSubtle,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectRoyalPreset(preset) }
                        .testTag("settings_preset_${preset.id}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(swatchBlue)
                                .border(1.5.dp, swatchGold, CircleShape),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(swatchGold),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = presetLabel,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) palette.goldHighlight else palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = palette.goldAccent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Font Size Settings
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.FormatSize,
                contentDescription = null,
                tint = palette.goldAccent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = copy.fontSizeLabel,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppFontSize.entries.forEach { size ->
                val selected = preferences.fontSize == size
                val label = when (size) {
                    AppFontSize.SMALL -> copy.fontSmallLabel
                    AppFontSize.NORMAL -> copy.fontNormalLabel
                    AppFontSize.LARGE -> copy.fontLargeLabel
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) palette.selectedCard else palette.card.copy(alpha = 0.72f),
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) palette.goldAccent else palette.borderSubtle,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectFontSize(size) }
                        .testTag("settings_font_${size.id}"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) palette.goldHighlight else palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.card.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, palette.borderSubtle.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = copy.fontPreviewSample,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun ThemeModeOptionTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTagId: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRoyalPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) palette.selectedCard else palette.card.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) palette.goldAccent else palette.borderSubtle,
        ),
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTagId),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) palette.goldAccent else palette.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) palette.goldHighlight else palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun NotificationSettingsCard(
    copy: AppCopy,
    preferences: AppUserPreferences,
    permissionDenied: Boolean,
    onToggleMaster: (Boolean) -> Unit,
    onToggleAiAlerts: (Boolean) -> Unit,
    onToggleDailyTips: (Boolean) -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    val palette = LocalRoyalPalette.current
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = if (palette.isDark) GoldInk else Color.White,
        checkedTrackColor = palette.goldAccent,
        uncheckedThumbColor = palette.textSecondary,
        uncheckedTrackColor = palette.card,
        uncheckedBorderColor = palette.borderSubtle,
    )

    SettingsCardContainer(modifier = Modifier.testTag("settings_notifications_card")) {
        SettingsSectionHeader(
            icon = Icons.Rounded.NotificationsActive,
            title = copy.notificationsSection,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = copy.notificationsMasterTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = copy.notificationsMasterSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = preferences.notificationsEnabled,
                onCheckedChange = onToggleMaster,
                colors = switchColors,
                modifier = Modifier.testTag("settings_notifications_switch"),
            )
        }

        AnimatedVisibility(
            visible = permissionDenied,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.card.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = copy.notificationsDeniedNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onOpenSystemSettings,
                        colors = ButtonDefaults.textButtonColors(contentColor = palette.goldAccent),
                        modifier = Modifier.testTag("settings_notifications_open_system"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = copy.notificationsOpenSettings,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = preferences.notificationsEnabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = copy.notificationsAiAlertsTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = copy.notificationsAiAlertsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    Switch(
                        checked = preferences.aiReplyAlerts,
                        onCheckedChange = onToggleAiAlerts,
                        colors = switchColors,
                        modifier = Modifier.testTag("settings_notif_ai_alerts"),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = copy.notificationsDailyTipsTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = copy.notificationsDailyTipsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    Switch(
                        checked = preferences.dailyTipReminders,
                        onCheckedChange = onToggleDailyTips,
                        colors = switchColors,
                        modifier = Modifier.testTag("settings_notif_daily_tips"),
                    )
                }
            }
        }
    }
}
