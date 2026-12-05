package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.core.AppCopy
import com.example.core.AppFontSize
import com.example.core.AppLanguage
import com.example.core.AppThemeMode
import com.example.core.AppUserPreferences
import com.example.core.RoyalThemePreset
import com.example.data.UserProfile
import com.example.ui.components.RoyalGoldButton
import com.example.ui.theme.GoldInk
import com.example.ui.theme.LocalRoyalPalette
import com.example.ui.theme.RoyalBrushes

private enum class SettingsDialogState {
    NONE,
    PRIVACY_POLICY,
    TERMS,
    HELP_CENTER,
    ABOUT,
    SIGN_OUT_CONFIRM,
}

@Composable
fun SettingsScreen(
    copy: AppCopy,
    profile: UserProfile?,
    fallbackName: String,
    userEmail: String?,
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveDisplayName: (String) -> Unit,
    onToggleVoiceAutoSpeak: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    appPreferences: AppUserPreferences = AppUserPreferences(),
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onSelectRoyalPreset: (RoyalThemePreset) -> Unit = {},
    onSelectFontSize: (AppFontSize) -> Unit = {},
    onNotificationsEnabledChange: (Boolean) -> Unit = {},
    onAiReplyAlertsChange: (Boolean) -> Unit = {},
    onDailyTipsChange: (Boolean) -> Unit = {},
    onShowNotice: (String) -> Unit = {},
    isSigningOut: Boolean = false,
    isGoogleSignIn: Boolean = true,
    isEmailPasswordUnverified: Boolean = false,
    onResendVerificationEmail: () -> Unit = {},
    onToggleBackgroundVoice: (Boolean) -> Unit = {},
    onToggleWakeWord: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = LocalRoyalPalette.current
    val resolvedName = profile?.displayName?.ifBlank { fallbackName } ?: fallbackName
    val autoSpeak = profile?.voiceAutoSpeak ?: true

    var nameDraft by remember { mutableStateOf(resolvedName) }
    var activeDialog by rememberSaveable { mutableStateOf(SettingsDialogState.NONE) }
    var notifPermissionDenied by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(resolvedName) {
        if (nameDraft.isBlank() || nameDraft == fallbackName) {
            nameDraft = resolvedName
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            notifPermissionDenied = false
            onNotificationsEnabledChange(true)
            onShowNotice(copy.notificationsEnabledNotice)
        } else {
            notifPermissionDenied = true
            onNotificationsEnabledChange(false)
            onShowNotice(copy.notificationsDeniedNotice)
        }
    }

    val micPermissionForBackgroundLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onToggleBackgroundVoice(true)
        } else {
            onToggleBackgroundVoice(false)
            onShowNotice(copy.micPermissionDeniedNotice)
        }
    }

    fun handleBackgroundVoiceToggle(enable: Boolean) {
        if (!enable) {
            onToggleBackgroundVoice(false)
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onToggleBackgroundVoice(true)
        } else {
            micPermissionForBackgroundLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun handleNotificationToggle(enable: Boolean) {
        if (!enable) {
            notifPermissionDenied = false
            onNotificationsEnabledChange(false)
            onShowNotice(copy.notificationsDisabledNotice)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                notifPermissionDenied = false
                onNotificationsEnabledChange(true)
                onShowNotice(copy.notificationsEnabledNotice)
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            notifPermissionDenied = false
            onNotificationsEnabledChange(true)
            onShowNotice(copy.notificationsEnabledNotice)
        }
    }

    fun openSystemNotificationSettings() {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                )
            }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.onFailure {
            onShowNotice(copy.notificationsDeniedNotice)
        }
    }

    fun launchContactSupport() {
        val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$SUPPORT_EMAIL")
            putExtra(Intent.EXTRA_SUBJECT, "SADDAM AI PRO Support (v${BuildConfig.VERSION_NAME})")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            if (mailIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mailIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (!launched) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Support Email", SUPPORT_EMAIL))
            onShowNotice(copy.contactSupportCopiedNotice)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .testTag("settings_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = copy.settingsTitle,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.goldHighlight,
            )

            // 1. Account & Profile Card
            SettingsCardContainer(highlightBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(RoyalBrushes.goldShimmerGradient),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = resolvedName.firstOrNull()?.uppercase() ?: "S",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldInk,
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = resolvedName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = palette.goldAccent,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            val accountBadgeLabel = when {
                                isGoogleSignIn -> copy.signedInWithGoogle
                                isEmailPasswordUnverified -> copy.emailNotVerifiedTitle
                                selectedLanguage == AppLanguage.HINDI -> "सत्यापित ईमेल खाता"
                                else -> "Verified Email Account"
                            }
                            Text(
                                text = accountBadgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.goldHighlight,
                            )
                        }
                    }
                }

                if (isEmailPasswordUnverified) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.card.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_email_unverified_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = copy.emailNotVerifiedSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onResendVerificationEmail,
                                modifier = Modifier.testTag("settings_resend_verification_button"),
                            ) {
                                Text(
                                    text = copy.resendVerificationAction,
                                    color = palette.goldAccent,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { if (it.length <= 80) nameDraft = it },
                    label = { Text(copy.displayNameLabel) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = palette.goldAccent,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.goldAccent,
                        unfocusedBorderColor = palette.borderSubtle,
                        focusedLabelColor = palette.goldHighlight,
                        unfocusedLabelColor = palette.textSecondary,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.goldAccent,
                        focusedContainerColor = palette.card.copy(alpha = 0.72f),
                        unfocusedContainerColor = palette.card.copy(alpha = 0.52f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_name_input"),
                )

                Spacer(modifier = Modifier.height(12.dp))

                RoyalGoldButton(
                    text = copy.saveProfileAction,
                    enabled = nameDraft.isNotBlank() && nameDraft.trim() != resolvedName,
                    onClick = { onSaveDisplayName(nameDraft.trim()) },
                    modifier = Modifier.testTag("settings_save_name_button"),
                )
            }

            // 2. App Appearance Card (Dark/Light Mode, Royal Theme Presets, Font Size)
            AppearanceSettingsCard(
                copy = copy,
                preferences = appPreferences,
                onSelectThemeMode = onSelectThemeMode,
                onSelectRoyalPreset = onSelectRoyalPreset,
                onSelectFontSize = onSelectFontSize,
            )

            // 3. Language Selection Card (Hindi & English)
            SettingsCardContainer {
                SettingsSectionHeader(
                    icon = Icons.Rounded.Language,
                    title = copy.languageSection,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = lang == selectedLanguage
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) palette.selectedCard else palette.card.copy(alpha = 0.72f),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) palette.goldAccent else palette.borderSubtle,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectLanguage(lang) }
                                .testTag("settings_lang_${lang.code}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = lang.nativeName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) palette.goldHighlight else palette.textPrimary,
                                    )
                                    Text(
                                        text = lang.englishName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = palette.goldAccent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Voice Assistant Preferences Card
            SettingsCardContainer {
                SettingsSectionHeader(
                    icon = Icons.Rounded.RecordVoiceOver,
                    title = copy.voiceSettingsSection,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = copy.autoSpeakTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = copy.autoSpeakSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = autoSpeak,
                        onCheckedChange = onToggleVoiceAutoSpeak,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = if (palette.isDark) GoldInk else Color.White,
                            checkedTrackColor = palette.goldAccent,
                            uncheckedThumbColor = palette.textSecondary,
                            uncheckedTrackColor = palette.card,
                            uncheckedBorderColor = palette.borderSubtle,
                        ),
                        modifier = Modifier.testTag("settings_autospeak_switch"),
                    )
                }

                HorizontalDivider(
                    color = palette.borderSubtle.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 10.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = copy.voiceBackgroundTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = copy.voiceBackgroundSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = appPreferences.backgroundVoiceEnabled,
                        onCheckedChange = ::handleBackgroundVoiceToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = if (palette.isDark) GoldInk else Color.White,
                            checkedTrackColor = palette.goldAccent,
                            uncheckedThumbColor = palette.textSecondary,
                            uncheckedTrackColor = palette.card,
                            uncheckedBorderColor = palette.borderSubtle,
                        ),
                        modifier = Modifier.testTag("settings_background_voice_switch"),
                    )
                }

                HorizontalDivider(
                    color = palette.borderSubtle.copy(alpha = 0.6f),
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
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = copy.voiceWakeWordSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = appPreferences.wakeWordEnabled,
                        onCheckedChange = onToggleWakeWord,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = if (palette.isDark) GoldInk else Color.White,
                            checkedTrackColor = palette.goldAccent,
                            uncheckedThumbColor = palette.textSecondary,
                            uncheckedTrackColor = palette.card,
                            uncheckedBorderColor = palette.borderSubtle,
                        ),
                        modifier = Modifier.testTag("settings_wake_word_switch"),
                    )
                }
            }

            // 5. Notification Preferences Card
            NotificationSettingsCard(
                copy = copy,
                preferences = appPreferences,
                permissionDenied = notifPermissionDenied,
                onToggleMaster = ::handleNotificationToggle,
                onToggleAiAlerts = onAiReplyAlertsChange,
                onToggleDailyTips = onDailyTipsChange,
                onOpenSystemSettings = ::openSystemNotificationSettings,
            )

            // 6. Privacy & Security Card
            SettingsCardContainer(modifier = Modifier.testTag("settings_privacy_card")) {
                SettingsSectionHeader(
                    icon = Icons.Rounded.Shield,
                    title = copy.privacySecuritySection,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.card.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = palette.goldAccent,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = copy.securityBadgeTitle,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.goldHighlight,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = copy.securityBadgeSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                SettingsActionRow(
                    icon = Icons.Rounded.VerifiedUser,
                    title = copy.privacyPolicyTitle,
                    subtitle = copy.privacyPolicySubtitle,
                    onClick = { activeDialog = SettingsDialogState.PRIVACY_POLICY },
                    testTagId = "settings_privacy_policy_row",
                    contentDescription = stringResource(id = R.string.cd_privacy_policy),
                )
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.6f))
                SettingsActionRow(
                    icon = Icons.Rounded.Description,
                    title = copy.termsTitle,
                    subtitle = copy.termsSubtitle,
                    onClick = { activeDialog = SettingsDialogState.TERMS },
                    testTagId = "settings_terms_row",
                    contentDescription = stringResource(id = R.string.cd_terms_conditions),
                )
            }

            // 7. Help & Support Card
            SettingsCardContainer(modifier = Modifier.testTag("settings_help_card")) {
                SettingsSectionHeader(
                    icon = Icons.Rounded.SupportAgent,
                    title = copy.helpSupportSection,
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingsActionRow(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    title = copy.helpCenterTitle,
                    subtitle = copy.helpCenterSubtitle,
                    onClick = { activeDialog = SettingsDialogState.HELP_CENTER },
                    testTagId = "settings_help_center_row",
                    contentDescription = stringResource(id = R.string.cd_help_center),
                )
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.6f))
                SettingsActionRow(
                    icon = Icons.Rounded.Email,
                    title = copy.contactSupportTitle,
                    subtitle = copy.contactSupportSubtitle,
                    onClick = ::launchContactSupport,
                    testTagId = "settings_contact_support_row",
                    contentDescription = stringResource(id = R.string.cd_contact_support),
                )
                HorizontalDivider(color = palette.borderSubtle.copy(alpha = 0.6f))
                SettingsActionRow(
                    icon = Icons.Rounded.Info,
                    title = copy.aboutAppTitle,
                    subtitle = copy.aboutAppSubtitle,
                    trailingBadge = "v${BuildConfig.VERSION_NAME}",
                    onClick = { activeDialog = SettingsDialogState.ABOUT },
                    testTagId = "settings_about_row",
                    contentDescription = stringResource(id = R.string.cd_about_app),
                )
            }

            // 8. Secure Sign Out Button
            OutlinedButton(
                onClick = { activeDialog = SettingsDialogState.SIGN_OUT_CONFIRM },
                enabled = !isSigningOut,
                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.72f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button"),
            ) {
                if (isSigningOut) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = palette.danger,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = copy.signOutAction,
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    when (activeDialog) {
        SettingsDialogState.PRIVACY_POLICY -> {
            RoyalLegalDocumentDialog(
                title = copy.privacyPolicyTitle,
                sections = remember(selectedLanguage) { buildPrivacyPolicySections(selectedLanguage) },
                closeLabel = copy.closeAction,
                onDismiss = { activeDialog = SettingsDialogState.NONE },
                testTagId = "privacy_policy_dialog",
            )
        }

        SettingsDialogState.TERMS -> {
            RoyalLegalDocumentDialog(
                title = copy.termsTitle,
                sections = remember(selectedLanguage) { buildTermsSections(selectedLanguage) },
                closeLabel = copy.closeAction,
                onDismiss = { activeDialog = SettingsDialogState.NONE },
                testTagId = "terms_dialog",
            )
        }

        SettingsDialogState.HELP_CENTER -> {
            HelpCenterFaqDialog(
                title = copy.helpCenterTitle,
                faqHeading = copy.faqSectionHeading,
                faqs = remember(selectedLanguage) { buildSettingsFaqs(selectedLanguage) },
                contactLabel = copy.contactSupportTitle,
                closeLabel = copy.closeAction,
                onContactSupport = ::launchContactSupport,
                onDismiss = { activeDialog = SettingsDialogState.NONE },
            )
        }

        SettingsDialogState.ABOUT -> {
            AboutAppDialog(
                copy = copy,
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE,
                onDismiss = { activeDialog = SettingsDialogState.NONE },
            )
        }

        SettingsDialogState.SIGN_OUT_CONFIRM -> {
            SignOutConfirmDialog(
                copy = copy,
                onConfirm = {
                    activeDialog = SettingsDialogState.NONE
                    onSignOut()
                },
                onDismiss = { activeDialog = SettingsDialogState.NONE },
            )
        }

        SettingsDialogState.NONE -> Unit
    }
}
