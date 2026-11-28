package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.DynamicForm
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PhotoFilter
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.ImageCategory
import com.example.data.model.PdfCategory
import com.example.data.model.ToolDefinition

object ToolIcons {

    fun forPdfCategory(category: PdfCategory): ImageVector = when (category) {
        PdfCategory.CONVERTERS -> Icons.Rounded.SwapHoriz
        PdfCategory.EDITORS -> Icons.Rounded.Edit
        PdfCategory.PAGE_MANAGEMENT -> Icons.Rounded.Layers
        PdfCategory.COMPRESSION -> Icons.Rounded.Compress
        PdfCategory.SECURITY -> Icons.Rounded.Security
        PdfCategory.SCANNER_OCR -> Icons.Rounded.DocumentScanner
        PdfCategory.FORMS -> Icons.Rounded.DynamicForm
        PdfCategory.READER_VIEWER -> Icons.Rounded.MenuBook
        PdfCategory.REPAIR_VALIDATION -> Icons.Rounded.Build
        PdfCategory.AI_PDF -> Icons.Rounded.AutoAwesome
    }

    fun forImageCategory(category: ImageCategory): ImageVector = when (category) {
        ImageCategory.PG_REMOVER -> Icons.Rounded.AutoFixHigh
        ImageCategory.IMAGE_EDITING -> Icons.Rounded.Tune
        ImageCategory.IMAGE_CONVERSION -> Icons.Rounded.SwapHoriz
        ImageCategory.IMAGE_COMPRESSION -> Icons.Rounded.Compress
        ImageCategory.IMAGE_UTILITIES -> Icons.Rounded.PhotoFilter
    }

    fun forTool(tool: ToolDefinition): ImageVector = when {
        tool.id == "pg_remover" -> Icons.Rounded.AutoFixHigh
        tool.id == "in_image_text_editor" -> Icons.Rounded.TextFields
        tool.id == "exam_photo_resizer" -> Icons.Rounded.PhotoSizeSelectLarge
        tool.id == "qr_barcode_studio" -> Icons.Rounded.QrCode2
        tool.id == "instant_copy_ocr" -> Icons.Rounded.ContentCopy
        tool.id == "quick_notes_pdf" -> Icons.Rounded.EditNote
        tool.id == "quick_calculator" -> Icons.Rounded.Calculate
        tool.id == "image_compressor" -> Icons.Rounded.Compress
        tool.id == "image_converter" || tool.id == "image_format_converter" -> Icons.Rounded.SwapHoriz
        tool.id == "image_resizer" -> Icons.Rounded.PhotoSizeSelectLarge
        tool.id == "image_cropper" -> Icons.Rounded.Crop
        tool.id == "image_editor" -> Icons.Rounded.Tune
        tool.id == "image_collage_maker" -> Icons.Rounded.GridView
        tool.id == "add_text_to_image" -> Icons.Rounded.TextFields
        tool.id == "image_watermark" || tool.id == "add_watermark" -> Icons.Rounded.WaterDrop
        tool.id == "image_metadata_viewer" || tool.id == "edit_metadata" || tool.id == "check_pdf_metadata" -> Icons.Rounded.Info
        tool.id == "merge_pdf" || tool.id == "batch_merge_pdf" -> Icons.Rounded.MergeType
        tool.id == "rotate_pages" -> Icons.Rounded.RotateRight
        tool.id == "print_pdf" -> Icons.Rounded.Print
        tool.id == "read_aloud_pdf" || tool.id == "ai_pdf_to_audio" -> Icons.Rounded.RecordVoiceOver
        tool.id == "ai_chat_pdf" || tool.id == "ai_qa_pdf" -> Icons.Rounded.QuestionAnswer
        tool.id == "ai_pdf_summarizer" -> Icons.Rounded.Summarize
        tool.id == "ai_pdf_translator" -> Icons.Rounded.Translate
        tool.id.contains("sign") -> Icons.Rounded.Draw
        tool.id.contains("password") || tool.id.contains("encrypt") -> Icons.Rounded.Lock
        tool.id.contains("verify") || tool.id.contains("validate") -> Icons.Rounded.VerifiedUser
        tool.id.contains("jpg") || tool.id.contains("png") || tool.id.contains("image") -> Icons.Rounded.Image
        tool.pdfCategory != null -> forPdfCategory(tool.pdfCategory)
        tool.imageCategory != null -> forImageCategory(tool.imageCategory)
        else -> Icons.Rounded.PictureAsPdf
    }
}
