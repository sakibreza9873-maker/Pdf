package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ImageCategory
import com.example.data.model.PdfCategory
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolExecutionKind
import com.example.data.model.ToolWorkspace
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.ui.theme.fasynqBouncyLaunch
import com.example.ui.theme.rememberReducedMotion

enum class ToolVisualOverlayStyle {
    BG_CUTOUT_SPLIT,
    EXAM_ID_PASSPORT,
    TEXT_LAYER_EDITOR,
    TEXT_CASE_COUNTER,
    QR_BARCODE_SCANNER,
    COMPRESSION_GAUGE,
    PDF_MERGE_FUNNEL,
    PDF_SPLIT_PAGES,
    OCR_LASER_SCAN,
    STUDIO_CROP_FRAME,
    PIXEL_RESIZE_SCALE,
    BENTO_COLLAGE_GRID,
    VAULT_LOCK_SECURITY,
    FORMAT_CONVERTER_BRIDGE,
    WATERMARK_BRAND_STAMP,
    AI_SMART_SUMMARY,
    UTILITY_NOTES_CALC,
    PHOTO_TUNE_SLIDERS,
    DEV_CODE_FORMATTER,
    MEDIA_AUDIO_VIDEO,
    FINANCE_CALC_CHART,
    PDF_FORM_CHECKLIST,
    PDF_READER_REPAIR,
}

@Immutable
data class ToolVisualSpec(
    @DrawableRes val drawableRes: Int,
    val beforeLabel: String,
    val afterLabel: String,
    val beforeLabelHi: String = beforeLabel,
    val afterLabelHi: String = afterLabel,
    val quickHintEn: String,
    val quickHintHi: String,
    val overlayStyle: ToolVisualOverlayStyle,
    val useSecondaryAccent: Boolean = false,
) {
    fun transformBadge(isHindi: Boolean): String {
        val from = if (isHindi) beforeLabelHi else beforeLabel
        val to = if (isHindi) afterLabelHi else afterLabel
        return "$from → $to"
    }
}

object ToolVisualCatalog {

    val spotlightToolIds: List<String> = listOf(
        "pg_remover",
        "image_compressor",
        "merge_pdf",
        "split_pdf",
        "qr_barcode_studio",
        "instant_copy_ocr",
        "text_case_word_counter",
        "exam_photo_resizer",
    )

    fun specForTool(tool: ToolDefinition): ToolVisualSpec = specForToolId(
        id = tool.id,
        workspace = tool.workspace,
        pdfCategory = tool.pdfCategory,
        imageCategory = tool.imageCategory,
        executionKind = tool.executionKind,
    )

