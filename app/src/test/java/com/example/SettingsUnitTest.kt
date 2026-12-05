package com.example

import com.example.core.AppFontSize
import com.example.core.AppLanguage
import com.example.core.AppPreferencesController
import com.example.core.AppStrings
import com.example.core.AppThemeMode
import com.example.core.AppUserPreferences
import com.example.core.InMemoryAppPreferencesStore
import com.example.core.RoyalThemePreset
import com.example.ui.screens.SUPPORT_EMAIL
import com.example.ui.screens.buildPrivacyPolicySections
import com.example.ui.screens.buildSettingsFaqs
import com.example.ui.screens.buildTermsSections
import com.example.ui.theme.buildSaddamTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsUnitTest {

    @Test
    fun appearanceAndNotificationPreferencesPersistAcrossSimulatedAppRestart() {
        val backingStore = InMemoryAppPreferencesStore()
        val firstSession = AppPreferencesController(backingStore)

        // Default preserves classic Royal Dark Mode + Imperial Gold + Normal Font
        assertEquals(AppThemeMode.DARK, firstSession.preferences.value.themeMode)
        assertEquals(RoyalThemePreset.IMPERIAL_GOLD, firstSession.preferences.value.royalPreset)
        assertEquals(AppFontSize.NORMAL, firstSession.preferences.value.fontSize)
        assertFalse(firstSession.preferences.value.notificationsEnabled)
        assertEquals(AppLanguage.ENGLISH.code, firstSession.preferences.value.preferredLanguageCode)

        // User customizes every setting
        firstSession.setThemeMode(AppThemeMode.LIGHT)
        firstSession.setRoyalPreset(RoyalThemePreset.SAPPHIRE_CROWN)
        firstSession.setFontSize(AppFontSize.LARGE)
        firstSession.setNotificationsEnabled(true)
        firstSession.setAiReplyAlerts(false)
        firstSession.setDailyTipReminders(true)
        firstSession.setPreferredLanguage(AppLanguage.HINDI)

        // Simulate reopening the app with a fresh controller reading from the same store
        val restartedSession = AppPreferencesController(backingStore)
        val restored = restartedSession.preferences.value

        assertEquals(AppThemeMode.LIGHT, restored.themeMode)
        assertEquals(RoyalThemePreset.SAPPHIRE_CROWN, restored.royalPreset)
        assertEquals(AppFontSize.LARGE, restored.fontSize)
        assertTrue(restored.notificationsEnabled)
        assertFalse(restored.aiReplyAlerts)
        assertTrue(restored.dailyTipReminders)
        assertEquals(AppLanguage.HINDI.code, restored.preferredLanguageCode)
    }

    @Test
    fun themePresetAndFontSizeParsersHandleUnknownValuesSafely() {
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromId("unknown"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromId("LIGHT"))
        assertEquals(RoyalThemePreset.IMPERIAL_GOLD, RoyalThemePreset.fromId(null))
        assertEquals(RoyalThemePreset.REGAL_BRONZE, RoyalThemePreset.fromId("regal_bronze"))
        assertEquals(AppFontSize.NORMAL, AppFontSize.fromId("invalid"))
        assertEquals(AppFontSize.SMALL, AppFontSize.fromId("small"))
        assertEquals(AppFontSize.LARGE, AppFontSize.fromId("LARGE"))
    }

    @Test
    fun fontSizeSettingsScaleTypographyProportionally() {
        val smallType = buildSaddamTypography(isHindi = false, fontScale = AppFontSize.SMALL.scale)
        val normalType = buildSaddamTypography(isHindi = false, fontScale = AppFontSize.NORMAL.scale)
        val largeType = buildSaddamTypography(isHindi = false, fontScale = AppFontSize.LARGE.scale)

        assertTrue(smallType.bodyLarge.fontSize.value < normalType.bodyLarge.fontSize.value)
        assertTrue(normalType.bodyLarge.fontSize.value < largeType.bodyLarge.fontSize.value)
        assertTrue(smallType.headlineSmall.fontSize.value < largeType.headlineSmall.fontSize.value)
        assertTrue(smallType.titleMedium.fontSize.value < largeType.titleMedium.fontSize.value)
    }

    @Test
    fun hindiAndEnglishSettingsStringsAreDistinctAndComplete() {
        val en = AppStrings.forLanguage(AppLanguage.ENGLISH)
        val hi = AppStrings.forLanguage(AppLanguage.HINDI)

        assertNotEquals(en.appearanceSection, hi.appearanceSection)
        assertNotEquals(en.darkModeLabel, hi.darkModeLabel)
        assertNotEquals(en.lightModeLabel, hi.lightModeLabel)
        assertNotEquals(en.notificationsSection, hi.notificationsSection)
        assertNotEquals(en.privacyPolicyTitle, hi.privacyPolicyTitle)
        assertNotEquals(en.termsTitle, hi.termsTitle)
        assertNotEquals(en.helpCenterTitle, hi.helpCenterTitle)
        assertNotEquals(en.aboutAppTitle, hi.aboutAppTitle)
        assertNotEquals(en.logoutDialogTitle, hi.logoutDialogTitle)

        assertTrue(en.contactSupportSubtitle.contains(SUPPORT_EMAIL))
        assertTrue(hi.contactSupportSubtitle.contains(SUPPORT_EMAIL))
    }

    @Test
    fun privacyPolicyTermsAndFaqContentArePopulatedForBothLanguages() {
        listOf(AppLanguage.ENGLISH, AppLanguage.HINDI).forEach { language ->
            val privacySections = buildPrivacyPolicySections(language)
            val termsSections = buildTermsSections(language)
            val faqs = buildSettingsFaqs(language)

            assertTrue("Privacy policy should have >= 4 sections for $language", privacySections.size >= 4)
            assertTrue("Terms should have >= 3 sections for $language", termsSections.size >= 3)
            assertTrue("FAQs should have >= 4 items for $language", faqs.size >= 4)

            privacySections.forEach {
                assertTrue(it.heading.isNotBlank())
                assertTrue(it.body.isNotBlank())
            }
            termsSections.forEach {
                assertTrue(it.heading.isNotBlank())
                assertTrue(it.body.isNotBlank())
            }
            faqs.forEach {
                assertTrue(it.id.isNotBlank())
                assertTrue(it.question.isNotBlank())
                assertTrue(it.answer.isNotBlank())
            }
        }
    }

    @Test
    fun defaultPreferencesPreserveOriginalRoyalDarkMode() {
        val defaults = AppUserPreferences()
        assertEquals(AppThemeMode.DARK, defaults.themeMode)
        assertEquals(RoyalThemePreset.IMPERIAL_GOLD, defaults.royalPreset)
        assertEquals(AppFontSize.NORMAL, defaults.fontSize)
        assertFalse(defaults.notificationsEnabled)
    }
}
