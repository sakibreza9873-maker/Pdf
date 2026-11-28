package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.engine.FileExportHelper
import com.example.engine.ImageProcessingEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class ResizeInputMode {
    CUSTOM_PIXELS,
    ASPECT_PRESETS,
}

enum class ResizeFitMode(
    val label: String,
    val subtitle: String,
) {
    SMART_FILL("Smart Fill", "Center-crop to match target ratio cleanly"),
    EXACT_SCALE("Exact Scale", "Stretch directly to exact pixel dimensions"),
    FIT_LETTERBOX("Fit & Pad", "Keep full photo inside target frame"),
}

enum class ResizerOutputFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
) {
    PNG("PNG", "png", "image/png"),
    JPG("JPG", "jpg", "image/jpeg"),
    WEBP("WEBP", "webp", "image/webp"),
}

enum class ResizeAspectPreset(
    val label: String,
    val ratioLabel: String,
    val defaultWidth: Int,
    val defaultHeight: Int,
    val ratioValue: Float?,
    val useCase: String,
) {
    ORIGINAL("Original", "Source", 0, 0, null, "Keep natural photo ratio"),
    SQUARE_1_1("Square", "1:1", 1080, 1080, 1f, "Instagram / Avatar"),
    PORTRAIT_4_5("Portrait", "4:5", 1080, 1350, 4f / 5f, "Social Feed"),
    STORY_9_16("Story", "9:16", 1080, 1920, 9f / 16f, "Reels / Shorts"),
    HD_16_9("Widescreen", "16:9", 1920, 1080, 16f / 9f, "YouTube / HD"),
    CLASSIC_4_3("Classic", "4:3", 1600, 1200, 4f / 3f, "Slides / Tablet"),
    PHOTO_3_2("Photo", "3:2", 1800, 1200, 3f / 2f, "DSLR / Print"),
    BANNER_3_1("Banner", "3:1", 1500, 500, 3f, "Header / Cover"),
}

data class ImageResizerUiState(
    val sourceBitmap: Bitmap? = null,
    val sourceDisplayName: String = "",
    val originalWidth: Int = 0,
    val originalHeight: Int = 0,
    val originalBytes: Long = 0L,
    val inputMode: ResizeInputMode = ResizeInputMode.CUSTOM_PIXELS,
    val widthInput: String = "",
    val heightInput: String = "",
    val targetWidth: Int = 0,
    val targetHeight: Int = 0,
    val lockAspectRatio: Boolean = true,
    val selectedPreset: ResizeAspectPreset = ResizeAspectPreset.ORIGINAL,
    val fitMode: ResizeFitMode = ResizeFitMode.SMART_FILL,
    val outputFormat: ResizerOutputFormat = ResizerOutputFormat.PNG,
    val activeScalePercent: Int? = 100,
    val isLoadingImage: Boolean = false,
    val isResizing: Boolean = false,
    val resizedBitmap: Bitmap? = null,
    val resizedFile: File? = null,
    val resizedBytes: Long? = null,
    val outputWidth: Int = 0,
    val outputHeight: Int = 0,
    val isSaving: Boolean = false,
    val validationMessage: String? = null,
    val saveSuccessMessage: String? = null,
    val errorMessage: String? = null,
) {
    val hasValidTargetDimensions: Boolean
        get() = targetWidth in MIN_DIM..MAX_DIM && targetHeight in MIN_DIM..MAX_DIM

    val targetAspectRatio: Float
        get() = if (targetWidth > 0 && targetHeight > 0) {
            targetWidth.toFloat() / targetHeight.toFloat()
        } else if (originalWidth > 0 && originalHeight > 0) {
            originalWidth.toFloat() / originalHeight.toFloat()
        } else {
            1f
        }

    val isAspectRatioChanged: Boolean
        get() {
            if (originalWidth <= 0 || originalHeight <= 0 || targetWidth <= 0 || targetHeight <= 0) return false
            val srcRatio = originalWidth.toFloat() / originalHeight.toFloat()
            val dstRatio = targetWidth.toFloat() / targetHeight.toFloat()
            return abs(srcRatio - dstRatio) > 0.02f
        }

    companion object {
        const val MIN_DIM = 16
        const val MAX_DIM = 4096
    }
}

/**
 * ViewModel for the local ImageResizer component.
 * Performs all bitmap decoding, aspect-ratio computation, high-quality filtered scaling,
 * and file export strictly on background coroutine dispatchers with zero server uploads.
 */
class ImageResizerViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ImageResizerUiState())
    val uiState: StateFlow<ImageResizerUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun loadImage(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isLoadingImage = true,
                errorMessage = null,
                saveSuccessMessage = null,
                validationMessage = null,
                resizedBitmap = null,
                resizedFile = null,
                resizedBytes = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) {
                    val bmp = ImageProcessingEngine.decodeWorkingBitmap(appContext, uri, maxDim = 2400)
                    val displayName = FileExportHelper.getDisplayName(appContext, uri)
                    val sizeBytes = FileExportHelper.getFileSizeBytes(appContext, uri)
                        .takeIf { it > 0L }
                        ?: estimateEncodedBytes(bmp, ResizerOutputFormat.JPG)
                    Triple(bmp, displayName, sizeBytes)
                }
                val (bmp, name, bytes) = loaded
                _uiState.update {
                    it.copy(
                        sourceBitmap = bmp,
                        sourceDisplayName = name,
                        originalWidth = bmp.width,
                        originalHeight = bmp.height,
                        originalBytes = bytes,
                        widthInput = bmp.width.toString(),
                        heightInput = bmp.height.toString(),
                        targetWidth = bmp.width,
                        targetHeight = bmp.height,
                        selectedPreset = ResizeAspectPreset.ORIGINAL,
                        activeScalePercent = 100,
                        isLoadingImage = false,
                        errorMessage = null,
                        validationMessage = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingImage = false,
                        errorMessage = e.localizedMessage ?: "Could not load selected image.",
                    )
                }
            }
        }
    }

    fun loadSampleImage(context: Context) {
        val appContext = context.applicationContext
        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isLoadingImage = true,
                errorMessage = null,
                saveSuccessMessage = null,
                validationMessage = null,
                resizedBitmap = null,
                resizedFile = null,
                resizedBytes = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val (bmp, bytes) = withContext(Dispatchers.IO) {
                    val decoded = BitmapFactory.decodeResource(
                        appContext.resources,
                        R.drawable.img_pg_onboarding_cutout_1795492265192,
                    ) ?: Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888)
                    val estimated = estimateEncodedBytes(decoded, ResizerOutputFormat.JPG)
                    decoded to estimated
                }
                _uiState.update {
                    it.copy(
                        sourceBitmap = bmp,
                        sourceDisplayName = "EveryTool_Studio_Sample.png",
                        originalWidth = bmp.width,
                        originalHeight = bmp.height,
                        originalBytes = bytes,
                        widthInput = bmp.width.toString(),
                        heightInput = bmp.height.toString(),
                        targetWidth = bmp.width,
                        targetHeight = bmp.height,
                        selectedPreset = ResizeAspectPreset.ORIGINAL,
                        activeScalePercent = 100,
                        isLoadingImage = false,
                        errorMessage = null,
                        validationMessage = null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingImage = false,
                        errorMessage = e.localizedMessage ?: "Could not load sample image.",
                    )
                }
            }
        }
    }

    fun setInputMode(mode: ResizeInputMode) {
        _uiState.update {
            it.copy(inputMode = mode, errorMessage = null, saveSuccessMessage = null)
        }
    }

    fun onWidthInputChanged(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(4)
        _uiState.update { state ->
            val parsedW = digitsOnly.toIntOrNull()
            val ratio = activeLockRatio(state)
            if (parsedW == null) {
                state.copy(
                    widthInput = digitsOnly,
                    targetWidth = 0,
                    activeScalePercent = null,
                    validationMessage = "Enter a width between ${ImageResizerUiState.MIN_DIM} and ${ImageResizerUiState.MAX_DIM} px.",
                    resizedBitmap = null,
                    resizedFile = null,
                    resizedBytes = null,
                    saveSuccessMessage = null,
                )
            } else {
                val clampedW = parsedW.coerceIn(ImageResizerUiState.MIN_DIM, ImageResizerUiState.MAX_DIM)
                val updatedH = if (state.lockAspectRatio && ratio > 0f) {
                    (clampedW / ratio).roundToInt()
                        .coerceIn(ImageResizerUiState.MIN_DIM, ImageResizerUiState.MAX_DIM)
                } else {
                    state.targetHeight
                }
                val updatedHeightInput = if (state.lockAspectRatio && ratio > 0f) {
                    updatedH.toString()
                } else {
                    state.heightInput
                }
                val warning = validateBounds(parsedW, updatedH)
                state.copy(
                    widthInput = digitsOnly,
                    heightInput = updatedHeightInput,
                    targetWidth = parsedW,
                    targetHeight = updatedH,
                    activeScalePercent = null,
                    validationMessage = warning,
                    resizedBitmap = null,
                    resizedFile = null,
                    resizedBytes = null,
                    saveSuccessMessage = null,
                )
            }
        }
    }

    fun onHeightInputChanged(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(4)
        _uiState.update { state ->
            val parsedH = digitsOnly.toIntOrNull()
            val ratio = activeLockRatio(state)
            if (parsedH == null) {
                state.copy(
                    heightInput = digitsOnly,
                    targetHeight = 0,
                    activeScalePercent = null,
                    validationMessage = "Enter a height between ${ImageResizerUiState.MIN_DIM} and ${ImageResizerUiState.MAX_DIM} px.",
                    resizedBitmap = null,
                    resizedFile = null,
                    resizedBytes = null,
                    saveSuccessMessage = null,
                )
            } else {
                val clampedH = parsedH.coerceIn(ImageResizerUiState.MIN_DIM, ImageResizerUiState.MAX_DIM)
                val updatedW = if (state.lockAspectRatio && ratio > 0f) {
                    (clampedH * ratio).roundToInt()
                        .coerceIn(ImageResizerUiState.MIN_DIM, ImageResizerUiState.MAX_DIM)
                } else {
                    state.targetWidth
                }
                val updatedWidthInput = if (state.lockAspectRatio && ratio > 0f) {
                    updatedW.toString()
                } else {
                    state.widthInput
                }
                val warning = validateBounds(updatedW, parsedH)
                state.copy(
                    widthInput = updatedWidthInput,
                    heightInput = digitsOnly,
                    targetWidth = updatedW,
                    targetHeight = parsedH,
                    activeScalePercent = null,
                    validationMessage = warning,
                    resizedBitmap = null,
                    resizedFile = null,
                    resizedBytes = null,
                    saveSuccessMessage = null,
                )
            }
        }
    }

    fun toggleAspectRatioLock() {
        _uiState.update { state ->
            val nextLock = !state.lockAspectRatio
            if (nextLock && state.originalWidth > 0 && state.originalHeight > 0 && state.targetWidth > 0) {
                val ratio = state.selectedPreset.ratioValue
                    ?: (state.originalWidth.toFloat() / state.originalHeight.toFloat())
                val snappedH = (state.targetWidth / ratio).roundToInt()
                    .coerceIn(ImageResizerUiState.MIN_DIM, ImageResizerUiState.MAX_DIM)
                state.copy(
                    lockAspectRatio = true,
                    targetHeight = snappedH,
                    heightInput = snappedH.toString(),
                    validationMessage = validateBounds(state.targetWidth, snappedH),
                    resizedBitmap = null,
                    resizedFile = null,
                    resizedBytes = null,
                    saveSuccessMessage = null,
                )
            } else {
                state.copy(lockAspectRatio = nextLock)
            }
        }
    }

    fun swapDimensions() {
        _uiState.update { state ->
            if (state.targetWidth <= 0 || state.targetHeight <= 0) return@update state
            val newW = state.targetHeight
            val newH = state.targetWidth
            state.copy(
                widthInput = newW.toString(),
                heightInput = newH.toString(),
                targetWidth = newW,
                targetHeight = newH,
                activeScalePercent = null,
                validationMessage = validateBounds(newW, newH),
                resizedBitmap = null,
                resizedFile = null,
                resizedBytes = null,
                saveSuccessMessage = null,
            )
        }
    }

    fun applyScalePercent(percent: Int) {
        _uiState.update { state ->
            if (state.originalWidth <= 0 || state.originalHeight <= 0) return@update state
            val baseW = if (state.selectedPreset == ResizeAspectPreset.ORIGINAL) {
                state.originalWidth
            } else {
                state.selectedPreset.defaultWidth
            }
            val baseH = if (state.selectedPreset == ResizeAspectPreset.ORIGINAL) {
                state.originalHeight
            } else {
                state.selectedPreset.defaultHeight
            }
            val factor = percent / 100f
            val newW = (baseW * factor).roundToInt()
                .coerceIn(ImageResizerUiState.MIN_DIM, ImageResizerUiState.MAX_DIM)
            val newH = (baseH * factor).roundToInt()
                .coerceIn(ImageResizerUiState.MIN_DIM, ImageResizerUiState.MAX_DIM)
            state.copy(
                widthInput = newW.toString(),
                heightInput = newH.toString(),
                targetWidth = newW,
                targetHeight = newH,
                activeScalePercent = percent,
                validationMessage = null,
                resizedBitmap = null,
                resizedFile = null,
                resizedBytes = null,
                saveSuccessMessage = null,
            )
        }
    }

    fun selectAspectPreset(preset: ResizeAspectPreset) {
        _uiState.update { state ->
            val newW = if (preset == ResizeAspectPreset.ORIGINAL) {
                state.originalWidth.takeIf { it > 0 } ?: 1080
            } else {
                preset.defaultWidth
            }
            val newH = if (preset == ResizeAspectPreset.ORIGINAL) {
                state.originalHeight.takeIf { it > 0 } ?: 1080
            } else {
                preset.defaultHeight
            }
            state.copy(
                selectedPreset = preset,
                widthInput = newW.toString(),
                heightInput = newH.toString(),
                targetWidth = newW,
                targetHeight = newH,
                lockAspectRatio = true,
                activeScalePercent = 100,
                validationMessage = null,
                resizedBitmap = null,
                resizedFile = null,
                resizedBytes = null,
                saveSuccessMessage = null,
            )
        }
    }

    fun resetToOriginalDimensions() {
        _uiState.update { state ->
            if (state.originalWidth <= 0 || state.originalHeight <= 0) return@update state
            state.copy(
                selectedPreset = ResizeAspectPreset.ORIGINAL,
                widthInput = state.originalWidth.toString(),
                heightInput = state.originalHeight.toString(),
                targetWidth = state.originalWidth,
                targetHeight = state.originalHeight,
                lockAspectRatio = true,
                activeScalePercent = 100,
                validationMessage = null,
                resizedBitmap = null,
                resizedFile = null,
                resizedBytes = null,
                saveSuccessMessage = null,
            )
        }
    }

    fun setFitMode(fitMode: ResizeFitMode) {
        _uiState.update {
            it.copy(
                fitMode = fitMode,
                resizedBitmap = null,
                resizedFile = null,
                resizedBytes = null,
                saveSuccessMessage = null,
            )
        }
    }

    fun setOutputFormat(format: ResizerOutputFormat) {
        _uiState.update {
            it.copy(
                outputFormat = format,
                resizedBitmap = null,
                resizedFile = null,
                resizedBytes = null,
                saveSuccessMessage = null,
            )
        }
    }

    fun resizeImage(
        context: Context,
        onCompleteHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val state = _uiState.value
        val source = state.sourceBitmap ?: return
        if (!state.hasValidTargetDimensions) {
            onErrorHaptic()
            _uiState.update {
                it.copy(
                    validationMessage = "Dimensions must be between ${ImageResizerUiState.MIN_DIM} and ${ImageResizerUiState.MAX_DIM} px.",
                )
            }
            return
        }

        val appContext = context.applicationContext
        val targetW = state.targetWidth
        val targetH = state.targetHeight
        val fitMode = state.fitMode
        val format = state.outputFormat

        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isResizing = true,
                errorMessage = null,
                saveSuccessMessage = null,
            )
        }

        activeJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) {
                    ensureActive()
                    val resizedBmp = renderResizedBitmap(source, targetW, targetH, fitMode, format)
                    ensureActive()
                    val outFile = FileExportHelper.createTempFile(appContext, "resized", format.extension)
                    FileOutputStream(outFile).use { stream ->
                        resizedBmp.compress(resolveCompressFormat(format), 94, stream)
                    }
                    ensureActive()
                    Triple(resizedBmp, outFile, outFile.length())
                }
                val (bmp, file, sizeBytes) = result
                _uiState.update {
                    it.copy(
                        isResizing = false,
                        resizedBitmap = bmp,
                        resizedFile = file,
                        resizedBytes = sizeBytes,
                        outputWidth = bmp.width,
                        outputHeight = bmp.height,
                        errorMessage = null,
                    )
                }
                onCompleteHaptic()
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isResizing = false) }
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isResizing = false,
                        errorMessage = e.localizedMessage ?: "Failed to resize image locally.",
                    )
                }
            }
        }
    }

    fun cancelResizing() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update { it.copy(isResizing = false) }
    }

    fun saveResizedToGallery(
        context: Context,
        onSuccessHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val file = _uiState.value.resizedFile ?: return
        val format = _uiState.value.outputFormat
        val appContext = context.applicationContext

        _uiState.update { it.copy(isSaving = true, errorMessage = null, saveSuccessMessage = null) }
        viewModelScope.launch {
            try {
                val saveResult = withContext(Dispatchers.IO) {
                    FileExportHelper.saveFileToDevice(appContext, file, format.mimeType)
                }
                saveResult
                    .onSuccess { savedMsg ->
                        onSuccessHaptic()
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                saveSuccessMessage = "$savedMsg (${it.outputWidth}×${it.outputHeight} ${format.label})",
                                errorMessage = null,
                            )
                        }
                    }
                    .onFailure { err ->
                        onErrorHaptic()
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                errorMessage = err.localizedMessage ?: "Could not save resized image to gallery.",
                            )
                        }
                    }
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.localizedMessage ?: "Could not save resized image.",
                    )
                }
            }
        }
    }

    fun shareResizedImage(context: Context) {
        val file = _uiState.value.resizedFile ?: return
        val format = _uiState.value.outputFormat
        FileExportHelper.shareFile(
            context = context,
            file = file,
            mimeType = format.mimeType,
            chooserTitle = "Share Resized Image (${_uiState.value.outputWidth}×${_uiState.value.outputHeight})",
        ).onFailure { err ->
            _uiState.update {
                it.copy(errorMessage = err.localizedMessage ?: "Could not open share sheet.")
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun cleanupTempFiles(context: Context) {
        FileExportHelper.cleanupTempFiles(context.applicationContext)
    }

    override fun onCleared() {
        activeJob?.cancel()
        super.onCleared()
    }

    private fun activeLockRatio(state: ImageResizerUiState): Float {
        state.selectedPreset.ratioValue?.let { return it }
        return if (state.originalWidth > 0 && state.originalHeight > 0) {
            state.originalWidth.toFloat() / state.originalHeight.toFloat()
        } else {
            1f
        }
    }

    private fun validateBounds(w: Int, h: Int): String? {
        return when {
            w < ImageResizerUiState.MIN_DIM || w > ImageResizerUiState.MAX_DIM ->
                "Width must be between ${ImageResizerUiState.MIN_DIM} and ${ImageResizerUiState.MAX_DIM} px."
            h < ImageResizerUiState.MIN_DIM || h > ImageResizerUiState.MAX_DIM ->
                "Height must be between ${ImageResizerUiState.MIN_DIM} and ${ImageResizerUiState.MAX_DIM} px."
            else -> null
        }
    }

    private fun renderResizedBitmap(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        fitMode: ResizeFitMode,
        format: ResizerOutputFormat,
    ): Bitmap {
        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        if (format == ResizerOutputFormat.JPG) {
            canvas.drawColor(Color.WHITE)
        } else if (fitMode == ResizeFitMode.FIT_LETTERBOX) {
            canvas.drawColor(Color.TRANSPARENT)
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

        when (fitMode) {
            ResizeFitMode.EXACT_SCALE -> {
                val dst = RectF(0f, 0f, targetWidth.toFloat(), targetHeight.toFloat())
                canvas.drawBitmap(source, null, dst, paint)
            }

            ResizeFitMode.SMART_FILL -> {
                val srcW = source.width.toFloat()
                val srcH = source.height.toFloat()
                val scale = max(targetWidth / srcW, targetHeight / srcH)
                val cropW = (targetWidth / scale).roundToInt().coerceIn(1, source.width)
                val cropH = (targetHeight / scale).roundToInt().coerceIn(1, source.height)
                val left = ((source.width - cropW) / 2).coerceAtLeast(0)
                val top = ((source.height - cropH) / 2).coerceAtLeast(0)
                val srcRect = Rect(left, top, left + cropW, top + cropH)
                val dstRect = RectF(0f, 0f, targetWidth.toFloat(), targetHeight.toFloat())
                canvas.drawBitmap(source, srcRect, dstRect, paint)
            }

            ResizeFitMode.FIT_LETTERBOX -> {
                val srcW = source.width.toFloat()
                val srcH = source.height.toFloat()
                val scale = min(targetWidth / srcW, targetHeight / srcH)
                val drawW = srcW * scale
                val drawH = srcH * scale
                val left = (targetWidth - drawW) / 2f
                val top = (targetHeight - drawH) / 2f
                val dstRect = RectF(left, top, left + drawW, top + drawH)
                canvas.drawBitmap(source, null, dstRect, paint)
            }
        }
        return output
    }

    private fun estimateEncodedBytes(bitmap: Bitmap, format: ResizerOutputFormat): Long {
        val baos = ByteArrayOutputStream()
        bitmap.compress(resolveCompressFormat(format), 92, baos)
        return baos.size().toLong()
    }

    private fun resolveCompressFormat(format: ResizerOutputFormat): Bitmap.CompressFormat {
        return when (format) {
            ResizerOutputFormat.PNG -> Bitmap.CompressFormat.PNG
            ResizerOutputFormat.JPG -> Bitmap.CompressFormat.JPEG
            ResizerOutputFormat.WEBP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }
        }
    }
}
