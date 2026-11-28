package com.example.ocrscanner

import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import java.util.UUID

enum class OcrScanFilter(val label: String) {
    DOCUMENT_ENHANCE("Doc Enhance"),
    CRISP_BW("Crisp B&W"),
    ORIGINAL("Original"),
}

enum class OcrPdfOutputMode(
    val title: String,
    val subtitle: String,
) {
    SEARCHABLE_SCAN(
        title = "Searchable Scan PDF",
        subtitle = "Scanned page image + invisible selectable OCR text layer",
    ),
    EDITABLE_TEXT(
        title = "Clean Editable Text PDF",
        subtitle = "Reflowed vector typography PDF from your edited OCR text",
    ),
}

/**
 * Normalized (0..1) bounding box of a single OCR-recognized line on a scanned page.
 */
data class OcrLineBox(
    val text: String,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float,
)

data class ScannedOcrPage(
    val id: String = UUID.randomUUID().toString(),
    val sourceUri: Uri,
    val label: String,
    val thumbnail: Bitmap?,
    val recognizedLines: List<OcrLineBox>,
    val editedText: String,
    val isRecognizing: Boolean = false,
) {
    val wordCount: Int
        get() = editedText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
}

data class OcrPdfExportResult(
    val outputFile: File,
    val pageCount: Int,
    val sizeBytes: Long,
    val embeddedCharCount: Int,
    val outputMode: OcrPdfOutputMode,
    val previewBitmaps: List<Bitmap>,
)

data class OcrScannerUiState(
    val pages: List<ScannedOcrPage> = emptyList(),
    val activePageIndex: Int = 0,
    val scanFilter: OcrScanFilter = OcrScanFilter.DOCUMENT_ENHANCE,
    val outputMode: OcrPdfOutputMode = OcrPdfOutputMode.SEARCHABLE_SCAN,
    val outputFileName: String = "Fasynq_OCR_Scan",
    val isBusyScanning: Boolean = false,
    val isExporting: Boolean = false,
    val progress: Float = 0f,
    val statusMessage: String = "",
    val exportResult: OcrPdfExportResult? = null,
    val isSaving: Boolean = false,
    val saveSuccessMessage: String? = null,
    val errorMessage: String? = null,
) {
    val activePage: ScannedOcrPage?
        get() = pages.getOrNull(activePageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))

    val totalWordCount: Int
        get() = pages.sumOf { it.wordCount }

    val canExport: Boolean
        get() = pages.isNotEmpty() && !isBusyScanning && !isExporting && pages.none { it.isRecognizing }
}
