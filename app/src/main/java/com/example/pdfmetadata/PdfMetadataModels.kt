package com.example.pdfmetadata

import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Editable PDF /Info dictionary metadata fields.
 */
data class PdfMetadataFields(
    val title: String = "",
    val author: String = "",
    val creationDateDisplay: String = "",
    val subject: String = "",
    val keywords: String = "",
    val creator: String = "",
    val producer: String = "",
    val modDateDisplay: String = "",
) {
    val isCompletelyEmpty: Boolean
        get() = title.isBlank() &&
            author.isBlank() &&
            creationDateDisplay.isBlank() &&
            subject.isBlank() &&
            keywords.isBlank() &&
            creator.isBlank() &&
            producer.isBlank()
}

data class PdfMetadataDocumentInfo(
    val uri: Uri,
    val displayName: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val pdfVersion: String,
    val originalMetadata: PdfMetadataFields,
    val coverPreview: Bitmap? = null,
)

data class PdfMetadataWriteResult(
    val outputFile: File,
    val sizeBytes: Long,
    val pageCount: Int,
    val appliedMetadata: PdfMetadataFields,
    val usedLosslessUpdate: Boolean,
    val scrubbedAll: Boolean,
)

data class PdfMetadataUiState(
    val document: PdfMetadataDocumentInfo? = null,
    val editedMetadata: PdfMetadataFields = PdfMetadataFields(),
    val scrubMode: Boolean = false,
    val outputFileName: String = "Fasynq_Metadata_Updated",
    val isLoadingFile: Boolean = false,
    val isProcessing: Boolean = false,
    val progress: Float = 0f,
    val statusMessage: String = "",
    val result: PdfMetadataWriteResult? = null,
    val isSaving: Boolean = false,
    val saveSuccessMessage: String? = null,
    val errorMessage: String? = null,
) {
    val hasChanges: Boolean
        get() {
            val doc = document ?: return false
            return scrubMode || editedMetadata != doc.originalMetadata
        }

    val canApply: Boolean
        get() = document != null && !isLoadingFile && !isProcessing
}

/**
 * Converts between raw PDF date strings (`D:YYYYMMDDHHmmSSZ`) and readable `YYYY-MM-DD HH:mm` strings.
 */
object PdfMetadataDateCodec {

    private val displayFormatter: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }

    fun nowDisplay(): String = displayFormatter.format(Date())

    fun toDisplayDate(rawPdfDate: String): String {
        val cleaned = rawPdfDate.trim().removePrefix("D:").removePrefix("d:")
        if (cleaned.length < 8) return rawPdfDate.trim()
        val year = cleaned.substring(0, 4)
        val month = cleaned.substring(4, 6)
        val day = cleaned.substring(6, 8)
        if (!year.all { it.isDigit() } || !month.all { it.isDigit() } || !day.all { it.isDigit() }) {
            return rawPdfDate.trim()
        }
        val hour = cleaned.substring(8, minOf(10, cleaned.length)).takeIf { it.length == 2 && it.all(Char::isDigit) }
        val minute = cleaned.substring(10, minOf(12, cleaned.length)).takeIf { it.length == 2 && it.all(Char::isDigit) }
        return if (hour != null && minute != null) {
            "$year-$month-$day $hour:$minute"
        } else {
            "$year-$month-$day"
        }
    }

    fun toPdfDateString(displayOrRaw: String): String {
        val trimmed = displayOrRaw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("D:") && trimmed.length >= 10) return trimmed

        val digits = trimmed.filter { it.isDigit() }
        if (digits.length >= 8) {
            val yyyy = digits.substring(0, 4)
            val mm = digits.substring(4, 6).toIntOrNull()?.coerceIn(1, 12)?.toString()?.padStart(2, '0') ?: "01"
            val dd = digits.substring(6, 8).toIntOrNull()?.coerceIn(1, 31)?.toString()?.padStart(2, '0') ?: "01"
            val hh = digits.drop(8).take(2).takeIf { it.length == 2 }?.toIntOrNull()?.coerceIn(0, 23)?.toString()?.padStart(2, '0') ?: "00"
            val min = digits.drop(10).take(2).takeIf { it.length == 2 }?.toIntOrNull()?.coerceIn(0, 59)?.toString()?.padStart(2, '0') ?: "00"
            val sec = digits.drop(12).take(2).takeIf { it.length == 2 }?.toIntOrNull()?.coerceIn(0, 59)?.toString()?.padStart(2, '0') ?: "00"
            return "D:$yyyy$mm$dd$hh$min${sec}Z"
        }
        return trimmed
    }
}
