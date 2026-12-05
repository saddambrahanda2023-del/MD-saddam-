package com.example.core

import com.example.ai.AiToolType
import com.example.ai.ImageToolMode
import com.example.ai.StudyToolMode
import com.example.ai.SummarizerToolMode
import com.example.ai.WritingTone
import com.example.ai.WritingToolMode

data class AiToolCardCopy(
    val tool: AiToolType,
    val title: String,
    val subtitle: String,
    val badge: String,
    val highlights: List<String>,
)

data class AiToolsCopy(
    val dashboardTitle: String,
    val dashboardSubtitle: String,
    val openToolAction: String,
    val generateAction: String,
    val translateAction: String,
    val analyzeImageAction: String,
    val summarizeAction: String,
    val clearAction: String,
    val resultHeading: String,
    val generatingStatus: String,
    val copyAction: String,
    val copiedNotice: String,
    val speakAction: String,
    val stopAction: String,
    val retryAction: String,
    val modeSectionLabel: String,
    val toneSectionLabel: String,
    val writingInputLabel: String,
    val writingInputPlaceholder: String,
    val studyInputLabel: String,
    val studyInputPlaceholder: String,
    val translatorFromLabel: String,
    val translatorToLabel: String,
    val translatorQuickHiEn: String,
    val translatorQuickEnHi: String,
    val translatorInputLabel: String,
    val translatorInputPlaceholder: String,
    val imageUploadTitle: String,
    val imageUploadSubtitle: String,
    val imageUploadAction: String,
    val imageChangeAction: String,
    val imageRemoveAction: String,
    val imagePrivacyNote: String,
    val imageQuestionLabel: String,
    val imageQuestionPlaceholder: String,
    val imageMissingNotice: String,
    val summarizerInputLabel: String,
    val summarizerInputPlaceholder: String,
    val charactersLabel: String,
    val cards: List<AiToolCardCopy>,
) {
    fun cardFor(tool: AiToolType): AiToolCardCopy =
        cards.first { it.tool == tool }
}

object AiToolsStrings {

    private val english = AiToolsCopy(
        dashboardTitle = "Royal AI Tools Studio",
        dashboardSubtitle = "Dedicated real-time AI assistants for writing, studying, translating, image understanding, and summarizing.",
        openToolAction = "Open Tool",
        generateAction = "Generate with AI",
        translateAction = "Translate Now",
        analyzeImageAction = "Analyze Image",
        summarizeAction = "Summarize Text",
        clearAction = "Clear",
        resultHeading = "Saddam AI Pro Result",
        generatingStatus = "Generating intelligent response...",
        copyAction = "Copy",
        copiedNotice = "Result copied to clipboard",
        speakAction = "Listen",
        stopAction = "Stop",
        retryAction = "Retry",
        modeSectionLabel = "Select Mode",
        toneSectionLabel = "Writing Tone",
        writingInputLabel = "Topic, Draft, or Text to Improve",
        writingInputPlaceholder = "e.g., Write a formal leave application for 3 days, or paste text to fix grammar...",
        studyInputLabel = "Topic, Question, or Chapter",
        studyInputPlaceholder = "e.g., Explain photosynthesis simply, or generate a quiz on Indian Constitution...",
        translatorFromLabel = "From",
        translatorToLabel = "To",
        translatorQuickHiEn = "Hindi → English",
        translatorQuickEnHi = "English → Hindi",
        translatorInputLabel = "Text to Translate",
        translatorInputPlaceholder = "Enter text in Hindi, English, or any supported language...",
        imageUploadTitle = "Upload Image, Document, or Screenshot",
        imageUploadSubtitle = "Uses Android's private Photo Picker — no gallery permissions needed.",
        imageUploadAction = "Choose Image",
        imageChangeAction = "Change Image",
        imageRemoveAction = "Remove",
        imagePrivacyNote = "Private & secure: images stay in temporary memory for your AI request and are never stored permanently.",
        imageQuestionLabel = "Question About This Image (Optional)",
        imageQuestionPlaceholder = "e.g., Explain this screenshot, read key details, or summarize this document...",
        imageMissingNotice = "Please select an image first.",
        summarizerInputLabel = "Paste Long Article, Notes, or Text",
        summarizerInputPlaceholder = "Paste any long paragraph, article, or study material here to summarize...",
        charactersLabel = "chars",
        cards = listOf(
            AiToolCardCopy(
                tool = AiToolType.WRITING,
                title = "AI Writing Assistant",
                subtitle = "Essays, formal letters, emails, grammar correction, and polished rewrites.",
                badge = "Writing",
                highlights = listOf("Essays & Letters", "Grammar Fix", "Rewrite"),
            ),
            AiToolCardCopy(
                tool = AiToolType.STUDY,
                title = "AI Study Assistant",
                subtitle = "Simple topic explanations, Q&A help, structured study notes, and practice quizzes.",
                badge = "Study",
                highlights = listOf("Simple Explain", "Notes", "Practice Quiz"),
            ),
            AiToolCardCopy(
                tool = AiToolType.TRANSLATOR,
                title = "AI Translator",
                subtitle = "Natural Hindi ↔ English and global language translation preserving true meaning.",
                badge = "10+ Languages",
                highlights = listOf("Hindi ↔ English", "Auto Detect", "Natural Meaning"),
            ),
            AiToolCardCopy(
                tool = AiToolType.IMAGE_UNDERSTANDING,
                title = "AI Image Understanding",
                subtitle = "Upload photos, screenshots, or documents to understand content and ask questions.",
                badge = "Vision AI",
                highlights = listOf("Photo Q&A", "Documents", "Screenshots"),
            ),
            AiToolCardCopy(
                tool = AiToolType.SUMMARIZER,
                title = "AI Summarizer",
                subtitle = "Condense long text into crisp summaries, key points, short notes, or simple insights.",
                badge = "Focus",
                highlights = listOf("Summary", "Key Points", "Short Notes"),
            ),
        ),
    )

