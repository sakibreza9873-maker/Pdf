package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.local.db.RecentProcessedImageEntity
import com.example.data.local.db.RecentProcessedImageRepository
import com.example.engine.FileExportHelper
import com.example.engine.ImageProcessingEngine
import com.example.engine.PgBackgroundMode
import com.example.engine.PgCutoutSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.hypot
import kotlin.math.min

enum class PgEditTab {
    BRUSH,
    BACKGROUND,
    ADJUST,
}

enum class PgPointerTool {
    ZOOM_PAN,
    ERASE,
    RESTORE,
}

/**
 * One-shot navigation events emitted by PgRemoverViewModel to coordinate
 * transitions across the 5-screen Navigation Compose NavHost.
 */
sealed interface PgNavigationEvent {
    data object ToProcessing : PgNavigationEvent
    data object ToResultPreview : PgNavigationEvent
    data object ProcessingCompleteToEditor : PgNavigationEvent
    data object ToEditor : PgNavigationEvent
    data object ToExport : PgNavigationEvent
    data object BackToSelection : PgNavigationEvent
}

/**
 * Sealed UI state representing the core PG Remover processing & session lifecycle.
 */
sealed interface PgRemoverUiState {
    data object Idle : PgRemoverUiState

    data class Processing(
        val progress: Float,
        val statusMessage: String,
        val stageLabel: String,
        val isPlaceholderSimulation: Boolean,
        val previewBitmap: Bitmap?,
    ) : PgRemoverUiState

    data class ResultPreview(
        val originalPreview: Bitmap,
        val cutoutPreview: Bitmap,
        val session: PgCutoutSession,
        val processingTimeMs: Long,
        val isPlaceholderDemo: Boolean,
    ) : PgRemoverUiState

    data class EditorReady(
        val session: PgCutoutSession,
        val isPlaceholderDemo: Boolean,
    ) : PgRemoverUiState

    data class Error(
        val message: String,
        val canRetry: Boolean = true,
    ) : PgRemoverUiState
}

/**
 * Centralized UI state for Screen 4 (Result & Editing Studio), surviving navigation
 * between Editor and Export without losing strokes, history, or backdrop choices.
 */
data class PgEditorUiState(
    val session: PgCutoutSession? = null,
    val renderedBitmap: Bitmap? = null,
    val activeTab: PgEditTab = PgEditTab.BRUSH,
    val pointerTool: PgPointerTool = PgPointerTool.ERASE,
    val brushSize: Float = 28f,
    val brushHardness: Float = 0.75f,
    val fingerOffsetDp: Float = 42f,
    val edgeSmooth: Int = 1,
    val featherLevel: Int = 0,
    val autoSensitivity: Float = 0.34f,
    val processingTimeMs: Long = 0L,
    val isComparingOriginal: Boolean = false,
    val showAutoCutoutBanner: Boolean = false,
    val isReCutting: Boolean = false,
    val bgMode: PgBackgroundMode = PgBackgroundMode.TRANSPARENT,
    val solidColorArgb: Int = AndroidColor.WHITE,
    val customBgBitmap: Bitmap? = null,
    val bgBlurRadius: Float = 16f,
    val subjectShadowEnabled: Boolean = false,
    val aspectRatio: String = "ORIGINAL",
    val scalePercent: Int = 100,
    val cropZoom: Float = 1f,
    val cropOffsetX: Float = 0f,
    val cropOffsetY: Float = 0f,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
) {
    val hasCropOrAdjustmentEdits: Boolean
        get() = aspectRatio != "ORIGINAL" ||
            scalePercent != 100 ||
            cropZoom > 1.01f ||
            kotlin.math.abs(cropOffsetX) > 0.01f ||
            kotlin.math.abs(cropOffsetY) > 0.01f ||
            featherLevel > 0

    fun computeTargetOutputSize(hdEnabled: Boolean): Pair<Int, Int> {
        val s = session ?: return 0 to 0
        val baseMax = if (hdEnabled && s.sourceUri != null) {
            val srcMax = kotlin.math.max(s.sourceWidth, s.sourceHeight).coerceAtLeast(1)
            val hdScale = min(1f, 2400f / srcMax.toFloat())
            val hdW = kotlin.math.max(1, (s.sourceWidth * hdScale).toInt())
            val hdH = kotlin.math.max(1, (s.sourceHeight * hdScale).toInt())
            hdW to hdH
        } else {
            s.width to s.height
        }
        val cropRect = ImageProcessingEngine.computeCropRect(
            srcW = baseMax.first,
            srcH = baseMax.second,
            aspectRatio = aspectRatio,
            cropZoom = cropZoom,
            cropOffsetX = cropOffsetX,
            cropOffsetY = cropOffsetY,
        )
        val pct = scalePercent.coerceIn(25, 100) / 100f
        val outW = kotlin.math.max(32, (cropRect.width() * pct).toInt())
        val outH = kotlin.math.max(32, (cropRect.height() * pct).toInt())
        return outW to outH
    }
}

/**
 * Centralized UI state for Screen 5 (Export & Error Handling).
 */
data class PgExportUiState(
    val isExporting: Boolean = false,
    val hdExportEnabled: Boolean = true,
    val jpgQuality: Int = 95,
    val exportedFile: File? = null,
    val exportedWidthPx: Int = 0,
    val exportedHeightPx: Int = 0,
    val successMessage: String? = null,
    val errorMessage: String? = null,
    val recentRefreshTick: Int = 0,
)

