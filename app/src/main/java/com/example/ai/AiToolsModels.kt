package com.example.ai

import com.example.core.AppLanguage

enum class AiToolType(val id: String) {
    WRITING("writing"),
    STUDY("study"),
    TRANSLATOR("translator"),
    IMAGE_UNDERSTANDING("image_understanding"),
    SUMMARIZER("summarizer"),
}

enum class WritingToolMode(val id: String) {
    ESSAY_PARAGRAPH("essay_paragraph"),
    LETTER_APPLICATION("letter_application"),
    EMAIL_MESSAGE("email_message"),
    GRAMMAR_FIX("grammar_fix"),
    REWRITE_IMPROVE("rewrite_improve"),
}

enum class WritingTone(val id: String) {
    PROFESSIONAL("professional"),
    FORMAL("formal"),
    FRIENDLY("friendly"),
    CREATIVE("creative"),
}

enum class StudyToolMode(val id: String) {
    SIMPLE_EXPLANATION("simple_explanation"),
    QA_SOLVER("qa_solver"),
    STUDY_NOTES("study_notes"),
    PRACTICE_QUIZ("practice_quiz"),
}

enum class TranslationLanguage(
    val id: String,
    val englishName: String,
    val nativeName: String,
    val allowAsTarget: Boolean = true,
) {
    AUTO_DETECT("auto", "Auto Detect", "Auto", allowAsTarget = false),
    HINDI("hi", "Hindi", "हिन्दी"),
    ENGLISH("en", "English", "English"),
    URDU("ur", "Urdu", "اردو"),
    SPANISH("es", "Spanish", "Español"),
    FRENCH("fr", "French", "Français"),
    ARABIC("ar", "Arabic", "العربية"),
    GERMAN("de", "German", "Deutsch"),
    BENGALI("bn", "Bengali", "বাংলা"),
    TAMIL("ta", "Tamil", "தமிழ்"),
    MARATHI("mr", "Marathi", "मराठी");

    companion object {
        val targetOptions: List<TranslationLanguage> = entries.filter { it.allowAsTarget }
    }
}

enum class ImageToolMode(val id: String) {
    DESCRIBE_UNDERSTAND("describe_understand"),
    ASK_QUESTION("ask_question"),
    EXPLAIN_DOCUMENT("explain_document"),
}

enum class SummarizerToolMode(val id: String) {
    CONCISE_SUMMARY("concise_summary"),
    KEY_POINTS("key_points"),
    SHORT_NOTES("short_notes"),
    EXPLAIN_SIMPLY("explain_simply"),
}

object AiToolsPromptBuilder {

    private fun languageDirective(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH ->
            "Respond in clear, natural English (unless the user explicitly wrote in Hindi or asked for Hindi)."
        AppLanguage.HINDI ->
            "कृपया शुद्ध, स्वाभाविक और स्पष्ट हिंदी (देवनागरी लिपि) में उत्तर दें (जब तक उपयोगकर्ता विशेष रूप से अंग्रेज़ी में न पूछे)।"
    }

    fun buildWritingPrompt(
        mode: WritingToolMode,
        tone: WritingTone,
        userInput: String,
        language: AppLanguage,
    ): String {
        val cleaned = userInput.trim()
        val toneInstruction = "Tone: ${tone.englishLabel()}."
        val taskInstruction = when (mode) {
            WritingToolMode.ESSAY_PARAGRAPH ->
                "Write a well-structured, engaging essay or cohesive paragraph on the topic below with clear introduction, body, and conclusion."
            WritingToolMode.LETTER_APPLICATION ->
                "Draft a complete, properly formatted letter or formal application (including subject, salutation, body, and closing) based on the request below."
            WritingToolMode.EMAIL_MESSAGE ->
                "Write a clear, ready-to-send email or message (with a crisp Subject line if it is an email) based on the request below."
            WritingToolMode.GRAMMAR_FIX ->
                "Correct all grammar, spelling, punctuation, and phrasing mistakes in the text below. First provide the Corrected Version, then briefly list the key fixes made."
            WritingToolMode.REWRITE_IMPROVE ->
                "Rewrite and elevate the text below for superior clarity, flow, and impact while preserving the exact original intent and facts."
        }
        return buildString {
            appendLine("You are the SADDAM AI PRO Writing Assistant.")
            appendLine(taskInstruction)
            appendLine(toneInstruction)
            appendLine(languageDirective(language))
            appendLine()
            appendLine("User Input:")
            append(cleaned)
        }
    }

