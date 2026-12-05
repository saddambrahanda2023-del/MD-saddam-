package com.example

import com.example.ai.AiToolType
import com.example.ai.AiToolsPromptBuilder
import com.example.ai.ImageToolMode
import com.example.ai.StudyToolMode
import com.example.ai.SummarizerToolMode
import com.example.ai.TranslationLanguage
import com.example.ai.WritingTone
import com.example.ai.WritingToolMode
import com.example.core.AiToolsStrings
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.viewmodel.computeSampleSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiToolsUnitTest {

    @Test
    fun writingAssistantPromptsCoverAllFiveWritingModesAndTones() {
        WritingToolMode.entries.forEach { mode ->
            val enPrompt = AiToolsPromptBuilder.buildWritingPrompt(
                mode = mode,
                tone = WritingTone.FORMAL,
                userInput = "Application for 2 days sick leave",
                language = AppLanguage.ENGLISH,
            )
            assertTrue(enPrompt.contains("Writing Assistant"))
            assertTrue(enPrompt.contains("Application for 2 days sick leave"))
            assertTrue(enPrompt.contains("Formal"))

            val hiPrompt = AiToolsPromptBuilder.buildWritingPrompt(
                mode = mode,
                tone = WritingTone.PROFESSIONAL,
                userInput = "समय का महत्व पर निबंध",
                language = AppLanguage.HINDI,
            )
            assertTrue(hiPrompt.contains("हिंदी"))
            assertTrue(hiPrompt.contains("समय का महत्व पर निबंध"))
        }
    }

    @Test
    fun studyAssistantPromptsCoverExplanationsQaNotesAndQuizzesInBothLanguages() {
        StudyToolMode.entries.forEach { mode ->
            val enPrompt = AiToolsPromptBuilder.buildStudyPrompt(
                mode = mode,
                userInput = "Newton's Laws of Motion",
                language = AppLanguage.ENGLISH,
            )
            assertTrue(enPrompt.contains("Study Assistant"))
            assertTrue(enPrompt.contains("Newton's Laws of Motion"))

            val hiPrompt = AiToolsPromptBuilder.buildStudyPrompt(
                mode = mode,
                userInput = "प्रकाश संश्लेषण",
                language = AppLanguage.HINDI,
            )
            assertTrue(hiPrompt.contains("हिंदी"))
            assertTrue(hiPrompt.contains("प्रकाश संश्लेषण"))
        }
    }

    @Test
    fun translatorPromptsPreserveMeaningForHindiEnglishAndGlobalLanguages() {
        val hiToEn = AiToolsPromptBuilder.buildTranslatorPrompt(
            source = TranslationLanguage.HINDI,
            target = TranslationLanguage.ENGLISH,
            textToTranslate = "सफलता निरंतर प्रयास से मिलती है।",
        )
        assertTrue(hiToEn.contains("Hindi"))
        assertTrue(hiToEn.contains("English"))
        assertTrue(hiToEn.contains("preserving the original meaning"))

        val autoToSpanish = AiToolsPromptBuilder.buildTranslatorPrompt(
            source = TranslationLanguage.AUTO_DETECT,
            target = TranslationLanguage.SPANISH,
            textToTranslate = "Good morning, how are you?",
        )
        assertTrue(autoToSpanish.contains("Automatically detect"))
        assertTrue(autoToSpanish.contains("Spanish"))

        // Auto Detect must never be selectable as a translation target
        assertFalse(TranslationLanguage.targetOptions.contains(TranslationLanguage.AUTO_DETECT))
        assertTrue(TranslationLanguage.targetOptions.size >= 10)
    }

    @Test
    fun imageUnderstandingPromptsEnforcePrivacyAndHandleOptionalQuestions() {
        val docPrompt = AiToolsPromptBuilder.buildImageUnderstandingPrompt(
            mode = ImageToolMode.EXPLAIN_DOCUMENT,
            question = "Explain the key dates in this notice",
            language = AppLanguage.ENGLISH,
        )
        assertTrue(docPrompt.contains("document"))
        assertTrue(docPrompt.contains("Respect user privacy"))
        assertTrue(docPrompt.contains("Explain the key dates in this notice"))

        val describeNoQuestion = AiToolsPromptBuilder.buildImageUnderstandingPrompt(
            mode = ImageToolMode.DESCRIBE_UNDERSTAND,
            question = "   ",
            language = AppLanguage.HINDI,
        )
        assertTrue(describeNoQuestion.contains("हिंदी"))
        assertFalse(describeNoQuestion.contains("User Question:"))
    }

    @Test
    fun summarizerPromptsCoverAllFourModes() {
        SummarizerToolMode.entries.forEach { mode ->
            val prompt = AiToolsPromptBuilder.buildSummarizerPrompt(
                mode = mode,
                sourceText = "Long technical article text about renewable solar grids...",
                language = AppLanguage.ENGLISH,
            )
            assertTrue(prompt.contains("Summarizer"))
            assertTrue(prompt.contains("Long technical article text"))
        }
    }

    @Test
    fun imageDownsamplingKeepsLargePhotosUnderTargetDimension() {
        assertEquals(1, computeSampleSize(width = 1024, height = 768, maxDim = 1536))
        assertEquals(2, computeSampleSize(width = 4000, height = 3000, maxDim = 1536))
        assertEquals(4, computeSampleSize(width = 8000, height = 6000, maxDim = 1536))
        assertEquals(1, computeSampleSize(width = 0, height = 0, maxDim = 1536))
    }

    @Test
    fun bilingualAiToolsDashboardCardsAndNavLabelsAreComplete() {
        val enTools = AiToolsStrings.forLanguage(AppLanguage.ENGLISH)
        val hiTools = AiToolsStrings.forLanguage(AppLanguage.HINDI)

        assertEquals(AiToolType.entries.size, enTools.cards.size)
        assertEquals(AiToolType.entries.size, hiTools.cards.size)

        AiToolType.entries.forEach { tool ->
            val enCard = enTools.cardFor(tool)
            val hiCard = hiTools.cardFor(tool)
            assertTrue(enCard.title.isNotBlank())
            assertTrue(hiCard.title.isNotBlank())
            assertNotEquals(enCard.title, hiCard.title)
            assertTrue(enCard.highlights.isNotEmpty())
            assertTrue(hiCard.highlights.isNotEmpty())
        }

        assertEquals("Tools", AppStrings.forLanguage(AppLanguage.ENGLISH).navTools)
        assertEquals("टूल्स", AppStrings.forLanguage(AppLanguage.HINDI).navTools)
    }
}
