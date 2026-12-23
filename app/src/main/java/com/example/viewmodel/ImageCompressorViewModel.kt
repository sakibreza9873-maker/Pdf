package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.engine.CropAspectPreset
import com.example.engine.FileExportHelper
import com.example.engine.ImageProcessingEngine
import com.example.engine.ImageTransformEngine
import com.example.engine.NormalizedCropRect
import com.example.engine.PhotoFilterEngine
import com.example.engine.PhotoFilterPreset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
import kotlin.math.max
import kotlin.math.roundToInt

enum class CompressionMode {
    QUALITY_PERCENT,
    TARGET_SIZE_KB,
}

enum class CompressorOutputFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
) {
    JPG("JPG", "jpg", "image/jpeg"),
    WEBP("WEBP", "webp", "image/webp"),
}

data class ImageCompressorUiState(
    val sourceBitmap: Bitmap? = null,
    val sourceDisplayName: String = "",
    val originalBytes: Long = 0L,
    val originalWidth: Int = 0,
    val originalHeight: Int = 0,
    val mode: CompressionMode = CompressionMode.QUALITY_PERCENT,
    val qualityPercent: Int = 75,
    val targetSizeKb: Int = 250,
    val outputFormat: CompressorOutputFormat = CompressorOutputFormat.JPG,
    val filterPreset: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
    val brightness: Float = 0f,
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val cropAspectPreset: CropAspectPreset = CropAspectPreset.ORIGINAL,
    val cropRect: NormalizedCropRect = NormalizedCropRect(),
    val isCropModeActive: Boolean = false,
    val orientedPreviewBitmap: Bitmap? = null,
    val croppedPreviewBitmap: Bitmap? = null,
    val isLoadingImage: Boolean = false,
    val isCompressing: Boolean = false,
    val compressionProgress: Float = 0f,
    val statusMessage: String = "",
    val compressedFile: File? = null,
    val compressedBitmap: Bitmap? = null,
    val compressedBytes: Long? = null,
    val estimatedBytes: Long? = null,
    val achievedQuality: Int? = null,
    val outputWidth: Int = 0,
    val outputHeight: Int = 0,
    val isSaving: Boolean = false,
    val saveSuccessMessage: String? = null,
    val errorMessage: String? = null,
) {
    val hasVisualAdjustments: Boolean
        get() = PhotoFilterEngine.hasAdjustments(filterPreset, brightness)

    val hasTransformAdjustments: Boolean
        get() = ImageTransformEngine.hasTransform(rotationDegrees, flipHorizontal, cropRect)

    val hasAnyEdits: Boolean
        get() = hasVisualAdjustments || hasTransformAdjustments

    val previewOutputWidth: Int
        get() = ImageTransformEngine.computeOutputDimensions(
            originalWidth,
            originalHeight,
            rotationDegrees,
            cropRect,
        ).first

    val previewOutputHeight: Int
        get() = ImageTransformEngine.computeOutputDimensions(
            originalWidth,
            originalHeight,
            rotationDegrees,
            cropRect,
        ).second

    val savingsPercent: Int?
        get() {
            val after = compressedBytes ?: return null
            if (originalBytes <= 0L) return null
            val saved = ((originalBytes - after).toDouble() / originalBytes.toDouble()) * 100.0
            return saved.roundToInt()
        }
}

/**
 * ViewModel for the Image Compressor screen.
 * Executes image decoding, quality/target-KB binary-search compression, and export
 * strictly on background coroutine dispatchers so the Compose UI stays responsive.
 */
class ImageCompressorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ImageCompressorUiState())
    val uiState: StateFlow<ImageCompressorUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var estimateJob: Job? = null
    private var previewJob: Job? = null

    fun loadImage(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isLoadingImage = true,
                errorMessage = null,
                saveSuccessMessage = null,
                compressedFile = null,
                compressedBitmap = null,
                compressedBytes = null,
                achievedQuality = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) {
                    val bmp = ImageProcessingEngine.decodeWorkingBitmap(appContext, uri, maxDim = 2048)
                    val displayName = FileExportHelper.getDisplayName(appContext, uri)
                    val sizeBytes = FileExportHelper.getFileSizeBytes(appContext, uri)
                        .takeIf { it > 0L }
                        ?: estimateEncodedBytes(bmp, CompressorOutputFormat.JPG, 95)
                    Triple(bmp, displayName, sizeBytes)
                }
                val (bmp, name, bytes) = loaded
                val suggestedTargetKb = max(60, ((bytes / 1024L) * 0.45f).roundToInt()).coerceIn(60, 2048)
                _uiState.update {
                    it.copy(
                        sourceBitmap = bmp,
                        sourceDisplayName = name,
                        originalBytes = bytes,
                        originalWidth = bmp.width,
                        originalHeight = bmp.height,
                        targetSizeKb = suggestedTargetKb,
                        filterPreset = PhotoFilterPreset.ORIGINAL,
                        brightness = 0f,
                        rotationDegrees = 0,
                        flipHorizontal = false,
                        cropAspectPreset = CropAspectPreset.ORIGINAL,
                        cropRect = NormalizedCropRect(),
                        isCropModeActive = false,
                        orientedPreviewBitmap = null,
                        croppedPreviewBitmap = null,
                        estimatedBytes = null,
                        outputWidth = 0,
                        outputHeight = 0,
                        isLoadingImage = false,
                        errorMessage = null,
                    )
                }
                scheduleSizeEstimate()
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
                compressedFile = null,
                compressedBitmap = null,
                compressedBytes = null,
                achievedQuality = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val (bmp, bytes) = withContext(Dispatchers.IO) {
                    val decoded = BitmapFactory.decodeResource(
                        appContext.resources,
                        R.drawable.img_pg_onboarding_cutout_1795492265192,
                    ) ?: Bitmap.createBitmap(1024, 1024, Bitmap.Config.ARGB_8888)
                    val estimated = estimateEncodedBytes(decoded, CompressorOutputFormat.JPG, 96)
                    decoded to estimated
                }
                val suggestedKb = max(50, ((bytes / 1024L) * 0.40f).roundToInt()).coerceIn(50, 1200)
                _uiState.update {
                    it.copy(
                        sourceBitmap = bmp,
                        sourceDisplayName = "studio_sample.jpg",
                        originalBytes = bytes,
                        originalWidth = bmp.width,
                        originalHeight = bmp.height,
                        targetSizeKb = suggestedKb,
                        filterPreset = PhotoFilterPreset.ORIGINAL,
                        brightness = 0f,
                        rotationDegrees = 0,
                        flipHorizontal = false,
                        cropAspectPreset = CropAspectPreset.ORIGINAL,
                        cropRect = NormalizedCropRect(),
                        isCropModeActive = false,
                        orientedPreviewBitmap = null,
                        croppedPreviewBitmap = null,
                        estimatedBytes = null,
                        outputWidth = 0,
                        outputHeight = 0,
                        isLoadingImage = false,
                        errorMessage = null,
                    )
                }
                scheduleSizeEstimate()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingImage = false,
                        errorMessage = e.localizedMessage ?: "Unable to load sample image.",
                    )
                }
            }
        }
    }

    fun selectMode(mode: CompressionMode) {
        _uiState.update { it.copy(mode = mode, saveSuccessMessage = null) }
        scheduleSizeEstimate()
    }

    fun updateQualityPercent(percent: Int) {
        _uiState.update { it.copy(qualityPercent = percent.coerceIn(10, 100), saveSuccessMessage = null) }
        scheduleSizeEstimate()
    }

    fun updateTargetSizeKb(kb: Int) {
        _uiState.update { it.copy(targetSizeKb = kb.coerceIn(30, 4096), saveSuccessMessage = null) }
        scheduleSizeEstimate()
    }

    fun selectOutputFormat(format: CompressorOutputFormat) {
        _uiState.update { it.copy(outputFormat = format, saveSuccessMessage = null) }
        scheduleSizeEstimate()
    }

    fun selectFilterPreset(preset: PhotoFilterPreset) {
        _uiState.update {
            it.copy(
                filterPreset = preset,
                compressedFile = null,
                compressedBitmap = null,
                compressedBytes = null,
                achievedQuality = null,
                outputWidth = 0,
                outputHeight = 0,
                saveSuccessMessage = null,
            )
        }
        scheduleSizeEstimate()
    }

    fun updateBrightness(value: Float) {
        val clamped = value.coerceIn(-0.5f, 0.5f)
        _uiState.update {
            it.copy(
                brightness = clamped,
                compressedFile = null,
                compressedBitmap = null,
                compressedBytes = null,
                achievedQuality = null,
                outputWidth = 0,
                outputHeight = 0,
                saveSuccessMessage = null,
            )
        }
        scheduleSizeEstimate()
    }

    fun resetPhotoEffects() {
        _uiState.update {
            it.copy(
                filterPreset = PhotoFilterPreset.ORIGINAL,
                brightness = 0f,
                compressedFile = null,
                compressedBitmap = null,
                compressedBytes = null,
                achievedQuality = null,
                outputWidth = 0,
                outputHeight = 0,
                saveSuccessMessage = null,
            )
        }
        scheduleSizeEstimate()
    }

    fun rotateLeft() {
        applyRotationDelta(-90)
    }

    fun rotateRight() {
        applyRotationDelta(90)
    }

    private fun applyRotationDelta(delta: Int) {
        _uiState.update { state ->
            val nextRot = ImageTransformEngine.normalizeRotation(state.rotationDegrees + delta)
            val (rotW, rotH) = ImageTransformEngine.rotatedDimensions(
                state.originalWidth,
                state.originalHeight,
                nextRot,
            )
            val nextRatio = state.cropAspectPreset.ratio
            val (nextPreset, nextCrop) = when {
                nextRatio != null -> state.cropAspectPreset to ImageTransformEngine.computeAspectCropRect(rotW, rotH, nextRatio)
                state.cropAspectPreset == CropAspectPreset.FREE -> CropAspectPreset.ORIGINAL to NormalizedCropRect()
                else -> state.cropAspectPreset to NormalizedCropRect()
            }
            state.copy(
                rotationDegrees = nextRot,
                cropAspectPreset = nextPreset,
                cropRect = nextCrop,
                compressedFile = null,
                compressedBitmap = null,
                compressedBytes = null,
                achievedQuality = null,
                outputWidth = 0,
                outputHeight = 0,
                saveSuccessMessage = null,
            )
        }
        refreshTransformPreviews(immediate = true)
        scheduleSizeEstimate()
    }

    fun toggleFlipHorizontal() {
        _uiState.update { state ->
            val mirroredCrop = if (state.cropRect.isFullFrame) {
                state.cropRect
            } else {
                NormalizedCropRect(
                    left = (1f - state.cropRect.right).coerceIn(0f, 1f),
                    top = state.cropRect.top,
                    right = (1f - state.cropRect.left).coerceIn(0f, 1f),
                    bottom = state.cropRect.bottom,
                )
            }
            state.copy(
                flipHorizontal = !state.flipHorizontal,
                cropRect = mirroredCrop,
                compressedFile = null,
                compressedBitmap = null,
                compressedBytes = null,
                achievedQuality = null,
                outputWidth = 0,
                outputHeight = 0,
                saveSuccessMessage = null,
            )
        }
        refreshTransformPreviews(immediate = true)
        scheduleSizeEstimate()
    }

    fun selectCropPreset(preset: CropAspectPreset) {
        _uiState.update { state ->
            val (rotW, rotH) = ImageTransformEngine.rotatedDimensions(
                state.originalWidth,
                state.originalHeight,
                state.rotationDegrees,
            )
            val nextCrop = when {
                preset == CropAspectPreset.ORIGINAL -> NormalizedCropRect()
                preset.ratio != null -> ImageTransformEngine.computeAspectCropRect(rotW, rotH, preset.ratio)
                else -> {
                    if (state.cropRect.isFullFrame) {
                        NormalizedCropRect(left = 0.08f, top = 0.08f, right = 0.92f, bottom = 0.92f)
                    } else {
                        state.cropRect
                    }
                }
            }
            state.copy(
                cropAspectPreset = preset,
                cropRect = nextCrop,
                isCropModeActive = preset != CropAspectPreset.ORIGINAL,
                compressedFile = null,
                compressedBitmap = null,
                compressedBytes = null,
                achievedQuality = null,
                outputWidth = 0,
                outputHeight = 0,
                saveSuccessMessage = null,
            )
        }
        refreshTransformPreviews(immediate = true)
        scheduleSizeEstimate()
    }

    fun updateCropRect(rect: NormalizedCropRect) {
        val clamped = ImageTransformEngine.clampCropRect(rect.left, rect.top, rect.right, rect.bottom)
        _uiState.update { state ->
            val nextPreset = if (state.cropAspectPreset == CropAspectPreset.ORIGINAL && !clamped.isFullFrame) {
                CropAspectPreset.FREE
            } else {
                state.cropAspectPreset
            }
            state.copy(
                cropAspectPreset = nextPreset,
                cropRect = clamped,
                compressedFile = null,
                compressedBitmap = null,
                compressedBytes = null,
                achievedQuality = null,
                outputWidth = 0,
                outputHeight = 0,
                saveSuccessMessage = null,
            )
        }
        refreshTransformPreviews(immediate = false)
        scheduleSizeEstimate()
    }

    fun setCropModeActive(active: Boolean) {
        _uiState.update { state ->
            val nextCrop = if (active && state.cropRect.isFullFrame && state.cropAspectPreset == CropAspectPreset.ORIGINAL) {
                NormalizedCropRect(left = 0.08f, top = 0.08f, right = 0.92f, bottom = 0.92f)
            } else {
                state.cropRect
            }
            val nextPreset = if (active && state.cropAspectPreset == CropAspectPreset.ORIGINAL) {
                CropAspectPreset.FREE
            } else {
                state.cropAspectPreset
            }
            state.copy(
                isCropModeActive = active,
                cropAspectPreset = nextPreset,
                cropRect = nextCrop,
                compressedFile = if (active) null else state.compressedFile,
                compressedBitmap = if (active) null else state.compressedBitmap,
                compressedBytes = if (active) null else state.compressedBytes,
                achievedQuality = if (active) null else state.achievedQuality,
                outputWidth = if (active) 0 else state.outputWidth,
                outputHeight = if (active) 0 else state.outputHeight,
                saveSuccessMessage = null,
            )
        }
        refreshTransformPreviews(immediate = true)
        scheduleSizeEstimate()
    }

    fun resetTransform() {
        _uiState.update {
            it.copy(
                rotationDegrees = 0,
                flipHorizontal = false,
                cropAspectPreset = CropAspectPreset.ORIGINAL,
                cropRect = NormalizedCropRect(),
                isCropModeActive = false,
                orientedPreviewBitmap = null,
                croppedPreviewBitmap = null,
                compressedFile = null,
                compressedBitmap = null,
                compressedBytes = null,
                achievedQuality = null,
                outputWidth = 0,
                outputHeight = 0,
                saveSuccessMessage = null,
            )
        }
        scheduleSizeEstimate()
    }

    private fun refreshTransformPreviews(immediate: Boolean) {
        val snapshot = _uiState.value
        val source = snapshot.sourceBitmap ?: return
        previewJob?.cancel()
        if (!snapshot.hasTransformAdjustments) {
            _uiState.update { it.copy(orientedPreviewBitmap = null, croppedPreviewBitmap = null) }
            return
        }
        previewJob = viewModelScope.launch {
            if (!immediate) delay(90L)
            val (oriented, cropped) = withContext(Dispatchers.Default) {
                ensureActive()
                val previewBase = ImageTransformEngine.downscaleForPreview(source, maxEdge = 1080)
                val orientedBmp = if (snapshot.rotationDegrees != 0 || snapshot.flipHorizontal) {
                    ImageTransformEngine.applyOrientation(
                        source = previewBase,
                        rotationDegrees = snapshot.rotationDegrees,
                        flipHorizontal = snapshot.flipHorizontal,
                    )
                } else {
                    null
                }
                ensureActive()
                val baseForCrop = orientedBmp ?: previewBase
                val croppedBmp = if (!snapshot.cropRect.isFullFrame) {
                    val px = ImageTransformEngine.computePixelCropRect(
                        baseForCrop.width,
                        baseForCrop.height,
                        snapshot.cropRect,
                    )
                    Bitmap.createBitmap(baseForCrop, px[0], px[1], px[2], px[3])
                } else {
                    null
                }
                orientedBmp to croppedBmp
            }
            _uiState.update {
                it.copy(
                    orientedPreviewBitmap = oriented,
                    croppedPreviewBitmap = cropped,
                )
            }
        }
    }

    private fun buildEditedFullResBitmap(source: Bitmap, snapshot: ImageCompressorUiState): Bitmap {
        val transformed = if (snapshot.hasTransformAdjustments) {
            ImageTransformEngine.applyTransform(
                source = source,
                rotationDegrees = snapshot.rotationDegrees,
                flipHorizontal = snapshot.flipHorizontal,
                cropRect = snapshot.cropRect,
            )
        } else {
            source
        }
        val needsFilter = PhotoFilterEngine.hasAdjustments(snapshot.filterPreset, snapshot.brightness)
        if (!needsFilter) return transformed
        return try {
            PhotoFilterEngine.applyToBitmap(
                source = transformed,
                preset = snapshot.filterPreset,
                brightness = snapshot.brightness,
            )
        } finally {
            if (transformed !== source) transformed.recycle()
        }
    }

    private fun scheduleSizeEstimate() {
        val snapshot = _uiState.value
        val source = snapshot.sourceBitmap ?: return
        if (snapshot.mode == CompressionMode.TARGET_SIZE_KB) {
            _uiState.update { it.copy(estimatedBytes = snapshot.targetSizeKb * 1024L) }
            return
        }
        estimateJob?.cancel()
        estimateJob = viewModelScope.launch {
            delay(160L)
            val est = withContext(Dispatchers.Default) {
                ensureActive()
                val targetBmp = buildEditedFullResBitmap(source, snapshot)
                try {
                    ensureActive()
                    estimateEncodedBytes(targetBmp, snapshot.outputFormat, snapshot.qualityPercent)
                } finally {
                    if (targetBmp !== source) targetBmp.recycle()
                }
            }
            _uiState.update { it.copy(estimatedBytes = est) }
        }
    }

    fun cancelCompression() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update {
            it.copy(
                isCompressing = false,
                compressionProgress = 0f,
                statusMessage = "",
            )
        }
    }

    fun compressImage(context: Context, onCompleteHaptic: () -> Unit = {}) {
        val appContext = context.applicationContext
        val snapshot = _uiState.value
        val source = snapshot.sourceBitmap ?: return

        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isCropModeActive = false,
                isCompressing = true,
                compressionProgress = 0.12f,
                statusMessage = "Preparing on-device compression…",
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }

        activeJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) {
                    ensureActive()
                    val format = snapshot.outputFormat
                    val workingSource = if (snapshot.hasAnyEdits) {
                        val stepLabel = when {
                            snapshot.hasTransformAdjustments && snapshot.hasVisualAdjustments ->
                                "Applying crop, rotation & photo effects…"
                            snapshot.hasTransformAdjustments -> "Applying crop & rotation…"
                            else -> "Applying photo filter & brightness…"
                        }
                        updateProgress(0.22f, stepLabel)
                        buildEditedFullResBitmap(source, snapshot)
                    } else {
                        source
                    }
                    val encodedResult = try {
                        when (snapshot.mode) {
                            CompressionMode.QUALITY_PERCENT -> {
                                updateProgress(0.45f, "Encoding ${format.label} at ${snapshot.qualityPercent}% quality…")
                                val bytes = encodeToByteArray(workingSource, format, snapshot.qualityPercent)
                                ensureActive()
                                EncodedPayload(
                                    bytes = bytes,
                                    quality = snapshot.qualityPercent,
                                    width = workingSource.width,
                                    height = workingSource.height,
                                )
                            }

                            CompressionMode.TARGET_SIZE_KB -> {
                                compressToTargetKilobytes(
                                    source = workingSource,
                                    format = format,
                                    targetBytes = snapshot.targetSizeKb * 1024L,
                                    onStep = { prog, msg -> updateProgress(prog, msg) },
                                )
                            }
                        }
                    } finally {
                        if (workingSource !== source) workingSource.recycle()
                    }

                    ensureActive()
                    updateProgress(0.88f, "Writing compressed output locally…")

                    val outFile = withContext(Dispatchers.IO) {
                        val file = FileExportHelper.createTempFile(appContext, "everytool_compressed", format.extension)
                        FileOutputStream(file).use { it.write(encodedResult.bytes) }
                        file
                    }

                    val previewBmp = BitmapFactory.decodeByteArray(
                        encodedResult.bytes,
                        0,
                        encodedResult.bytes.size,
                    )

                    CompressionOutput(
                        file = outFile,
                        previewBitmap = previewBmp,
                        sizeBytes = encodedResult.bytes.size.toLong(),
                        achievedQuality = encodedResult.quality,
                        width = encodedResult.width,
                        height = encodedResult.height,
                    )
                }

                _uiState.update {
                    it.copy(
                        isCompressing = false,
                        compressionProgress = 1f,
                        statusMessage = "Compression complete",
                        compressedFile = result.file,
                        compressedBitmap = result.previewBitmap,
                        compressedBytes = result.sizeBytes,
                        achievedQuality = result.achievedQuality,
                        outputWidth = result.width,
                        outputHeight = result.height,
                        errorMessage = null,
                    )
                }
                onCompleteHaptic()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCompressing = false,
                        compressionProgress = 0f,
                        statusMessage = "",
                        errorMessage = e.localizedMessage ?: "Compression failed. Please try again.",
                    )
                }
            }
        }
    }

    fun saveCompressedToGallery(context: Context, onSuccessHaptic: () -> Unit = {}) {
        val appContext = context.applicationContext
        val state = _uiState.value
        val file = state.compressedFile ?: return
        if (!file.exists()) {
            _uiState.update { it.copy(errorMessage = "Compressed file expired. Please compress again.") }
            return
        }

        _uiState.update { it.copy(isSaving = true, errorMessage = null, saveSuccessMessage = null) }
        viewModelScope.launch {
            val res = FileExportHelper.saveFileToDevice(appContext, file, state.outputFormat.mimeType)
            res.onSuccess { msg ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveSuccessMessage = msg,
                        errorMessage = null,
                    )
                }
                onSuccessHaptic()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = err.localizedMessage ?: "Failed to save image to gallery.",
                    )
                }
            }
        }
    }

    fun shareCompressedImage(context: Context) {
        val state = _uiState.value
        val file = state.compressedFile ?: return
        if (!file.exists()) {
            _uiState.update { it.copy(errorMessage = "Please compress the image before sharing.") }
            return
        }
        FileExportHelper.shareFile(context, file, state.outputFormat.mimeType, "Share Compressed Image")
    }

    fun cleanupTempFiles(context: Context) {
        activeJob?.cancel()
        runCatching {
            val cacheDir = File(context.applicationContext.cacheDir, "everytool_temp")
            cacheDir.listFiles()?.forEach { f ->
                if (f.name.startsWith("everytool_compressed_")) {
                    f.delete()
                }
            }
        }
    }

    private fun updateProgress(progress: Float, message: String) {
        _uiState.update {
            it.copy(
                compressionProgress = progress.coerceIn(0.05f, 1f),
                statusMessage = message,
            )
        }
    }

    private suspend fun compressToTargetKilobytes(
        source: Bitmap,
        format: CompressorOutputFormat,
        targetBytes: Long,
        onStep: (Float, String) -> Unit,
    ): EncodedPayload = withContext(Dispatchers.Default) {
        var working = source
        var scale = 1.0f
        var bestBytes: ByteArray? = null
        var bestQuality = 15
        var bestW = source.width
        var bestH = source.height

        // Up to 3 resolution passes (100%, 75%, 55%) if needed to satisfy aggressive target KB limits
        for (pass in 0..2) {
            ensureActive()
            val baseProgress = 0.18f + pass * 0.22f
            onStep(baseProgress, "Optimizing for ${targetBytes / 1024L} KB target (pass ${pass + 1})…")

            // Binary search quality in [12..96]
            var lo = 12
            var hi = 96
            var passBest: ByteArray? = null
            var passBestQ = lo

            while (lo <= hi) {
                ensureActive()
                val mid = (lo + hi) / 2
                val candidate = encodeToByteArray(working, format, mid)
                if (candidate.size.toLong() <= targetBytes) {
                    passBest = candidate
                    passBestQ = mid
                    lo = mid + 6
                } else {
                    hi = mid - 6
                }
            }

            if (passBest != null) {
                if (working !== source) working.recycle()
                return@withContext EncodedPayload(
                    bytes = passBest,
                    quality = passBestQ,
                    width = working.width,
                    height = working.height,
                )
            }

            // Record smallest attempt on this pass in case target is extraordinarily small
            val minCandidate = encodeToByteArray(working, format, 12)
            if (bestBytes == null || minCandidate.size < bestBytes.size) {
                bestBytes = minCandidate
                bestQuality = 12
                bestW = working.width
                bestH = working.height
            }

            // Downscale for next pass
            scale *= 0.72f
            val nextW = max(240, (source.width * scale).roundToInt())
            val nextH = max(240, (source.height * scale).roundToInt())
            if (working !== source) working.recycle()
            working = Bitmap.createScaledBitmap(source, nextW, nextH, true)
        }

        if (working !== source) working.recycle()
        EncodedPayload(
            bytes = bestBytes ?: encodeToByteArray(source, format, 12),
            quality = bestQuality,
            width = bestW,
            height = bestH,
        )
    }

    private fun encodeToByteArray(
        bitmap: Bitmap,
        format: CompressorOutputFormat,
        quality: Int,
    ): ByteArray {
        val compressFormat = when (format) {
            CompressorOutputFormat.JPG -> Bitmap.CompressFormat.JPEG
            CompressorOutputFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
        }
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(compressFormat, quality.coerceIn(10, 100), out)
            out.toByteArray()
        }
    }

    private fun estimateEncodedBytes(
        bitmap: Bitmap,
        format: CompressorOutputFormat,
        quality: Int,
    ): Long = encodeToByteArray(bitmap, format, quality).size.toLong()

    override fun onCleared() {
        activeJob?.cancel()
        estimateJob?.cancel()
        previewJob?.cancel()
        super.onCleared()
    }

    private data class EncodedPayload(
        val bytes: ByteArray,
        val quality: Int,
        val width: Int,
        val height: Int,
    )

    private data class CompressionOutput(
        val file: File,
        val previewBitmap: Bitmap?,
        val sizeBytes: Long,
        val achievedQuality: Int,
        val width: Int,
        val height: Int,
    )
}