    fun buildStudyPrompt(
        mode: StudyToolMode,
        userInput: String,
        language: AppLanguage,
    ): String {
        val cleaned = userInput.trim()
        val taskInstruction = when (mode) {
            StudyToolMode.SIMPLE_EXPLANATION ->
                "Explain this topic in simple, beginner-friendly language using an everyday analogy and clear step-by-step breakdown."
            StudyToolMode.QA_SOLVER ->
                "Answer the educational question accurately with clear reasoning, key concepts, and step-by-step explanation where appropriate."
            StudyToolMode.STUDY_NOTES ->
                "Create structured, exam-ready study notes with clear headings, key definitions, important bullet points, and a quick revision takeaway."
            StudyToolMode.PRACTICE_QUIZ ->
                "Generate a helpful 5-question practice quiz (mix of multiple-choice and short questions) on this topic, followed by an Answer Key with brief explanations."
        }
        return buildString {
            appendLine("You are the SADDAM AI PRO Study Assistant.")
            appendLine(taskInstruction)
            appendLine(languageDirective(language))
            appendLine()
            appendLine("Study Topic / Question:")
            append(cleaned)
        }
    }

    fun buildTranslatorPrompt(
        source: TranslationLanguage,
        target: TranslationLanguage,
        textToTranslate: String,
    ): String {
        val cleaned = textToTranslate.trim()
        val sourceInstruction = if (source == TranslationLanguage.AUTO_DETECT) {
            "Automatically detect the source language."
        } else {
            "Source language: ${source.englishName} (${source.nativeName})."
        }
        return buildString {
            appendLine("You are the SADDAM AI PRO Translator.")
            appendLine(sourceInstruction)
            appendLine("Target language: ${target.englishName} (${target.nativeName}).")
            appendLine("Translate the text accurately into natural, fluent ${target.englishName} while strictly preserving the original meaning, tone, and context.")
            appendLine("Output the clean translation first. If helpful for idioms or cultural nuances, add a brief 1-line note below.")
            appendLine()
            appendLine("Text to translate:")
            append(cleaned)
        }
    }

    fun buildImageUnderstandingPrompt(
        mode: ImageToolMode,
        question: String,
        language: AppLanguage,
    ): String {
        val cleanedQuestion = question.trim()
        val taskInstruction = when (mode) {
            ImageToolMode.DESCRIBE_UNDERSTAND ->
                "Carefully analyze this image. Describe what is shown, highlight important objects, text, or context, and summarize key observations clearly."
            ImageToolMode.ASK_QUESTION ->
                if (cleanedQuestion.isNotBlank()) {
                    "Analyze this image carefully and answer the user's specific question accurately based on what is visible in the image."
                } else {
                    "Analyze this image carefully and explain the most useful insights and details visible in it."
                }
            ImageToolMode.EXPLAIN_DOCUMENT ->
                "Examine this document, note, or screenshot. Extract key visible text/information, explain what it means in plain language, and list any important action items or takeaways."
        }
        return buildString {
            appendLine("You are the SADDAM AI PRO Vision & Image Understanding Assistant.")
            appendLine(taskInstruction)
            appendLine("Respect user privacy: describe only what is relevant to the user's request and avoid guessing sensitive personal identities.")
            appendLine(languageDirective(language))
            if (cleanedQuestion.isNotBlank()) {
                appendLine()
                appendLine("User Question:")
                append(cleanedQuestion)
            }
        }
    }

    fun buildSummarizerPrompt(
        mode: SummarizerToolMode,
        sourceText: String,
        language: AppLanguage,
    ): String {
        val cleaned = sourceText.trim()
        val taskInstruction = when (mode) {
            SummarizerToolMode.CONCISE_SUMMARY ->
                "Provide a crisp, accurate summary of the text below that captures the core message without losing critical facts."
            SummarizerToolMode.KEY_POINTS ->
                "Extract the most important points from the text below as a clean, prioritized bulleted list."
            SummarizerToolMode.SHORT_NOTES ->
                "Convert the text below into concise, easy-to-scan short study/revision notes with short headings and bullet points."
            SummarizerToolMode.EXPLAIN_SIMPLY ->
                "Break down the complex information below and explain it in very simple, everyday language anyone can understand quickly."
        }
        return buildString {
            appendLine("You are the SADDAM AI PRO Summarizer.")
            appendLine(taskInstruction)
            appendLine(languageDirective(language))
            appendLine()
            appendLine("Text to summarize:")
            append(cleaned)
        }
    }

    private fun WritingTone.englishLabel(): String = when (this) {
        WritingTone.PROFESSIONAL -> "Professional & clear"
        WritingTone.FORMAL -> "Formal & respectful"
        WritingTone.FRIENDLY -> "Warm & friendly"
        WritingTone.CREATIVE -> "Creative & engaging"
    }
}
