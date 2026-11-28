package com.example.ocrscanner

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
 * ViewModel for the offline on-device OCR Scanner studio.
 * Orchestrates camera/gallery captures, offline ML Kit text recognition, live text editing per
 * scanned page, searchable/text-editable PDF generation, and local save/share/print.
 */
class OcrScannerViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(OcrScannerUiState())
    val uiState: StateFlow<OcrScannerUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun applyInitialToolDefaults(toolId: String) {
        if (_uiState.value.pages.isNotEmpty()) return
        val mode = when (toolId) {
            "ocr_pdf", "image_to_text" -> OcrPdfOutputMode.EDITABLE_TEXT
            else -> OcrPdfOutputMode.SEARCHABLE_SCAN
        }
        _uiState.update { it.copy(outputMode = mode) }
    }

    fun addCapturedUris(
        context: Context,
        uris: List<Uri>,
        sourceLabelPrefix: String = "Scan",
        onCompleteHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        if (uris.isEmpty()) return
        val appContext = context.applicationContext
        _uiState.update {
            it.copy(
                isBusyScanning = true,
                statusMessage = "Running offline on-device OCR…",
                exportResult = null,
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val startIndex = _uiState.value.pages.size
                val scanned = mutableListOf<ScannedOcrPage>()
                uris.forEachIndexed { idx, uri ->
                    _uiState.update {
                        it.copy(statusMessage = "Recognizing text on page ${startIndex + idx + 1} offline…")
                    }
                    val page = OcrScannerEngine.recognizeDocumentImage(
                        context = appContext,
                        uri = uri,
                        label = "$sourceLabelPrefix ${startIndex + idx + 1}",
                    )
                    scanned.add(page)
                }
                _uiState.update { state ->
                    val updated = state.pages + scanned
                    state.copy(
                        pages = updated,
                        activePageIndex = (updated.size - 1).coerceAtLeast(0),
                        isBusyScanning = false,
                        statusMessage = "",
                        errorMessage = null,
                    )
                }
                onCompleteHaptic()
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isBusyScanning = false, statusMessage = "") }
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isBusyScanning = false,
                        statusMessage = "",
                        errorMessage = e.localizedMessage ?: "Offline OCR recognition failed.",
                    )
                }
            }
        }
    }

    fun loadSampleDocumentScan(
        context: Context,
        onCompleteHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val appContext = context.applicationContext
        _uiState.update {
            it.copy(
                isBusyScanning = true,
                statusMessage = "Creating local sample scan & running offline OCR…",
                errorMessage = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val sampleUri = OcrScannerEngine.createSampleDocumentImage(appContext)
                val page = OcrScannerEngine.recognizeDocumentImage(
                    context = appContext,
                    uri = sampleUri,
                    label = "Sample Invoice",
                )
                _uiState.update { state ->
                    val updated = state.pages + page
                    state.copy(
                        pages = updated,
                        activePageIndex = updated.lastIndex,
                        isBusyScanning = false,
                        statusMessage = "",
                        exportResult = null,
                        saveSuccessMessage = null,
                    )
                }
                onCompleteHaptic()
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isBusyScanning = false,
                        statusMessage = "",
                        errorMessage = e.localizedMessage ?: "Could not scan sample document.",
                    )
                }
            }
        }
    }

    fun selectActivePage(index: Int) {
        _uiState.update { state ->
            if (index !in state.pages.indices) state else state.copy(activePageIndex = index)
        }
    }

    fun updateActivePageText(newText: String) {
        _uiState.update { state ->
            val idx = state.activePageIndex
            if (idx !in state.pages.indices) return@update state
            val updated = state.pages.toMutableList()
            updated[idx] = updated[idx].copy(editedText = newText)
            state.copy(
                pages = updated,
                exportResult = null,
                saveSuccessMessage = null,
            )
        }
    }

    fun removePage(pageId: String) {
        _uiState.update { state ->
            val target = state.pages.find { it.id == pageId }
            target?.thumbnail?.let { if (!it.isRecycled) it.recycle() }
            val remaining = state.pages.filterNot { it.id == pageId }
            state.copy(
                pages = remaining,
                activePageIndex = state.activePageIndex.coerceIn(0, (remaining.size - 1).coerceAtLeast(0)),
                exportResult = null,
                saveSuccessMessage = null,
            )
        }
    }

    fun selectFilter(filter: OcrScanFilter) {
        _uiState.update { it.copy(scanFilter = filter, exportResult = null, saveSuccessMessage = null) }
    }

    fun selectOutputMode(mode: OcrPdfOutputMode) {
        _uiState.update { it.copy(outputMode = mode, exportResult = null, saveSuccessMessage = null) }
    }

    fun updateOutputFileName(raw: String) {
        val cleaned = raw.replace(Regex("[/\\\\:*?\"<>|]"), "").take(64)
        _uiState.update { it.copy(outputFileName = cleaned) }
    }

    fun exportSearchablePdf(
        context: Context,
        onCompleteHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val state = _uiState.value
        if (!state.canExport) return
        val appContext = context.applicationContext

        activeJob?.cancel()
        recycleExportBitmaps()
        _uiState.update {
            it.copy(
                isExporting = true,
                progress = 0.06f,
                statusMessage = "Generating searchable PDF locally…",
                exportResult = null,
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }

        activeJob = viewModelScope.launch {
            try {
                val res = OcrScannerEngine.exportSearchablePdf(
                    context = appContext,
                    pages = state.pages,
                    filter = state.scanFilter,
                    outputMode = state.outputMode,
                    outputBaseName = state.outputFileName,
                    onProgress = { prog, msg ->
                        _uiState.update { curr ->
                            curr.copy(progress = prog.coerceIn(0.06f, 0.99f), statusMessage = msg)
                        }
                    },
                )
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        progress = 1f,
                        statusMessage = "Searchable PDF ready",
                        exportResult = res,
                        errorMessage = null,
                    )
                }
                onCompleteHaptic()
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isExporting = false, progress = 0f, statusMessage = "") }
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        progress = 0f,
                        errorMessage = e.localizedMessage ?: "Failed to build searchable PDF.",
                    )
                }
            }
        }
    }

    fun cancelWork() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update {
            it.copy(isBusyScanning = false, isExporting = false, progress = 0f, statusMessage = "")
        }
    }

    fun saveExportedPdf(
        context: Context,
        onSuccessHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val file = _uiState.value.exportResult?.outputFile ?: return
        val appContext = context.applicationContext
        val desiredName = _uiState.value.outputFileName
            .trim()
            .removeSuffix(".pdf")
            .ifBlank { "EveryTool_OCR_Scan" } + ".pdf"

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
                        it.copy(isSaving = false, errorMessage = err.localizedMessage ?: "Could not save PDF.")
                    }
                }
        }
    }

    fun shareExportedPdf(context: Context) {
        val file = _uiState.value.exportResult?.outputFile ?: return
        FileExportHelper.shareFile(
            context = context,
            file = file,
            mimeType = "application/pdf",
            chooserTitle = "Share Searchable PDF",
        ).onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Could not open share sheet.") }
        }
    }

    fun printExportedPdf(context: Context) {
        val file = _uiState.value.exportResult?.outputFile ?: return
        FileExportHelper.printPdfFile(
            context = context,
            pdfFile = file,
            jobName = file.nameWithoutExtension,
        ).onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Unable to start print job.") }
        }
    }

    fun clearAll() {
        activeJob?.cancel()
        recycleAllBitmaps()
        _uiState.update { OcrScannerUiState(scanFilter = it.scanFilter, outputMode = it.outputMode) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun cleanupTempFiles(context: Context) {
        activeJob?.cancel()
        recycleAllBitmaps()
        FileExportHelper.cleanupTempFiles(context.applicationContext)
    }

    private fun recycleExportBitmaps() {
        _uiState.value.exportResult?.previewBitmaps?.forEach { if (!it.isRecycled) it.recycle() }
    }

    private fun recycleAllBitmaps() {
        recycleExportBitmaps()
        _uiState.value.pages.forEach { p -> p.thumbnail?.let { if (!it.isRecycled) it.recycle() } }
    }

    override fun onCleared() {
        activeJob?.cancel()
        recycleAllBitmaps()
        super.onCleared()
    }
}
