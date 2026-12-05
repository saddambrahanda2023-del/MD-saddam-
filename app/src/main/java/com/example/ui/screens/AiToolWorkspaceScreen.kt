package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiToolType
import com.example.ai.AiToolsPromptBuilder
import com.example.ai.ImageToolMode
import com.example.ai.StudyToolMode
import com.example.ai.SummarizerToolMode
import com.example.ai.TranslationLanguage
import com.example.ai.WritingTone
import com.example.ai.WritingToolMode
import com.example.core.AiToolsCopy
import com.example.core.AiToolsStrings
import com.example.core.AppLanguage
import com.example.ui.components.RoyalErrorBanner
import com.example.ui.components.RoyalGoldButton
import com.example.ui.theme.LocalRoyalPalette
import com.example.viewmodel.AiToolResultState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiToolWorkspaceScreen(
    tool: AiToolType,
    toolsCopy: AiToolsCopy,
    selectedLanguage: AppLanguage,
    resultState: AiToolResultState,
    selectedImageBitmap: Bitmap?,
    isDecodingImage: Boolean,
    isSpeaking: Boolean,
    onBack: () -> Unit,
    onRunTool: (prompt: String, image: Bitmap?) -> Unit,
    onRetry: () -> Unit,
    onClearResult: () -> Unit,
    onPickImageUri: (Uri) -> Unit,
    onClearImage: () -> Unit,
    onSpeakResult: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onShowNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = LocalRoyalPalette.current
    val cardCopy = remember(tool, toolsCopy) { toolsCopy.cardFor(tool) }

    var writingMode by rememberSaveable(tool) { mutableStateOf(WritingToolMode.ESSAY_PARAGRAPH) }
    var writingTone by rememberSaveable(tool) { mutableStateOf(WritingTone.PROFESSIONAL) }
    var studyMode by rememberSaveable(tool) { mutableStateOf(StudyToolMode.SIMPLE_EXPLANATION) }
    var sourceLang by rememberSaveable(tool) { mutableStateOf(TranslationLanguage.AUTO_DETECT) }
    var targetLang by rememberSaveable(tool) {
        mutableStateOf(
            if (selectedLanguage == AppLanguage.HINDI) TranslationLanguage.ENGLISH else TranslationLanguage.HINDI,
        )
    }
    var imageMode by rememberSaveable(tool) { mutableStateOf(ImageToolMode.DESCRIBE_UNDERSTAND) }
    var summarizerMode by rememberSaveable(tool) { mutableStateOf(SummarizerToolMode.CONCISE_SUMMARY) }
    var inputText by rememberSaveable(tool) { mutableStateOf("") }

    // Zero-permission Android Photo Picker (Google Play Policy compliant).
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onPickImageUri(uri)
        }
    }

    val isRunning = resultState is AiToolResultState.Loading || resultState is AiToolResultState.Streaming

    fun submitCurrentTool() {
        when (tool) {
            AiToolType.WRITING -> {
                if (inputText.isBlank()) return
                val prompt = AiToolsPromptBuilder.buildWritingPrompt(
                    mode = writingMode,
                    tone = writingTone,
                    userInput = inputText,
                    language = selectedLanguage,
                )
                onRunTool(prompt, null)
            }

            AiToolType.STUDY -> {
                if (inputText.isBlank()) return
                val prompt = AiToolsPromptBuilder.buildStudyPrompt(
                    mode = studyMode,
                    userInput = inputText,
                    language = selectedLanguage,
                )
                onRunTool(prompt, null)
            }

            AiToolType.TRANSLATOR -> {
                if (inputText.isBlank()) return
                val prompt = AiToolsPromptBuilder.buildTranslatorPrompt(
                    source = sourceLang,
                    target = targetLang,
                    textToTranslate = inputText,
                )
                onRunTool(prompt, null)
            }

            AiToolType.IMAGE_UNDERSTANDING -> {
                val bitmap = selectedImageBitmap
                if (bitmap == null) {
                    onShowNotice(toolsCopy.imageMissingNotice)
                    return
                }
                val prompt = AiToolsPromptBuilder.buildImageUnderstandingPrompt(
                    mode = imageMode,
                    question = inputText,
                    language = selectedLanguage,
                )
                onRunTool(prompt, bitmap)
            }

            AiToolType.SUMMARIZER -> {
                if (inputText.isBlank()) return
                val prompt = AiToolsPromptBuilder.buildSummarizerPrompt(
                    mode = summarizerMode,
                    sourceText = inputText,
                    language = selectedLanguage,
                )
                onRunTool(prompt, null)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("tool_workspace_${tool.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Workspace Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        onStopSpeaking()
                        onBack()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("tool_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.cd_tools_back),
                        tint = palette.goldHighlight,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.goldAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = iconForAiTool(tool),
                        contentDescription = null,
                        tint = palette.goldAccent,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cardCopy.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.goldHighlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = cardCopy.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
                if (inputText.isNotBlank() || resultState !is AiToolResultState.Idle) {
                    IconButton(
                        onClick = {
                            inputText = ""
                            onStopSpeaking()
                            onClearResult()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tool_clear_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = stringResource(id = R.string.cd_clear_tool_input),
                            tint = palette.textSecondary,
                        )
                    }
                }
            }

            // Tool Configuration & Input Card
            SettingsCardContainer(highlightBorder = true) {
                when (tool) {
                    AiToolType.WRITING -> {
                        ToolChipSectionLabel(toolsCopy.modeSectionLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            WritingToolMode.entries.forEach { mode ->
                                ToolOptionChip(
                                    label = AiToolsStrings.writingModeLabel(mode, selectedLanguage),
                                    selected = writingMode == mode,
                                    onClick = { writingMode = mode },
                                    testTagId = "writing_mode_${mode.id}",
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        ToolChipSectionLabel(toolsCopy.toneSectionLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            WritingTone.entries.forEach { tone ->
                                ToolOptionChip(
                                    label = AiToolsStrings.writingToneLabel(tone, selectedLanguage),
                                    selected = writingTone == tone,
                                    onClick = { writingTone = tone },
                                    testTagId = "writing_tone_${tone.id}",
                                )
                            }
                        }
                    }

                    AiToolType.STUDY -> {
                        ToolChipSectionLabel(toolsCopy.modeSectionLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StudyToolMode.entries.forEach { mode ->
                                ToolOptionChip(
                                    label = AiToolsStrings.studyModeLabel(mode, selectedLanguage),
                                    selected = studyMode == mode,
                                    onClick = { studyMode = mode },
                                    testTagId = "study_mode_${mode.id}",
                                )
                            }
                        }
                    }

                    AiToolType.TRANSLATOR -> {
                        TranslatorLanguageBar(
                            toolsCopy = toolsCopy,
                            sourceLang = sourceLang,
                            targetLang = targetLang,
                            onSelectSource = { sourceLang = it },
                            onSelectTarget = { targetLang = it },
                            onSwap = {
                                if (sourceLang == TranslationLanguage.AUTO_DETECT) {
                                    sourceLang = targetLang
                                    targetLang = if (targetLang == TranslationLanguage.HINDI) {
                                        TranslationLanguage.ENGLISH
                                    } else {
                                        TranslationLanguage.HINDI
                                    }
                                } else {
                                    val prevSource = sourceLang
                                    sourceLang = targetLang
                                    targetLang = prevSource
                                }
                            },
                            onQuickHiEn = {
                                sourceLang = TranslationLanguage.HINDI
                                targetLang = TranslationLanguage.ENGLISH
                            },
                            onQuickEnHi = {
                                sourceLang = TranslationLanguage.ENGLISH
                                targetLang = TranslationLanguage.HINDI
                            },
                        )
                    }

                    AiToolType.IMAGE_UNDERSTANDING -> {
                        ImagePickerSection(
                            toolsCopy = toolsCopy,
                            selectedImageBitmap = selectedImageBitmap,
                            isDecodingImage = isDecodingImage,
                            onLaunchPicker = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            onRemoveImage = onClearImage,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        ToolChipSectionLabel(toolsCopy.modeSectionLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ImageToolMode.entries.forEach { mode ->
                                ToolOptionChip(
                                    label = AiToolsStrings.imageModeLabel(mode, selectedLanguage),
                                    selected = imageMode == mode,
                                    onClick = { imageMode = mode },
                                    testTagId = "image_mode_${mode.id}",
                                )
                            }
                        }
                    }

                    AiToolType.SUMMARIZER -> {
                        ToolChipSectionLabel(toolsCopy.modeSectionLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SummarizerToolMode.entries.forEach { mode ->
                                ToolOptionChip(
                                    label = AiToolsStrings.summarizerModeLabel(mode, selectedLanguage),
                                    selected = summarizerMode == mode,
                                    onClick = { summarizerMode = mode },
                                    testTagId = "summarizer_mode_${mode.id}",
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Input Field
                val (inputLabel, inputPlaceholder) = when (tool) {
                    AiToolType.WRITING -> toolsCopy.writingInputLabel to toolsCopy.writingInputPlaceholder
                    AiToolType.STUDY -> toolsCopy.studyInputLabel to toolsCopy.studyInputPlaceholder
                    AiToolType.TRANSLATOR -> toolsCopy.translatorInputLabel to toolsCopy.translatorInputPlaceholder
                    AiToolType.IMAGE_UNDERSTANDING -> toolsCopy.imageQuestionLabel to toolsCopy.imageQuestionPlaceholder
                    AiToolType.SUMMARIZER -> toolsCopy.summarizerInputLabel to toolsCopy.summarizerInputPlaceholder
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { if (it.length <= 12_000) inputText = it },
                    label = { Text(inputLabel) },
                    placeholder = {
                        Text(
                            text = inputPlaceholder,
                            color = palette.textSecondary.copy(alpha = 0.72f),
                        )
                    },
                    minLines = if (tool == AiToolType.SUMMARIZER) 5 else if (tool == AiToolType.IMAGE_UNDERSTANDING) 2 else 4,
                    maxLines = 9,
                    shape = RoundedCornerShape(16.dp),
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
                        .testTag("tool_input_field"),
                )

                if (tool == AiToolType.SUMMARIZER && inputText.isNotEmpty()) {
                    Text(
                        text = "${inputText.length} ${toolsCopy.charactersLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 4.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                val ctaLabel = when (tool) {
                    AiToolType.TRANSLATOR -> toolsCopy.translateAction
                    AiToolType.IMAGE_UNDERSTANDING -> toolsCopy.analyzeImageAction
                    AiToolType.SUMMARIZER -> toolsCopy.summarizeAction
                    else -> toolsCopy.generateAction
                }
                val canSubmit = if (tool == AiToolType.IMAGE_UNDERSTANDING) {
                    selectedImageBitmap != null && !isDecodingImage && !isRunning
                } else {
                    inputText.isNotBlank() && !isRunning
                }

                RoyalGoldButton(
                    text = ctaLabel,
                    enabled = canSubmit,
                    loading = isRunning,
                    onClick = ::submitCurrentTool,
                    modifier = Modifier.testTag("tool_submit_button"),
                )
            }

            // Live Result / Error Section
            when (resultState) {
                AiToolResultState.Idle -> Unit

                AiToolResultState.Loading -> {
                    SettingsCardContainer(modifier = Modifier.testTag("tool_loading_card")) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = palette.goldAccent,
                                strokeWidth = 2.4.dp,
                            )
                            Text(
                                text = toolsCopy.generatingStatus,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.goldHighlight,
                            )
                        }
                    }
                }

                is AiToolResultState.Error -> {
                    RoyalErrorBanner(
                        message = resultState.message,
                        retryLabel = toolsCopy.retryAction,
                        onRetry = onRetry,
                    )
                }

                is AiToolResultState.Streaming,
                is AiToolResultState.Success -> {
                    val outputText = when (resultState) {
                        is AiToolResultState.Streaming -> resultState.partialText
                        is AiToolResultState.Success -> resultState.text
                        else -> ""
                    }
                    val streaming = resultState is AiToolResultState.Streaming
                    ToolResultCard(
                        heading = toolsCopy.resultHeading,
                        resultText = outputText,
                        isStreaming = streaming,
                        isSpeaking = isSpeaking,
                        copyLabel = toolsCopy.copyAction,
                        speakLabel = toolsCopy.speakAction,
                        stopLabel = toolsCopy.stopAction,
                        onCopy = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Saddam AI Pro Result", outputText))
                            onShowNotice(toolsCopy.copiedNotice)
                        },
                        onSpeakToggle = {
                            if (isSpeaking) onStopSpeaking() else onSpeakResult(outputText)
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ToolChipSectionLabel(text: String) {
    val palette = LocalRoyalPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = palette.textSecondary,
    )
}

@Composable
private fun ToolOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTagId: String,
) {
    val palette = LocalRoyalPalette.current
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) palette.selectedCard else palette.card.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) palette.goldAccent else palette.borderSubtle,
        ),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTagId),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) palette.goldHighlight else palette.textPrimary,
            )
        }
    }
}

@Composable
private fun TranslatorLanguageBar(
    toolsCopy: AiToolsCopy,
    sourceLang: TranslationLanguage,
    targetLang: TranslationLanguage,
    onSelectSource: (TranslationLanguage) -> Unit,
    onSelectTarget: (TranslationLanguage) -> Unit,
    onSwap: () -> Unit,
    onQuickHiEn: () -> Unit,
    onQuickEnHi: () -> Unit,
) {
    val palette = LocalRoyalPalette.current
    var showSourceMenu by remember { mutableStateOf(false) }
    var showTargetMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Source Language Selector
            Box(modifier = Modifier.weight(1f)) {
                LanguageDropdownTrigger(
                    caption = toolsCopy.translatorFromLabel,
                    language = sourceLang,
                    onClick = { showSourceMenu = true },
                    testTagId = "translator_source_selector",
                )
                DropdownMenu(
                    expanded = showSourceMenu,
                    onDismissRequest = { showSourceMenu = false },
                    containerColor = palette.surface,
                ) {
                    TranslationLanguage.entries.forEach { lang ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${lang.englishName} (${lang.nativeName})",
                                    color = palette.textPrimary,
                                )
                            },
                            onClick = {
                                onSelectSource(lang)
                                showSourceMenu = false
                            },
                        )
                    }
                }
            }

            IconButton(
                onClick = onSwap,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.card)
                    .testTag("translator_swap_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(id = R.string.cd_swap_languages),
                    tint = palette.goldAccent,
                )
            }

            // Target Language Selector
            Box(modifier = Modifier.weight(1f)) {
                LanguageDropdownTrigger(
                    caption = toolsCopy.translatorToLabel,
                    language = targetLang,
                    onClick = { showTargetMenu = true },
                    testTagId = "translator_target_selector",
                )
                DropdownMenu(
                    expanded = showTargetMenu,
                    onDismissRequest = { showTargetMenu = false },
                    containerColor = palette.surface,
                ) {
                    TranslationLanguage.targetOptions.forEach { lang ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${lang.englishName} (${lang.nativeName})",
                                    color = palette.textPrimary,
                                )
                            },
                            onClick = {
                                onSelectTarget(lang)
                                showTargetMenu = false
                            },
                        )
                    }
                }
            }
        }

        // Quick Hindi <-> English presets
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ToolOptionChip(
                label = toolsCopy.translatorQuickHiEn,
                selected = sourceLang == TranslationLanguage.HINDI && targetLang == TranslationLanguage.ENGLISH,
                onClick = onQuickHiEn,
                testTagId = "translator_quick_hi_en",
            )
            ToolOptionChip(
                label = toolsCopy.translatorQuickEnHi,
                selected = sourceLang == TranslationLanguage.ENGLISH && targetLang == TranslationLanguage.HINDI,
                onClick = onQuickEnHi,
                testTagId = "translator_quick_en_hi",
            )
        }
    }
}