    private val hindi = AiToolsCopy(
        dashboardTitle = "शाही AI टूल्स स्टूडियो",
        dashboardSubtitle = "लेखन, पढ़ाई, अनुवाद, छवि विश्लेषण और सारांश के लिए समर्पित रियल-टाइम AI उपकरण।",
        openToolAction = "खोलें",
        generateAction = "AI से तैयार करें",
        translateAction = "अनुवाद करें",
        analyzeImageAction = "छवि का विश्लेषण करें",
        summarizeAction = "सारांश बनाएँ",
        clearAction = "साफ़ करें",
        resultHeading = "Saddam AI Pro परिणाम",
        generatingStatus = "बुद्धिमान उत्तर तैयार हो रहा है...",
        copyAction = "कॉपी करें",
        copiedNotice = "परिणाम क्लिपबोर्ड पर कॉपी हो गया",
        speakAction = "सुनें",
        stopAction = "रोकें",
        retryAction = "पुनः प्रयास",
        modeSectionLabel = "मोड चुनें",
        toneSectionLabel = "लेखन शैली (Tone)",
        writingInputLabel = "विषय, पत्र विवरण या सुधारने के लिए टेक्स्ट",
        writingInputPlaceholder = "जैसे, 3 दिन की छुट्टी के लिए आवेदन लिखें, या व्याकरण सुधारने के लिए टेक्स्ट पेस्ट करें...",
        studyInputLabel = "विषय, प्रश्न या अध्याय",
        studyInputPlaceholder = "जैसे, प्रकाश संश्लेषण को सरल भाषा में समझाएँ, या अभ्यास क्विज़ बनाएँ...",
        translatorFromLabel = "से (From)",
        translatorToLabel = "में (To)",
        translatorQuickHiEn = "हिंदी → अंग्रेज़ी",
        translatorQuickEnHi = "अंग्रेज़ी → हिंदी",
        translatorInputLabel = "अनुवाद करने के लिए टेक्स्ट",
        translatorInputPlaceholder = "हिंदी, अंग्रेज़ी या किसी भी समर्थित भाषा में टेक्स्ट लिखें...",
        imageUploadTitle = "फोटो, दस्तावेज़ या स्क्रीनशॉट अपलोड करें",
        imageUploadSubtitle = "Android के निजी Photo Picker का उपयोग — किसी गैलरी अनुमति की आवश्यकता नहीं।",
        imageUploadAction = "छवि चुनें",
        imageChangeAction = "छवि बदलें",
        imageRemoveAction = "हटाएँ",
        imagePrivacyNote = "निजी और सुरक्षित: आपकी छवि केवल इस अनुरोध के लिए अस्थायी मेमोरी में रहती है और स्थायी रूप से सहेजी नहीं जाती।",
        imageQuestionLabel = "इस छवि के बारे में प्रश्न (वैकल्पिक)",
        imageQuestionPlaceholder = "जैसे, इस स्क्रीनशॉट को समझाएँ, मुख्य जानकारी निकालें, या दस्तावेज़ का सार बताएँ...",
        imageMissingNotice = "कृपया पहले कोई छवि चुनें।",
        summarizerInputLabel = "लंबा लेख, नोट्स या टेक्स्ट पेस्ट करें",
        summarizerInputPlaceholder = "सारांश, मुख्य बिंदु या संक्षिप्त नोट्स बनाने के लिए टेक्स्ट यहाँ पेस्ट करें...",
        charactersLabel = "अक्षर",
        cards = listOf(
            AiToolCardCopy(
                tool = AiToolType.WRITING,
                title = "AI लेखन सहायक",
                subtitle = "निबंध, औपचारिक पत्र, आवेदन, ईमेल, व्याकरण सुधार और बेहतर पुनर्लेखन।",
                badge = "लेखन",
                highlights = listOf("निबंध और पत्र", "व्याकरण सुधार", "पुनर्लेखन"),
            ),
            AiToolCardCopy(
                tool = AiToolType.STUDY,
                title = "AI अध्ययन सहायक",
                subtitle = "कठिन विषयों की सरल व्याख्या, प्रश्न-उत्तर, स्टडी नोट्स और अभ्यास क्विज़।",
                badge = "अध्ययन",
                highlights = listOf("सरल व्याख्या", "स्टडी नोट्स", "अभ्यास क्विज़"),
            ),
            AiToolCardCopy(
                tool = AiToolType.TRANSLATOR,
                title = "AI अनुवादक",
                subtitle = "मूल अर्थ सुरक्षित रखते हुए हिंदी ↔ अंग्रेज़ी और प्रमुख भाषाओं में स्वाभाविक अनुवाद।",
                badge = "10+ भाषाएँ",
                highlights = listOf("हिंदी ↔ अंग्रेज़ी", "ऑटो पहचान", "सटीक अर्थ"),
            ),
            AiToolCardCopy(
                tool = AiToolType.IMAGE_UNDERSTANDING,
                title = "AI छवि विश्लेषण",
                subtitle = "फोटो, स्क्रीनशॉट या दस्तावेज़ अपलोड करें, सामग्री समझें और प्रश्न पूछें।",
                badge = "विज़न AI",
                highlights = listOf("फोटो प्रश्न-उत्तर", "दस्तावेज़", "स्क्रीनशॉट"),
            ),
            AiToolCardCopy(
                tool = AiToolType.SUMMARIZER,
                title = "AI सारांशक",
                subtitle = "लंबे टेक्स्ट का सटीक सारांश, मुख्य बिंदु, संक्षिप्त नोट्स और सरल व्याख्या।",
                badge = "सारांश",
                highlights = listOf("सारांश", "मुख्य बिंदु", "संक्षिप्त नोट्स"),
            ),
        ),
    )