    fun specForToolId(
        id: String,
        workspace: ToolWorkspace = ToolWorkspace.IMAGE,
        pdfCategory: PdfCategory? = null,
        imageCategory: ImageCategory? = null,
        executionKind: ToolExecutionKind? = null,
    ): ToolVisualSpec {
        val lower = id.lowercase()
        if (com.example.engine.ProSuite50Engine.handles(lower)) {
            val proSpec = com.example.engine.ProSuite50Engine.specFor(lower)
            val style = when {
                lower.startsWith("pro_video_") || lower.startsWith("pro_srt_") || lower.startsWith("pro_subtitle_") || lower.startsWith("pro_youtube_") ->
                    ToolVisualOverlayStyle.MEDIA_AUDIO_VIDEO
                lower.startsWith("pro_audio_") || lower.startsWith("pro_bpm_") || lower.startsWith("pro_podcast_") || lower.startsWith("pro_loudness_") || lower.startsWith("pro_pitch_") || lower.startsWith("pro_voiceover_") || lower.startsWith("pro_sample_") ->
                    ToolVisualOverlayStyle.MEDIA_AUDIO_VIDEO
                lower.startsWith("pro_pdf_print_") || lower.startsWith("pro_pdf_page_") ->
                    ToolVisualOverlayStyle.PDF_MERGE_FUNNEL
                lower.startsWith("pro_pdf_dpi_") ->
                    ToolVisualOverlayStyle.COMPRESSION_GAUGE
                lower.startsWith("pro_markdown_") || lower.startsWith("pro_json_") || lower.startsWith("pro_csv_") ->
                    ToolVisualOverlayStyle.FORMAT_CONVERTER_BRIDGE
                lower.startsWith("pro_resume_") || lower.startsWith("pro_citation_") ->
                    ToolVisualOverlayStyle.PDF_READER_REPAIR
                lower.startsWith("pro_invoice_") || lower.startsWith("pro_unit_price_") || lower.startsWith("pro_study_") ->
                    ToolVisualOverlayStyle.FINANCE_CALC_CHART
                lower.startsWith("pro_color_") || lower.startsWith("pro_hex_") || lower.startsWith("pro_palette_") || lower.startsWith("pro_css_") || lower.startsWith("pro_shadow_") ->
                    ToolVisualOverlayStyle.PHOTO_TUNE_SLIDERS
                lower.startsWith("pro_print_") || lower.startsWith("pro_golden_") || lower.startsWith("pro_image_aspect_") ->
                    ToolVisualOverlayStyle.STUDIO_CROP_FRAME
                lower.startsWith("pro_svg_") ->
                    ToolVisualOverlayStyle.BENTO_COLLAGE_GRID
                lower.startsWith("pro_password_") ->
                    ToolVisualOverlayStyle.VAULT_LOCK_SECURITY
                lower.startsWith("pro_cron_") || lower.startsWith("pro_regex_") || lower.startsWith("pro_utm_") || lower.startsWith("pro_seo_") ->
                    ToolVisualOverlayStyle.DEV_CODE_FORMATTER
                else -> ToolVisualOverlayStyle.TEXT_LAYER_EDITOR
            }
            return ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = proSpec.transformBefore,
                afterLabel = proSpec.transformAfter,
                quickHintEn = "${proSpec.categoryLabel} · Live on-device preview & export",
                quickHintHi = "${proSpec.categoryLabel} · लाइव ऑफ़लाइन प्रीव्यू और एक्सपोर्ट",
                overlayStyle = style,
                useSecondaryAccent = true,
            )
        }
        return when {
            lower == "viral_nocrop_blur_dp" -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Photo",
                afterLabel = "1:1 DP",
                beforeLabelHi = "फ़ोटो",
                afterLabelHi = "1:1 DP",
                quickHintEn = "Zero-crop 1:1 WhatsApp DP or 4:5 post with blurred backdrop",
                quickHintHi = "बिना काटे 1:1 ब्लर DP और इंस्टाग्राम फ़्रेम बनाएं",
                overlayStyle = ToolVisualOverlayStyle.STUDIO_CROP_FRAME,
                useSecondaryAccent = true,
            )
            lower == "viral_carousel_slicer" -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Banner",
                afterLabel = "Slides + ZIP",
                beforeLabelHi = "बैनर",
                afterLabelHi = "स्लाइड्स",
                quickHintEn = "Slice wide panoramas into seamless swipeable IG/LinkedIn slides",
                quickHintHi = "एक फ़ोटो को लगातार स्वाइप होने वाली स्लाइड्स में बांटें",
                overlayStyle = ToolVisualOverlayStyle.BENTO_COLLAGE_GRID,
                useSecondaryAccent = true,
            )
            lower == "viral_signature_extractor" -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Paper",
                afterLabel = "Ink PNG",
                beforeLabelHi = "कागज़",
                afterLabelHi = "साफ़ PNG",
                quickHintEn = "Extract crisp transparent black/blue ink signature off white paper",
                quickHintHi = "कागज़ पर बने हस्ताक्षर से साफ़ पारदर्शी PNG निकालें",
                overlayStyle = ToolVisualOverlayStyle.BG_CUTOUT_SPLIT,
                useSecondaryAccent = true,
            )
            lower == "viral_id_privacy_masker" -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "ID Card",
                afterLabel = "Masked",
                beforeLabelHi = "ID कार्ड",
                afterLabelHi = "मास्क",
                quickHintEn = "Cover Aadhaar/PAN numbers cleanly with mosaic blur or black bars",
                quickHintHi = "शेयर करने से पहले ID के निजी नंबर सुरक्षित ढकें",
                overlayStyle = ToolVisualOverlayStyle.VAULT_LOCK_SECURITY,
                useSecondaryAccent = true,
            )
            lower == "viral_color_palette_card" -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Photo",
                afterLabel = "HEX Card",
                beforeLabelHi = "फ़ोटो",
                afterLabelHi = "HEX रंग",
                quickHintEn = "Extract dominant HEX palette & export a crisp designer swatch card",
                quickHintHi = "किसी भी फ़ोटो से टॉप 6 रंगों के HEX कोड निकालें",
                overlayStyle = ToolVisualOverlayStyle.PHOTO_TUNE_SLIDERS,
                useSecondaryAccent = true,
            )
            lower == "viral_quote_card_maker" -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Text",
                afterLabel = "Quote Card",
                beforeLabelHi = "टेक्स्ट",
                afterLabelHi = "कार्ड",
                quickHintEn = "Create crisp editorial quote & post cards for X, Threads & IG",
                quickHintHi = "सुंदर कोट और पोस्ट कार्ड बनाकर तुरंत शेयर करें",
                overlayStyle = ToolVisualOverlayStyle.TEXT_LAYER_EDITOR,
                useSecondaryAccent = true,
            )
            lower == "viral_reels_thumbnail_safezone" -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Frame",
                afterLabel = "Safe-Zone",
                beforeLabelHi = "फ़्रेम",
                afterLabelHi = "सेफ़-ज़ोन",
                quickHintEn = "Check Reels/Shorts UI overlay safe zones or export 16:9 thumbnail",
                quickHintHi = "Reels और YouTube थंबनेल सेफ़-ज़ोन जांचें और एक्सपोर्ट करें",
                overlayStyle = ToolVisualOverlayStyle.MEDIA_AUDIO_VIDEO,
                useSecondaryAccent = true,
            )
            lower == "viral_upi_collect_poster" || lower == "viral_wifi_guest_card" || lower == "viral_vcard_bio_card" -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = if (lower.contains("upi")) "UPI" else if (lower.contains("wifi")) "Wi-Fi" else "Bio",
                afterLabel = "QR Card",
                beforeLabelHi = "डिटेल्स",
                afterLabelHi = "QR कार्ड",
                quickHintEn = "Generate high-res branded scannable QR poster ready to print or share",
                quickHintHi = "प्रिंट या शेयर करने के लिए साफ़ ब्रांडेड QR कार्ड बनाएं",
                overlayStyle = ToolVisualOverlayStyle.QR_BARCODE_SCANNER,
                useSecondaryAccent = true,
            )
            lower == "viral_trip_bill_splitter" -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Group",
                afterLabel = "Split Bill",
                beforeLabelHi = "ग्रुप",
                afterLabelHi = "हिसाब",
                quickHintEn = "Compute minimum friend-to-friend transfers & share bill summary",
                quickHintHi = "दोस्तों के बीच कम से कम ट्रांज़ैक्शन में पूरा हिसाब तय करें",
                overlayStyle = ToolVisualOverlayStyle.FINANCE_CALC_CHART,
                useSecondaryAccent = false,
            )
            lower == "viral_focus_sound_mixer" -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Noise",
                afterLabel = "Focus Mix",
                beforeLabelHi = "शोर",
                afterLabelHi = "फ़ोकस",
                quickHintEn = "Offline synthesized Brown, Pink & Rain soundscapes for deep work",
                quickHintHi = "गहरी पढ़ाई व फ़ोकस के लिए ऑफ़लाइन ब्राउन और रेन नॉइज़ चलाएं",
                overlayStyle = ToolVisualOverlayStyle.MEDIA_AUDIO_VIDEO,
                useSecondaryAccent = false,
            )
            lower == "pg_remover" || lower.contains("bg_remov") || lower.contains("cutout") || lower.contains("backdrop_studio") -> ToolVisualSpec(
                drawableRes = R.drawable.img_pg_onboarding_cutout_1795492265192,
                beforeLabel = if (lower.contains("backdrop")) "Photo BG" else "Photo",
                afterLabel = if (lower.contains("backdrop")) "Studio BG" else "Clean PNG",
                beforeLabelHi = "फ़ोटो BG",
                afterLabelHi = if (lower.contains("backdrop")) "स्टूडियो BG" else "साफ़ PNG",
                quickHintEn = "Pick photo → Auto erase or replace studio background",
                quickHintHi = "फ़ोटो चुनें → बैकग्राउंड तुरंत हटाएं या बदलें",
                overlayStyle = ToolVisualOverlayStyle.BG_CUTOUT_SPLIT,
                useSecondaryAccent = true,
            )

            lower.contains("exam_photo") || lower.contains("exam_signature") || lower.contains("name_date_stamper") || lower.contains("passport_photo") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = if (lower.contains("signature")) "140×60 px" else if (lower.contains("stamper")) "Photo" else "3.5×4.5 cm",
                afterLabel = if (lower.contains("signature")) "10-20 KB" else if (lower.contains("stamper")) "Name + DOP" else "Print Sheet",
                beforeLabelHi = if (lower.contains("signature")) "हस्ताक्षर" else "फ़ोटो+साइन",
                afterLabelHi = if (lower.contains("signature")) "10-20 KB" else if (lower.contains("stamper")) "नाम+तारीख़" else "प्रिंट शीट",
                quickHintEn = "Passport, UPSC, SSC photo, DOP slate & signature KB preset",
                quickHintHi = "UPSC/SSC/पासपोर्ट फ़ोटो, तारीख़ और साइन साइज़ पाएं",
                overlayStyle = ToolVisualOverlayStyle.EXAM_ID_PASSPORT,
                useSecondaryAccent = true,
            )

            lower.contains("id_card_a4_combiner") || lower.contains("photo_grid_sheet") || lower.contains("polaroid") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = if (lower.contains("polaroid")) "Raw Photo" else "Front + Back",
                afterLabel = if (lower.contains("polaroid")) "Framed Card" else "1 Print Sheet",
                beforeLabelHi = if (lower.contains("polaroid")) "फ़ोटो" else "फ्रंट + बैक",
                afterLabelHi = if (lower.contains("polaroid")) "फ़्रेम कार्ड" else "1 प्रिंट शीट",
                quickHintEn = "Combine photos or ID cards onto crisp printable frames & sheets",
                quickHintHi = "फ़ोटो या ID कार्ड को साफ़ प्रिंट शीट या फ़्रेम में बदलें",
                overlayStyle = ToolVisualOverlayStyle.BENTO_COLLAGE_GRID,
                useSecondaryAccent = true,
            )

            lower.contains("in_image_text") || lower.contains("add_text") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Photo Text",
                afterLabel = "Editable Aa",
                beforeLabelHi = "फ़ोटो टेक्स्ट",
                afterLabelHi = "एडिट करें",
                quickHintEn = "Tap any text inside photo to edit & restyle",
                quickHintHi = "फ़ोटो चुनें → टेक्स्ट पर टैप कर बदलें",
                overlayStyle = ToolVisualOverlayStyle.TEXT_LAYER_EDITOR,
                useSecondaryAccent = true,
            )

            lower.contains("qr") || lower.contains("barcode") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Scan / Link",
                afterLabel = "HD QR & Code128",
                beforeLabelHi = "स्कैन/लिंक",
                afterLabelHi = "HD QR",
                quickHintEn = "Scan QR/Barcode or create custom UPI/Wi-Fi/Link QR",
                quickHintHi = "स्कैन करें या लिंक डालें → तुरंत QR पाएं",
                overlayStyle = ToolVisualOverlayStyle.QR_BARCODE_SCANNER,
                useSecondaryAccent = true,
            )

            lower == "text_case_word_counter" || lower.contains("case_word_counter") || lower.contains("word_counter") ||
                lower.contains("text_stats") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Raw Text / File",
                afterLabel = "Words + Case",
                beforeLabelHi = "टेक्स्ट / फ़ाइल",
                afterLabelHi = "वर्ड + केस",
                quickHintEn = "Live word/char counts, UPPER/Title/Sentence case & stats",
                quickHintHi = "वर्ड/अक्षर गिनें और 1-टैप में केस बदलें",
                overlayStyle = ToolVisualOverlayStyle.TEXT_CASE_COUNTER,
                useSecondaryAccent = true,
            )

            lower.contains("compress") || lower.contains("reduce") || lower.contains("optimize") ||
                lower.contains("shrink") || lower.contains("zip") ||
                pdfCategory == PdfCategory.COMPRESSION || imageCategory == ImageCategory.IMAGE_COMPRESSION ||
                executionKind == ToolExecutionKind.PDF_COMPRESS_OPT -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = if (lower.contains("zip")) "Files" else "5.0 MB",
                afterLabel = if (lower.contains("zip")) "ZIP Archive" else "150 KB",
                beforeLabelHi = if (lower.contains("zip")) "फ़ाइलें" else "5.0 MB",
                afterLabelHi = if (lower.contains("zip")) "ZIP पैक" else "150 KB",
                quickHintEn = if (lower.contains("zip")) "Bundle or extract ZIP archives privately offline" else "Shrink file size with smooth target KB/quality control",
                quickHintHi = if (lower.contains("zip")) "ZIP फ़ाइल बनाएं या एक्सट्रैक्ट करें" else "क्वालिटी बचाकर फ़ाइल का साइज़ कम करें",
                overlayStyle = ToolVisualOverlayStyle.COMPRESSION_GAUGE,
                useSecondaryAccent = workspace == ToolWorkspace.IMAGE,
            )

            lower.contains("scan") || lower.contains("ocr") || lower.contains("copy_text") ||
                lower.contains("deskew") || pdfCategory == PdfCategory.SCANNER_OCR ||
                executionKind == ToolExecutionKind.PDF_SCANNER_OCR -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Paper / Photo",
                afterLabel = "OCR + Scan",
                beforeLabelHi = "पेपर स्कैन",
                afterLabelHi = "साफ़ टेक्स्ट",
                quickHintEn = "Extract selectable OCR text, enhance scan & export PDF",
                quickHintHi = "डॉक्यूमेंट स्कैन करें → साफ़ टेक्स्ट या PDF पाएं",
                overlayStyle = ToolVisualOverlayStyle.OCR_LASER_SCAN,
                useSecondaryAccent = false,
            )

            lower.contains("merge") || lower.contains("combine") || lower.contains("booklet") ||
                lower.contains("nup") || lower.contains("poster") || lower.contains("grid_sheet") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Multiple Pages",
                afterLabel = "Unified Layout",
                beforeLabelHi = "कई पेज",
                afterLabelHi = "1 लेआउट PDF",
                quickHintEn = "Combine PDFs or arrange booklet, 2-up & grid print pages",
                quickHintHi = "PDF जोड़ें या स्मार्ट प्रिंट लेआउट बनाएं",
                overlayStyle = ToolVisualOverlayStyle.PDF_MERGE_FUNNEL,
                useSecondaryAccent = false,
            )

            lower.contains("split") || lower.contains("extract_page") || lower.contains("delete_page") ||
                lower.contains("reorder") || lower.contains("rotate") || lower.contains("reverse") ||
                lower.contains("duplicate") || lower.contains("odd_even") || lower.contains("insert_blank") ||
                pdfCategory == PdfCategory.PAGE_MANAGEMENT || executionKind == ToolExecutionKind.PDF_PAGE_OPS -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "All Pages",
                afterLabel = "Edited Order",
                beforeLabelHi = "सभी पेज",
                afterLabelHi = "नया क्रम",
                quickHintEn = "Split, extract, reorder, rotate or clean PDF pages cleanly",
                quickHintHi = "PDF चुनें → पेज अलग या व्यवस्थित करें",
                overlayStyle = ToolVisualOverlayStyle.PDF_SPLIT_PAGES,
                useSecondaryAccent = false,
            )

            lower.contains("crop") || lower.contains("round_corner") || lower.contains("border_frame") ||
                lower.contains("split_grid") || lower.contains("mirror") || lower.contains("flip") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Full Frame",
                afterLabel = if (lower.contains("split_grid")) "IG Grid" else "Framed Crop",
                beforeLabelHi = "फ़ोटो",
                afterLabelHi = "स्टूडियो फ़्रेम",
                quickHintEn = "Precision crop, rounded corners, frames, flip & Instagram grid",
                quickHintHi = "फ़ोटो क्रॉप करें, बॉर्डर लगाएं या ग्रिड बनाएं",
                overlayStyle = ToolVisualOverlayStyle.STUDIO_CROP_FRAME,
                useSecondaryAccent = true,
            )

            lower.contains("resize") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Original PX",
                afterLabel = "Exact W×H",
                beforeLabelHi = "बड़ा साइज़",
                afterLabelHi = "सही PX",
                quickHintEn = "Resize to exact pixel width/height or percentage",
                quickHintHi = "फ़ोटो चुनें → सटीक चौड़ाई/ऊंचाई सेट करें",
                overlayStyle = ToolVisualOverlayStyle.PIXEL_RESIZE_SCALE,
                useSecondaryAccent = true,
            )

            lower.contains("collage") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "2-4 Photos",
                afterLabel = "Bento Grid",
                beforeLabelHi = "2-4 फ़ोटो",
                afterLabelHi = "कोलाज ग्रिड",
                quickHintEn = "Combine 2 to 4 photos into a crisp studio grid",
                quickHintHi = "2-4 फ़ोटो चुनें → सुंदर कोलाज ग्रिड बनाएं",
                overlayStyle = ToolVisualOverlayStyle.BENTO_COLLAGE_GRID,
                useSecondaryAccent = true,
            )

            lower.contains("watermark") || lower.contains("stamp") || lower.contains("bates") ||
                lower.contains("page_number") || lower.contains("header_footer") || lower.contains("invoice") ||
                lower.contains("certificate") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = if (lower.contains("invoice") || lower.contains("certificate")) "Details" else "Clean File",
                afterLabel = if (lower.contains("invoice")) "Tax PDF" else if (lower.contains("certificate")) "Award PDF" else "© Stamped",
                beforeLabelHi = "असली फ़ाइल",
                afterLabelHi = "ब्रांडेड PDF",
                quickHintEn = "Create invoices, certificates, page numbers or brand watermarks",
                quickHintHi = "इनवॉइस, सर्टिफिकेट, पेज नंबर या वॉटरमार्क जोड़ें",
                overlayStyle = ToolVisualOverlayStyle.WATERMARK_BRAND_STAMP,
                useSecondaryAccent = workspace == ToolWorkspace.IMAGE,
            )

            lower.contains("password") || lower.contains("encrypt") || lower.contains("unlock") ||
                lower.contains("decrypt") || lower.contains("redact") || lower.contains("sign") ||
                lower.contains("scrub") || lower.contains("privacy_blur") || lower.contains("hmac") ||
                lower.contains("hash") || lower.contains("jwt") ||
                pdfCategory == PdfCategory.SECURITY || executionKind == ToolExecutionKind.PDF_SECURITY_OPS -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = if (workspace == ToolWorkspace.DEV_WEB) "Payload / Key" else "Sensitive",
                afterLabel = if (workspace == ToolWorkspace.DEV_WEB) "Verified Crypto" else "Vault Safe",
                beforeLabelHi = "फ़ाइल / डेटा",
                afterLabelHi = "सुरक्षित लॉक",
                quickHintEn = "Lock, unlock, redact, blur faces or verify cryptographic hashes",
                quickHintHi = "सुरक्षा लॉक, रिडैक्शन, ब्लर या क्रिप्टो हैश तैयार करें",
                overlayStyle = ToolVisualOverlayStyle.VAULT_LOCK_SECURITY,
                useSecondaryAccent = workspace == ToolWorkspace.DEV_WEB || workspace == ToolWorkspace.IMAGE,
            )

            lower.startsWith("ai_") || pdfCategory == PdfCategory.AI_PDF ||
                executionKind == ToolExecutionKind.AI_PDF_TOOL -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Long PDF",
                afterLabel = "Key Insights",
                beforeLabelHi = "बड़ा PDF",
                afterLabelHi = "स्मार्ट सारांश",
                quickHintEn = "Generate structured summary, key points & Q&A",
                quickHintHi = "PDF चुनें → तुरंत सारांश या जवाब पाएं",
                overlayStyle = ToolVisualOverlayStyle.AI_SMART_SUMMARY,
                useSecondaryAccent = true,
            )

            pdfCategory == PdfCategory.FORMS || lower.contains("form") || lower.contains("checkbox") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Blank Form",
                afterLabel = "Filled + Signed",
                beforeLabelHi = "खाली फ़ॉर्म",
                afterLabelHi = "भरा हुआ PDF",
                quickHintEn = "Fill checkboxes, text fields, dates & flatten PDF forms",
                quickHintHi = "PDF फ़ॉर्म भरें, चेकबॉक्स और तारीख़ जोड़ें",
                overlayStyle = ToolVisualOverlayStyle.PDF_FORM_CHECKLIST,
                useSecondaryAccent = false,
            )

            pdfCategory == PdfCategory.READER_VIEWER || pdfCategory == PdfCategory.REPAIR_VALIDATION ||
                lower.contains("repair") || lower.contains("compare") || lower.contains("reader") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = if (lower.contains("repair") || lower.contains("compare")) "Raw / Broken" else "PDF File",
                afterLabel = if (lower.contains("repair") || lower.contains("compare")) "Verified PDF" else "Reader Mode",
                beforeLabelHi = "PDF फ़ाइल",
                afterLabelHi = "रीडर / चेक",
                quickHintEn = "Read in dark mode, compare versions or validate & repair PDFs",
                quickHintHi = "डार्क मोड में पढ़ें, तुलना करें या PDF रिपेयर करें",
                overlayStyle = ToolVisualOverlayStyle.PDF_READER_REPAIR,
                useSecondaryAccent = false,
            )

            lower.contains("to_pdf") || executionKind == ToolExecutionKind.IMAGE_TO_PDF -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Input File",
                afterLabel = "HD PDF",
                beforeLabelHi = "फ़ाइल / फ़ोटो",
                afterLabelHi = "HD PDF",
                quickHintEn = "Convert photos, text, CSV or notes into clean crisp PDFs",
                quickHintHi = "फ़ोटो या टेक्स्ट को तुरंत साफ़ PDF में बदलें",
                overlayStyle = ToolVisualOverlayStyle.FORMAT_CONVERTER_BRIDGE,
                useSecondaryAccent = false,
            )

            lower.contains("pdf_to_") || executionKind == ToolExecutionKind.PDF_TO_IMAGE -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "PDF Pages",
                afterLabel = "HD Export",
                beforeLabelHi = "PDF पेज",
                afterLabelHi = "HD एक्सपोर्ट",
                quickHintEn = "Export PDF pages into high-resolution JPG/PNG, long strip or HTML",
                quickHintHi = "PDF से हर पेज की साफ़ फ़ोटो या डेटा पाएं",
                overlayStyle = ToolVisualOverlayStyle.FORMAT_CONVERTER_BRIDGE,
                useSecondaryAccent = false,
            )

            workspace == ToolWorkspace.DEV_WEB -> when {
                lower.contains("color") || lower.contains("shadow") || lower.contains("svg") ||
                    lower.contains("viewport") -> ToolVisualSpec(
                    drawableRes = R.drawable.ic_fasynq_logo,
                    beforeLabel = "UI Tokens",
                    afterLabel = "CSS / Vector",
                    beforeLabelHi = "डिज़ाइन",
                    afterLabelHi = "CSS / SVG",
                    quickHintEn = "Inspect palettes, shadows, SVG paths & device viewport dp specs",
                    quickHintHi = "कलर, शैडो, SVG और स्क्रीन स्पेक तुरंत तैयार करें",
                    overlayStyle = ToolVisualOverlayStyle.DEV_CODE_FORMATTER,
                    useSecondaryAccent = true,
                )
                lower.contains("diff") || lower.contains("markdown") || lower.contains("formatter") ||
                    lower.contains("sql") || lower.contains("regex") || lower.contains("slug") ||
                    lower.contains("lorem") -> ToolVisualSpec(
                    drawableRes = R.drawable.ic_fasynq_logo,
                    beforeLabel = "Raw Code",
                    afterLabel = if (lower.contains("diff")) "Clean Delta" else "Formatted Code",
                    beforeLabelHi = "रॉ कोड",
                    afterLabelHi = "साफ़ आउटपुट",
                    quickHintEn = "Beautify, diff, test regex or convert code formats offline",
                    quickHintHi = "कोड फॉर्मेट, डिफ़ या रेगेक्स तुरंत जांचें",
                    overlayStyle = ToolVisualOverlayStyle.DEV_CODE_FORMATTER,
                    useSecondaryAccent = true,
                )
                else -> ToolVisualSpec(
                    drawableRes = R.drawable.ic_fasynq_logo,
                    beforeLabel = "Input Data",
                    afterLabel = "Decoded / Calc",
                    beforeLabelHi = "डेटा",
                    afterLabelHi = "कन्वर्ट / आउटपुट",
                    quickHintEn = "Instant offline encoding, cron, epoch, query, CIDR & JSON tools",
                    quickHintHi = "Base64, URL, Cron, CIDR और JSON यूटिलिटी तुरंत चलाएं",
                    overlayStyle = ToolVisualOverlayStyle.DEV_CODE_FORMATTER,
                    useSecondaryAccent = true,
                )
            }

            lower.startsWith("pdf_gen_") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Blank A4",
                afterLabel = "Ready Sheet",
                beforeLabelHi = "सादा A4",
                afterLabelHi = "प्रिंट शीट",
                quickHintEn = "Generate crisp printable A4 planners, ledgers & study sheets",
                quickHintHi = "साफ़ प्रिंटेबल A4 प्लानर, लेजर या नोट्स शीट बनाएं",
                overlayStyle = ToolVisualOverlayStyle.PDF_MERGE_FUNNEL,
                useSecondaryAccent = false,
            )

            workspace == ToolWorkspace.AV_UTILITY -> when {
                lower.contains("audio") || lower.contains("voice") || lower.contains("morse") ||
                    lower.contains("screen_mic") || lower.contains("media_bpm") || lower.contains("media_metronome") ||
                    lower.contains("media_tone") || lower.contains("media_noise") || lower.contains("media_podcast") ||
                    lower.contains("media_playlist") || lower.contains("media_ffmpeg") -> ToolVisualSpec(
                    drawableRes = R.drawable.ic_fasynq_logo,
                    beforeLabel = if (lower.contains("voice")) "Live Mic" else "Audio Clip",
                    afterLabel = if (lower.contains("morse")) "Morse Tone" else "Studio Out",
                    beforeLabelHi = "ऑडियो / माइक",
                    afterLabelHi = "साफ़ आउटपुट",
                    quickHintEn = "Trim M4A clips, record memos, analyze loudness & audio tools",
                    quickHintHi = "ऑडियो काटें, वॉइस रिकॉर्ड करें या साउंड टूल चलाएं",
                    overlayStyle = ToolVisualOverlayStyle.MEDIA_AUDIO_VIDEO,
                    useSecondaryAccent = true,
                )
                lower.contains("video") || lower.contains("media_aspect") || lower.contains("media_frame") ||
                    lower.contains("media_subtitle") || lower.contains("media_thumbnail") || lower.contains("media_chapters") ||
                    lower.contains("media_screen_dpi") -> ToolVisualSpec(
                    drawableRes = R.drawable.ic_fasynq_logo,
                    beforeLabel = "Video Clip",
                    afterLabel = if (lower.contains("frame")) "HD Frame" else "Media Specs",
                    beforeLabelHi = "वीडियो क्लिप",
                    afterLabelHi = "HD एक्सपोर्ट",
                    quickHintEn = "Grab crisp video frames, timestamps, subtitles & aspect specs",
                    quickHintHi = "वीडियो से फ़ोटो निकालें, सबटाइटल या स्पेक देखें",
                    overlayStyle = ToolVisualOverlayStyle.MEDIA_AUDIO_VIDEO,
                    useSecondaryAccent = true,
                )
                lower.startsWith("calc_") || lower.contains("sip") || lower.contains("gst") ||
                    lower.contains("unit_price") || lower.contains("bmi") || lower.contains("age_date") ||
                    lower.contains("expense") -> ToolVisualSpec(
                    drawableRes = R.drawable.ic_fasynq_logo,
                    beforeLabel = "Inputs",
                    afterLabel = "Exact Calc",
                    beforeLabelHi = "नंबर / बजट",
                    afterLabelHi = "सटीक हिसाब",
                    quickHintEn = "Accurate offline finance, GST, health, unit & daily calculators",
                    quickHintHi = "फाइनेंस, GST, हेल्थ और डेली हिसाब तुरंत निकालें",
                    overlayStyle = ToolVisualOverlayStyle.FINANCE_CALC_CHART,
                    useSecondaryAccent = true,
                )
                else -> ToolVisualSpec(
                    drawableRes = R.drawable.ic_fasynq_logo,
                    beforeLabel = "Daily Task",
                    afterLabel = "Smart Result",
                    beforeLabelHi = "टास्क / स्टडी",
                    afterLabelHi = "स्मार्ट रिजल्ट",
                    quickHintEn = "Pomodoro, stopwatch, flashcards, scratchpad & study tools",
                    quickHintHi = "पोमोडोरो, स्टॉपवॉच, फ्लैशकार्ड और नोटपैड टूल्स",
                    overlayStyle = ToolVisualOverlayStyle.FINANCE_CALC_CHART,
                    useSecondaryAccent = true,
                )
            }

            lower.contains("convert") || imageCategory == ImageCategory.IMAGE_CONVERSION ||
                pdfCategory == PdfCategory.CONVERTERS -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = if (workspace == ToolWorkspace.IMAGE) "PNG / JPG" else "Document",
                afterLabel = if (workspace == ToolWorkspace.IMAGE) "WEBP / JPG" else "Pro PDF",
                beforeLabelHi = "फ़ाइल",
                afterLabelHi = "कन्वर्ट",
                quickHintEn = "Instant lossless format conversion on device",
                quickHintHi = "फ़ाइल चुनें → फॉर्मेट चुनें → कन्वर्ट करें",
                overlayStyle = ToolVisualOverlayStyle.FORMAT_CONVERTER_BRIDGE,
                useSecondaryAccent = workspace == ToolWorkspace.IMAGE,
            )

            lower.contains("notes") || lower.contains("calculator") || lower.contains("metadata") -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Quick Input",
                afterLabel = "Instant Export",
                beforeLabelHi = "इनपुट",
                afterLabelHi = "तुरंत रिजल्ट",
                quickHintEn = "Fast notes to PDF, smart math & EXIF inspector",
                quickHintHi = "टाइप या कैलकुलेट करें → तुरंत रिजल्ट पाएं",
                overlayStyle = ToolVisualOverlayStyle.FINANCE_CALC_CHART,
                useSecondaryAccent = workspace == ToolWorkspace.IMAGE,
            )

            workspace == ToolWorkspace.IMAGE -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Raw Photo",
                afterLabel = "Studio Pro",
                beforeLabelHi = "फ़ोटो",
                afterLabelHi = "स्टूडियो HD",
                quickHintEn = "Fine-tune brightness, contrast, filters, blur & tone",
                quickHintHi = "फ़ोटो चुनें → आसानी से एडिट करें → सेव करें",
                overlayStyle = ToolVisualOverlayStyle.PHOTO_TUNE_SLIDERS,
                useSecondaryAccent = true,
            )

            else -> ToolVisualSpec(
                drawableRes = R.drawable.ic_fasynq_logo,
                beforeLabel = "Document",
                afterLabel = "Ready PDF",
                beforeLabelHi = "डॉक्यूमेंट",
                afterLabelHi = "तैयार PDF",
                quickHintEn = "Select PDF → Customize → Save or share",
                quickHintHi = "PDF चुनें → सेटिंग चुनें → सेव करें",
                overlayStyle = ToolVisualOverlayStyle.PDF_MERGE_FUNNEL,
                useSecondaryAccent = false,
            )
        }
    }

    fun specForPdfCategory(category: PdfCategory): ToolVisualSpec = when (category) {
        PdfCategory.CONVERTERS -> ToolVisualSpec(
            drawableRes = R.drawable.ic_fasynq_logo,
            beforeLabel = "JPG / Doc",
            afterLabel = "PDF",
            beforeLabelHi = "फ़ोटो/डॉक",
            afterLabelHi = "PDF",
            quickHintEn = "Convert photos, docs & web pages",
            quickHintHi = "फ़ोटो और डॉक्यूमेंट को PDF में बदलें",
            overlayStyle = ToolVisualOverlayStyle.FORMAT_CONVERTER_BRIDGE,
        )
        PdfCategory.SCANNER_OCR -> ToolVisualSpec(
            drawableRes = R.drawable.ic_fasynq_logo,
            beforeLabel = "Camera",
            afterLabel = "Scan + Text",
            beforeLabelHi = "कैमरा",
            afterLabelHi = "स्कैन + टेक्स्ट",
            quickHintEn = "Scan paper & copy text instantly",
            quickHintHi = "पेपर स्कैन करें और टेक्स्ट कॉपी करें",
            overlayStyle = ToolVisualOverlayStyle.OCR_LASER_SCAN,
        )
        PdfCategory.EDITORS -> ToolVisualSpec(
            drawableRes = R.drawable.ic_fasynq_logo,
            beforeLabel = "PDF",
            afterLabel = "Annotated",
            beforeLabelHi = "PDF",
            afterLabelHi = "एडिटेड",
            quickHintEn = "Add text, watermarks, stamps & crop",
            quickHintHi = "टेक्स्ट, वॉटरमार्क और स्टाम्प जोड़ें",
            overlayStyle = ToolVisualOverlayStyle.TEXT_LAYER_EDITOR,
        )
        PdfCategory.PAGE_MANAGEMENT -> ToolVisualSpec(
            drawableRes = R.drawable.ic_fasynq_logo,
            beforeLabel = "Pages",
            afterLabel = "Merge/Split",
            beforeLabelHi = "पेज",
            afterLabelHi = "मर्ज/स्प्लिट",
            quickHintEn = "Merge, split, rotate & reorder pages",
            quickHintHi = "पेज जोड़ें, अलग करें और घुमाएं",
            overlayStyle = ToolVisualOverlayStyle.PDF_MERGE_FUNNEL,
        )
        PdfCategory.COMPRESSION -> ToolVisualSpec(
            drawableRes = R.drawable.ic_fasynq_logo,
            beforeLabel = "5 MB",
            afterLabel = "180 KB",
            beforeLabelHi = "बड़ी फ़ाइल",
            afterLabelHi = "कम KB",
            quickHintEn = "Shrink file size while keeping clarity",
            quickHintHi = "क्वालिटी बचाकर PDF का साइज़ कम करें",
            overlayStyle = ToolVisualOverlayStyle.COMPRESSION_GAUGE,
        )
        PdfCategory.SECURITY -> ToolVisualSpec(
            drawableRes = R.drawable.ic_fasynq_logo,
            beforeLabel = "PDF",
            afterLabel = "Locked",
            beforeLabelHi = "PDF",
            afterLabelHi = "लॉक/अनलॉक",
            quickHintEn = "Password protect, unlock & sign PDFs",
            quickHintHi = "पासवर्ड लगाएं या हटाएं",
            overlayStyle = ToolVisualOverlayStyle.VAULT_LOCK_SECURITY,
        )
        PdfCategory.FORMS -> ToolVisualSpec(
            drawableRes = R.drawable.ic_fasynq_logo,
            beforeLabel = "Blank Form",
            afterLabel = "Filled",
            beforeLabelHi = "फ़ॉर्म",
            afterLabelHi = "भरा हुआ",
            quickHintEn = "Fill, sign & flatten PDF forms",
            quickHintHi = "PDF फ़ॉर्म आसानी से भरें और सेव करें",
            overlayStyle = ToolVisualOverlayStyle.PDF_FORM_CHECKLIST,
        )
        PdfCategory.READER_VIEWER -> ToolVisualSpec(
            drawableRes = R.drawable.ic_fasynq_logo,
            beforeLabel = "PDF",
            afterLabel = "Read / Audio",
            beforeLabelHi = "PDF",
            afterLabelHi = "पढ़ें / सुनें",
            quickHintEn = "Dark mode viewer, search & read aloud",
            quickHintHi = "डार्क मोड में पढ़ें या ऑडियो सुनें",
            overlayStyle = ToolVisualOverlayStyle.PDF_READER_REPAIR,
        )
        PdfCategory.REPAIR_VALIDATION -> ToolVisualSpec(
            drawableRes = R.drawable.ic_fasynq_logo,
            beforeLabel = "Broken",
            afterLabel = "Fixed PDF",
            beforeLabelHi = "खराब PDF",
            afterLabelHi = "ठीक करें",
            quickHintEn = "Repair, inspect & compare PDF files",
            quickHintHi = "PDF चेक और रिपेयर करें",
            overlayStyle = ToolVisualOverlayStyle.PDF_READER_REPAIR,
        )
        PdfCategory.AI_PDF -> ToolVisualSpec(
            drawableRes = R.drawable.ic_fasynq_logo,
            beforeLabel = "PDF",
            afterLabel = "AI Summary",
            beforeLabelHi = "PDF",
            afterLabelHi = "AI सारांश",
            quickHintEn = "Summarize, translate & chat with PDFs",
            quickHintHi = "सारांश, अनुवाद और प्रश्नोत्तर पाएं",
            overlayStyle = ToolVisualOverlayStyle.AI_SMART_SUMMARY,
            useSecondaryAccent = true,
        )
    }
}

