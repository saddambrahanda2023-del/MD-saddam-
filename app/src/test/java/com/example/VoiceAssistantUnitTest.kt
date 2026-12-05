package com.example

import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.voice.VoiceControllerState
import com.example.voice.computeEffectiveSpeechVolume
import com.example.voice.sanitizeTextForSpeech
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceAssistantUnitTest {

    @Test
    fun speechLocaleMapping_supportsEnglishAndHindi() {
        assertEquals("en-IN", AppLanguage.ENGLISH.toSpeechLocaleTag())
        assertEquals("hi-IN", AppLanguage.HINDI.toSpeechLocaleTag())
        assertEquals("en", AppLanguage.ENGLISH.toLocale().language)
        assertEquals("hi", AppLanguage.HINDI.toLocale().language)
    }

    @Test
    fun computeEffectiveSpeechVolume_clampsRangeAndRespectsMute() {
        assertEquals(0.85f, computeEffectiveSpeechVolume(0.85f, muted = false), 0.0001f)
        assertEquals(0f, computeEffectiveSpeechVolume(0.85f, muted = true), 0.0001f)
        assertEquals(1f, computeEffectiveSpeechVolume(1.5f, muted = false), 0.0001f)
        assertEquals(0f, computeEffectiveSpeechVolume(-0.4f, muted = false), 0.0001f)
    }

    @Test
    fun sanitizeTextForSpeech_cleansMarkdownWhilePreservingEnglishAndHindiText() {
        val englishMarkdown = "## Welcome to **SADDAM AI PRO**! Check [our guide](https://example.com) and run `start`."
        val hindiMarkdown = "**नमस्ते!** आज का *सुविचार*: सफलता नियमित प्रयास से मिलती है।"

        assertEquals(
            "Welcome to SADDAM AI PRO! Check our guide and run start.",
            sanitizeTextForSpeech(englishMarkdown),
        )
        assertEquals(
            "नमस्ते! आज का सुविचार: सफलता नियमित प्रयास से मिलती है।",
            sanitizeTextForSpeech(hindiMarkdown),
        )
    }

    @Test
    fun voiceControllerState_defaultsAreSafeAndPrivacyFirst() {
        val state = VoiceControllerState()
        assertFalse(state.listening)
        assertFalse(state.speaking)
        assertFalse(state.muted)
        assertTrue(state.volume in 0.5f..1.0f)
    }

    @Test
    fun voiceStudioStrings_provideCompleteBilingualPlayStopVolumeTypingAndPermissionCopy() {
        val en = AppStrings.forLanguage(AppLanguage.ENGLISH)
        val hi = AppStrings.forLanguage(AppLanguage.HINDI)

        assertTrue(en.voicePlayAction.isNotBlank())
        assertTrue(en.stopSpeakingAction.isNotBlank())
        assertTrue(en.voiceVolumeLabel.isNotBlank())
        assertTrue(en.voiceTypePlaceholder.isNotBlank())
        assertTrue(en.voicePrivacyNote.isNotBlank())
        assertTrue(en.voicePermissionBody.isNotBlank())
        assertTrue(en.voicePermissionDeniedBody.isNotBlank())
        assertTrue(en.voiceOpenSettingsAction.isNotBlank())
        assertTrue(en.voiceProcessingStatus.isNotBlank())

        assertTrue(hi.voicePlayAction.isNotBlank())
        assertTrue(hi.stopSpeakingAction.isNotBlank())
        assertTrue(hi.voiceVolumeLabel.isNotBlank())
        assertTrue(hi.voiceTypePlaceholder.isNotBlank())
        assertTrue(hi.voicePrivacyNote.isNotBlank())
        assertTrue(hi.voicePermissionBody.isNotBlank())
        assertTrue(hi.voicePermissionDeniedBody.isNotBlank())
        assertTrue(hi.voiceOpenSettingsAction.isNotBlank())
        assertTrue(hi.voiceProcessingStatus.isNotBlank())

        assertNotEquals(en.voicePlayAction, hi.voicePlayAction)
        assertNotEquals(en.voiceVolumeLabel, hi.voiceVolumeLabel)
        assertNotEquals(en.voiceTypePlaceholder, hi.voiceTypePlaceholder)
        assertNotEquals(en.voicePrivacyNote, hi.voicePrivacyNote)
    }
}
