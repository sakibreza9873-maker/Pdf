package com.example.pdfcompressor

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
 * ViewModel for the strictly local, on-device PDF Compressor module.
 */
class PdfCompressorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PdfCompressorUiState())
    val uiState: StateFlow<PdfCompressorUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun applyInitialToolDefaults(toolId: String) {
        val current = _uiState.value
        if (current.selectedDocument != null) return
        val preset = when (toolId) {
            "reduce_resolution", "optimize_for_web" -> PdfCompressionPreset.COMPACT
            "advanced_compression" -> PdfCompressionPreset.CUSTOM
            "reduce_image_quality" -> PdfCompressionPreset.RECOMMENDED
            else -> PdfCompressionPreset.RECOMMENDED
        }
        val colorMode = when (toolId) {
            "grayscale_pdf" -> PdfColorMode.GRAYSCALE
            else -> PdfColorMode.CRISP_TEXT
        }
        _uiState.update {
            it.copy(
                config = it.config.copy(
                    preset = preset,
                    colorMode = colorMode,
                ),
            )
        }
    }

    fun loadPdf(
        context: Context,
        uri: Uri,
        onLoadedHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val appContext = context.applicationContext
        activeJob?.cancel()
        recycleCurrentBitmaps()
        _uiState.update {
            it.copy(
                isLoadingFile = true,
                report = null,
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val info = PdfCompressorEngine.inspectPdf(appContext, uri)
                val base = info.displayName.substringBeforeLast(".").take(48).ifBlank { "Document" }
                _uiState.update {
                    it.copy(
                        selectedDocument = info,
                        outputFileName = "${base}_compressed",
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
                        errorMessage = e.localizedMessage ?: "Could not open the selected PDF file.",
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
        recycleCurrentBitmaps()
        _uiState.update {
            it.copy(
                isLoadingFile = true,
                report = null,
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val sampleFile = PdfCompressorEngine.createSamplePdf(appContext)
                val info = PdfCompressorEngine.inspectPdf(appContext, Uri.fromFile(sampleFile))
                _uiState.update {
                    it.copy(
                        selectedDocument = info,
                        outputFileName = "Sample_Rich_Report_compressed",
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
                        errorMessage = e.localizedMessage ?: "Could not prepare sample PDF.",
                    )
                }
            }
        }
    }

    fun selectPreset(preset: PdfCompressionPreset) {
        _uiState.update { state ->
            state.copy(
                config = state.config.copy(
                    preset = preset,
                    customDpi = if (preset == PdfCompressionPreset.CUSTOM) state.config.customDpi else preset.targetDpi,
                    customQuality = if (preset == PdfCompressionPreset.CUSTOM) state.config.customQuality else preset.jpegQuality,
                ),
                saveSuccessMessage = null,
            )
        }
    }

    fun selectColorMode(mode: PdfColorMode) {
        _uiState.update { state ->
            state.copy(
                config = state.config.copy(colorMode = mode),
                saveSuccessMessage = null,
            )
        }
    }

    fun updateCustomDpi(dpi: Int) {
        _uiState.update { state ->
            state.copy(
                config = state.config.copy(
                    preset = PdfCompressionPreset.CUSTOM,
                    customDpi = dpi.coerceIn(96, 220),
                ),
            )
        }
    }

    fun updateCustomQuality(quality: Int) {
        _uiState.update { state ->
            state.copy(
                config = state.config.copy(
                    preset = PdfCompressionPreset.CUSTOM,
                    customQuality = quality.coerceIn(38, 92),
                ),
            )
        }
    }

    fun toggleStripMetadata(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(config = state.config.copy(stripMetadata = enabled))
        }
    }

    fun toggleTargetSize(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(config = state.config.copy(useTargetSize = enabled))
        }
    }

    fun updateTargetSizeKb(kb: Int) {
        _uiState.update { state ->
            state.copy(config = state.config.copy(targetSizeKb = kb.coerceIn(80, 10_000)))
        }
    }

    fun updateOutputFileName(raw: String) {
        val cleaned = raw.replace(Regex("[/\\\\:*?\"<>|]"), "").take(64)
        _uiState.update { it.copy(outputFileName = cleaned) }
    }

    fun compressPdf(
        context: Context,
        onCompleteHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val state = _uiState.value
        val doc = state.selectedDocument ?: return
        val appContext = context.applicationContext

        activeJob?.cancel()
        recycleReportBitmaps()
        _uiState.update {
            it.copy(
                isCompressing = true,
                progress = 0.05f,
                statusMessage = "Starting on-device compression…",
                report = null,
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }

        activeJob = viewModelScope.launch {
            try {
                val report = PdfCompressorEngine.compressPdf(
                    context = appContext,
                    uri = doc.uri,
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
                        isCompressing = false,
                        progress = 1f,
                        statusMessage = "Compressed locally on device",
                        report = report,
                        errorMessage = null,
                    )
                }
                onCompleteHaptic()
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isCompressing = false, progress = 0f, statusMessage = "") }
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isCompressing = false,
                        progress = 0f,
                        errorMessage = e.localizedMessage ?: "PDF compression failed.",
                    )
                }
            }
        }
    }

    fun cancelCompression() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update { it.copy(isCompressing = false, progress = 0f, statusMessage = "") }
    }

    fun saveCompressedPdf(
        context: Context,
        onSuccessHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val file = _uiState.value.report?.outputFile ?: return
        val appContext = context.applicationContext
        val desiredName = _uiState.value.outputFileName
            .trim()
            .removeSuffix(".pdf")
            .ifBlank { "EveryTool_Compressed" } + ".pdf"

        _uiState.update { it.copy(isSaving = true, errorMessage = null, saveSuccessMessage = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                FileExportHelper.saveFileToDevice(
                    context = appContext,
                    sourceFile = file,
                    mimeType = "application/pdf",
                    displayName = desiredName,
                )
            }
            result
                .onSuccess { msg ->
                    onSuccessHaptic()
                    _uiState.update { it.copy(isSaving = false, saveSuccessMessage = msg, errorMessage = null) }
                }
                .onFailure { err ->
                    onErrorHaptic()
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = err.localizedMessage ?: "Could not save compressed PDF.")
                    }
                }
        }
    }

    fun shareCompressedPdf(context: Context) {
        val file = _uiState.value.report?.outputFile ?: return
        FileExportHelper.shareFile(
            context = context,
            file = file,
            mimeType = "application/pdf",
            chooserTitle = "Share Compressed PDF",
        ).onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Could not open share sheet.") }
        }
    }

    fun printCompressedPdf(context: Context) {
        val file = _uiState.value.report?.outputFile ?: return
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
        recycleCurrentBitmaps()
        _uiState.update {
            PdfCompressorUiState(config = it.config)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun cleanupTempFiles(context: Context) {
        activeJob?.cancel()
        recycleCurrentBitmaps()
        FileExportHelper.cleanupTempFiles(context.applicationContext)
    }

    private fun recycleReportBitmaps() {
        _uiState.value.report?.previewBitmaps?.forEach { if (!it.isRecycled) it.recycle() }
    }

    private fun recycleCurrentBitmaps() {
        recycleReportBitmaps()
        _uiState.value.selectedDocument?.coverPreview?.let { if (!it.isRecycled) it.recycle() }
    }

    override fun onCleared() {
        activeJob?.cancel()
        recycleCurrentBitmaps()
        super.onCleared()
    }
}