/**
 * Compact high-contrast Before -> After transformation capsule so users grasp what a tool does
 * immediately by sight without reading paragraphs.
 */
@Composable
fun ToolBeforeAfterPill(
    text: String,
    useSecondaryAccent: Boolean = false,
    darkBackdrop: Boolean = false,
    accentOverride: Color? = null,
    modifier: Modifier = Modifier,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val accent = accentOverride
        ?: if (useSecondaryAccent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val containerColor = when {
        darkBackdrop || isDark -> Color(0xE60B1320)
        else -> Color(0xF5FFFFFF)
    }
    val textColor = when {
        darkBackdrop || isDark -> Color(0xFFF8FAFC)
        else -> accent
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (darkBackdrop || isDark) accent.copy(alpha = 0.55f) else accent.copy(alpha = 0.28f),
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = StudioGrid.Space8, vertical = 3.dp),
        )
    }
}

/**
 * Adobe Acrobat & iLovePDF-inspired vector reference blueprint stage for every tool card,
 * spotlight banner, guide banner, and full-screen blueprint preview.
 */
@Composable
fun ToolVisualPreviewStage(
    spec: ToolVisualSpec,
    icon: ImageVector,
    contentDescription: String,
    isHindi: Boolean = false,
    showTransformPill: Boolean = true,
    showCornerIcon: Boolean = true,
    enableAmbientMotion: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val reducedMotion = rememberReducedMotion()
    val stagePalette = remember(spec.overlayStyle, spec.useSecondaryAccent, isDark) {
        resolveEditorialStagePalette(
            style = spec.overlayStyle,
            useSecondaryAccent = spec.useSecondaryAccent,
            isDark = isDark,
        )
    }
    val textMeasurer = rememberTextMeasurer()
    val animPhase = if (enableAmbientMotion && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "stage_ambient_motion")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "stage_phase",
        ).value
    } else {
        0f
    }

    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        stagePalette.stageBgStart,
                        stagePalette.stageBgEnd,
                    ),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawAdobeIlovePdfStage(
                style = spec.overlayStyle,
                palette = stagePalette,
                textMeasurer = textMeasurer,
                compact = false,
                animPhase = animPhase,
            )
        }

        if (showCornerIcon) {
            Surface(
                shape = StudioGrid.ShapeXs,
                color = stagePalette.chromeSurface,
                border = BorderStroke(1.dp, stagePalette.chromeBorder),
                shadowElevation = if (isDark) 0.dp else 1.5.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(StudioGrid.Space8)
                    .size(30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = stagePalette.onChromeTint,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        if (showTransformPill) {
            ToolBeforeAfterPill(
                text = spec.transformBadge(isHindi),
                useSecondaryAccent = spec.useSecondaryAccent,
                darkBackdrop = isDark,
                accentOverride = stagePalette.accent,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = StudioGrid.Space8, end = StudioGrid.Space8, bottom = StudioGrid.Space8),
            )
        }
    }
}

