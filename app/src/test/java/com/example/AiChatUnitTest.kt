package com.example

import com.example.ai.formatMessageTimestamp
import com.example.ai.mapAiErrorMessage
import com.example.ai.sanitizeChatHistory
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.data.ChatMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale

class AiChatUnitTest {

    @Test
    fun sanitizeChatHistory_preservesValidBilingualAlternatingTurns() {
        val history = listOf(
            ChatMessage(id = "1", role = "user", content = "Hello Saddam AI Pro", language = "en"),
            ChatMessage(id = "2", role = "assistant", content = "Welcome! How can I assist you today?", language = "en"),
            ChatMessage(id = "3", role = "user", content = "भारत की राजधानी क्या है?", language = "hi"),
            ChatMessage(id = "4", role = "assistant", content = "भारत की राजधानी नई दिल्ली है।", language = "hi"),
        )

        val sanitized = sanitizeChatHistory(history)

        assertEquals(4, sanitized.size)
        assertEquals(listOf("user", "assistant", "user", "assistant"), sanitized.map { it.role })
        assertEquals("भारत की राजधानी नई दिल्ली है।", sanitized.last().content)
    }

    @Test
    fun sanitizeChatHistory_dropsLeadingAssistantTrailingUserAndBlanks() {
        val history = listOf(
            ChatMessage(id = "0", role = "assistant", content = "Orphaned greeting"),
            ChatMessage(id = "1", role = "user", content = "   "),
            ChatMessage(id = "2", role = "user", content = "First question"),
            ChatMessage(id = "3", role = "user", content = "First question"),
            ChatMessage(id = "4", role = "assistant", content = "First answer"),
            ChatMessage(id = "5", role = "user", content = "Failed pending prompt"),
        )

        val sanitized = sanitizeChatHistory(history)

        assertEquals(2, sanitized.size)
        assertEquals("user", sanitized[0].role)
        assertEquals("First question", sanitized[0].content)
        assertEquals("assistant", sanitized[1].role)
        assertEquals("First answer", sanitized[1].content)
    }

    @Test
    fun sanitizeChatHistory_mergesDistinctConsecutiveUserTurnsAndEnforcesMaxWindow() {
        val turns = buildList {
            for (i in 1..15) {
                add(ChatMessage(id = "u$i", role = "user", content = "Question $i"))
                add(ChatMessage(id = "a$i", role = "assistant", content = "Answer $i"))
            }
        }

        val sanitized = sanitizeChatHistory(turns, maxMessages = 20)

        assertEquals(20, sanitized.size)
        assertEquals("user", sanitized.first().role)
        assertEquals("assistant", sanitized.last().role)
        assertEquals("Question 6", sanitized.first().content)
        assertEquals("Answer 15", sanitized.last().content)
    }

    @Test
    fun formatMessageTimestamp_handlesPendingAndValidTimestampsInEnglishAndHindi() {
        assertEquals("Just now", formatMessageTimestamp(null, AppLanguage.ENGLISH))
        assertEquals("अभी", formatMessageTimestamp(null, AppLanguage.HINDI))
        assertEquals("Just now", formatMessageTimestamp(0L, AppLanguage.ENGLISH))

        val formattedEn = formatMessageTimestamp(1_733_300_000_000L, AppLanguage.ENGLISH, Locale.US)
        val formattedHi = formatMessageTimestamp(1_733_300_000_000L, AppLanguage.HINDI, AppLanguage.HINDI.toLocale())
        assertTrue(formattedEn.contains(":"))
        assertTrue(formattedHi.isNotBlank())
        assertNotEquals("Just now", formattedEn)
        assertNotEquals("अभी", formattedHi)
    }

    @Test
    fun mapAiErrorMessage_returnsLocalizedOfflineAndTimeoutMessages() {
        val enOffline = mapAiErrorMessage(UnknownHostException("Unable to resolve host"), AppLanguage.ENGLISH)
        val hiOffline = mapAiErrorMessage(IOException("Network is unreachable"), AppLanguage.HINDI)
        val enTimeout = mapAiErrorMessage(SocketTimeoutException("timeout"), AppLanguage.ENGLISH)
        val hiTimeout = mapAiErrorMessage(SocketTimeoutException("timeout"), AppLanguage.HINDI)

        assertTrue(enOffline.contains("internet", ignoreCase = true))
        assertTrue(hiOffline.contains("इंटरनेट"))
        assertTrue(enTimeout.contains("timed out", ignoreCase = true))
        assertTrue(hiTimeout.contains("समय समाप्त"))
    }

    @Test
    fun mapAiErrorMessage_preservesAppCheckAndHttp403Details() {
        val appCheckError = IllegalStateException("App Check token was rejected (HTTP 403)")
        val mapped = mapAiErrorMessage(appCheckError, AppLanguage.ENGLISH)

        assertTrue(mapped.contains("App Check"))
        assertTrue(mapped.contains("403"))
    }

    @Test
    fun appStrings_providesBilingualChatAndVoiceControls() {
        val en = AppStrings.forLanguage(AppLanguage.ENGLISH)
        val hi = AppStrings.forLanguage(AppLanguage.HINDI)

        assertTrue(en.newChat.isNotBlank())
        assertTrue(en.clearChatDialogTitle.isNotBlank())
        assertTrue(en.clearChatConfirm.isNotBlank())
        assertTrue(en.copyAction.isNotBlank())
        assertTrue(en.speakAction.isNotBlank())
        assertTrue(en.stopSpeakingAction.isNotBlank())
        assertTrue(en.speakingBannerTitle.isNotBlank())

        assertTrue(hi.newChat.isNotBlank())
        assertTrue(hi.clearChatDialogTitle.isNotBlank())
        assertTrue(hi.clearChatConfirm.isNotBlank())
        assertTrue(hi.copyAction.isNotBlank())
        assertTrue(hi.speakAction.isNotBlank())
        assertTrue(hi.stopSpeakingAction.isNotBlank())
        assertTrue(hi.speakingBannerTitle.isNotBlank())

        assertNotEquals(en.clearChatDialogTitle, hi.clearChatDialogTitle)
        assertNotEquals(en.newChat, hi.newChat)
        assertNotEquals(en.copyAction, hi.copyAction)
    }
}