/**
 * Abstraction for the background removal pipeline so placeholder simulation
 * and real on-device segmentation engines can be swapped cleanly.
 */
interface PgBackgroundRemoverProcessor {
    suspend fun process(
        context: Context,
        sourceUri: Uri?,
        edgeSmooth: Int,
        onPreviewReady: (Bitmap) -> Unit,
        onProgress: (progress: Float, stageLabel: String, statusMessage: String) -> Unit,
    ): PgCutoutSession
}

/**
 * Placeholder background-removal processor that simulates a realistic multi-stage
 * progress-based animation and synthesizes a transparent dummy cutout result image
 * ready for the full PG Remover editor.
 */
class PlaceholderPgRemoverProcessor : PgBackgroundRemoverProcessor {

    override suspend fun process(
        context: Context,
        sourceUri: Uri?,
        edgeSmooth: Int,
        onPreviewReady: (Bitmap) -> Unit,
        onProgress: (progress: Float, stageLabel: String, statusMessage: String) -> Unit,
    ): PgCutoutSession = withContext(Dispatchers.Default) {
        onProgress(0.15f, "STAGE 1 / 4", "Loading studio image locally…")
        val sampleBitmap = decodeBundledSampleBitmap(context)
        onPreviewReady(sampleBitmap)

        onProgress(0.45f, "STAGE 2 / 4", "Scanning subject contours & edge depth…")
        onProgress(0.75f, "STAGE 3 / 4", "Isolating foreground & removing background…")
        val dummySession = buildDummyCutoutSession(sampleBitmap, edgeSmooth)

        onProgress(1.0f, "COMPLETE", "Cutout ready in <0.1s for editor studio")

        dummySession
    }

    private fun decodeBundledSampleBitmap(context: Context): Bitmap {
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        val decoded = BitmapFactory.decodeResource(
            context.resources,
            R.drawable.img_pg_onboarding_cutout_1795492265192,
            opts,
        )
        return if (decoded != null) {
            decoded.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        }
    }

    private fun buildDummyCutoutSession(source: Bitmap, edgeSmooth: Int): PgCutoutSession {
        val w = source.width
        val h = source.height
        val rawMask = IntArray(w * h)
        val cx = w * 0.5f
        val cy = h * 0.48f
        val rx = (w * 0.34f).coerceAtLeast(1f)
        val ry = (h * 0.41f).coerceAtLeast(1f)
        val featherBand = 0.08f

        for (y in 0 until h) {
            val dy = (y - cy) / ry
            val rowOffset = y * w
            for (x in 0 until w) {
                val dx = (x - cx) / rx
                val dist = hypot(dx, dy)
                val alpha = when {
                    dist <= 1f - featherBand -> 255
                    dist >= 1f + featherBand -> 0
                    else -> {
                        val t = (1f + featherBand - dist) / (2f * featherBand)
                        (t.coerceIn(0f, 1f) * 255f).toInt()
                    }
                }
                rawMask[rowOffset + x] = alpha
            }
        }

        val refinedMask = if (edgeSmooth > 0) {
            ImageProcessingEngine.applyFeatherAndSmooth(rawMask, w, h, edgeSmooth, featherLevel = 1)
        } else {
            rawMask
        }

        return PgCutoutSession(
            originalBitmap = source,
            alphaMask = refinedMask,
            width = w,
            height = h,
        )
    }
}

/**
 * Production on-device background removal processor delegating to ImageProcessingEngine.
 */
class OnDevicePgRemoverProcessor : PgBackgroundRemoverProcessor {
    override suspend fun process(
        context: Context,
        sourceUri: Uri?,
        edgeSmooth: Int,
        onPreviewReady: (Bitmap) -> Unit,
        onProgress: (progress: Float, stageLabel: String, statusMessage: String) -> Unit,
    ): PgCutoutSession {
        val uri = requireNotNull(sourceUri) { "Please select an image first." }
        onProgress(0.10f, "DECODE", "Decoding high-resolution image locally…")
        val (srcW, srcH) = ImageProcessingEngine.readOrientedImageBounds(context, uri)
        val bmp = ImageProcessingEngine.decodeWorkingBitmap(context, uri, maxDim = 1080)
        onPreviewReady(bmp)

        return ImageProcessingEngine.removeBackgroundOnDevice(
            source = bmp,
            sensitivity = 0.34f,
            edgeSmooth = edgeSmooth,
            sourceUri = uri,
            sourceWidth = srcW,
            sourceHeight = srcH,
        ) { prog, msg ->
            val label = when {
                prog < 0.35f -> "ANALYZE"
                prog < 0.70f -> "SEGMENT"
                prog < 0.95f -> "REFINE"
                else -> "FINALIZE"
            }
            onProgress(prog, label, msg)
        }
    }
}

/**
 * Core ViewModel coordinating UI state and navigation across all 5 screens of PG Remover:
 * 1. Onboarding -> 2. Image Selection -> 3. Processing -> (Result Preview) -> 4. Editor -> 5. Export.
 */