@Composable
private fun LanguageDropdownTrigger(
    caption: String,
    language: TranslationLanguage,
    onClick: () -> Unit,
    testTagId: String,
) {
    val palette = LocalRoyalPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.card.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, palette.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTagId),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
                Text(
                    text = language.englishName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.goldHighlight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.goldAccent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ImagePickerSection(
    toolsCopy: AiToolsCopy,
    selectedImageBitmap: Bitmap?,
    isDecodingImage: Boolean,
    onLaunchPicker: () -> Unit,
    onRemoveImage: () -> Unit,
) {
    val palette = LocalRoyalPalette.current

    if (selectedImageBitmap != null) {
        val imageBitmap = remember(selectedImageBitmap) { selectedImageBitmap.asImageBitmap() }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.7f)),
                color = palette.card,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = toolsCopy.imageUploadTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 260.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .testTag("tool_selected_image_preview"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onLaunchPicker,
                    border = BorderStroke(1.dp, palette.goldAccent),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.goldHighlight),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tool_change_image_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = stringResource(id = R.string.cd_pick_image),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = toolsCopy.imageChangeAction)
                }
                OutlinedButton(
                    onClick = onRemoveImage,
                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("tool_remove_image_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(id = R.string.cd_remove_image),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = toolsCopy.imageRemoveAction)
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.card.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(enabled = !isDecodingImage, onClick = onLaunchPicker)
                .testTag("tool_upload_image_button"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isDecodingImage) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = palette.goldAccent,
                        strokeWidth = 2.5.dp,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(palette.goldAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = stringResource(id = R.string.cd_pick_image),
                            tint = palette.goldAccent,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Text(
                    text = toolsCopy.imageUploadTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                )
                Text(
                    text = toolsCopy.imageUploadSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = palette.goldAccent,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = toolsCopy.imagePrivacyNote,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
        )
    }
}

@Composable
private fun ToolResultCard(
    heading: String,
    resultText: String,
    isStreaming: Boolean,
    isSpeaking: Boolean,
    copyLabel: String,
    speakLabel: String,
    stopLabel: String,
    onCopy: () -> Unit,
    onSpeakToggle: () -> Unit,
) {
    val palette = LocalRoyalPalette.current
    SettingsCardContainer(
        highlightBorder = true,
        modifier = Modifier.testTag("tool_result_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = palette.goldAccent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = heading,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.goldHighlight,
                modifier = Modifier.weight(1f),
            )
            if (isStreaming) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = palette.goldAccent,
                    strokeWidth = 2.dp,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = resultText,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
            modifier = Modifier.testTag("tool_result_text"),
        )
        if (!isStreaming) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onSpeakToggle,
                    colors = ButtonDefaults.textButtonColors(contentColor = palette.goldHighlight),
                    modifier = Modifier.testTag("tool_result_speak_button"),
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(text = if (isSpeaking) stopLabel else speakLabel)
                }
                TextButton(
                    onClick = onCopy,
                    colors = ButtonDefaults.textButtonColors(contentColor = palette.goldAccent),
                    modifier = Modifier.testTag("tool_result_copy_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(text = copyLabel)
                }
            }
        }
    }
}
