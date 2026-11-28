package com.example.pdfwatermark

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import java.io.File

enum class WatermarkOverlayType(val label: String) {
    TEXT("Text Overlay"),
    IMAGE("Image Overlay"),
}

enum class WatermarkPosition(
    val shortLabel: String,
    val contentDesc: String,
    val normX: Float,
    val normY: Float,
) {
    TOP_LEFT("TL", "Top Left", 0.18f, 0.14f),
    TOP_CENTER("TC", "Top Center", 0.50f, 0.14f),
    TOP_RIGHT("TR", "Top Right", 0.82f, 0.14f),
    CENTER_LEFT("ML", "Middle Left", 0.18f, 0.50f),
    CENTER("C", "Center", 0.50f, 0.50f),
    CENTER_RIGHT("MR", "Middle Right", 0.82f, 0.50f),
    BOTTOM_LEFT("BL", "Bottom Left", 0.18f, 0.86f),
    BOTTOM_CENTER("BC", "Bottom Center", 0.50f, 0.86f),
    BOTTOM_RIGHT("BR", "Bottom Right", 0.82f, 0.86f),
    TILED("Tiled", "Tiled Repeat Across Page", 0.50f, 0.50f),
}

enum class WatermarkColorPreset(
    val label: String,
    val argb: Int,
) {
    SLATE("Slate", Color.rgb(71, 85, 105)),
    TEAL("Teal", Color.rgb(15, 118, 110)),
    CRIMSON("Crimson", Color.rgb(220, 38, 38)),
    ROYAL("Blue", Color.rgb(37, 99, 235)),
    CHARCOAL("Black", Color.rgb(15, 23, 42)),
    WHITE("White", Color.rgb(255, 255, 255)),
}

enum class WatermarkPageScope(val label: String) {
    ALL_PAGES("All Pages"),
    FIRST_PAGE("Page 1"),
    ODD_PAGES("Odd"),
    EVEN_PAGES("Even"),
}

data class PdfWatermarkConfig(
    val overlayType: WatermarkOverlayType = WatermarkOverlayType.TEXT,
    val text: String = "CONFIDENTIAL",
    val fontSizePt: Float = 44f,
    val isBold: Boolean = true,
    val colorArgb: Int = WatermarkColorPreset.SLATE.argb,
    val imageUri: Uri? = null,
    val imageDisplayName: String? = null,
    val imageScaleFraction: Float = 0.36f,
    val opacity: Float = 0.32f,
    val rotationDegrees: Float = -35f,
    val position: WatermarkPosition = WatermarkPosition.CENTER,
    val pageScope: WatermarkPageScope = WatermarkPageScope.ALL_PAGES,
)

data class PdfWatermarkSourceInfo(
    val uri: Uri,
    val displayName: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val coverPreview: Bitmap? = null,
)

data class PdfWatermarkResult(
    val outputFile: File,
    val pageCount: Int,
    val watermarkedPages: Int,
    val sizeBytes: Long,
    val previewBitmaps: List<Bitmap>,
)

data class PdfWatermarkUiState(
    val sourceDocument: PdfWatermarkSourceInfo? = null,
    val overlayPreviewBitmap: Bitmap? = null,
    val config: PdfWatermarkConfig = PdfWatermarkConfig(),
    val outputFileName: String = "Fasynq_Watermarked",
    val isLoadingFile: Boolean = false,
    val isProcessing: Boolean = false,
    val progress: Float = 0f,
    val statusMessage: String = "",
    val result: PdfWatermarkResult? = null,
    val isSaving: Boolean = false,
    val saveSuccessMessage: String? = null,
    val errorMessage: String? = null,
) {
    val canApply: Boolean
        get() {
            if (sourceDocument == null || isLoadingFile || isProcessing) return false
            return when (config.overlayType) {
                WatermarkOverlayType.TEXT -> config.text.isNotBlank()
                WatermarkOverlayType.IMAGE -> config.imageUri != null && overlayPreviewBitmap != null
            }
        }
}