/**
 * Compact square Adobe/iLovePDF vector thumbnail for list rows and category cards so users recognize
 * each tool immediately from a razor-sharp mini-diagram + icon badge.
 */
@Composable
fun ToolVisualThumbnail(
    spec: ToolVisualSpec,
    icon: ImageVector,
    contentDescription: String,
    size: Dp = 60.dp,
    modifier: Modifier = Modifier,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val stagePalette = remember(spec.overlayStyle, spec.useSecondaryAccent, isDark) {
        resolveEditorialStagePalette(
            style = spec.overlayStyle,
            useSecondaryAccent = spec.useSecondaryAccent,
            isDark = isDark,
        )
    }
    val textMeasurer = rememberTextMeasurer()

    Surface(
        modifier = modifier.size(size),
        shape = StudioGrid.ShapeMd,
        color = stagePalette.stageBgStart,
        border = BorderStroke(1.dp, stagePalette.chromeBorder),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(stagePalette.stageBgStart, stagePalette.stageBgEnd),
                    ),
                ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawAdobeIlovePdfStage(
                    style = spec.overlayStyle,
                    palette = stagePalette,
                    textMeasurer = textMeasurer,
                    compact = true,
                )
            }
            Surface(
                shape = CircleShape,
                color = stagePalette.chromeSurface,
                border = BorderStroke(1.dp, stagePalette.chromeBorder),
                shadowElevation = if (isDark) 0.dp else 1.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .size(24.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = stagePalette.onChromeTint,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

/**
 * Featured large visual showcase card on the Home screen so users can spot popular actions
 * directly from bespoke tool reference diagrams + Before -> After previews and start in 1 tap.
 */
@Composable
fun VisualSpotlightCard(
    tool: ToolDefinition,
    isFavorite: Boolean,
    isHindi: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = remember(tool.id) { ToolVisualCatalog.specForTool(tool) }
    val isDark = StudioGlass.isDarkThemeSurface()
    val stagePalette = remember(spec.overlayStyle, spec.useSecondaryAccent, isDark) {
        resolveEditorialStagePalette(
            style = spec.overlayStyle,
            useSecondaryAccent = spec.useSecondaryAccent,
            isDark = isDark,
        )
    }
    val accent = stagePalette.accent

    Surface(
        modifier = modifier
            .width(246.dp)
            .fasynqBouncyLaunch(targetScale = 0.95f)
            .clip(StudioGrid.ShapeBentoHero)
            .clickable(onClick = onClick)
            .testTag("visual_spotlight_${tool.id}"),
        shape = StudioGrid.ShapeBentoHero,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isFavorite) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = if (isDark) 3.dp else 1.5.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp),
            ) {
                ToolVisualPreviewStage(
                    spec = spec,
                    icon = ToolIcons.forTool(tool),
                    contentDescription = tool.name,
                    isHindi = isHindi,
                    showTransformPill = true,
                    showCornerIcon = true,
                    modifier = Modifier.fillMaxSize(),
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .testTag("spotlight_fav_${tool.id}"),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = stagePalette.chromeSurface,
                        border = BorderStroke(1.dp, stagePalette.chromeBorder),
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = if (isFavorite) "Saved" else "Save tool",
                                tint = if (isFavorite) accent else stagePalette.onChromeTint,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space12),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tool.shortName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.14f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = if (isHindi) "शुरू" else "Try",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
                Text(
                    text = if (isHindi) spec.quickHintHi else spec.quickHintEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Visual guide & live 3-step tracker displayed at the top of ToolExecutionScreen so every user
 * immediately understands what the tool produces visually and which step they are on.
 */
@Composable
fun ToolVisualGuideBanner(
    tool: ToolDefinition,
    hasInputSelected: Boolean,
    hasResultReady: Boolean,
    isHindi: Boolean,
    modifier: Modifier = Modifier,
) {
    val spec = remember(tool.id) { ToolVisualCatalog.specForTool(tool) }
    val isImageTool = tool.workspace == ToolWorkspace.IMAGE
    val accent = if (isImageTool) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tool_visual_guide_banner"),
        shape = StudioGrid.ShapeLg,
        highlighted = true,
        useSecondaryAccent = isImageTool,
        contentPadding = PaddingValues(StudioGrid.Space12),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(104.dp)
                    .height(82.dp)
                    .clip(StudioGrid.ShapeMd),
            ) {
                ToolVisualPreviewStage(
                    spec = spec,
                    icon = ToolIcons.forTool(tool),
                    contentDescription = "${tool.name} visual guide",
                    isHindi = isHindi,
                    showTransformPill = false,
                    showCornerIcon = true,
                    enableAmbientMotion = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space6),
                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space6),
                ) {
                    ToolBeforeAfterPill(
                        text = spec.transformBadge(isHindi),
                        useSecondaryAccent = isImageTool,
                    )
                    ToolPrivacyChip(privacy = tool.privacy, isHindi = isHindi)
                }
                Text(
                    text = if (isHindi) spec.quickHintHi else spec.quickHintEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Visual 3-Step Flow Strip: 1. Pick -> 2. Options -> 3. Export
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VisualStepChip(
                stepNumber = "1",
                label = if (isHindi) "चुनें" else "Pick File",
                completed = hasInputSelected,
                active = !hasInputSelected,
                accent = accent,
                modifier = Modifier.weight(1f),
            )
            VisualStepChip(
                stepNumber = "2",
                label = if (isHindi) "सेटिंग" else "Options",
                completed = hasResultReady,
                active = hasInputSelected && !hasResultReady,
                accent = accent,
                modifier = Modifier.weight(1f),
            )
            VisualStepChip(
                stepNumber = "3",
                label = if (isHindi) "सेव" else "Export",
                completed = hasResultReady,
                active = hasResultReady,
                accent = accent,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun VisualStepChip(
    stepNumber: String,
    label: String,
    completed: Boolean,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val containerColor = when {
        completed -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
        active -> accent.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val contentColor = when {
        completed -> MaterialTheme.colorScheme.tertiary
        active -> accent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        shape = StudioGrid.ShapeSm,
        color = containerColor,
        border = BorderStroke(
            width = StudioGrid.HairlineBorder,
            color = if (active || completed) contentColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = StudioGrid.Space8, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (completed) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp),
                )
            } else {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active || completed) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
