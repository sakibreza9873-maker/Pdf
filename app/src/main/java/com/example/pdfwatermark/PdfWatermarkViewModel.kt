package com.example.pdfwatermark

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.FileExportHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel for the strictly local on-device PDF Watermarking module.
 */
class PdfWatermarkViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PdfWatermarkUiState())
    val uiState: StateFlow<PdfWatermarkUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun loadPdf(
        context: Context,
        uri: Uri,
        onLoadedHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val appContext = context.applicationContext
        activeJob?.cancel()
        recycleSourceAndResultBitmaps()
        _uiState.update {
            it.copy(
                isLoadingFile = true,
                result = null,
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val info = PdfWatermarkEngine.inspectPdf(appContext, uri)
                val base = info.displayName.substringBeforeLast(".").take(48).ifBlank { "Document" }
                _uiState.update {
                    it.copy(
                        sourceDocument = info,
                        outputFileName = "${base}_watermarked",
                        isLoadingFile = false,
                        errorMessage = null,
                    )
                }
                onLoadedHaptic()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isLoadingFile = false,
                        errorMessage = e.localizedMessage ?: "Unable to read the selected PDF file.",
                    )
                }
            }
        }
    }

    fun loadSamplePdf(
        context: Context,
        onLoadedHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val appContext = context.applicationContext
        activeJob?.cancel()
        recycleSourceAndResultBitmaps()
        _uiState.update {
            it.copy(
                isLoadingFile = true,
                result = null,
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val sampleFile = PdfWatermarkEngine.createSamplePdf(appContext)
                val info = PdfWatermarkEngine.inspectPdf(appContext, Uri.fromFile(sampleFile))
                _uiState.update {
                    it.copy(
                        sourceDocument = info,
                        outputFileName = "Sample_Contract_watermarked",
                        isLoadingFile = false,
                        errorMessage = null,
                    )
                }
                onLoadedHaptic()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isLoadingFile = false,
                        errorMessage = e.localizedMessage ?: "Unable to create sample PDF.",
                    )
                }
            }
        }
    }

    fun loadWatermarkImage(
        context: Context,
        uri: Uri,
        onLoadedHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                val (bmp, name) = PdfWatermarkEngine.decodeOverlayImage(appContext, uri, maxEdgePx = 700)
                val oldOverlay = _uiState.value.overlayPreviewBitmap
                _uiState.update { state ->
                    state.copy(
                        overlayPreviewBitmap = bmp,
                        config = state.config.copy(
                            overlayType = WatermarkOverlayType.IMAGE,
                            imageUri = uri,
                            imageDisplayName = name,
                        ),
                        result = null,
                        saveSuccessMessage = null,
                        errorMessage = null,
                    )
                }
                oldOverlay?.let { if (!it.isRecycled && it !== bmp) it.recycle() }
                onLoadedHaptic()
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Could not load selected watermark image.")
                }
            }
        }
    }

    fun selectOverlayType(type: WatermarkOverlayType) {
        _uiState.update { it.copy(config = it.config.copy(overlayType = type), saveSuccessMessage = null) }
    }

    fun updateText(value: String) {
        _uiState.update { it.copy(config = it.config.copy(text = value.take(64)), saveSuccessMessage = null) }
    }

    fun updateFontSize(sizePt: Float) {
        _uiState.update { it.copy(config = it.config.copy(fontSizePt = sizePt.coerceIn(18f, 96f))) }
    }

    fun toggleBold(bold: Boolean) {
        _uiState.update { it.copy(config = it.config.copy(isBold = bold)) }
    }

    fun selectColor(argb: Int) {
        _uiState.update { it.copy(config = it.config.copy(colorArgb = argb)) }
    }

    fun updateImageScale(fraction: Float) {
        _uiState.update { it.copy(config = it.config.copy(imageScaleFraction = fraction.coerceIn(0.14f, 0.80f))) }
    }

    fun updateOpacity(opacity: Float) {
        _uiState.update { it.copy(config = it.config.copy(opacity = opacity.coerceIn(0.05f, 1f))) }
    }

    fun updateRotation(degrees: Float) {
        _uiState.update { it.copy(config = it.config.copy(rotationDegrees = degrees.coerceIn(-180f, 180f))) }
    }

    fun selectPosition(position: WatermarkPosition) {
        _uiState.update { it.copy(config = it.config.copy(position = position)) }
    }

    fun selectPageScope(scope: WatermarkPageScope) {
        _uiState.update { it.copy(config = it.config.copy(pageScope = scope)) }
    }

    fun updateOutputFileName(raw: String) {
        val cleaned = raw.replace(Regex("[/\\\\:*?\"<>|]"), "").take(64)
        _uiState.update { it.copy(outputFileName = cleaned) }
    }

    fun applyWatermark(
        context: Context,
        onCompleteHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val state = _uiState.value
        val doc = state.sourceDocument ?: return
        if (state.config.overlayType == WatermarkOverlayType.TEXT && state.config.text.isBlank()) {
            onErrorHaptic()
            _uiState.update { it.copy(errorMessage = "Enter watermark text before applying.") }
            return
        }
        if (state.config.overlayType == WatermarkOverlayType.IMAGE && state.config.imageUri == null) {
            onErrorHaptic()
            _uiState.update { it.copy(errorMessage = "Select an overlay image before applying.") }
            return
        }

        val appContext = context.applicationContext
        activeJob?.cancel()
        recycleResultBitmaps()
        _uiState.update {
            it.copy(
                isProcessing = true,
                progress = 0.05f,
                statusMessage = "Applying watermark locally…",
                result = null,
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }

        activeJob = viewModelScope.launch {
            try {
                val res = PdfWatermarkEngine.applyWatermark(
                    context = appContext,
                    pdfUri = doc.uri,
                    config = state.config,
                    outputBaseName = state.outputFileName,
                    onProgress = { prog, msg ->
                        _uiState.update { curr ->
                            curr.copy(
                                progress = prog.coerceIn(0.05f, 0.99f),
                                statusMessage = msg,
                            )
                        }
                    },
                )
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        progress = 1f,
                        statusMessage = "Watermarked ${res.watermarkedPages} of ${res.pageCount} pages",
                        result = res,
                        errorMessage = null,
                    )
                }
                onCompleteHaptic()
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isProcessing = false, progress = 0f, statusMessage = "") }
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        progress = 0f,
                        errorMessage = e.localizedMessage ?: "Failed to apply watermark.",
                    )
                }
            }
        }
    }

    fun cancelProcessing() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update { it.copy(isProcessing = false, progress = 0f, statusMessage = "") }
    }

    fun saveWatermarkedPdf(
        context: Context,
        onSuccessHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val file = _uiState.value.result?.outputFile ?: return
        val appContext = context.applicationContext
        val desiredName = _uiState.value.outputFileName
            .trim()
            .removeSuffix(".pdf")
            .ifBlank { "EveryTool_Watermarked" } + ".pdf"

        _uiState.update { it.copy(isSaving = true, errorMessage = null, saveSuccessMessage = null) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                FileExportHelper.saveFileToDevice(
                    context = appContext,
                    sourceFile = file,
                    mimeType = "application/pdf",
                    displayName = desiredName,
                )
            }
            res
                .onSuccess { msg ->
                    onSuccessHaptic()
                    _uiState.update { it.copy(isSaving = false, saveSuccessMessage = msg, errorMessage = null) }
                }
                .onFailure { err ->
                    onErrorHaptic()
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = err.localizedMessage ?: "Could not save watermarked PDF.")
                    }
                }
        }
    }

    fun shareWatermarkedPdf(context: Context) {
        val file = _uiState.value.result?.outputFile ?: return
        FileExportHelper.shareFile(
            context = context,
            file = file,
            mimeType = "application/pdf",
            chooserTitle = "Share Watermarked PDF",
        ).onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Could not open share sheet.") }
        }
    }

    fun printWatermarkedPdf(context: Context) {
        val file = _uiState.value.result?.outputFile ?: return
        FileExportHelper.printPdfFile(
            context = context,
            pdfFile = file,
            jobName = file.nameWithoutExtension,
        ).onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Unable to start print job.") }
        }
    }

    fun clearDocument() {
        activeJob?.cancel()
        recycleSourceAndResultBitmaps()
        _uiState.update {
            it.copy(
                sourceDocument = null,
                result = null,
                isProcessing = false,
                progress = 0f,
                statusMessage = "",
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun cleanupTempFiles(context: Context) {
        activeJob?.cancel()
        recycleAllBitmaps()
        FileExportHelper.cleanupTempFiles(context.applicationContext)
    }

    private fun recycleResultBitmaps() {
        _uiState.value.result?.previewBitmaps?.forEach { if (!it.isRecycled) it.recycle() }
    }

    private fun recycleSourceAndResultBitmaps() {
        recycleResultBitmaps()
        _uiState.value.sourceDocument?.coverPreview?.let { if (!it.isRecycled) it.recycle() }
    }

    private fun recycleAllBitmaps() {
        recycleSourceAndResultBitmaps()
        _uiState.value.overlayPreviewBitmap?.let { if (!it.isRecycled) it.recycle() }
    }

    override fun onCleared() {
        activeJob?.cancel()
        recycleAllBitmaps()
        super.onCleared()
    }
}