class PgRemoverViewModel(
    private val recentImagesRepository: RecentProcessedImageRepository? = null,
    private val onDeviceProcessor: PgBackgroundRemoverProcessor = OnDevicePgRemoverProcessor(),
    private val placeholderProcessor: PgBackgroundRemoverProcessor = PlaceholderPgRemoverProcessor(),
) : ViewModel() {

    private val _uiState = MutableStateFlow<PgRemoverUiState>(PgRemoverUiState.Idle)
    val uiState: StateFlow<PgRemoverUiState> = _uiState.asStateFlow()

    private val _editorState = MutableStateFlow(PgEditorUiState())
    val editorState: StateFlow<PgEditorUiState> = _editorState.asStateFlow()

    private val _exportState = MutableStateFlow(PgExportUiState())
    val exportState: StateFlow<PgExportUiState> = _exportState.asStateFlow()

    private val _navigationEvents = MutableSharedFlow<PgNavigationEvent>(extraBufferCapacity = 8)
    val navigationEvents: SharedFlow<PgNavigationEvent> = _navigationEvents.asSharedFlow()

    /**
     * Reactive local-only list of recently processed image file paths stored in Room.
     */
    val recentProcessedImages: StateFlow<List<RecentProcessedImageEntity>> =
        (recentImagesRepository?.observeRecentImages() ?: flowOf(emptyList()))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList(),
            )

    private var processingJob: Job? = null
    private var recomposeJob: Job? = null
    private var recutJob: Job? = null
    private var lastSelectedUri: Uri? = null
    private var lastWasPlaceholderDemo: Boolean = false

    // Mask & Undo/Redo stacks managed cleanly inside ViewModel
    private var currentMask: IntArray? = null
    private var undoStack: List<IntArray> = emptyList()
    private var redoStack: List<IntArray> = emptyList()
    private var lastExportParams: Triple<Boolean, Boolean, Boolean> = Triple(true, false, false)

    // -------------------------------------------------------------------------
    // Screen 2 & 3: Image Selection & Background Removal Processing
    // -------------------------------------------------------------------------

    fun startBackgroundRemoval(context: Context, uri: Uri) {
        lastSelectedUri = uri
        lastWasPlaceholderDemo = false
        launchProcessor(
            context = context.applicationContext,
            processor = onDeviceProcessor,
            sourceUri = uri,
            edgeSmooth = _editorState.value.edgeSmooth,
            isPlaceholderDemo = false,
        )
    }

    fun startPlaceholderDemoRemoval(context: Context) {
        lastSelectedUri = null
        lastWasPlaceholderDemo = true
        launchProcessor(
            context = context.applicationContext,
            processor = placeholderProcessor,
            sourceUri = null,
            edgeSmooth = _editorState.value.edgeSmooth,
            isPlaceholderDemo = true,
        )
    }

    fun retryLastAction(context: Context) {
        val uri = lastSelectedUri
        if (lastWasPlaceholderDemo || uri == null) {
            startPlaceholderDemoRemoval(context)
        } else {
            startBackgroundRemoval(context, uri)
        }
    }

    fun cancelProcessing(context: Context? = null) {
        processingJob?.cancel()
        processingJob = null
        if (context != null) {
            ImageProcessingEngine.cleanupStalePgTempFiles(context.applicationContext, keepFile = null)
        }
        _uiState.value = PgRemoverUiState.Idle
        _navigationEvents.tryEmit(PgNavigationEvent.BackToSelection)
    }

    fun reportSelectionError(message: String) {
        processingJob?.cancel()
        processingJob = null
        _uiState.value = PgRemoverUiState.Error(
            message = message,
            canRetry = lastSelectedUri != null || lastWasPlaceholderDemo,
        )
    }

    fun clearSelectionError() {
        if (_uiState.value is PgRemoverUiState.Error) {
            _uiState.value = PgRemoverUiState.Idle
        }
    }

    fun removeRecentProcessedImage(entity: RecentProcessedImageEntity) {
        val repo = recentImagesRepository ?: return
        viewModelScope.launch {
            repo.deleteEntry(entity)
        }
    }

    fun clearRecentProcessedImages() {
        val repo = recentImagesRepository ?: return
        viewModelScope.launch {
            repo.clearAll()
        }
    }

    // -------------------------------------------------------------------------
    // Result Preview -> Screen 4 (Full Editor) Handoff
    // -------------------------------------------------------------------------

    fun proceedToFullEditor(context: Context) {
        val current = _uiState.value
        if (current is PgRemoverUiState.ResultPreview) {
            currentMask = current.session.alphaMask.copyOf()
            undoStack = emptyList()
            redoStack = emptyList()
            _editorState.update {
                it.copy(
                    session = current.session,
                    renderedBitmap = current.cutoutPreview,
                    bgMode = PgBackgroundMode.TRANSPARENT,
                    bgBlurRadius = 16f,
                    subjectShadowEnabled = false,
                    aspectRatio = "ORIGINAL",
                    scalePercent = 100,
                    featherLevel = 0,
                    canUndo = false,
                    canRedo = false,
                )
            }
            _uiState.value = PgRemoverUiState.EditorReady(
                session = current.session,
                isPlaceholderDemo = current.isPlaceholderDemo,
            )
            _navigationEvents.tryEmit(PgNavigationEvent.ToEditor)
            scheduleRecompose(context.applicationContext)
        }
    }

    // -------------------------------------------------------------------------
    // Screen 4: Manual Brush, Background Changer, Adjustments, Undo/Redo
    // -------------------------------------------------------------------------

    fun selectEditTab(tab: PgEditTab) {
        _editorState.update { it.copy(activeTab = tab) }
    }

    fun selectPointerTool(tool: PgPointerTool) {
        _editorState.update { it.copy(pointerTool = tool) }
    }

    fun updateBrushSize(size: Float) {
        _editorState.update { it.copy(brushSize = size) }
    }

    fun updateBrushHardness(hardness: Float) {
        _editorState.update { it.copy(brushHardness = hardness) }
    }

    fun updateFingerOffset(offsetDp: Float) {
        _editorState.update { it.copy(fingerOffsetDp = offsetDp) }
    }

    fun selectBackgroundMode(context: Context, mode: PgBackgroundMode) {
        _editorState.update { it.copy(bgMode = mode) }
        scheduleRecompose(context.applicationContext)
    }

    fun selectSolidColor(context: Context, argb: Int) {
        _editorState.update {
            it.copy(
                solidColorArgb = argb,
                bgMode = PgBackgroundMode.SOLID_COLOR,
            )
        }
        scheduleRecompose(context.applicationContext)
    }

    fun updateBgBlurRadius(context: Context, radius: Float) {
        _editorState.update {
            it.copy(
                bgBlurRadius = radius.coerceIn(4f, 32f),
                bgMode = PgBackgroundMode.BLUR_ORIGINAL,
            )
        }
        scheduleRecompose(context.applicationContext)
    }

    fun toggleSubjectShadow(context: Context, enabled: Boolean) {
        _editorState.update { it.copy(subjectShadowEnabled = enabled) }
        scheduleRecompose(context.applicationContext)
    }

    fun loadCustomBackground(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                val bmp = ImageProcessingEngine.decodeWorkingBitmap(appContext, uri, maxDim = 900)
                _editorState.update {
                    it.copy(
                        customBgBitmap = bmp,
                        bgMode = PgBackgroundMode.CUSTOM_IMAGE,
                    )
                }
                scheduleRecompose(appContext)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val msg = if (e is OutOfMemoryError) {
                    "Custom background image is too large for memory. Pick a smaller image."
                } else {
                    e.localizedMessage ?: "Could not load the selected background image."
                }
                _exportState.update { it.copy(errorMessage = msg) }
            }
        }
    }

    fun selectAspectRatio(context: Context, ratio: String) {
        _editorState.update { it.copy(aspectRatio = ratio, cropOffsetX = 0f, cropOffsetY = 0f) }
        scheduleRecompose(context.applicationContext)
    }

    fun updateScalePercent(context: Context, percent: Int) {
        _editorState.update { it.copy(scalePercent = percent.coerceIn(25, 100)) }
        scheduleRecompose(context.applicationContext)
    }

    fun updateCropZoom(context: Context, zoom: Float) {
        val clamped = zoom.coerceIn(1f, 2.5f)
        _editorState.update {
            it.copy(
                cropZoom = clamped,
                cropOffsetX = if (clamped <= 1.01f && it.aspectRatio == "ORIGINAL") 0f else it.cropOffsetX,
                cropOffsetY = if (clamped <= 1.01f && it.aspectRatio == "ORIGINAL") 0f else it.cropOffsetY,
            )
        }
        scheduleRecompose(context.applicationContext)
    }

    fun updateCropOffsetX(context: Context, offsetX: Float) {
        _editorState.update { it.copy(cropOffsetX = offsetX.coerceIn(-1f, 1f)) }
        scheduleRecompose(context.applicationContext)
    }

    fun updateCropOffsetY(context: Context, offsetY: Float) {
        _editorState.update { it.copy(cropOffsetY = offsetY.coerceIn(-1f, 1f)) }
        scheduleRecompose(context.applicationContext)
    }

    fun resetAdjustments(context: Context) {
        _editorState.update {
            it.copy(
                aspectRatio = "ORIGINAL",
                scalePercent = 100,
                cropZoom = 1f,
                cropOffsetX = 0f,
                cropOffsetY = 0f,
                edgeSmooth = 1,
                featherLevel = 0,
            )
        }
        scheduleRecompose(context.applicationContext)
    }

    fun resetMaskToAuto(context: Context) {
        val s = _editorState.value.session ?: return
        currentMask?.let { prev ->
            undoStack = (undoStack + listOf(prev.copyOf())).takeLast(20)
            redoStack = emptyList()
        }
        currentMask = s.alphaMask.copyOf()
        _editorState.update {
            it.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = false,
                isComparingOriginal = false,
            )
        }
        scheduleRecompose(context.applicationContext)
    }

    fun updateEdgeSmooth(context: Context, level: Int) {
        _editorState.update { it.copy(edgeSmooth = level.coerceIn(0, 4)) }
        scheduleRecompose(context.applicationContext)
    }

    fun updateFeatherLevel(context: Context, level: Int) {
        _editorState.update { it.copy(featherLevel = level.coerceIn(0, 6)) }
        scheduleRecompose(context.applicationContext)
    }

    fun setCompareOriginal(comparing: Boolean) {
        _editorState.update { it.copy(isComparingOriginal = comparing) }
    }

    fun dismissAutoCutoutBanner() {
        _editorState.update { it.copy(showAutoCutoutBanner = false) }
    }

    fun updateAutoSensitivityAndRecut(context: Context, sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.10f, 0.85f)
        val ed = _editorState.value
        val s = ed.session ?: return
        val appContext = context.applicationContext

        _editorState.update {
            it.copy(
                autoSensitivity = clamped,
                isComparingOriginal = false,
                isReCutting = true,
            )
        }

        recutJob?.cancel()
        recutJob = viewModelScope.launch {
            try {
                delay(16L)
                val updatedSession = ImageProcessingEngine.removeBackgroundOnDevice(
                    source = s.originalBitmap,
                    sensitivity = clamped,
                    edgeSmooth = _editorState.value.edgeSmooth,
                    sourceUri = s.sourceUri,
                    sourceWidth = s.sourceWidth,
                    sourceHeight = s.sourceHeight,
                )
                currentMask?.let { prev ->
                    undoStack = (undoStack + listOf(prev.copyOf())).takeLast(20)
                    redoStack = emptyList()
                }
                currentMask = updatedSession.alphaMask.copyOf()
                _editorState.update {
                    it.copy(
                        session = updatedSession,
                        isReCutting = false,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = false,
                    )
                }
                scheduleRecompose(appContext)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _editorState.update { it.copy(isReCutting = false) }
                val msg = if (e is OutOfMemoryError) {
                    "Not enough memory to re-run cutout. Try exporting or selecting a smaller photo."
                } else {
                    e.localizedMessage ?: "Could not re-run background removal."
                }
                _exportState.update { it.copy(errorMessage = msg) }
            }
        }
    }

    fun beginBrushStroke() {
        val mask = currentMask ?: return
        undoStack = (undoStack + listOf(mask.copyOf())).takeLast(20)
        redoStack = emptyList()
        _editorState.update {
            it.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = false,
                showAutoCutoutBanner = false,
                isComparingOriginal = false,
            )
        }
    }

    fun applyBrushAt(context: Context, normX: Float, normY: Float) {
        applyBrushSegment(context, normX, normY, normX, normY)
    }

    fun applyBrushSegment(
        context: Context,
        fromNormX: Float,
        fromNormY: Float,
        toNormX: Float,
        toNormY: Float,
    ) {
        val ed = _editorState.value
        val s = ed.session ?: return
        val mask = currentMask ?: return
        val startX = fromNormX.coerceIn(0f, 1f) * s.width
        val startY = fromNormY.coerceIn(0f, 1f) * s.height
        val endX = toNormX.coerceIn(0f, 1f) * s.width
        val endY = toNormY.coerceIn(0f, 1f) * s.height
        val radiusPx = (ed.brushSize / 100f) * min(s.width, s.height) * 0.22f
        currentMask = ImageProcessingEngine.applyBrushSegmentToMask(
            mask = mask,
            width = s.width,
            height = s.height,
            startX = startX,
            startY = startY,
            endX = endX,
            endY = endY,
            radiusPx = radiusPx,
            hardness = ed.brushHardness,
            isErase = ed.pointerTool == PgPointerTool.ERASE,
        )
        scheduleRecompose(context.applicationContext)
    }

    fun undo(context: Context): Boolean {
        val prev = undoStack.lastOrNull() ?: return false
        currentMask?.let { redoStack = redoStack + listOf(it) }
        currentMask = prev
        undoStack = undoStack.dropLast(1)
        _editorState.update {
            it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
        scheduleRecompose(context.applicationContext)
        return true
    }

    fun redo(context: Context): Boolean {
        val next = redoStack.lastOrNull() ?: return false
        currentMask?.let { undoStack = undoStack + listOf(it) }
        currentMask = next
        redoStack = redoStack.dropLast(1)
        _editorState.update {
            it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
        scheduleRecompose(context.applicationContext)
        return true
    }

    // -------------------------------------------------------------------------
    // Screen 5: Export, Share, Error Recovery & Session Cleanup
    // -------------------------------------------------------------------------

    fun setHdExportEnabled(enabled: Boolean) {
        _exportState.update { it.copy(hdExportEnabled = enabled) }
    }

    fun updateJpgQuality(quality: Int) {
        _exportState.update { it.copy(jpgQuality = quality.coerceIn(75, 100)) }
    }

    fun prepareExport() {
        _exportState.update {
            it.copy(
                exportedFile = null,
                successMessage = null,
                errorMessage = null,
                isExporting = false,
            )
        }
        _navigationEvents.tryEmit(PgNavigationEvent.ToExport)
    }

    fun exportImage(
        context: Context,
        asPng: Boolean,
        whiteBg: Boolean,
        forceTransparent: Boolean,
        onSuccessHaptic: () -> Unit = {},
    ) {
        val appContext = context.applicationContext
        val ed = _editorState.value
        val exp = _exportState.value
        val previewBmp = ed.renderedBitmap ?: return
        val s = ed.session
        val mask = currentMask

        lastExportParams = Triple(asPng, whiteBg, forceTransparent)
        _exportState.update {
            it.copy(isExporting = true, errorMessage = null, successMessage = null)
        }

        viewModelScope.launch {
            try {
                val exportBmp = if (s != null && mask != null) {
                    val refined = withContext(Dispatchers.Default) {
                        if (ed.edgeSmooth > 0 || ed.featherLevel > 0) {
                            ImageProcessingEngine.applyFeatherAndSmooth(
                                mask,
                                s.width,
                                s.height,
                                ed.edgeSmooth,
                                ed.featherLevel,
                            )
                        } else {
                            mask
                        }
                    }
                    val targetBgMode = if (forceTransparent) PgBackgroundMode.TRANSPARENT else ed.bgMode
                    val tplRes = when (targetBgMode) {
                        PgBackgroundMode.TEMPLATE_STUDIO -> R.drawable.img_bg_studio_minimal_1795492297797
                        PgBackgroundMode.TEMPLATE_GRADIENT -> R.drawable.img_bg_gradient_mesh_1795492263431
                        else -> null
                    }
                    if (exp.hdExportEnabled) {
                        try {
                            ImageProcessingEngine.composePgHdBitmap(
                                context = appContext,
                                session = s,
                                refinedWorkingMask = refined,
                                bgMode = targetBgMode,
                                solidColor = ed.solidColorArgb,
                                templateResId = tplRes,
                                customBgBitmap = ed.customBgBitmap,
                                bgBlurRadius = ed.bgBlurRadius,
                                subjectShadowEnabled = if (forceTransparent) false else ed.subjectShadowEnabled,
                                aspectRatio = ed.aspectRatio,
                                scalePercent = ed.scalePercent,
                                cropZoom = ed.cropZoom,
                                cropOffsetX = ed.cropOffsetX,
                                cropOffsetY = ed.cropOffsetY,
                                hdMaxDim = 2400,
                            )
                        } catch (_: OutOfMemoryError) {
                            System.gc()
                            withContext(Dispatchers.Default) {
                                ImageProcessingEngine.composePgBitmap(
                                    context = appContext,
                                    original = s.originalBitmap,
                                    alphaMask = refined,
                                    bgMode = targetBgMode,
                                    solidColor = ed.solidColorArgb,
                                    templateResId = tplRes,
                                    customBgBitmap = ed.customBgBitmap,
                                    bgBlurRadius = ed.bgBlurRadius,
                                    subjectShadowEnabled = if (forceTransparent) false else ed.subjectShadowEnabled,
                                    aspectRatio = ed.aspectRatio,
                                    scalePercent = ed.scalePercent,
                                    cropZoom = ed.cropZoom,
                                    cropOffsetX = ed.cropOffsetX,
                                    cropOffsetY = ed.cropOffsetY,
                                )
                            }
                        }
                    } else {
                        withContext(Dispatchers.Default) {
                            ImageProcessingEngine.composePgBitmap(
                                context = appContext,
                                original = s.originalBitmap,
                                alphaMask = refined,
                                bgMode = targetBgMode,
                                solidColor = ed.solidColorArgb,
                                templateResId = tplRes,
                                customBgBitmap = ed.customBgBitmap,
                                bgBlurRadius = ed.bgBlurRadius,
                                subjectShadowEnabled = if (forceTransparent) false else ed.subjectShadowEnabled,
                                aspectRatio = ed.aspectRatio,
                                scalePercent = ed.scalePercent,
                                cropZoom = ed.cropZoom,
                                cropOffsetX = ed.cropOffsetX,
                                cropOffsetY = ed.cropOffsetY,
                            )
                        }
                    }
                } else {
                    previewBmp
                }

                val file = ImageProcessingEngine.exportPgBitmap(
                    context = appContext,
                    bitmap = exportBmp,
                    asPng = asPng,
                    whiteBgForJpg = whiteBg,
                    quality = exp.jpgQuality,
                )
                val exportW = exportBmp.width
                val exportH = exportBmp.height
                val snapshotFile = runCatching {
                    ImageProcessingEngine.saveRecentCutoutSnapshot(
                        context = appContext,
                        bitmap = exportBmp,
                        asPng = asPng,
                    )
                }.getOrNull()
                if (exportBmp !== previewBmp) exportBmp.recycle()

                val mime = if (asPng) "image/png" else "image/jpeg"
                val saveRes = FileExportHelper.saveFileToDevice(appContext, file, mime)
                val bgStyleLabel = when {
                    forceTransparent -> "Transparent"
                    whiteBg && !asPng -> "White Studio"
                    else -> when (ed.bgMode) {
                        PgBackgroundMode.TRANSPARENT -> "Transparent"
                        PgBackgroundMode.BLUR_ORIGINAL -> "Portrait Blur"
                        PgBackgroundMode.SOLID_COLOR -> "Solid Color"
                        PgBackgroundMode.TEMPLATE_PASSPORT_WHITE -> "Passport White"
                        PgBackgroundMode.TEMPLATE_VISA_BLUE -> "Visa / ID Blue"
                        PgBackgroundMode.TEMPLATE_ECOM_PODIUM -> "E-Com Podium"
                        PgBackgroundMode.TEMPLATE_LINKEDIN_EXEC -> "Executive LinkedIn"
                        PgBackgroundMode.TEMPLATE_EDITORIAL_CREAM -> "Editorial Cream"
                        PgBackgroundMode.TEMPLATE_BOTANICAL_MINT -> "Botanical Mint"
                        PgBackgroundMode.TEMPLATE_NEON_RIM -> "Neon Cyber Rim"
                        PgBackgroundMode.TEMPLATE_STUDIO -> "Studio Backdrop"
                        PgBackgroundMode.TEMPLATE_GRADIENT -> "Teal Gradient"
                        PgBackgroundMode.TEMPLATE_SLATE_GRADIENT -> "Slate Gradient"
                        PgBackgroundMode.TEMPLATE_SUNSET_GLOW -> "Sunset Glow"
                        PgBackgroundMode.TEMPLATE_SOFT_DAYLIGHT -> "Soft Daylight"
                        PgBackgroundMode.TEMPLATE_ARCHITECTURAL -> "Studio Floor"
                        PgBackgroundMode.CUSTOM_IMAGE -> "Custom Backdrop"
                    }
                }
                val sourceLabel = lastSelectedUri?.let { uri ->
                    runCatching { FileExportHelper.getDisplayName(appContext, uri) }.getOrNull()
                }
                saveRes.onSuccess { msg ->
                    if (snapshotFile != null) {
                        recentImagesRepository?.recordProcessedImage(
                            file = snapshotFile,
                            format = if (asPng) "PNG" else "JPG",
                            widthPx = exportW,
                            heightPx = exportH,
                            displayName = sourceLabel ?: file.name,
                            sourceFilePath = lastSelectedUri?.toString(),
                            backgroundStyle = bgStyleLabel,
                        )
                    }
                    ImageProcessingEngine.cleanupStalePgTempFiles(appContext, keepFile = file)
                    val qualityBadge = if (exp.hdExportEnabled) "HD" else "Standard"
                    _exportState.update {
                        it.copy(
                            isExporting = false,
                            exportedFile = file,
                            exportedWidthPx = exportW,
                            exportedHeightPx = exportH,
                            successMessage = "$msg ($qualityBadge · ${exportW}×${exportH} px)",
                            errorMessage = null,
                            recentRefreshTick = it.recentRefreshTick + 1,
                        )
                    }
                    onSuccessHaptic()
                }.onFailure { err ->
                    ImageProcessingEngine.cleanupStalePgTempFiles(appContext, keepFile = null)
                    _exportState.update {
                        it.copy(
                            isExporting = false,
                            errorMessage = err.localizedMessage ?: "Export failed.",
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                ImageProcessingEngine.cleanupStalePgTempFiles(appContext, keepFile = null)
                val msg = if (e is OutOfMemoryError) {
                    "Not enough memory for HD export. Turn off HD Export and try again."
                } else {
                    e.localizedMessage ?: "Export failed. Please retry."
                }
                _exportState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = msg,
                    )
                }
            }
        }
    }

    fun retryExport(context: Context, onSuccessHaptic: () -> Unit = {}) {
        val (asPng, whiteBg, forceTransparent) = lastExportParams
        exportImage(context, asPng, whiteBg, forceTransparent, onSuccessHaptic)
    }

    fun shareCurrentResult(context: Context) {
        val existingFile = _exportState.value.exportedFile
        if (existingFile != null && existingFile.exists()) {
            val mime = if (existingFile.extension.equals("png", ignoreCase = true)) "image/png" else "image/jpeg"
            FileExportHelper.shareFile(context, existingFile, mime, "Share BG Remover Cutout")
            return
        }
        val bmp = _editorState.value.renderedBitmap ?: return
        val appContext = context.applicationContext
        viewModelScope.launch {
            runCatching {
                val file = ImageProcessingEngine.exportPgBitmap(appContext, bmp, asPng = true)
                ImageProcessingEngine.cleanupStalePgTempFiles(appContext, keepFile = file)
                _exportState.update { it.copy(exportedFile = file) }
                FileExportHelper.shareFile(context, file, "image/png", "Share BG Remover Cutout")
            }.onFailure { err ->
                _exportState.update {
                    it.copy(errorMessage = err.localizedMessage ?: "Unable to share cutout.")
                }
            }
        }
    }

    fun resetToSelection() {
        processingJob?.cancel()
        processingJob = null
        recomposeJob?.cancel()
        recomposeJob = null
        _uiState.value = PgRemoverUiState.Idle
        _navigationEvents.tryEmit(PgNavigationEvent.BackToSelection)
    }

    fun startNewImageSession(context: Context) {
        ImageProcessingEngine.cleanupStalePgTempFiles(context.applicationContext, keepFile = null)
        currentMask = null
        undoStack = emptyList()
        redoStack = emptyList()
        _editorState.value = PgEditorUiState()
        _exportState.update {
            PgExportUiState(recentRefreshTick = it.recentRefreshTick + 1)
        }
        resetToSelection()
    }

    fun cleanupOnExit(context: Context) {
        processingJob?.cancel()
        recomposeJob?.cancel()
        recutJob?.cancel()
        ImageProcessingEngine.cleanupStalePgTempFiles(context.applicationContext, keepFile = null)
    }

    // -------------------------------------------------------------------------
    // Internal Pipeline & Composition Helpers
    // -------------------------------------------------------------------------

    private fun launchProcessor(
        context: Context,
        processor: PgBackgroundRemoverProcessor,
        sourceUri: Uri?,
        edgeSmooth: Int,
        isPlaceholderDemo: Boolean,
    ) {
        processingJob?.cancel()
        val startedAt = SystemClock.elapsedRealtime()
        var activePreview: Bitmap? = null

        _uiState.value = PgRemoverUiState.Processing(
            progress = 0.06f,
            statusMessage = if (isPlaceholderDemo) {
                "Starting placeholder background removal preview…"
            } else {
                "Initializing on-device cutout engine…"
            },
            stageLabel = if (isPlaceholderDemo) "STAGE 1 / 4" else "INIT",
            isPlaceholderSimulation = isPlaceholderDemo,
            previewBitmap = null,
        )
        _navigationEvents.tryEmit(PgNavigationEvent.ToProcessing)

        processingJob = viewModelScope.launch {
            try {
                val resultSession = processor.process(
                    context = context,
                    sourceUri = sourceUri,
                    edgeSmooth = edgeSmooth,
                    onPreviewReady = { bmp ->
                        activePreview = bmp
                        val curr = _uiState.value
                        if (curr is PgRemoverUiState.Processing) {
                            _uiState.value = curr.copy(previewBitmap = bmp)
                        }
                    },
                    onProgress = { progress, stageLabel, statusMessage ->
                        _uiState.value = PgRemoverUiState.Processing(
                            progress = progress.coerceIn(0.05f, 1f),
                            statusMessage = statusMessage,
                            stageLabel = stageLabel,
                            isPlaceholderSimulation = isPlaceholderDemo,
                            previewBitmap = activePreview,
                        )
                    },
                )

                val cutoutPreview = withContext(Dispatchers.Default) {
                    ImageProcessingEngine.composePgBitmap(
                        context = context,
                        original = resultSession.originalBitmap,
                        alphaMask = resultSession.alphaMask,
                        bgMode = PgBackgroundMode.TRANSPARENT,
                    )
                }

                val elapsedMs = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(1L)

                // Persist local cutout snapshot path + metadata in Room for the 'Recent Processed' strip
                runCatching {
                    val snapshotFile = ImageProcessingEngine.saveRecentCutoutSnapshot(
                        context = context,
                        bitmap = cutoutPreview,
                        asPng = true,
                    )
                    val displayLabel = sourceUri?.let { uri ->
                        runCatching { FileExportHelper.getDisplayName(context, uri) }.getOrNull()
                    } ?: if (isPlaceholderDemo) "Sample Cutout Demo" else snapshotFile.name
                    recentImagesRepository?.recordProcessedImage(
                        file = snapshotFile,
                        format = "PNG",
                        widthPx = resultSession.width,
                        heightPx = resultSession.height,
                        displayName = displayLabel,
                        sourceFilePath = sourceUri?.toString(),
                        backgroundStyle = "Transparent",
                        processingDurationMs = elapsedMs,
                    )
                }

                // Immediately populate the live Editor Studio so the user can brush, change backgrounds,
                // adjust edges/crop, or export HD PNG/JPG right after automatic removal without extra steps.
                currentMask = resultSession.alphaMask.copyOf()
                undoStack = emptyList()
                redoStack = emptyList()
                _editorState.update {
                    it.copy(
                        session = resultSession,
                        renderedBitmap = cutoutPreview,
                        activeTab = PgEditTab.BRUSH,
                        pointerTool = PgPointerTool.ERASE,
                        bgMode = PgBackgroundMode.TRANSPARENT,
                        bgBlurRadius = 16f,
                        subjectShadowEnabled = false,
                        aspectRatio = "ORIGINAL",
                        scalePercent = 100,
                        cropZoom = 1f,
                        cropOffsetX = 0f,
                        cropOffsetY = 0f,
                        featherLevel = 0,
                        autoSensitivity = 0.34f,
                        processingTimeMs = elapsedMs,
                        isComparingOriginal = false,
                        showAutoCutoutBanner = true,
                        isReCutting = false,
                        canUndo = false,
                        canRedo = false,
                    )
                }
                _uiState.value = PgRemoverUiState.EditorReady(
                    session = resultSession,
                    isPlaceholderDemo = isPlaceholderDemo,
                )
                _navigationEvents.tryEmit(PgNavigationEvent.ProcessingCompleteToEditor)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val msg = if (e is OutOfMemoryError) {
                    "This image is too large for available device memory. Please try a smaller photo."
                } else {
                    e.localizedMessage ?: "Background removal failed. Please try another image."
                }
                _uiState.value = PgRemoverUiState.Error(
                    message = msg,
                    canRetry = true,
                )
                _navigationEvents.tryEmit(PgNavigationEvent.BackToSelection)
            }
        }
    }

    private fun scheduleRecompose(appContext: Context) {
        val ed = _editorState.value
        val s = ed.session ?: return
        val mask = currentMask ?: return

        recomposeJob?.cancel()
        recomposeJob = viewModelScope.launch {
            try {
                val composed = withContext(Dispatchers.Default) {
                    val refinedMask = if (ed.edgeSmooth > 0 || ed.featherLevel > 0) {
                        ImageProcessingEngine.applyFeatherAndSmooth(
                            mask,
                            s.width,
                            s.height,
                            ed.edgeSmooth,
                            ed.featherLevel,
                        )
                    } else {
                        mask
                    }
                    val tplRes = when (ed.bgMode) {
                        PgBackgroundMode.TEMPLATE_STUDIO -> R.drawable.img_bg_studio_minimal_1795492297797
                        PgBackgroundMode.TEMPLATE_GRADIENT -> R.drawable.img_bg_gradient_mesh_1795492263431
                        else -> null
                    }
                    ImageProcessingEngine.composePgBitmap(
                        context = appContext,
                        original = s.originalBitmap,
                        alphaMask = refinedMask,
                        bgMode = ed.bgMode,
                        solidColor = ed.solidColorArgb,
                        templateResId = tplRes,
                        customBgBitmap = ed.customBgBitmap,
                        bgBlurRadius = ed.bgBlurRadius,
                        subjectShadowEnabled = ed.subjectShadowEnabled,
                        aspectRatio = ed.aspectRatio,
                        scalePercent = ed.scalePercent,
                        cropZoom = ed.cropZoom,
                        cropOffsetX = ed.cropOffsetX,
                        cropOffsetY = ed.cropOffsetY,
                    )
                }
                _editorState.update { it.copy(renderedBitmap = composed) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val msg = if (e is OutOfMemoryError) {
                    "Low memory while refreshing preview. Try reducing crop zoom or exporting now."
                } else {
                    e.localizedMessage ?: "Preview refresh failed. Please retry."
                }
                _exportState.update { it.copy(errorMessage = msg) }
            }
        }
    }

    override fun onCleared() {
        processingJob?.cancel()
        recomposeJob?.cancel()
        recutJob?.cancel()
        super.onCleared()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                PgRemoverViewModel(
                    recentImagesRepository = RecentProcessedImageRepository.create(app.applicationContext),
                )
            }
        }
    }
}
