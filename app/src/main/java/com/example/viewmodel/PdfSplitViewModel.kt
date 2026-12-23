package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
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
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PageSelectionPreset(val label: String) {
    ALL("All"),
    ODD("Odd"),
    EVEN("Even"),
    FIRST_HALF("First Half"),
    SECOND_HALF("Second Half"),
    CLEAR("Clear"),
}

data class SplitPageItem(
    val pageNumber: Int,
    val previewBitmap: Bitmap?,
)

data class ExtractedPdfFile(
    val pageNumber: Int,
    val file: File,
    val displayName: String,
    val sizeBytes: Long,
    val previewBitmap: Bitmap?,
    val isSaved: Boolean = false,
    val savedLocationText: String? = null,
)

data class PdfSplitUiState(
    val sourceUri: Uri? = null,
    val sourceFile: File? = null,
    val sourceDisplayName: String = "",
    val sourceSizeBytes: Long = 0L,
    val totalPageCount: Int = 0,
    val pageThumbnails: List<SplitPageItem> = emptyList(),
    val selectedPages: Set<Int> = emptySet(),
    val rangeInput: String = "",
    val rangeError: String? = null,
    val filePrefix: String = "Fasynq_Split",
    val isLoadingDocument: Boolean = false,
    val isSplitting: Boolean = false,
    val splitProgress: Float = 0f,
    val statusMessage: String = "",
    val extractedFiles: List<ExtractedPdfFile> = emptyList(),
    val isSavingAll: Boolean = false,
    val savingPageNumber: Int? = null,
    val saveAllBanner: String? = null,
    val combinedPdfFile: File? = null,
    val combinedPdfSizeBytes: Long = 0L,
    val combinedSavedBanner: String? = null,
    val errorMessage: String? = null,
) {
    val hasDocument: Boolean
        get() = sourceFile != null && totalPageCount > 0

    val sortedSelectedPages: List<Int>
        get() = selectedPages.filter { it in 1..totalPageCount }.sorted()

    val canSplit: Boolean
        get() = hasDocument && sortedSelectedPages.isNotEmpty() && !isSplitting && !isLoadingDocument

    val totalExtractedBytes: Long
        get() = extractedFiles.sumOf { it.sizeBytes.coerceAtLeast(0L) }

    val savedCount: Int
        get() = extractedFiles.count { it.isSaved }

    val allSaved: Boolean
        get() = extractedFiles.isNotEmpty() && savedCount == extractedFiles.size
}

/**
 * ViewModel for the local on-device Split PDF & Extract Pages tool.
 * Renders selectable page thumbnails, parses custom page ranges, extracts each chosen page
 * into its own individual PDF file on Dispatchers.IO, and saves/shares/prints individual files.
 */
class PdfSplitViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PdfSplitUiState())
    val uiState: StateFlow<PdfSplitUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun loadPdfUri(
        context: Context,
        uri: Uri,
        onLoadedHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val appContext = context.applicationContext
        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isLoadingDocument = true,
                errorMessage = null,
                rangeError = null,
                saveAllBanner = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) {
                    val displayName = FileExportHelper.getDisplayName(appContext, uri)
                    val tempFile = PdfProcessingEngine.copyUriToTempFile(appContext, uri, "pdf")
                    val sizeBytes = tempFile.length().takeIf { it > 0L }
                        ?: FileExportHelper.getFileSizeBytes(appContext, uri)
                    val (pageCount, thumbnails) = renderSelectableThumbnails(tempFile)
                    if (pageCount <= 0) {
                        throw IllegalStateException("The selected PDF contains no readable pages.")
                    }
                    LoadedPdfData(
                        uri = uri,
                        file = tempFile,
                        displayName = displayName,
                        sizeBytes = sizeBytes,
                        pageCount = pageCount,
                        thumbnails = thumbnails,
                    )
                }

                val defaultPrefix = loaded.displayName
                    .removeSuffix(".pdf")
                    .removeSuffix(".PDF")
                    .replace(Regex("[/\\\\:*?\"<>|\\s]+"), "_")
                    .trim('_')
                    .take(48)
                    .ifBlank { "EveryTool_Split" }

                val initialSelection = (1..min(loaded.pageCount, 12)).toSet()
                _uiState.update {
                    PdfSplitUiState(
                        sourceUri = loaded.uri,
                        sourceFile = loaded.file,
                        sourceDisplayName = loaded.displayName,
                        sourceSizeBytes = loaded.sizeBytes,
                        totalPageCount = loaded.pageCount,
                        pageThumbnails = loaded.thumbnails,
                        selectedPages = initialSelection,
                        rangeInput = formatPagesAsRange(initialSelection),
                        filePrefix = defaultPrefix,
                        isLoadingDocument = false,
                    )
                }
                onLoadedHaptic()
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isLoadingDocument = false) }
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isLoadingDocument = false,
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
        _uiState.update {
            it.copy(
                isLoadingDocument = true,
                errorMessage = null,
                rangeError = null,
                saveAllBanner = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) {
                    val sampleFile = createFivePageSamplePdf(appContext)
                    val (pageCount, thumbnails) = renderSelectableThumbnails(sampleFile)
                    LoadedPdfData(
                        uri = Uri.fromFile(sampleFile),
                        file = sampleFile,
                        displayName = sampleFile.name,
                        sizeBytes = sampleFile.length(),
                        pageCount = pageCount,
                        thumbnails = thumbnails,
                    )
                }
                val defaultSelected = setOf(1, 3, 5)
                _uiState.update {
                    PdfSplitUiState(
                        sourceUri = loaded.uri,
                        sourceFile = loaded.file,
                        sourceDisplayName = loaded.displayName,
                        sourceSizeBytes = loaded.sizeBytes,
                        totalPageCount = loaded.pageCount,
                        pageThumbnails = loaded.thumbnails,
                        selectedPages = defaultSelected,
                        rangeInput = formatPagesAsRange(defaultSelected),
                        filePrefix = "Sample_Annual_Report",
                        isLoadingDocument = false,
                    )
                }
                onLoadedHaptic()
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isLoadingDocument = false) }
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isLoadingDocument = false,
                        errorMessage = e.localizedMessage ?: "Unable to create sample PDF.",
                    )
                }
            }
        }
    }

    fun togglePage(pageNumber: Int) {
        _uiState.update { state ->
            if (pageNumber !in 1..state.totalPageCount) return@update state
            val updated = if (pageNumber in state.selectedPages) {
                state.selectedPages - pageNumber
            } else {
                state.selectedPages + pageNumber
            }
            state.copy(
                selectedPages = updated,
                rangeInput = formatPagesAsRange(updated),
                rangeError = null,
                extractedFiles = emptyList(),
                saveAllBanner = null,
                errorMessage = null,
            )
        }
    }

    fun selectPreset(preset: PageSelectionPreset) {
        _uiState.update { state ->
            val total = state.totalPageCount
            if (total <= 0) return@update state
            val updated = when (preset) {
                PageSelectionPreset.ALL -> (1..total).toSet()
                PageSelectionPreset.ODD -> (1..total).filter { it % 2 == 1 }.toSet()
                PageSelectionPreset.EVEN -> (1..total).filter { it % 2 == 0 }.toSet()
                PageSelectionPreset.FIRST_HALF -> {
                    val mid = max(1, (total + 1) / 2)
                    (1..mid).toSet()
                }
                PageSelectionPreset.SECOND_HALF -> {
                    val start = min(total, (total + 1) / 2 + 1)
                    (start..total).toSet()
                }
                PageSelectionPreset.CLEAR -> emptySet()
            }
            state.copy(
                selectedPages = updated,
                rangeInput = formatPagesAsRange(updated),
                rangeError = null,
                extractedFiles = emptyList(),
                saveAllBanner = null,
                errorMessage = null,
            )
        }
    }

    fun updateRangeInput(raw: String) {
        val cleaned = raw.filter { it.isDigit() || it == ',' || it == '-' || it == ' ' }.take(80)
        _uiState.update { state ->
            val total = state.totalPageCount
            if (cleaned.isBlank()) {
                return@update state.copy(
                    rangeInput = "",
                    selectedPages = emptySet(),
                    rangeError = null,
                    extractedFiles = emptyList(),
                    saveAllBanner = null,
                )
            }
            val parsed = parsePageRangeSpec(cleaned, total)
            state.copy(
                rangeInput = cleaned,
                selectedPages = parsed.pages,
                rangeError = parsed.error,
                extractedFiles = emptyList(),
                saveAllBanner = null,
            )
        }
    }

    fun updateFilePrefix(raw: String) {
        val cleaned = raw.replace(Regex("[/\\\\:*?\"<>|]"), "").take(48)
        _uiState.update { it.copy(filePrefix = cleaned) }
    }

    fun splitSelectedPages(
        context: Context,
        onCompleteHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val state = _uiState.value
        val sourceFile = state.sourceFile
        val pagesToExtract = state.sortedSelectedPages

        if (sourceFile == null || !sourceFile.exists()) {
            onErrorHaptic()
            _uiState.update { it.copy(errorMessage = "Please select a PDF document first.") }
            return
        }
        if (pagesToExtract.isEmpty()) {
            onErrorHaptic()
            _uiState.update { it.copy(errorMessage = "Select at least one page to extract.") }
            return
        }

        val appContext = context.applicationContext
        val prefix = state.filePrefix
            .trim()
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .ifBlank { "EveryTool_Split" }
        val existingThumbs = state.pageThumbnails.associate { it.pageNumber to it.previewBitmap }

        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isSplitting = true,
                splitProgress = 0.05f,
                statusMessage = "Preparing to extract ${pagesToExtract.size} page(s)…",
                extractedFiles = emptyList(),
                saveAllBanner = null,
                errorMessage = null,
            )
        }

        activeJob = viewModelScope.launch {
            try {
                val outputs = withContext(Dispatchers.IO) {
                    val splitDir = File(appContext.cacheDir, "everytool_tmp/split_${System.currentTimeMillis()}").apply {
                        mkdirs()
                    }
                    val extracted = mutableListOf<ExtractedPdfFile>()

                    ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            val totalCount = pagesToExtract.size
                            pagesToExtract.forEachIndexed { idx, pageNumber ->
                                ensureActive()
                                val pageIndex = pageNumber - 1
                                if (pageIndex !in 0 until renderer.pageCount) return@forEachIndexed

                                val progress = (idx + 0.35f) / totalCount.toFloat()
                                _uiState.update { curr ->
                                    curr.copy(
                                        splitProgress = progress.coerceIn(0.06f, 0.96f),
                                        statusMessage = "Extracting page $pageNumber (${idx + 1} of $totalCount)…",
                                    )
                                }

                                val outName = "${prefix}_page_${pageNumber}.pdf"
                                val outFile = File(splitDir, outName)

                                renderer.openPage(pageIndex).use { srcPage ->
                                    val pageWidthPt = max(100, srcPage.width)
                                    val pageHeightPt = max(100, srcPage.height)
                                    // Render at crisp 2x scale capped safely for memory efficiency
                                    val renderScale = min(2.0f, 1600f / max(pageWidthPt, pageHeightPt).toFloat())
                                        .coerceAtLeast(1.0f)
                                    val bmpW = (pageWidthPt * renderScale).roundToInt().coerceAtLeast(100)
                                    val bmpH = (pageHeightPt * renderScale).roundToInt().coerceAtLeast(100)

                                    val renderedBitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                    try {
                                        val bmpCanvas = Canvas(renderedBitmap)
                                        bmpCanvas.drawColor(Color.WHITE)
                                        srcPage.render(
                                            renderedBitmap,
                                            null,
                                            null,
                                            PdfRenderer.Page.RENDER_MODE_FOR_PRINT,
                                        )

                                        val singlePageDoc = PdfDocument()
                                        try {
                                            val pageInfo = PdfDocument.PageInfo.Builder(
                                                pageWidthPt,
                                                pageHeightPt,
                                                1,
                                            ).create()
                                            val outPage = singlePageDoc.startPage(pageInfo)
                                            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                                            outPage.canvas.drawColor(Color.WHITE)
                                            outPage.canvas.drawBitmap(
                                                renderedBitmap,
                                                null,
                                                Rect(0, 0, pageWidthPt, pageHeightPt),
                                                paint,
                                            )
                                            singlePageDoc.finishPage(outPage)
                                            FileOutputStream(outFile).use { fos ->
                                                singlePageDoc.writeTo(fos)
                                            }
                                        } finally {
                                            singlePageDoc.close()
                                        }

                                        val thumb = existingThumbs[pageNumber]
                                            ?: Bitmap.createScaledBitmap(
                                                renderedBitmap,
                                                220,
                                                max(1, (220f * bmpH / bmpW.toFloat()).roundToInt()),
                                                true,
                                            )

                                        extracted.add(
                                            ExtractedPdfFile(
                                                pageNumber = pageNumber,
                                                file = outFile,
                                                displayName = outName,
                                                sizeBytes = outFile.length(),
                                                previewBitmap = thumb,
                                            ),
                                        )
                                    } finally {
                                        renderedBitmap.recycle()
                                    }
                                }
                            }
                        }
                    }
                    extracted
                }

                if (outputs.isEmpty()) {
                    throw IllegalStateException("No pages could be extracted from this PDF.")
                }

                _uiState.update {
                    it.copy(
                        isSplitting = false,
                        splitProgress = 1f,
                        statusMessage = "Extracted ${outputs.size} individual PDF ${if (outputs.size == 1) "file" else "files"}",
                        extractedFiles = outputs,
                        errorMessage = null,
                    )
                }
                onCompleteHaptic()
            } catch (e: CancellationException) {
                _uiState.update {
                    it.copy(isSplitting = false, splitProgress = 0f, statusMessage = "")
                }
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isSplitting = false,
                        splitProgress = 0f,
                        errorMessage = e.localizedMessage ?: "Failed to split selected PDF pages.",
                    )
                }
            }
        }
    }

    fun extractCombinedSelectedPdf(
        context: Context,
        onCompleteHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val state = _uiState.value
        val sourceFile = state.sourceFile
        val pagesToExtract = state.sortedSelectedPages

        if (sourceFile == null || !sourceFile.exists()) {
            onErrorHaptic()
            _uiState.update { it.copy(errorMessage = "Please select a PDF document first.") }
            return
        }
        if (pagesToExtract.isEmpty()) {
            onErrorHaptic()
            _uiState.update { it.copy(errorMessage = "Select at least one page to combine.") }
            return
        }

        val appContext = context.applicationContext
        val prefix = state.filePrefix
            .trim()
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .ifBlank { "Fasynq_Split" }

        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isSplitting = true,
                splitProgress = 0.08f,
                statusMessage = "Combining ${pagesToExtract.size} selected page(s) into 1 PDF…",
                combinedPdfFile = null,
                combinedSavedBanner = null,
                errorMessage = null,
            )
        }

        activeJob = viewModelScope.launch {
            try {
                val outFile = withContext(Dispatchers.IO) {
                    val splitDir = File(appContext.cacheDir, "everytool_tmp/split_combined_${System.currentTimeMillis()}").apply {
                        mkdirs()
                    }
                    val file = File(splitDir, "${prefix}_pages_${pagesToExtract.first()}-${pagesToExtract.last()}.pdf")
                    val doc = PdfDocument()
                    try {
                        ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                            PdfRenderer(pfd).use { renderer ->
                                pagesToExtract.forEachIndexed { idx, pageNumber ->
                                    ensureActive()
                                    val pageIndex = pageNumber - 1
                                    if (pageIndex !in 0 until renderer.pageCount) return@forEachIndexed

                                    val p = ((idx + 0.4f) / pagesToExtract.size.toFloat()).coerceIn(0.1f, 0.94f)
                                    _uiState.update { curr ->
                                        curr.copy(
                                            splitProgress = p,
                                            statusMessage = "Adding page $pageNumber (${idx + 1}/${pagesToExtract.size})…",
                                        )
                                    }

                                    renderer.openPage(pageIndex).use { srcPage ->
                                        val pageWidthPt = max(100, srcPage.width)
                                        val pageHeightPt = max(100, srcPage.height)
                                        val renderScale = min(2.0f, 1600f / max(pageWidthPt, pageHeightPt).toFloat())
                                            .coerceAtLeast(1.0f)
                                        val bmpW = (pageWidthPt * renderScale).roundToInt().coerceAtLeast(100)
                                        val bmpH = (pageHeightPt * renderScale).roundToInt().coerceAtLeast(100)
                                        val renderedBitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                                        try {
                                            Canvas(renderedBitmap).drawColor(Color.WHITE)
                                            srcPage.render(renderedBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                            val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPt, pageHeightPt, idx + 1).create()
                                            val outPage = doc.startPage(pageInfo)
                                            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                                            outPage.canvas.drawColor(Color.WHITE)
                                            outPage.canvas.drawBitmap(renderedBitmap, null, Rect(0, 0, pageWidthPt, pageHeightPt), paint)
                                            doc.finishPage(outPage)
                                        } finally {
                                            renderedBitmap.recycle()
                                        }
                                    }
                                }
                            }
                        }
                        FileOutputStream(file).use { doc.writeTo(it) }
                    } finally {
                        doc.close()
                    }
                    file
                }

                val savedMsg = withContext(Dispatchers.IO) {
                    FileExportHelper.saveFileToDevice(
                        context = appContext,
                        sourceFile = outFile,
                        mimeType = "application/pdf",
                        displayName = outFile.name,
                    )
                }.getOrElse { "Combined PDF ready (${FileExportHelper.formatFileSize(outFile.length())})" }

                _uiState.update {
                    it.copy(
                        isSplitting = false,
                        splitProgress = 1f,
                        statusMessage = "Combined ${pagesToExtract.size} page(s) into ${outFile.name}",
                        combinedPdfFile = outFile,
                        combinedPdfSizeBytes = outFile.length(),
                        combinedSavedBanner = savedMsg,
                        errorMessage = null,
                    )
                }
                onCompleteHaptic()
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isSplitting = false, splitProgress = 0f, statusMessage = "") }
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isSplitting = false,
                        splitProgress = 0f,
                        errorMessage = e.localizedMessage ?: "Failed to combine selected pages.",
                    )
                }
            }
        }
    }

    fun saveSingleExtractedFile(
        context: Context,
        pageNumber: Int,
        onSuccessHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val target = _uiState.value.extractedFiles.firstOrNull { it.pageNumber == pageNumber } ?: return
        val appContext = context.applicationContext

        _uiState.update {
            it.copy(
                savingPageNumber = pageNumber,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val saveRes = withContext(Dispatchers.IO) {
                    FileExportHelper.saveFileToDevice(
                        context = appContext,
                        sourceFile = target.file,
                        mimeType = "application/pdf",
                        displayName = target.displayName,
                    )
                }
                saveRes
                    .onSuccess { savedMsg ->
                        onSuccessHaptic()
                        _uiState.update { state ->
                            state.copy(
                                savingPageNumber = null,
                                extractedFiles = state.extractedFiles.map { item ->
                                    if (item.pageNumber == pageNumber) {
                                        item.copy(isSaved = true, savedLocationText = savedMsg)
                                    } else {
                                        item
                                    }
                                },
                                saveAllBanner = savedMsg,
                                errorMessage = null,
                            )
                        }
                    }
                    .onFailure { err ->
                        onErrorHaptic()
                        _uiState.update {
                            it.copy(
                                savingPageNumber = null,
                                errorMessage = err.localizedMessage ?: "Could not save ${target.displayName}.",
                            )
                        }
                    }
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        savingPageNumber = null,
                        errorMessage = e.localizedMessage ?: "Could not save ${target.displayName}.",
                    )
                }
            }
        }
    }

    fun saveAllExtractedFiles(
        context: Context,
        onSuccessHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val files = _uiState.value.extractedFiles
        if (files.isEmpty()) return
        val appContext = context.applicationContext

        _uiState.update {
            it.copy(
                isSavingAll = true,
                saveAllBanner = null,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            try {
                val results = withContext(Dispatchers.IO) {
                    val savedMap = mutableMapOf<Int, String>()
                    var firstError: Throwable? = null
                    for (item in files) {
                        val res = FileExportHelper.saveFileToDevice(
                            context = appContext,
                            sourceFile = item.file,
                            mimeType = "application/pdf",
                            displayName = item.displayName,
                        )
                        res.onSuccess { msg -> savedMap[item.pageNumber] = msg }
                            .onFailure { err -> if (firstError == null) firstError = err }
                    }
                    savedMap to firstError
                }

                val (savedMap, firstError) = results
                if (savedMap.isEmpty()) {
                    onErrorHaptic()
                    _uiState.update {
                        it.copy(
                            isSavingAll = false,
                            errorMessage = firstError?.localizedMessage ?: "Could not save extracted PDF files.",
                        )
                    }
                    return@launch
                }

                onSuccessHaptic()
                val summary = if (savedMap.size == 1) {
                    savedMap.values.first()
                } else {
                    "Saved ${savedMap.size} individual PDF files to your default save folder."
                }
                _uiState.update { state ->
                    state.copy(
                        isSavingAll = false,
                        extractedFiles = state.extractedFiles.map { item ->
                            val msg = savedMap[item.pageNumber]
                            if (msg != null) item.copy(isSaved = true, savedLocationText = msg) else item
                        },
                        saveAllBanner = summary,
                        errorMessage = if (savedMap.size < files.size) {
                            "Saved ${savedMap.size} of ${files.size} files. ${firstError?.localizedMessage.orEmpty()}"
                        } else {
                            null
                        },
                    )
                }
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isSavingAll = false,
                        errorMessage = e.localizedMessage ?: "Could not save extracted PDF files.",
                    )
                }
            }
        }
    }

    fun shareExtractedFile(context: Context, item: ExtractedPdfFile) {
        FileExportHelper.shareFile(
            context = context,
            file = item.file,
            mimeType = "application/pdf",
            chooserTitle = "Share ${item.displayName}",
        ).onFailure { err ->
            _uiState.update {
                it.copy(errorMessage = err.localizedMessage ?: "Could not open share sheet.")
            }
        }
    }

    fun printExtractedFile(context: Context, item: ExtractedPdfFile) {
        FileExportHelper.printPdfFile(
            context = context,
            pdfFile = item.file,
            jobName = item.file.nameWithoutExtension,
        ).onFailure { err ->
            _uiState.update {
                it.copy(errorMessage = err.localizedMessage ?: "Unable to start print job.")
            }
        }
    }

    fun cancelSplit() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update { it.copy(isSplitting = false, splitProgress = 0f, statusMessage = "") }
    }

    fun clearDocument() {
        activeJob?.cancel()
        activeJob = null
        _uiState.value = PdfSplitUiState()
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

    private data class LoadedPdfData(
        val uri: Uri,
        val file: File,
        val displayName: String,
        val sizeBytes: Long,
        val pageCount: Int,
        val thumbnails: List<SplitPageItem>,
    )

    private data class RangeParseResult(
        val pages: Set<Int>,
        val error: String?,
    )

    private fun renderSelectableThumbnails(pdfFile: File): Pair<Int, List<SplitPageItem>> {
        val items = mutableListOf<SplitPageItem>()
        var totalPages = 0
        val maxThumbRenderCount = 40

        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                totalPages = renderer.pageCount
                for (i in 0 until totalPages) {
                    val bmp = if (i < maxThumbRenderCount) {
                        renderer.openPage(i).use { page ->
                            val targetW = 240
                            val scale = targetW.toFloat() / max(1, page.width).toFloat()
                            val h = (page.height * scale).roundToInt().coerceIn(100, 420)
                            val bitmap = Bitmap.createBitmap(targetW, h, Bitmap.Config.ARGB_8888)
                            Canvas(bitmap).drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmap
                        }
                    } else {
                        null
                    }
                    items.add(SplitPageItem(pageNumber = i + 1, previewBitmap = bmp))
                }
            }
        }
        return totalPages to items
    }

    private fun parsePageRangeSpec(spec: String, maxPages: Int): RangeParseResult {
        if (maxPages <= 0) return RangeParseResult(emptySet(), null)
        val result = linkedSetOf<Int>()
        var warning: String? = null
        val tokens = spec.split(',').map { it.trim() }.filter { it.isNotEmpty() }

        for (token in tokens) {
            if ('-' in token) {
                val parts = token.split('-').map { it.trim() }
                if (parts.size == 2) {
                    val start = parts[0].toIntOrNull()
                    val end = parts[1].toIntOrNull()
                    if (start != null && end != null) {
                        val low = min(start, end)
                        val high = max(start, end)
                        if (low < 1 || high > maxPages) {
                            warning = "Pages must be between 1 and $maxPages."
                        }
                        for (p in low.coerceAtLeast(1)..high.coerceAtMost(maxPages)) {
                            result.add(p)
                        }
                    } else if (parts[0].isNotEmpty() && parts[1].isNotEmpty()) {
                        warning = "Invalid range \"$token\"."
                    }
                } else {
                    warning = "Invalid range \"$token\"."
                }
            } else {
                val page = token.toIntOrNull()
                if (page == null) {
                    warning = "Invalid page number \"$token\"."
                } else if (page !in 1..maxPages) {
                    warning = "Page $page is outside 1–$maxPages."
                } else {
                    result.add(page)
                }
            }
        }
        return RangeParseResult(result, warning)
    }

    private fun formatPagesAsRange(pages: Set<Int>): String {
        val sorted = pages.sorted()
        if (sorted.isEmpty()) return ""
        val ranges = mutableListOf<String>()
        var start = sorted.first()
        var prev = start
        for (i in 1 until sorted.size) {
            val current = sorted[i]
            if (current == prev + 1) {
                prev = current
            } else {
                ranges.add(if (start == prev) "$start" else "$start-$prev")
                start = current
                prev = current
            }
        }
        ranges.add(if (start == prev) "$start" else "$start-$prev")
        return ranges.joinToString(", ")
    }

    private fun createFivePageSamplePdf(context: Context): File {
        val dir = File(context.cacheDir, "everytool_tmp").apply { if (!exists()) mkdirs() }
        val file = File(dir, "Sample_Annual_Report.pdf")
        val chapters = listOf(
            Triple(
                "Page 1 · Executive Summary",
                Color.rgb(20, 184, 166),
                listOf(
                    "EveryTool On-Device PDF Split Sample",
                    "Tap any page thumbnail or enter ranges like 1, 3-5.",
                    "Each selected page is saved as its own standalone PDF.",
                ),
            ),
            Triple(
                "Page 2 · Quarterly Metrics",
                Color.rgb(14, 165, 233),
                listOf(
                    "Q1 Adoption: +42% On-Device Processing",
                    "Q2 Speed Gain: 2.1x Faster Local Rendering",
                    "Q3–Q4 Privacy Score: 100% Zero-Upload",
                ),
            ),
            Triple(
                "Page 3 · Design Philosophy",
                Color.rgb(99, 102, 241),
                listOf(
                    "Tactile Material 3 Interactions",
                    "Integrated HapticFeedbackManager cues on every tap.",
                    "Crisp previews and clean individual exports.",
                ),
            ),
            Triple(
                "Page 4 · Privacy Architecture",
                Color.rgb(245, 158, 11),
                listOf(
                    "Zero Cloud Retention for Local PDF Splits",
                    "Zero Broad Storage Permissions Required (SAF + MediaStore)",
                    "Respects your DataStore Default Save Location.",
                ),
            ),
            Triple(
                "Page 5 · Release Checklist",
                Color.rgb(16, 185, 129),
                listOf(
                    "• Individual page PDF extraction verified",
                    "• Batch Save All & single-file Share/Print ready",
                    "• EveryTool by Minesaf.in",
                ),
            ),
        )

        val doc = PdfDocument()
        try {
            chapters.forEachIndexed { idx, (heading, accent, lines) ->
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
                canvas.drawRect(0f, 0f, 595f, 112f, headerPaint)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 23f
                    isFakeBoldText = true
                }
                canvas.drawText(heading, 42f, 68f, titlePaint)

                val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(40, Color.red(accent), Color.green(accent), Color.blue(accent))
                }
                canvas.drawRoundRect(42f, 148f, 182f, 194f, 14f, 14f, badgePaint)

                val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    textSize = 18f
                    isFakeBoldText = true
                }
                canvas.drawText("PAGE ${idx + 1} OF 5", 58f, 178f, badgeTextPaint)

                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(30, 41, 59)
                    textSize = 16f
                }
                var y = 248f
                lines.forEach { line ->
                    canvas.drawText(line, 42f, y, bodyPaint)
                    y += 40f
                }

                val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(100, 116, 139)
                    textSize = 11f
                }
                canvas.drawText("Sample_Annual_Report.pdf · Generated Locally by EveryTool", 42f, 800f, footerPaint)
                doc.finishPage(page)
            }
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        return file
    }
}