    fun forLanguage(language: AppLanguage): AiToolsCopy = when (language) {
        AppLanguage.ENGLISH -> english
        AppLanguage.HINDI -> hindi
    }

    fun writingModeLabel(mode: WritingToolMode, language: AppLanguage): String =
        if (language == AppLanguage.HINDI) {
            when (mode) {
                WritingToolMode.ESSAY_PARAGRAPH -> "निबंध / अनुच्छेद"
                WritingToolMode.LETTER_APPLICATION -> "पत्र / आवेदन"
                WritingToolMode.EMAIL_MESSAGE -> "ईमेल / संदेश"
                WritingToolMode.GRAMMAR_FIX -> "व्याकरण सुधार"
                WritingToolMode.REWRITE_IMPROVE -> "बेहतर लिखें"
            }
        } else {
            when (mode) {
                WritingToolMode.ESSAY_PARAGRAPH -> "Essay & Paragraph"
                WritingToolMode.LETTER_APPLICATION -> "Letter & Application"
                WritingToolMode.EMAIL_MESSAGE -> "Email & Message"
                WritingToolMode.GRAMMAR_FIX -> "Grammar & Spelling"
                WritingToolMode.REWRITE_IMPROVE -> "Rewrite & Improve"
            }
        }

    fun writingToneLabel(tone: WritingTone, language: AppLanguage): String =
        if (language == AppLanguage.HINDI) {
            when (tone) {
                WritingTone.PROFESSIONAL -> "प्रोफेशनल"
                WritingTone.FORMAL -> "औपचारिक"
                WritingTone.FRIENDLY -> "मित्रवत"
                WritingTone.CREATIVE -> "रचनात्मक"
            }
        } else {
            when (tone) {
                WritingTone.PROFESSIONAL -> "Professional"
                WritingTone.FORMAL -> "Formal"
                WritingTone.FRIENDLY -> "Friendly"
                WritingTone.CREATIVE -> "Creative"
            }
        }

