package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiToolType
import com.example.ai.SaddamAiService
import com.example.ai.mapAiErrorMessage
import com.example.core.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "AiToolsViewModel"
private const val MAX_IMAGE_DIMENSION_PX = 1536

sealed interface AiToolResultState {
    data object Idle : AiToolResultState
    data object Loading : AiToolResultState
    data class Streaming(val partialText: String) : AiToolResultState
    data class Success(val text: String) : AiToolResultState
    data class Error(val message: String) : AiToolResultState
}

internal fun computeSampleSize(width: Int, height: Int, maxDim: Int = MAX_IMAGE_DIMENSION_PX): Int {
    if (width <= 0 || height <= 0 || maxDim <= 0) return 1
    var inSampleSize = 1
    val longest = max(width, height)
    while (longest / (inSampleSize * 2) >= maxDim) {
        inSampleSize *= 2
    }
    return inSampleSize
}

/**
 * Decodes and downscales a user-selected image URI strictly in memory so payloads stay well under
 * Gemini's 20MB inline media limit while protecting user privacy (nothing is written to disk).
 */
suspend fun decodeToolImageBitmap(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = MAX_IMAGE_DIMENSION_PX,
): Result<Bitmap> = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: error("Could not read the selected image.")

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            error("Selected file is not a supported image.")
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: error("Failed to decode the selected image.")

        val longest = max(decoded.width, decoded.height)
        if (longest <= maxDimensionPx) {
            decoded
        } else {
            val scale = maxDimensionPx.toFloat() / longest.toFloat()
            val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
            if (scaled !== decoded) {
                decoded.recycle()
            }
            scaled
        }
    }
}

class AiToolsViewModel(
    private val aiService: SaddamAiService,
) : ViewModel() {

    private data class LastToolRequest(
        val prompt: String,
        val language: AppLanguage,
        val image: Bitmap?,
    )

    private val _selectedTool = MutableStateFlow<AiToolType?>(null)
    val selectedTool: StateFlow<AiToolType?> = _selectedTool.asStateFlow()

    private val _resultState = MutableStateFlow<AiToolResultState>(AiToolResultState.Idle)
    val resultState: StateFlow<AiToolResultState> = _resultState.asStateFlow()

    private val _selectedImageBitmap = MutableStateFlow<Bitmap?>(null)
    val selectedImageBitmap: StateFlow<Bitmap?> = _selectedImageBitmap.asStateFlow()

    private val _isDecodingImage = MutableStateFlow(false)
    val isDecodingImage: StateFlow<Boolean> = _isDecodingImage.asStateFlow()

    private var activeJob: Job? = null
    private var lastRequest: LastToolRequest? = null

    fun openTool(tool: AiToolType) {
        if (_selectedTool.value != tool) {
            cancelAndResetResult()
            _selectedTool.value = tool
        }
    }

    fun closeTool() {
        cancelAndResetResult()
        _selectedTool.value = null
    }

    fun clearResult() {
        cancelAndResetResult()
    }

    fun loadPickedImage(context: Context, uri: Uri, language: AppLanguage) {
        viewModelScope.launch {
            _isDecodingImage.value = true
            val decoded = decodeToolImageBitmap(context, uri)
            _isDecodingImage.value = false
            decoded.onSuccess { bitmap ->
                _selectedImageBitmap.value = bitmap
                if (_resultState.value is AiToolResultState.Error) {
                    _resultState.value = AiToolResultState.Idle
                }
            }.onFailure { error ->
                Log.e(TAG, "Image decode failed", error)
                _resultState.value = AiToolResultState.Error(
                    if (language == AppLanguage.HINDI) {
                        "चुनी गई छवि लोड नहीं हो सकी। कृपया कोई अन्य फोटो चुनें।"
                    } else {
                        error.localizedMessage ?: "Could not load the selected image. Please try another photo."
                    },
                )
            }
        }
    }

    fun clearSelectedImage() {
        _selectedImageBitmap.value = null
        if (lastRequest?.image != null) {
            lastRequest = null
        }
    }

    fun runTool(
        prompt: String,
        language: AppLanguage,
        image: Bitmap? = null,
    ) {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty()) return

        activeJob?.cancel()
        val request = LastToolRequest(prompt = cleaned, language = language, image = image)
        lastRequest = request

        activeJob = viewModelScope.launch {
            _resultState.value = AiToolResultState.Loading
            try {
                val reply = aiService.streamToolResponse(
                    prompt = cleaned,
                    language = language,
                    image = image,
                    onAttemptReset = {
                        _resultState.value = AiToolResultState.Loading
                    },
                    onStreamUpdate = { partial ->
                        if (partial.isNotBlank()) {
                            _resultState.value = AiToolResultState.Streaming(partial)
                        }
                    },
                )
                if (reply.isNotBlank()) {
                    _resultState.value = AiToolResultState.Success(reply)
                } else {
                    _resultState.value = AiToolResultState.Error(
                        if (language == AppLanguage.HINDI) {
                            "AI से कोई उत्तर प्राप्त नहीं हुआ। कृपया पुनः प्रयास करें।"
                        } else {
                            "Saddam AI Pro returned an empty response. Please try again."
                        },
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Tool request timed out", e)
                _resultState.value = AiToolResultState.Error(mapAiErrorMessage(e, language))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Tool generation failed", e)
                _resultState.value = AiToolResultState.Error(mapAiErrorMessage(e, language))
            }
        }
    }

    fun retryLastRequest() {
        val req = lastRequest ?: return
        runTool(prompt = req.prompt, language = req.language, image = req.image)
    }

    private fun cancelAndResetResult() {
        activeJob?.cancel()
        activeJob = null
        lastRequest = null
        _resultState.value = AiToolResultState.Idle
    }
}
