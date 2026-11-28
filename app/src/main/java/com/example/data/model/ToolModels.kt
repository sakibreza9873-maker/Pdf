package com.example.data.model

import androidx.compose.ui.graphics.vector.ImageVector

enum class MainTab {
    HOME,
    PDF,
    IMAGE,
    ACCOUNT,
}

enum class ToolWorkspace {
    PDF,
    IMAGE,
}

enum class ProcessingPrivacy(val badgeLabel: String, val badgeLabelHi: String) {
    ON_DEVICE("Processed on Your Device", "आपके डिवाइस पर प्रोसेस"),
    INTERNET_REQUIRED("Internet Required", "इंटरनेट आवश्यक"),
    ONLINE_AI("Online AI Processing", "ऑनलाइन AI प्रोसेसिंग"),
}

enum class PdfCategory(
    val id: String,
    val title: String,
    val titleHi: String,
    val subtitle: String,
    val groupCode: String,
) {
    CONVERTERS(
        id = "pdf_converters",
        title = "PDF Converters",
        titleHi = "PDF कनवर्टर",
        subtitle = "Images, Docs, Web & PDF to other formats",
        groupCode = "A",
    ),
    EDITORS(
        id = "pdf_editors",
        title = "PDF Editors",
        titleHi = "PDF एडिटर",
        subtitle = "Text, watermarks, annotations, crop & layout",
        groupCode = "B",
    ),
    PAGE_MANAGEMENT(
        id = "pdf_pages",
        title = "Page Management",
        titleHi = "पेज मैनेजमेंट",
        subtitle = "Merge, split, rotate, reorder & extract",
        groupCode = "C",
    ),
    COMPRESSION(
        id = "pdf_compression",
        title = "Compression & Optimization",
        titleHi = "कम्प्रेशन और ऑप्टिमाइज़ेशन",
        subtitle = "Shrink size, grayscale, B&W & web optimize",
        groupCode = "D",
    ),
    SECURITY(
        id = "pdf_security",
        title = "PDF Security",
        titleHi = "PDF सुरक्षा",
        subtitle = "Protect, unlock, redact & digital signatures",
        groupCode = "E",
    ),
    SCANNER_OCR(
        id = "pdf_scanner_ocr",
        title = "Scanner & OCR",
        titleHi = "स्कैनर और OCR",
        subtitle = "Camera scan, auto-crop, deskew & extract text",
        groupCode = "F",
    ),
    FORMS(
        id = "pdf_forms",
        title = "PDF Forms",
        titleHi = "PDF फ़ॉर्म",
        subtitle = "Fill, create, edit & flatten fillable forms",
        groupCode = "G",
    ),
    READER_VIEWER(
        id = "pdf_reader",
        title = "PDF Reader & Viewer",
        titleHi = "PDF रीडर और व्यूअर",
        subtitle = "View, search, dark mode, print & read aloud",
        groupCode = "H",
    ),
    REPAIR_VALIDATION(
        id = "pdf_repair",
        title = "Repair & Validation",
        titleHi = "रिपेयर और वैलिडेशन",
        subtitle = "Inspect, repair, compare & verify compliance",
        groupCode = "I",
    ),
    AI_PDF(
        id = "pdf_ai",
        title = "AI PDF Tools",
        titleHi = "AI PDF टूल्स",
        subtitle = "Chat, summarize, translate, quiz & insights",
        groupCode = "J",
    ),
}

enum class ImageCategory(
    val id: String,
    val title: String,
    val titleHi: String,
    val subtitle: String,
) {
    PG_REMOVER("img_pg_remover", "PG Remover", "PG रिमूवर", "One-click precision background removal studio"),
    IMAGE_EDITING("img_editing", "Image Editing", "इमेज एडिटिंग", "Adjustments, crop, resize, text & collage"),
    IMAGE_CONVERSION("img_conversion", "Image Conversion", "इमेज कन्वर्ज़न", "Convert PNG, JPG, WEBP & high-efficiency formats"),
    IMAGE_COMPRESSION("img_compression", "Image Compression", "इमेज कम्प्रेशन", "Reduce image size with quality control"),
    IMAGE_UTILITIES("img_utilities", "Image Utilities", "इमेज यूटिलिटीज़", "Watermarks, metadata viewer & batch utilities"),
}

enum class ToolExecutionKind {
    PG_REMOVER_STUDIO,
    IMAGE_TO_PDF,
    DOC_TEXT_TO_PDF,
    WEB_URL_TO_PDF,
    PDF_TO_IMAGE,
    PDF_TO_DOCUMENT,
    PDF_EDIT_OVERLAY,
    PDF_PAGE_OPS,
    PDF_COMPRESS_OPT,
    PDF_SECURITY_OPS,
    PDF_SCANNER_OCR,
    PDF_FORMS_OPS,
    PDF_READER_VIEWER,
    PDF_REPAIR_VALIDATE,
    AI_PDF_TOOL,
    IMAGE_UTILITY_OP,
}

data class ToolDefinition(
    val id: String,
    val name: String,
    val shortName: String = name,
    val description: String,
    val workspace: ToolWorkspace,
    val pdfCategory: PdfCategory? = null,
    val imageCategory: ImageCategory? = null,
    val subGroup: String = "",
    val supportedFormats: List<String>,
    val keywords: List<String>,
    val privacy: ProcessingPrivacy = ProcessingPrivacy.ON_DEVICE,
    val executionKind: ToolExecutionKind,
    val isPopular: Boolean = false,
    val isNew: Boolean = false,
    val allowsMultiFile: Boolean = false,
)

enum class SaveLocationOption(
    val id: String,
    val label: String,
    val pathPreview: String,
) {
    AUTO("AUTO", "Auto", "Pictures/Fasynq (Images) · Downloads/Fasynq (PDFs)"),
    DOWNLOADS("DOWNLOADS", "Downloads", "Downloads/Fasynq"),
    PICTURES("PICTURES", "Pictures", "Pictures/Fasynq"),
    DCIM("DCIM", "DCIM", "DCIM/Fasynq"),
    DOCUMENTS("DOCUMENTS", "Documents", "Documents/Fasynq");

    companion object {
        fun fromId(raw: String?): SaveLocationOption {
            return entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: AUTO
        }
    }
}

data class AppLocalPreferences(
    val themeMode: String = "DARK",
    val defaultSaveLocation: String = SaveLocationOption.AUTO.id,
    val language: String = "EN",
    val hapticFeedback: Boolean = true,
    val soundEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val defaultPdfQuality: String = "RECOMMENDED",
    val defaultImageFormat: String = "PNG",
    val favoriteToolIds: Set<String> = setOf("pg_remover", "jpg_to_pdf", "compress_pdf", "merge_pdf"),
    val recentToolIds: List<String> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val toolUsageCounts: Map<String, Int> = emptyMap(),
    val pgOnboardingCompleted: Boolean = false,
)

data class ToolCategoryMeta(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val toolCount: Int,
)