    fun studyModeLabel(mode: StudyToolMode, language: AppLanguage): String =
        if (language == AppLanguage.HINDI) {
            when (mode) {
                StudyToolMode.SIMPLE_EXPLANATION -> "सरल व्याख्या"
                StudyToolMode.QA_SOLVER -> "प्रश्न-उत्तर"
                StudyToolMode.STUDY_NOTES -> "स्टडी नोट्स"
                StudyToolMode.PRACTICE_QUIZ -> "अभ्यास क्विज़"
            }
        } else {
            when (mode) {
                StudyToolMode.SIMPLE_EXPLANATION -> "Simple Explanation"
                StudyToolMode.QA_SOLVER -> "Q&A Solver"
                StudyToolMode.STUDY_NOTES -> "Study Notes"
                StudyToolMode.PRACTICE_QUIZ -> "Practice Quiz"
            }
        }

    fun imageModeLabel(mode: ImageToolMode, language: AppLanguage): String =
        if (language == AppLanguage.HINDI) {
            when (mode) {
                ImageToolMode.DESCRIBE_UNDERSTAND -> "छवि समझें"
                ImageToolMode.ASK_QUESTION -> "प्रश्न पूछें"
                ImageToolMode.EXPLAIN_DOCUMENT -> "दस्तावेज़ / स्क्रीनशॉट"
            }
        } else {
            when (mode) {
                ImageToolMode.DESCRIBE_UNDERSTAND -> "Understand Image"
                ImageToolMode.ASK_QUESTION -> "Ask a Question"
                ImageToolMode.EXPLAIN_DOCUMENT -> "Explain Document"
            }
        }

    fun summarizerModeLabel(mode: SummarizerToolMode, language: AppLanguage): String =
        if (language == AppLanguage.HINDI) {
            when (mode) {
                SummarizerToolMode.CONCISE_SUMMARY -> "सारांश"
                SummarizerToolMode.KEY_POINTS -> "मुख्य बिंदु"
                SummarizerToolMode.SHORT_NOTES -> "संक्षिप्त नोट्स"
                SummarizerToolMode.EXPLAIN_SIMPLY -> "सरल भाषा में"
            }
        } else {
            when (mode) {
                SummarizerToolMode.CONCISE_SUMMARY -> "Concise Summary"
                SummarizerToolMode.KEY_POINTS -> "Key Points"
                SummarizerToolMode.SHORT_NOTES -> "Short Notes"
                SummarizerToolMode.EXPLAIN_SIMPLY -> "Explain Simply"
            }
        }
}
