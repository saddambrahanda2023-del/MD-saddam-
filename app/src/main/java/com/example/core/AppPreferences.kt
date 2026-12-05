package com.example.core

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val APP_PREFS_NAME = "saddam_ai_appearance_prefs"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_ROYAL_PRESET = "royal_preset"
private const val KEY_FONT_SIZE = "font_size"
private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
private const val KEY_AI_REPLY_ALERTS = "ai_reply_alerts"
private const val KEY_DAILY_TIPS = "daily_tips"
private const val KEY_LANGUAGE_CODE = "preferred_language_code"
private const val KEY_BACKGROUND_VOICE = "background_voice_enabled"
private const val KEY_WAKE_WORD = "wake_word_enabled"

enum class AppThemeMode(val id: String) {
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromId(raw: String?): AppThemeMode =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: DARK
    }
}

enum class RoyalThemePreset(val id: String) {
    IMPERIAL_GOLD("imperial_gold"),
    SAPPHIRE_CROWN("sapphire_crown"),
    REGAL_BRONZE("regal_bronze"),
    ROYAL_BLACK_GOLD("royal_black_gold");

    companion object {
        fun fromId(raw: String?): RoyalThemePreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: IMPERIAL_GOLD
    }
}

enum class AppFontSize(val id: String, val scale: Float) {
    SMALL("small", 0.90f),
    NORMAL("normal", 1.00f),
    LARGE("large", 1.15f);

    companion object {
        fun fromId(raw: String?): AppFontSize =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

data class AppUserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val royalPreset: RoyalThemePreset = RoyalThemePreset.IMPERIAL_GOLD,
    val fontSize: AppFontSize = AppFontSize.NORMAL,
    val notificationsEnabled: Boolean = false,
    val aiReplyAlerts: Boolean = true,
    val dailyTipReminders: Boolean = false,
    val preferredLanguageCode: String = AppLanguage.ENGLISH.code,
    val backgroundVoiceEnabled: Boolean = false,
    val wakeWordEnabled: Boolean = false,
)

interface AppPreferencesStore {
    fun load(): AppUserPreferences
    fun save(prefs: AppUserPreferences)
}

class InMemoryAppPreferencesStore(
    initial: AppUserPreferences = AppUserPreferences(),
) : AppPreferencesStore {
    private var stored: AppUserPreferences = initial
    override fun load(): AppUserPreferences = stored
    override fun save(prefs: AppUserPreferences) {
        stored = prefs
    }
}

class SharedPrefsAppPreferencesStore(
    context: Context,
) : AppPreferencesStore {
    private val prefs = context.applicationContext.getSharedPreferences(APP_PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): AppUserPreferences = AppUserPreferences(
        themeMode = AppThemeMode.fromId(prefs.getString(KEY_THEME_MODE, AppThemeMode.DARK.id)),
        royalPreset = RoyalThemePreset.fromId(prefs.getString(KEY_ROYAL_PRESET, RoyalThemePreset.IMPERIAL_GOLD.id)),
        fontSize = AppFontSize.fromId(prefs.getString(KEY_FONT_SIZE, AppFontSize.NORMAL.id)),
        notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, false),
        aiReplyAlerts = prefs.getBoolean(KEY_AI_REPLY_ALERTS, true),
        dailyTipReminders = prefs.getBoolean(KEY_DAILY_TIPS, false),
        preferredLanguageCode = AppLanguage.fromCode(
            prefs.getString(KEY_LANGUAGE_CODE, AppLanguage.ENGLISH.code),
        ).code,
        backgroundVoiceEnabled = prefs.getBoolean(KEY_BACKGROUND_VOICE, false),
        wakeWordEnabled = prefs.getBoolean(KEY_WAKE_WORD, false),
    )

    override fun save(prefs: AppUserPreferences) {
        this.prefs.edit()
            .putString(KEY_THEME_MODE, prefs.themeMode.id)
            .putString(KEY_ROYAL_PRESET, prefs.royalPreset.id)
            .putString(KEY_FONT_SIZE, prefs.fontSize.id)
            .putBoolean(KEY_NOTIFICATIONS_ENABLED, prefs.notificationsEnabled)
            .putBoolean(KEY_AI_REPLY_ALERTS, prefs.aiReplyAlerts)
            .putBoolean(KEY_DAILY_TIPS, prefs.dailyTipReminders)
            .putString(KEY_LANGUAGE_CODE, prefs.preferredLanguageCode)
            .putBoolean(KEY_BACKGROUND_VOICE, prefs.backgroundVoiceEnabled)
            .putBoolean(KEY_WAKE_WORD, prefs.wakeWordEnabled)
            .apply()
    }
}

/**
 * Reactive controller for app-wide appearance, language, voice session, and notification preferences.
 * Persists immediately via [AppPreferencesStore] so preferences survive app restarts.
 */
class AppPreferencesController(
    private val store: AppPreferencesStore,
) {
    private val _preferences = MutableStateFlow(store.load())
    val preferences: StateFlow<AppUserPreferences> = _preferences.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) = update { copy(themeMode = mode) }

    fun setRoyalPreset(preset: RoyalThemePreset) = update { copy(royalPreset = preset) }

    fun setFontSize(size: AppFontSize) = update { copy(fontSize = size) }

    fun setNotificationsEnabled(enabled: Boolean) = update { copy(notificationsEnabled = enabled) }

    fun setAiReplyAlerts(enabled: Boolean) = update { copy(aiReplyAlerts = enabled) }

    fun setDailyTipReminders(enabled: Boolean) = update { copy(dailyTipReminders = enabled) }

    fun setPreferredLanguage(language: AppLanguage) = update { copy(preferredLanguageCode = language.code) }

    fun setBackgroundVoiceEnabled(enabled: Boolean) = update { copy(backgroundVoiceEnabled = enabled) }

    fun setWakeWordEnabled(enabled: Boolean) = update { copy(wakeWordEnabled = enabled) }

    private inline fun update(transform: AppUserPreferences.() -> AppUserPreferences) {
        val next = _preferences.value.transform()
        if (next != _preferences.value) {
            _preferences.value = next
            store.save(next)
        }
    }
}
