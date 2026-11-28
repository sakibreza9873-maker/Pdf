package com.example.pdfcompressor

import android.graphics.Bitmap
import android.net.Uri
import java.io.File

/**
 * Preset profiles tuned to maximize PDF size reduction while preserving text legibility.
 */
enum class PdfCompressionPreset(
    val title: String,
    val subtitle: String,
    val targetDpi: Int,
    val jpegQuality: Int,
    val readabilityLabel: String,
) {
    RECOMMENDED(
        title = "Balanced",
        subtitle = "150 DPI · Crisp text & strong savings",
        targetDpi = 150,
        jpegQuality = 68,
        readabilityLabel = "High Readability",
    ),
    HIGH_READABILITY(
        title = "High Clarity",
        subtitle = "200 DPI · Sharpest small print",
        targetDpi = 200,
        jpegQuality = 82,
        readabilityLabel = "Ultra Sharp",
    ),
    COMPACT(
        title = "Max Savings",
        subtitle = "115 DPI · Smallest shareable file",
        targetDpi = 115,
        jpegQuality = 52,
        readabilityLabel = "Balanced Clarity",
    ),
    CUSTOM(
        title = "Custom",
        subtitle = "Fine-tune DPI, quality & target KB",
        targetDpi = 150,
        jpegQuality = 68,
        readabilityLabel = "Custom Tuned",
    ),
}

/**
 * Color & contrast optimization modes applied strictly on-device before DCT stream encoding.
 */
enum class PdfColorMode(
    val label: String,
    val shortDescription: String,
) {
    CRISP_TEXT(
        label = "Crisp Text",
        shortDescription = "Clean white background & boosted text contrast",
    ),
    ORIGINAL(
        label = "Original Color",
        shortDescription = "Preserve full document colors",
    ),
    GRAYSCALE(
        label = "Grayscale",
        shortDescription = "Monochrome tone for smaller text documents",
    ),
}

data class PdfCompressionConfig(
    val preset: PdfCompressionPreset = PdfCompressionPreset.RECOMMENDED,
    val customDpi: Int = 150,
    val customQuality: Int = 68,
    val colorMode: PdfColorMode = PdfColorMode.CRISP_TEXT,
    val stripMetadata: Boolean = true,
    val useTargetSize: Boolean = false,
    val targetSizeKb: Int = 500,
) {
    val effectiveDpi: Int
        get() = if (preset == PdfCompressionPreset.CUSTOM) customDpi.coerceIn(96, 220) else preset.targetDpi

    val effectiveQuality: Int
        get() = if (preset == PdfCompressionPreset.CUSTOM) customQuality.coerceIn(38, 92) else preset.jpegQuality
}

data class PdfDocumentInfo(
    val uri: Uri,
    val displayName: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val coverPreview: Bitmap? = null,
)

data class PdfCompressionReport(
    val outputFile: File,
    val originalBytes: Long,
    val compressedBytes: Long,
    val pageCount: Int,
    val effectiveDpi: Int,
    val effectiveQuality: Int,
    val readabilityLabel: String,
    val previewBitmaps: List<Bitmap>,
    val keptCompactOriginal: Boolean = false,
) {
    val savedBytes: Long
        get() = (originalBytes - compressedBytes).coerceAtLeast(0L)

    val savedPercent: Int
        get() = if (originalBytes > 0L && compressedBytes < originalBytes) {
            (((originalBytes - compressedBytes).toDouble() / originalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 99)
        } else {
            0
        }
}

data class PdfCompressorUiState(
    val selectedDocument: PdfDocumentInfo? = null,
    val config: PdfCompressionConfig = PdfCompressionConfig(),
    val outputFileName: String = "Fasynq_Compressed",
    val isLoadingFile: Boolean = false,
    val isCompressing: Boolean = false,
    val progress: Float = 0f,
    val statusMessage: String = "",
    val report: PdfCompressionReport? = null,
    val isSaving: Boolean = false,
    val saveSuccessMessage: String? = null,
    val errorMessage: String? = null,
) {
    val canCompress: Boolean
        get() = selectedDocument != null && !isLoadingFile && !isCompressing
}
