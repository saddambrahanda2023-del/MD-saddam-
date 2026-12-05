package com.example

import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.data.ChatSession
import com.example.ui.screens.filterChatHistory
import com.example.ui.screens.formatHistoryDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class ChatHistoryUnitTest {

    private val sampleSessions = listOf(
        ChatSession(
            id = "chat_3",
            userId = "uid_user_1",
            title = "Daily Productivity Schedule",
            lastMessagePreview = "Start with deep focus blocks in the morning.",
            language = "en",
            messageCount = 6,
        ),
        ChatSession(
            id = "chat_2",
            userId = "uid_user_1",
            title = "भारत का इतिहास",
            lastMessagePreview = "सिंधु घाटी सभ्यता भारत की प्राचीनतम सभ्यता है।",
            language = "hi",
            messageCount = 4,
        ),
        ChatSession(
            id = "chat_1",
            userId = "uid_user_1",
            title = "Business Partnership Email",
            lastMessagePreview = "Dear Partner, I would like to propose a collaboration.",
            language = "en",
            messageCount = 2,
        ),
    )

    @Test
    fun filterChatHistory_blankQueryReturnsAllInNewestFirstOrder() {
        val result = filterChatHistory(sampleSessions, "   ")
        assertEquals(listOf("chat_3", "chat_2", "chat_1"), result.map { it.id })
    }

    @Test
    fun filterChatHistory_matchesTitlePreviewAndHindiOrEnglishLanguage() {
        val byTitle = filterChatHistory(sampleSessions, "productivity")
        assertEquals(listOf("chat_3"), byTitle.map { it.id })

        val byPreview = filterChatHistory(sampleSessions, "collaboration")
        assertEquals(listOf("chat_1"), byPreview.map { it.id })

        val byHindiContent = filterChatHistory(sampleSessions, "भारत")
        assertEquals(listOf("chat_2"), byHindiContent.map { it.id })

        val byLanguage = filterChatHistory(sampleSessions, "hindi")
        assertEquals(listOf("chat_2"), byLanguage.map { it.id })

        val noMatch = filterChatHistory(sampleSessions, "nonexistent_topic_xyz")
        assertTrue(noMatch.isEmpty())
    }

    @Test
    fun formatHistoryDateTime_formatsTodayYesterdayOlderAndPendingInEnglishAndHindi() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 4, 15, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayEarlier = (nowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 15)
        }.timeInMillis
        val yesterday = (nowCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }.timeInMillis
        val lastMonth = (nowCal.clone() as Calendar).apply {
            set(2026, Calendar.NOVEMBER, 12, 9, 0, 0)
        }.timeInMillis

        assertEquals("Just now", formatHistoryDateTime(null, AppLanguage.ENGLISH, nowCal.timeInMillis))
        assertEquals("अभी", formatHistoryDateTime(null, AppLanguage.HINDI, nowCal.timeInMillis))

        val enToday = formatHistoryDateTime(todayEarlier, AppLanguage.ENGLISH, nowCal.timeInMillis, Locale.US)
        val hiToday = formatHistoryDateTime(todayEarlier, AppLanguage.HINDI, nowCal.timeInMillis)
        assertTrue(enToday.startsWith("Today • "))
        assertTrue(hiToday.startsWith("आज • "))

        val enYesterday = formatHistoryDateTime(yesterday, AppLanguage.ENGLISH, nowCal.timeInMillis, Locale.US)
        val hiYesterday = formatHistoryDateTime(yesterday, AppLanguage.HINDI, nowCal.timeInMillis)
        assertTrue(enYesterday.startsWith("Yesterday • "))
        assertTrue(hiYesterday.startsWith("कल • "))

        val enOlder = formatHistoryDateTime(lastMonth, AppLanguage.ENGLISH, nowCal.timeInMillis, Locale.US)
        assertTrue(enOlder.contains("12") && enOlder.contains("•"))
    }

    @Test
    fun historyStrings_provideCompleteBilingualSearchDeleteAndClearAllCopy() {
        val en = AppStrings.forLanguage(AppLanguage.ENGLISH)
        val hi = AppStrings.forLanguage(AppLanguage.HINDI)

        assertTrue(en.historySearchPlaceholder.isNotBlank())
        assertTrue(en.historyClearAllDialogTitle.isNotBlank())
        assertTrue(en.historyClearAllConfirm.isNotBlank())
        assertTrue(en.historyDeleteDialogTitle.isNotBlank())
        assertTrue(en.historyActiveBadge.isNotBlank())

        assertTrue(hi.historySearchPlaceholder.isNotBlank())
        assertTrue(hi.historyClearAllDialogTitle.isNotBlank())
        assertTrue(hi.historyClearAllConfirm.isNotBlank())
        assertTrue(hi.historyDeleteDialogTitle.isNotBlank())
        assertTrue(hi.historyActiveBadge.isNotBlank())

        assertNotEquals(en.historySearchPlaceholder, hi.historySearchPlaceholder)
        assertNotEquals(en.historyClearAllDialogTitle, hi.historyClearAllDialogTitle)
        assertNotEquals(en.historyDeleteDialogTitle, hi.historyDeleteDialogTitle)
    }
}
