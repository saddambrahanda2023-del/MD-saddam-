package com.example

import com.example.auth.mapEmailAuthError
import com.example.auth.mapEmailAuthErrorCode
import com.example.auth.validateEmail
import com.example.auth.validatePassword
import com.example.core.AppLanguage
import com.example.core.AppPreferencesController
import com.example.core.AppStrings
import com.example.core.AppThemeMode
import com.example.core.InMemoryAppPreferencesStore
import com.example.core.RoyalThemePreset
import com.example.voice.extractWakeWordCommand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM verification suite for Tasks 7-15 features:
 * - Bilingual "Hey Saddam" / "हे सद्दाम" wake-phrase command extraction
 * - Email/Password validation and friendly bilingual error mapping
 * - Royal Black & Gold theme preset + background voice / wake-word preference persistence
 * - Bilingual AppStrings coverage for Share, Regenerate, Rename, Voice Foreground & Auth flows
 */
class MasterSuiteUnitTest {

    @Test
    fun wakeWordDisabledPassesThroughOriginalTranscript() {
        assertEquals(
            "Explain quantum computing simply",
            extractWakeWordCommand("  Explain quantum computing simply  ", wakeWordEnabled = false),
        )
        assertNull(extractWakeWordCommand("   ", wakeWordEnabled = false))
    }

    @Test
    fun wakeWordEnabledExtractsEnglishAndHindiCommands() {
        assertEquals(
            "What is the weather today?",
            extractWakeWordCommand("Hey Saddam, What is the weather today?", wakeWordEnabled = true),
        )
        assertEquals(
            "write an email",
            extractWakeWordCommand("OK SADDAM: write an email", wakeWordEnabled = true),
        )
        assertEquals(
            "आज का मौसम कैसा है",
            extractWakeWordCommand("हे सद्दाम, आज का मौसम कैसा है", wakeWordEnabled = true),
        )
        assertEquals(
            "Hello",
            extractWakeWordCommand("Hey Saddam", wakeWordEnabled = true),
        )
        assertNull(
            extractWakeWordCommand("Random background chatter without wake phrase", wakeWordEnabled = true),
        )
    }

    @Test
    fun emailAndPasswordValidationEnforcesRulesInBothLanguages() {
        assertNull(validateEmail("royal.member@example.com", AppLanguage.ENGLISH))
        assertNotNull(validateEmail("not-an-email", AppLanguage.ENGLISH))
        assertNotNull(validateEmail("", AppLanguage.HINDI))
        assertTrue(validateEmail("bad@", AppLanguage.HINDI)!!.contains("ईमेल"))

        assertNull(validatePassword("Royal#2026", AppLanguage.ENGLISH))
        assertNotNull(validatePassword("12345", AppLanguage.ENGLISH))
        assertTrue(validatePassword("123", AppLanguage.HINDI)!!.contains("6"))
    }

    @Test
    fun emailAuthErrorMappingHandlesNetworkAndGenericErrorsCleanly() {
        val enMessage = mapEmailAuthErrorCode(null, isNetworkError = true, language = AppLanguage.ENGLISH)
        val hiMessage = mapEmailAuthErrorCode(null, isNetworkError = true, language = AppLanguage.HINDI)
        assertTrue(enMessage.contains("Network", ignoreCase = true))
        assertTrue(hiMessage.contains("नेटवर्क"))

        val weakEn = mapEmailAuthErrorCode("ERROR_WEAK_PASSWORD", isNetworkError = false, language = AppLanguage.ENGLISH)
        assertTrue(weakEn.contains("weak", ignoreCase = true))

        val collisionHi = mapEmailAuthErrorCode("ERROR_EMAIL_ALREADY_IN_USE", isNetworkError = false, language = AppLanguage.HINDI)
        assertTrue(collisionHi.contains("खाता"))

        val genericEn = mapEmailAuthError(IllegalStateException("internal_secret_trace"), AppLanguage.ENGLISH)
        assertFalse(genericEn.contains("internal_secret_trace"))
    }

    @Test
    fun royalBlackGoldPresetAndVoiceSessionPrefsPersistAcrossRestart() {
        val store = InMemoryAppPreferencesStore()
        val controller = AppPreferencesController(store)

        // Default preserves Royal Blue & Gold and keeps background voice OFF by default
        assertEquals(RoyalThemePreset.IMPERIAL_GOLD, controller.preferences.value.royalPreset)
        assertFalse(controller.preferences.value.backgroundVoiceEnabled)
        assertFalse(controller.preferences.value.wakeWordEnabled)

        controller.setThemeMode(AppThemeMode.DARK)
        controller.setRoyalPreset(RoyalThemePreset.ROYAL_BLACK_GOLD)
        controller.setBackgroundVoiceEnabled(true)
        controller.setWakeWordEnabled(true)

        // Simulate app restart with fresh controller reading the same persisted store
        val restored = AppPreferencesController(store).preferences.value
        assertEquals(RoyalThemePreset.ROYAL_BLACK_GOLD, restored.royalPreset)
        assertTrue(restored.backgroundVoiceEnabled)
        assertTrue(restored.wakeWordEnabled)
    }

    @Test
    fun bilingualCopyCoversAllMasterPromptFeatures() {
        val en = AppStrings.forLanguage(AppLanguage.ENGLISH)
        val hi = AppStrings.forLanguage(AppLanguage.HINDI)

        assertTrue(en.shareAction.isNotBlank() && hi.shareAction.isNotBlank())
        assertTrue(en.regenerateAction.isNotBlank() && hi.regenerateAction.isNotBlank())
        assertTrue(en.renameChatDialogTitle.isNotBlank() && hi.renameChatDialogTitle.isNotBlank())
        assertTrue(en.voiceInterruptRestartAction.isNotBlank() && hi.voiceInterruptRestartAction.isNotBlank())
        assertTrue(en.voiceBackgroundActiveBanner.isNotBlank() && hi.voiceBackgroundActiveBanner.isNotBlank())
        assertTrue(en.presetRoyalBlackGold.isNotBlank() && hi.presetRoyalBlackGold.isNotBlank())
        assertTrue(en.forgotPasswordAction.isNotBlank() && hi.forgotPasswordAction.isNotBlank())
        assertTrue(en.signInWithEmailAction.isNotBlank() && hi.signInWithEmailAction.isNotBlank())
    }
}
