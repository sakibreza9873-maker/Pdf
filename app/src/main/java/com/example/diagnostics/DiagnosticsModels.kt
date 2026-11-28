package com.example.diagnostics

enum class DiagnosticStatus {
    PASS,
    WARN,
    FAIL,
}

enum class DiagnosticCategory(val title: String) {
    APP_IDENTITY("App Identity & Packaging"),
    PDF_ENGINE("PDF Processing Modules"),
    MEDIA_OCR("Image, PG Remover & Offline OCR"),
    AUTH_DATA("Auth, Firebase & Local Storage"),
}

data class DiagnosticCheckItem(
    val id: String,
    val title: String,
    val category: DiagnosticCategory,
    val status: DiagnosticStatus,
    val detail: String,
    val latencyMs: Long = 0L,
)

data class BuildDiagnosticsSummary(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val buildType: String,
    val installedApkSizeBytes: Long,
    val totalPdfToolsCount: Int,
    val totalImageToolsCount: Int,
    val checkedAtMs: Long,
    val checks: List<DiagnosticCheckItem>,
) {
    val passCount: Int get() = checks.count { it.status == DiagnosticStatus.PASS }
    val warnCount: Int get() = checks.count { it.status == DiagnosticStatus.WARN }
    val failCount: Int get() = checks.count { it.status == DiagnosticStatus.FAIL }
}
