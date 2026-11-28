package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.FileExportHelper
import com.example.engine.PdfProcessingEngine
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
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class SelectedPdfItem(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val displayName: String,
    val pageCount: Int,
    val sizeBytes: Long,
)

data class PdfMergeUiState(
    val selectedPdfs: List<SelectedPdfItem> = emptyList(),
    val outputFileName: String = "Fasynq_Merged",
    val isLoadingFiles: Boolean = false,
    val isMerging: Boolean = false,
    val mergeProgress: Float = 0f,
    val statusMessage: String = "",
    val mergedFile: File? = null,
    val mergedPageCount: Int = 0,
    val mergedSizeBytes: Long = 0L,
    val mergedPreviews: List<Bitmap> = emptyList(),
    val isSaving: Boolean = false,
    val saveSuccessMessage: String? = null,
    val errorMessage: String? = null,
) {
    val totalInputPages: Int
        get() = selectedPdfs.sumOf { it.pageCount.coerceAtLeast(1) }

    val totalInputBytes: Long
        get() = selectedPdfs.sumOf { it.sizeBytes.coerceAtLeast(0L) }

    val canMerge: Boolean
        get() = selectedPdfs.size >= 2 && !isMerging && !isLoadingFiles
}

/**
 * ViewModel for the local on-device Merge PDF feature.
 * Manages multi-PDF selection, reordering, custom naming, background Coroutine merging,
 * and local export (Save honoring DataStore save location, Share, and Print).
 */
class PdfMergeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PdfMergeUiState())
    val uiState: StateFlow<PdfMergeUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun addPdfUris(
        context: Context,
        uris: List<Uri>,
        onAddedHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        if (uris.isEmpty()) return
        val appContext = context.applicationContext
        _uiState.update {
            it.copy(
                isLoadingFiles = true,
                errorMessage = null,
                saveSuccessMessage = null,
            )
        }
        viewModelScope.launch {
            try {
                val existingUris = _uiState.value.selectedPdfs.map { it.uri.toString() }.toSet()
                val newlyLoaded = withContext(Dispatchers.IO) {
                    uris.filterNot { it.toString() in existingUris }.map { uri ->
                        val name = FileExportHelper.getDisplayName(appContext, uri)
                        val size = FileExportHelper.getFileSizeBytes(appContext, uri)
                        val pages = readPageCountSafe(appContext, uri)
                        SelectedPdfItem(
                            uri = uri,
                            displayName = name,
                            pageCount = pages,
                            sizeBytes = size,
                        )
                    }
                }
                _uiState.update { state ->
                    state.copy(
                        selectedPdfs = state.selectedPdfs + newlyLoaded,
                        isLoadingFiles = false,
                        mergedFile = null,
                        mergedPreviews = emptyList(),
                        saveSuccessMessage = null,
                        errorMessage = null,
                    )
                }
                if (newlyLoaded.isNotEmpty()) {
                    onAddedHaptic()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isLoadingFiles = false,
                        errorMessage = e.localizedMessage ?: "Could not read selected PDF files.",
                    )
                }
            }
        }
    }

    fun loadSamplePdfs(
        context: Context,
        onLoadedHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val appContext = context.applicationContext
        _uiState.update {
            it.copy(
                isLoadingFiles = true,
                errorMessage = null,
                saveSuccessMessage = null,
            )
        }
        viewModelScope.launch {
            try {
                val sampleItems = withContext(Dispatchers.IO) {
                    val f1 = createSamplePdf(
                        context = appContext,
                        fileName = "Sample_Project_Brief.pdf",
                        title = "Project Brief — Part 1",
                        accentColor = Color.rgb(20, 184, 166),
                        pageLines = listOf(
                            listOf("EveryTool Sample Document #1", "Section 1: Overview & Goals", "Generated locally on your device."),
                            listOf("Section 2: Milestones", "• Multi-PDF Merge Queue", "• Custom Reordering & Preview"),
                        ),
                    )
                    val f2 = createSamplePdf(
                        context = appContext,
                        fileName = "Sample_Design_Specs.pdf",
                        title = "Design Specs — Part 2",
                        accentColor = Color.rgb(59, 130, 246),
                        pageLines = listOf(
                            listOf("EveryTool Sample Document #2", "Section 3: Visual System", "Drag-and-Drop Batch Reordering Ready."),
                        ),
                    )
                    val f3 = createSamplePdf(
                        context = appContext,
                        fileName = "Sample_Appendix_Notes.pdf",
                        title = "Appendix & Summary — Part 3",
                        accentColor = Color.rgb(139, 92, 246),
                        pageLines = listOf(
                            listOf("EveryTool Sample Document #3", "Appendix A: Local Privacy Spec", "Zero uploads · 100% On-Device."),
                        ),
                    )
                    listOf(
                        SelectedPdfItem(
                            uri = Uri.fromFile(f1),
                            displayName = f1.name,
                            pageCount = 2,
                            sizeBytes = f1.length(),
                        ),
                        SelectedPdfItem(
                            uri = Uri.fromFile(f2),
                            displayName = f2.name,
                            pageCount = 1,
                            sizeBytes = f2.length(),
                        ),
                        SelectedPdfItem(
                            uri = Uri.fromFile(f3),
                            displayName = f3.name,
                            pageCount = 1,
                            sizeBytes = f3.length(),
                        ),
                    )
                }
                _uiState.update {
                    it.copy(
                        selectedPdfs = sampleItems,
                        isLoadingFiles = false,
                        mergedFile = null,
                        mergedPreviews = emptyList(),
                        saveSuccessMessage = null,
                        errorMessage = null,
                    )
                }
                onLoadedHaptic()
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isLoadingFiles = false,
                        errorMessage = e.localizedMessage ?: "Unable to create sample PDFs.",
                    )
                }
            }
        }
    }

    fun moveItem(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val list = state.selectedPdfs
            if (fromIndex == toIndex || fromIndex !in list.indices || toIndex !in list.indices) {
                return@update state
            }
            val mutable = list.toMutableList()
            val moved = mutable.removeAt(fromIndex)
            mutable.add(toIndex, moved)
            state.copy(
                selectedPdfs = mutable,
                mergedFile = null,
                mergedPreviews = emptyList(),
                saveSuccessMessage = null,
            )
        }
    }

    fun moveItemUp(index: Int) {
        moveItem(index, index - 1)
    }

    fun moveItemDown(index: Int) {
        moveItem(index, index + 1)
    }

    fun sortByNameAsc() {
        _uiState.update { state ->
            if (state.selectedPdfs.size < 2) return@update state
            state.copy(
                selectedPdfs = state.selectedPdfs.sortedBy { it.displayName.lowercase() },
                mergedFile = null,
                mergedPreviews = emptyList(),
                saveSuccessMessage = null,
            )
        }
    }

    fun reverseOrder() {
        _uiState.update { state ->
            if (state.selectedPdfs.size < 2) return@update state
            state.copy(
                selectedPdfs = state.selectedPdfs.reversed(),
                mergedFile = null,
                mergedPreviews = emptyList(),
                saveSuccessMessage = null,
            )
        }
    }

    fun removeItem(itemId: String) {
        _uiState.update { state ->
            state.copy(
                selectedPdfs = state.selectedPdfs.filterNot { it.id == itemId },
                mergedFile = null,
                mergedPreviews = emptyList(),
                saveSuccessMessage = null,
            )
        }
    }

    fun clearAll() {
        activeJob?.cancel()
        _uiState.update {
            it.copy(
                selectedPdfs = emptyList(),
                isMerging = false,
                mergeProgress = 0f,
                statusMessage = "",
                mergedFile = null,
                mergedPageCount = 0,
                mergedSizeBytes = 0L,
                mergedPreviews = emptyList(),
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }
    }

    fun updateOutputFileName(raw: String) {
        val cleaned = raw.replace(Regex("[/\\\\:*?\"<>|]"), "").take(64)
        _uiState.update { it.copy(outputFileName = cleaned) }
    }

    fun mergePdfs(
        context: Context,
        onCompleteHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val state = _uiState.value
        if (state.selectedPdfs.size < 2) {
            onErrorHaptic()
            _uiState.update {
                it.copy(errorMessage = "Select at least 2 PDF files to merge into a single document.")
            }
            return
        }

        val appContext = context.applicationContext
        val uris = state.selectedPdfs.map { it.uri }
        val baseName = state.outputFileName.trim().removeSuffix(".pdf").ifBlank { "EveryTool_Merged" }

        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isMerging = true,
                mergeProgress = 0.06f,
                statusMessage = "Preparing ${uris.size} PDF documents…",
                errorMessage = null,
                saveSuccessMessage = null,
            )
        }

        activeJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    ensureActive()
                    val processRes = PdfProcessingEngine.managePdfPages(
                        context = appContext,
                        uris = uris,
                        toolId = "merge_pdf",
                        onProgress = { progress, status ->
                            _uiState.update { curr ->
                                curr.copy(
                                    mergeProgress = progress.coerceIn(0.06f, 0.98f),
                                    statusMessage = status,
                                )
                            }
                        },
                    )
                    ensureActive()
                    val rawFile = processRes.outputFile
                        ?: throw IllegalStateException("Merged PDF output was not generated.")
                    val namedFile = File(rawFile.parentFile, "${baseName}.pdf")
                    val finalFile = if (rawFile.absolutePath != namedFile.absolutePath) {
                        rawFile.copyTo(namedFile, overwrite = true)
                        runCatching { rawFile.delete() }
                        namedFile
                    } else {
                        rawFile
                    }
                    val actualPages = readPageCountFromFile(finalFile)
                        .takeIf { it > 0 } ?: processRes.pageCount
                    Triple(finalFile, actualPages, processRes.previewBitmaps)
                }

                val (file, pageCount, previews) = result
                _uiState.update {
                    it.copy(
                        isMerging = false,
                        mergeProgress = 1f,
                        statusMessage = "Merged ${uris.size} PDFs into $pageCount pages",
                        mergedFile = file,
                        mergedPageCount = pageCount,
                        mergedSizeBytes = file.length(),
                        mergedPreviews = previews,
                        errorMessage = null,
                    )
                }
                onCompleteHaptic()
            } catch (e: CancellationException) {
                _uiState.update {
                    it.copy(isMerging = false, mergeProgress = 0f, statusMessage = "")
                }
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isMerging = false,
                        mergeProgress = 0f,
                        errorMessage = e.localizedMessage ?: "Failed to merge selected PDFs.",
                    )
                }
            }
        }
    }

    fun cancelMerge() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update { it.copy(isMerging = false, mergeProgress = 0f, statusMessage = "") }
    }

    fun saveMergedPdf(
        context: Context,
        onSuccessHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val file = _uiState.value.mergedFile ?: return
        val appContext = context.applicationContext
        val desiredName = _uiState.value.outputFileName
            .trim()
            .removeSuffix(".pdf")
            .ifBlank { "EveryTool_Merged" } + ".pdf"

        _uiState.update { it.copy(isSaving = true, errorMessage = null, saveSuccessMessage = null) }
        viewModelScope.launch {
            try {
                val saveRes = withContext(Dispatchers.IO) {
                    FileExportHelper.saveFileToDevice(
                        context = appContext,
                        sourceFile = file,
                        mimeType = "application/pdf",
                        displayName = desiredName,
                    )
                }
                saveRes
                    .onSuccess { msg ->
                        onSuccessHaptic()
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                saveSuccessMessage = msg,
                                errorMessage = null,
                            )
                        }
                    }
                    .onFailure { err ->
                        onErrorHaptic()
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                errorMessage = err.localizedMessage ?: "Could not save merged PDF.",
                            )
                        }
                    }
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.localizedMessage ?: "Could not save merged PDF.",
                    )
                }
            }
        }
    }

    fun shareMergedPdf(context: Context) {
        val file = _uiState.value.mergedFile ?: return
        FileExportHelper.shareFile(
            context = context,
            file = file,
            mimeType = "application/pdf",
            chooserTitle = "Share Merged PDF",
        ).onFailure { err ->
            _uiState.update {
                it.copy(errorMessage = err.localizedMessage ?: "Could not open share sheet.")
            }
        }
    }

    fun printMergedPdf(context: Context) {
        val file = _uiState.value.mergedFile ?: return
        FileExportHelper.printPdfFile(
            context = context,
            pdfFile = file,
            jobName = file.nameWithoutExtension,
        ).onFailure { err ->
            _uiState.update {
                it.copy(errorMessage = err.localizedMessage ?: "Unable to start print job.")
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

    private fun readPageCountSafe(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            } ?: 1
        } catch (_: Exception) {
            1
        }
    }

    private fun readPageCountFromFile(file: File): Int {
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            }
        } catch (_: Exception) {
            0
        }
    }

    private fun createSamplePdf(
        context: Context,
        fileName: String,
        title: String,
        accentColor: Int,
        pageLines: List<List<String>>,
    ): File {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val file = File(dir, fileName)
        val doc = PdfDocument()
        try {
            pageLines.forEachIndexed { idx, lines ->
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
                canvas.drawRect(0f, 0f, 595f, 96f, headerPaint)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 22f
                    isFakeBoldText = true
                }
                canvas.drawText(title, 40f, 58f, titlePaint)

                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(30, 41, 59)
                    textSize = 15f
                }
                var y = 154f
                lines.forEach { line ->
                    canvas.drawText(line, 40f, y, bodyPaint)
                    y += 34f
                }

                val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(100, 116, 139)
                    textSize = 11f
                }
                canvas.drawText("EveryTool Local PDF · Page ${idx + 1}", 40f, 800f, footerPaint)
                doc.finishPage(page)
            }
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        return file
    }
}
