package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhotoFilter
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ToolDefinition
import com.example.data.registry.ToolCatalog
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

/**
 * 6 Curated Feature Suites synthesizing the best 32 capabilities from the top 30+
 * PDF, Scanner, Background Cutout, Exam Photo, and AI Document apps.
 */
enum class BenchmarkSuiteCategory(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val badgeText: String,
    val icon: ImageVector,
    val accentColor: Color,
) {
    ALL("all_featured", "All Featured", "सभी फ़ीचर्ड", "PRO", Icons.Rounded.AutoAwesome, Color(0xFF14B8A6)),
    EXAM_ID("exam_id", "Exam & ID Forms", "एग्ज़ाम और ID फ़ॉर्म", "GOVT KB", Icons.Rounded.Badge, Color(0xFF22D3EE)),
    CUTOUT_STUDIO("cutout", "BG Cutout & Studio", "BG रिमूवर स्टूडियो", "HD PNG", Icons.Rounded.AutoFixHigh, Color(0xFF3B82F6)),
    SCAN_OCR("scan_ocr", "CamScan & OCR", "स्कैनर और OCR", "OFFLINE", Icons.Rounded.DocumentScanner, Color(0xFF14B8A6)),
    PDF_ENGINE("pdf_engine", "Merge, Slim & Convert", "PDF मर्ज और कंप्रेस", "LOSSLESS", Icons.Rounded.PictureAsPdf, Color(0xFF0EA5E9)),
    VAULT_AI("vault_ai", "Sign, Lock & AI Study", "लॉक, साइन और AI", "AES + AI", Icons.Rounded.Security, Color(0xFF6366F1)),
}

@Immutable
data class StudioSmartPipeline(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val subtitleEn: String,
    val subtitleHi: String,
    val badge: String,
    val stepsEn: List<String>,
    val stepsHi: List<String>,
    val primaryToolId: String,
    val accentColor: Color,
    val secondaryColor: Color,
    val icon: ImageVector,
)

@Immutable
data class BenchmarkFeaturePreset(
    val id: String,
    val numberTag: Int,
    val titleEn: String,
    val titleHi: String,
    val specBadgeEn: String,
    val specBadgeHi: String,
    val descriptionEn: String,
    val descriptionHi: String,
    val suite: BenchmarkSuiteCategory,
    val targetToolId: String,
    val icon: ImageVector,
    val accentColor: Color,
)

object StudioBenchmarkCatalog {

    /**
     * 6 Multi-Step Smart Workflows inspired by iLovePDF Workflows, CamScanner Batch Actions,
     * and PhotoRoom Studio Pipelines.
     */
    val smartPipelines: List<StudioSmartPipeline> = listOf(
        StudioSmartPipeline(
            id = "pipeline_exam_form",
            titleEn = "Exam Form 20–50 KB Pack",
            titleHi = "एग्ज़ाम फ़ॉर्म 20–50 KB पैक",
            subtitleEn = "Passport photo + signature exact KB & pixel resizer for UPSC/SSC/IBPS",
            subtitleHi = "UPSC/SSC फ़ॉर्म के लिए सटीक KB फ़ोटो और सिग्नेचर रिसाइज़र",
            badge = "UPSC · SSC · PAN",
            stepsEn = listOf("Crop 3.5×4.5cm", "Lock 20–50 KB", "Export JPG/PDF"),
            stepsHi = listOf("3.5×4.5cm क्रॉप", "20–50 KB लॉक", "JPG/PDF सेव"),
            primaryToolId = "exam_photo_resizer",
            accentColor = Color(0xFFF59E0B),
            secondaryColor = Color(0xFFEF4444),
            icon = Icons.Rounded.Badge,
        ),
        StudioSmartPipeline(
            id = "pipeline_ecom_cutout",
            titleEn = "E-Com Product & BG Studio",
            titleHi = "प्रोडक्ट और BG कटआउट स्टूडियो",
            subtitleEn = "1-tap background removal, feather edge brush & studio backdrop export",
            subtitleHi = "1-टैप बैकग्राउंड हटाएं, स्मूद एज ब्रश और HD PNG सेव करें",
            badge = "PHOTOROOM STYLE",
            stepsEn = listOf("Auto BG Cutout", "Feather & Backdrop", "HD Alpha PNG"),
            stepsHi = listOf("ऑटो BG कटआउट", "स्मूद एज/बैकड्रॉप", "HD पारदर्शी PNG"),
            primaryToolId = "pg_remover",
            accentColor = Color(0xFF14B8A6),
            secondaryColor = Color(0xFF3B82F6),
            icon = Icons.Rounded.Storefront,
        ),
        StudioSmartPipeline(
            id = "pipeline_whatsapp_slim_pdf",
            titleEn = "WhatsApp & Email Slim PDF",
            titleHi = "WhatsApp और ईमेल स्लिम PDF",
            subtitleEn = "Merge multiple documents & shrink PDF size by up to 80% for fast sharing",
            subtitleHi = "कई फ़ाइलें जोड़ें और बिना क्वालिटी खोए 80% तक साइज़ घटाएं",
            badge = "UNDER 200 KB",
            stepsEn = listOf("Combine Pages", "Smart 80% Shrink", "1-Tap Share"),
            stepsHi = listOf("पेज मर्ज करें", "80% साइज़ घटाएं", "तुरंत शेयर करें"),
            primaryToolId = "compress_pdf",
            accentColor = Color(0xFF10B981),
            secondaryColor = Color(0xFF06B6D4),
            icon = Icons.Rounded.Compress,
        ),
        StudioSmartPipeline(
            id = "pipeline_camscan_ocr",
            titleEn = "CamScan → Offline OCR → PDF",
            titleHi = "कैमरा स्कैन → ऑफ़लाइन OCR → PDF",
            subtitleEn = "Capture paper notes, enhance contrast & extract copyable text offline",
            subtitleHi = "दस्तावेज़ स्कैन करें, साफ़ करें और बिना इंटरनेट टेक्स्ट कॉपी करें",
            badge = "100% OFFLINE OCR",
            stepsEn = listOf("Auto-Crop Scan", "Extract Text", "Searchable PDF"),
            stepsHi = listOf("ऑटो-क्रॉप स्कैन", "टेक्स्ट निकालें", "सर्चेबल PDF"),
            primaryToolId = "scan_to_pdf",
            accentColor = Color(0xFF0D9488),
            secondaryColor = Color(0xFF22D3EE),
            icon = Icons.Rounded.DocumentScanner,
        ),
        StudioSmartPipeline(
            id = "pipeline_in_image_text",
            titleEn = "In-Photo Word & Text Replacer",
            titleHi = "फ़ोटो के अंदर लिखा टेक्स्ट बदलें",
            subtitleEn = "Detect words inside any image, erase background cleanly & type new text",
            subtitleHi = "फ़ोटो के पुराने शब्दों को मिटाकर उसी रंग और जगह पर नया टेक्स्ट लिखें",
            badge = "SMART INPAINT",
            stepsEn = listOf("Detect Words", "Inpaint Erase", "Match Ink & Nudge"),
            stepsHi = listOf("शब्द पहचानें", "बैकग्राउंड क्लीन", "नया टेक्स्ट लिखें"),
            primaryToolId = "in_image_text_editor",
            accentColor = Color(0xFF3B82F6),
            secondaryColor = Color(0xFF06B6D4),
            icon = Icons.Rounded.TextFields,
        ),
        StudioSmartPipeline(
            id = "pipeline_contract_vault",
            titleEn = "Contract Stamp, Clean & Lock",
            titleHi = "डॉक्यूमेंट वॉटरमार्क और पासवर्ड लॉक",
            subtitleEn = "Apply brand watermark, strip hidden EXIF metadata & lock with password",
            subtitleHi = "वॉटरमार्क लगाएं, हिडन मेटाडेटा हटाएं और पासवर्ड से सुरक्षित करें",
            badge = "ZERO-TRUST VAULT",
            stepsEn = listOf("Brand Watermark", "Strip Metadata", "Password Lock"),
            stepsHi = listOf("वॉटरमार्क स्टाम्प", "मेटाडेटा क्लीन", "पासवर्ड लॉक"),
            primaryToolId = "password_protect_pdf",
            accentColor = Color(0xFF6366F1),
            secondaryColor = Color(0xFFA855F7),
            icon = Icons.Rounded.Lock,
        ),
    )

    /**
     * 32 Flagship Capabilities benchmarked from the top 30 PDF/Image/Scanner apps on Google Play,
     * mapped directly to working on-device tools in Fasynq Studio.
     */
    val all32BenchmarkFeatures: List<BenchmarkFeaturePreset> = listOf(
        // --- SUITE 1: EXAM & ID FORMS (1..6) ---
        BenchmarkFeaturePreset(
            id = "bf_01_upsc_photo",
            numberTag = 1,
            titleEn = "UPSC / SSC Passport Photo (20–50 KB)",
            titleHi = "UPSC / SSC पासपोर्ट फ़ोटो (20–50 KB)",
            specBadgeEn = "3.5×4.5 cm → 20-50 KB",
            specBadgeHi = "3.5×4.5 सेमी → 20-50 KB",
            descriptionEn = "Auto-fits exact government portal pixel dimensions & strict KB target.",
            descriptionHi = "सरकारी परीक्षा फ़ॉर्म के लिए सटीक साइज़ और KB बजट लॉक।",
            suite = BenchmarkSuiteCategory.EXAM_ID,
            targetToolId = "exam_photo_resizer",
            icon = Icons.Rounded.Badge,
            accentColor = Color(0xFFF59E0B),
        ),
        BenchmarkFeaturePreset(
            id = "bf_02_exam_signature",
            numberTag = 2,
            titleEn = "Exam Signature Optimizer (10–20 KB)",
            titleHi = "एग्ज़ाम सिग्नेचर रिसाइज़र (10–20 KB)",
            specBadgeEn = "140×60 px → 10-20 KB",
            specBadgeHi = "140×60 px → 10-20 KB",
            descriptionEn = "Sharpens dark pen ink on white paper and locks file size between 10–20 KB.",
            descriptionHi = "हस्ताक्षर को साफ़ करें और 10–20 KB के अंदर कंप्रेस करें।",
            suite = BenchmarkSuiteCategory.EXAM_ID,
            targetToolId = "exam_photo_resizer",
            icon = Icons.Rounded.Draw,
            accentColor = Color(0xFFD97706),
        ),
        BenchmarkFeaturePreset(
            id = "bf_03_date_name_slate",
            numberTag = 3,
            titleEn = "Name & Date-of-Photo Slate Stamper",
            titleHi = "फ़ोटो पर नाम और तारीख़ (DOP) पट्टी",
            specBadgeEn = "Photo → Name + Date Bar",
            specBadgeHi = "फ़ोटो → नाम + तारीख़",
            descriptionEn = "Adds mandatory Candidate Name & Date of Photograph slate on passport photos.",
            descriptionHi = "पासपोर्ट फ़ोटो के नीचे नाम और तारीख़ लिखने का टूल।",
            suite = BenchmarkSuiteCategory.EXAM_ID,
            targetToolId = "add_text_to_image",
            icon = Icons.Rounded.TextFields,
            accentColor = Color(0xFFEA580C),
        ),
        BenchmarkFeaturePreset(
            id = "bf_04_id_card_a4_combiner",
            numberTag = 4,
            titleEn = "Aadhaar / ID Front + Back Page Grid",
            titleHi = "ID कार्ड फ्रंट + बैक 1-पेज प्रिंट",
            specBadgeEn = "2 Sides → 1 Print Sheet",
            specBadgeHi = "2 साइड → 1 शीट",
            descriptionEn = "Combines front and back of ID cards onto a single aligned sheet for printing.",
            descriptionHi = "आधार/पैन कार्ड के दोनों साइड को एक ही पेज पर सेट करें।",
            suite = BenchmarkSuiteCategory.EXAM_ID,
            targetToolId = "image_collage_maker",
            icon = Icons.Rounded.GridOn,
            accentColor = Color(0xFF0284C7),
        ),
        BenchmarkFeaturePreset(
            id = "bf_05_pan_nsdl_dpi",
            numberTag = 5,
            titleEn = "PAN / NSDL 200 DPI Exact Resizer",
            titleHi = "PAN / NSDL 200 DPI फ़ोटो रिसाइज़र",
            specBadgeEn = "213×213 px → <30 KB",
            specBadgeHi = "213×213 px → <30 KB",
            descriptionEn = "Resizes photo & signature to NSDL/UTIITSL PAN specifications under 30 KB.",
            descriptionHi = "NSDL और पैन कार्ड पोर्टल के लिए सटीक पिक्सेल और KB सेटिंग।",
            suite = BenchmarkSuiteCategory.EXAM_ID,
            targetToolId = "exam_photo_resizer",
            icon = Icons.Rounded.PhotoSizeSelectLarge,
            accentColor = Color(0xFF0284C7),
        ),
        BenchmarkFeaturePreset(
            id = "bf_06_doc_kb_budget_pdf",
            numberTag = 6,
            titleEn = "Portal PDF Under 100 KB / 200 KB",
            titleHi = "सरकारी पोर्टल PDF (100 KB से कम)",
            specBadgeEn = "Multi-MB → <100 KB PDF",
            specBadgeHi = "बड़ी PDF → <100 KB",
            descriptionEn = "Compresses certificates & marksheets to strict portal upload limits.",
            descriptionHi = "मार्कशीट और सर्टिफिकेट PDF को 100 KB/200 KB के अंदर लाएं।",
            suite = BenchmarkSuiteCategory.EXAM_ID,
            targetToolId = "compress_pdf",
            icon = Icons.Rounded.Compress,
            accentColor = Color(0xFF10B981),
        ),

        // --- SUITE 2: BG CUTOUT & PHOTO STUDIO (7..13) ---
        BenchmarkFeaturePreset(
            id = "bf_07_pg_remover_pro",
            numberTag = 7,
            titleEn = "BG Remover 1-Tap Cutout Studio",
            titleHi = "BG रिमूवर 1-टैप बैकग्राउंड कटआउट",
            specBadgeEn = "Photo BG → Alpha PNG",
            specBadgeHi = "बैकग्राउंड → साफ़ PNG",
            descriptionEn = "Instant on-device background removal with manual Erase/Restore & edge feather.",
            descriptionHi = "1-टैप में बैकग्राउंड हटाएं, ब्रश से सुधारें और HD PNG सेव करें।",
            suite = BenchmarkSuiteCategory.CUTOUT_STUDIO,
            targetToolId = "pg_remover",
            icon = Icons.Rounded.AutoFixHigh,
            accentColor = Color(0xFF14B8A6),
        ),
        BenchmarkFeaturePreset(
            id = "bf_08_passport_backdrop",
            numberTag = 8,
            titleEn = "Studio White & Blue Passport Backdrop",
            titleHi = "स्टूडियो व्हाइट और ब्लू बैकग्राउंड",
            specBadgeEn = "Any BG → Studio Color",
            specBadgeHi = "कोई भी BG → स्टूडियो रंग",
            descriptionEn = "Replaces messy backgrounds with crisp white, royal blue, or studio gradients.",
            descriptionHi = "फ़ोटो के पीछे साफ़ सफ़ेद या नीला स्टूडियो बैकग्राउंड लगाएं।",
            suite = BenchmarkSuiteCategory.CUTOUT_STUDIO,
            targetToolId = "pg_remover",
            icon = Icons.Rounded.Storefront,
            accentColor = Color(0xFF3B82F6),
        ),
        BenchmarkFeaturePreset(
            id = "bf_09_in_image_text_replace",
            numberTag = 9,
            titleEn = "In-Image Word & Text Replacer",
            titleHi = "फ़ोटो के अंदर टेक्स्ट एडिट और रिप्लेस",
            specBadgeEn = "Old Word → New Ink",
            specBadgeHi = "पुराना शब्द → नया शब्द",
            descriptionEn = "Detects text inside photos, inpaints background & writes new matched text.",
            descriptionHi = "फ़ोटो में लिखे शब्दों को मिटाकर उसी जगह नया टेक्स्ट लिखें।",
            suite = BenchmarkSuiteCategory.CUTOUT_STUDIO,
            targetToolId = "in_image_text_editor",
            icon = Icons.Rounded.TextFields,
            accentColor = Color(0xFF06B6D4),
        ),
        BenchmarkFeaturePreset(
            id = "bf_10_batch_image_compress",
            numberTag = 10,
            titleEn = "Lossless Photo KB Shrinker",
            titleHi = "HD फ़ोटो साइज़ कंप्रेसर",
            specBadgeEn = "6 MB → 180 KB HD",
            specBadgeHi = "6 MB → 180 KB HD",
            descriptionEn = "Reduces photo size by up to 90% with live Before/After quality preview.",
            descriptionHi = "क्वालिटी कम किए बिना फ़ोटो का साइज़ 90% तक घटाएं।",
            suite = BenchmarkSuiteCategory.CUTOUT_STUDIO,
            targetToolId = "image_compressor",
            icon = Icons.Rounded.Compress,
            accentColor = Color(0xFF14B8A6),
        ),
        BenchmarkFeaturePreset(
            id = "bf_11_aspect_crop_presets",
            numberTag = 11,
            titleEn = "Social & Print Aspect Ratio Cropper",
            titleHi = "1:1, 4:3, 16:9 और पासपोर्ट क्रॉपर",
            specBadgeEn = "1:1 · 4:3 · 16:9 · 3:4",
            specBadgeHi = "1:1 · 4:3 · 16:9 · 3:4",
            descriptionEn = "Precision crop presets for Instagram, YouTube thumbnails, A4 & ID cards.",
            descriptionHi = "सोशल मीडिया, थंबनेल और प्रिंट के लिए सटीक क्रॉप।",
            suite = BenchmarkSuiteCategory.CUTOUT_STUDIO,
            targetToolId = "image_cropper",
            icon = Icons.Rounded.ContentCut,
            accentColor = Color(0xFFF97316),
        ),
        BenchmarkFeaturePreset(
            id = "bf_12_color_grade_studio",
            numberTag = 12,
            titleEn = "Pro Color, Brightness & Contrast Lab",
            titleHi = "फ़ोटो ब्राइटनेस, कंट्रास्ट और फ़िल्टर",
            specBadgeEn = "Raw → Studio Tuned",
            specBadgeHi = "साधारण → स्टूडियो ट्यून",
            descriptionEn = "Fine-tune exposure, contrast, saturation, 90° rotation & clean studio filters.",
            descriptionHi = "ब्राइटनेस, कंट्रास्ट, रोटेशन और स्टूडियो फ़िल्टर एडजस्ट करें।",
            suite = BenchmarkSuiteCategory.CUTOUT_STUDIO,
            targetToolId = "image_editor",
            icon = Icons.Rounded.PhotoFilter,
            accentColor = Color(0xFF8B5CF6),
        ),
        BenchmarkFeaturePreset(
            id = "bf_13_format_bridge_webp",
            numberTag = 13,
            titleEn = "PNG ↔ JPG ↔ WEBP Format Bridge",
            titleHi = "PNG ↔ JPG ↔ WEBP फ़ॉर्मेट कन्वर्टर",
            specBadgeEn = "HEIC/PNG → JPG/WEBP",
            specBadgeHi = "PNG/HEIC → JPG/WEBP",
            descriptionEn = "Instant offline conversion between PNG, JPG, and next-gen WEBP formats.",
            descriptionHi = "फ़ोटो को तुरंत PNG, JPG या WEBP फ़ॉर्मेट में बदलें।",
            suite = BenchmarkSuiteCategory.CUTOUT_STUDIO,
            targetToolId = "image_converter",
            icon = Icons.Rounded.SwapHoriz,
            accentColor = Color(0xFF2563EB),
        ),

        // --- SUITE 3: CAMSCANNER & OFFLINE OCR SUITE (14..19) ---
        BenchmarkFeaturePreset(
            id = "bf_14_cam_doc_scanner",
            numberTag = 14,
            titleEn = "HD Camera Document Scanner to PDF",
            titleHi = "HD कैमरा डॉक्यूमेंट स्कैनर (PDF)",
            specBadgeEn = "Camera → Crisp A4 PDF",
            specBadgeHi = "कैमरा → साफ़ A4 PDF",
            descriptionEn = "Capture bills, notes, and certificates directly into multi-page A4 PDFs.",
            descriptionHi = "मोबाइल कैमरे से नोट्स, बिल और दस्तावेज़ सीधे PDF में स्कैन करें।",
            suite = BenchmarkSuiteCategory.SCAN_OCR,
            targetToolId = "scan_to_pdf",
            icon = Icons.Rounded.DocumentScanner,
            accentColor = Color(0xFF0D9488),
        ),
        BenchmarkFeaturePreset(
            id = "bf_15_instant_copy_ocr",
            numberTag = 15,
            titleEn = "1-Tap Offline Text Extractor (OCR)",
            titleHi = "फ़ोटो से तुरंत टेक्स्ट कॉपी करें (OCR)",
            specBadgeEn = "Image → Copied Text",
            specBadgeHi = "फ़ोटो → कॉपी टेक्स्ट",
            descriptionEn = "Extracts printed text from any photo or screenshot 100% offline to clipboard.",
            descriptionHi = "बिना इंटरनेट किसी भी फ़ोटो या स्क्रीनशॉट से टेक्स्ट कॉपी करें।",
            suite = BenchmarkSuiteCategory.SCAN_OCR,
            targetToolId = "instant_copy_ocr",
            icon = Icons.Rounded.Description,
            accentColor = Color(0xFF10B981),
        ),
        BenchmarkFeaturePreset(
            id = "bf_16_searchable_pdf_ocr",
            numberTag = 16,
            titleEn = "Searchable OCR PDF Generator",
            titleHi = "सर्चेबल OCR PDF मेकर",
            specBadgeEn = "Scan → Searchable PDF",
            specBadgeHi = "स्कैन → सर्चेबल PDF",
            descriptionEn = "Converts scanned image pages into text-searchable PDF documents.",
            descriptionHi = "स्कैन की गई फ़ोटो को टेक्स्ट-सर्चेबल PDF में बदलें।",
            suite = BenchmarkSuiteCategory.SCAN_OCR,
            targetToolId = "searchable_pdf",
            icon = Icons.Rounded.DocumentScanner,
            accentColor = Color(0xFF0891B2),
        ),
        BenchmarkFeaturePreset(
            id = "bf_17_bw_high_contrast_doc",
            numberTag = 17,
            titleEn = "B/W Ink & Grayscale Print Enhancer",
            titleHi = "ब्लैक एंड व्हाइट प्रिंट-रेडी PDF",
            specBadgeEn = "Color Scan → B/W Ink",
            specBadgeHi = "रंगीन → साफ़ B/W प्रिंट",
            descriptionEn = "Removes paper shadows and converts colored scans to high-contrast B/W PDF.",
            descriptionHi = "कागज़ की परछाई हटाएं और प्रिंटिंग के लिए साफ़ B/W PDF बनाएं।",
            suite = BenchmarkSuiteCategory.SCAN_OCR,
            targetToolId = "grayscale_pdf",
            icon = Icons.Rounded.FilterBAndW,
            accentColor = Color(0xFF475569),
        ),
        BenchmarkFeaturePreset(
            id = "bf_18_qr_barcode_hub",
            numberTag = 18,
            titleEn = "QR & Code-128 Barcode Studio",
            titleHi = "QR और बारकोड स्कैनर + जनरेटर",
            specBadgeEn = "Scan + UPI/Wi-Fi QR",
            specBadgeHi = "स्कैन + UPI/Wi-Fi QR",
            descriptionEn = "Scan any QR/barcode or generate high-DPI QR & Code-128 labels offline.",
            descriptionHi = "QR/बारकोड स्कैन करें या UPI, Wi-Fi और लिंक का नया QR बनाएं।",
            suite = BenchmarkSuiteCategory.SCAN_OCR,
            targetToolId = "qr_barcode_studio",
            icon = Icons.Rounded.QrCodeScanner,
            accentColor = Color(0xFF06B6D4),
        ),
        BenchmarkFeaturePreset(
            id = "bf_19_quick_notes_a4_pdf",
            numberTag = 19,
            titleEn = "Quick Notes & Letterhead to A4 PDF",
            titleHi = "क्विक नोट्स से A4 PDF राइटर",
            specBadgeEn = "Typed Notes → A4 PDF",
            specBadgeHi = "नोट्स → A4 PDF",
            descriptionEn = "Type or paste structured notes, applications, or checklists and export A4 PDF.",
            descriptionHi = "नोट्स या एप्लीकेशन लिखें और तुरंत साफ़ A4 PDF में सेव करें।",
            suite = BenchmarkSuiteCategory.SCAN_OCR,
            targetToolId = "quick_notes_pdf",
            icon = Icons.Rounded.EditNote,
            accentColor = Color(0xFF059669),
        ),

        // --- SUITE 4: MERGE, SLIM & CONVERT PDF ENGINE (20..26) ---
        BenchmarkFeaturePreset(
            id = "bf_20_multi_pdf_merger",
            numberTag = 20,
            titleEn = "Multi-PDF Reorder & Merger",
            titleHi = "मल्टी-PDF मर्जर (जोड़ने का टूल)",
            specBadgeEn = "2+ PDFs → 1 Unified PDF",
            specBadgeHi = "2+ PDF → 1 PDF",
            descriptionEn = "Combine unlimited PDF files in your custom page order on-device.",
            descriptionHi = "कई PDF फ़ाइलों को अपने मनचाहे क्रम में जोड़कर एक PDF बनाएं।",
            suite = BenchmarkSuiteCategory.PDF_ENGINE,
            targetToolId = "merge_pdf",
            icon = Icons.Rounded.Layers,
            accentColor = Color(0xFFD93829),
        ),
        BenchmarkFeaturePreset(
            id = "bf_21_split_extract_range",
            numberTag = 21,
            titleEn = "Page Range Splitter & Extractor",
            titleHi = "PDF पेज स्प्लिटर और एक्सट्रैक्टर",
            specBadgeEn = "1 PDF → Custom Pages",
            specBadgeHi = "1 PDF → चुनिंदा पेज",
            descriptionEn = "Extract specific page ranges (e.g., 1-3, 7) or burst every page into individual PDFs.",
            descriptionHi = "बड़ी PDF में से सिर्फ़ ज़रूरी पेज अलग करके नई PDF बनाएं।",
            suite = BenchmarkSuiteCategory.PDF_ENGINE,
            targetToolId = "split_pdf",
            icon = Icons.Rounded.ContentCut,
            accentColor = Color(0xFF0EA5E9),
        ),
        BenchmarkFeaturePreset(
            id = "bf_22_hyper_pdf_compress",
            numberTag = 22,
            titleEn = "3-Tier Smart PDF Compressor",
            titleHi = "3-लेवल स्मार्ट PDF कंप्रेसर",
            specBadgeEn = "10 MB → 450 KB Crisp",
            specBadgeHi = "10 MB → 450 KB",
            descriptionEn = "Choose Extreme, Recommended, or High-Quality DPI compression with live savings.",
            descriptionHi = "अपनी ज़रूरत के हिसाब से PDF का साइज़ 85% तक कम करें।",
            suite = BenchmarkSuiteCategory.PDF_ENGINE,
            targetToolId = "compress_pdf",
            icon = Icons.Rounded.Compress,
            accentColor = Color(0xFF10B981),
        ),
        BenchmarkFeaturePreset(
            id = "bf_23_photos_to_a4_pdf",
            numberTag = 23,
            titleEn = "Gallery Photos to A4 PDF Album",
            titleHi = "गैलरी फ़ोटो से A4 PDF कन्वर्टर",
            specBadgeEn = "JPG/PNG → A4 PDF",
            specBadgeHi = "फ़ोटो → A4 PDF",
            descriptionEn = "Convert multiple gallery photos into a clean margin-aligned A4 PDF document.",
            descriptionHi = "कई फ़ोटो को एक साथ चुनकर A4 साइज़ की PDF फ़ाइल बनाएं।",
            suite = BenchmarkSuiteCategory.PDF_ENGINE,
            targetToolId = "jpg_to_pdf",
            icon = Icons.Rounded.PictureAsPdf,
            accentColor = Color(0xFFF59E0B),
        ),
        BenchmarkFeaturePreset(
            id = "bf_24_pdf_to_hd_images",
            numberTag = 24,
            titleEn = "PDF Pages to 300-DPI JPG / PNG",
            titleHi = "PDF पेज से HD JPG / PNG इमेज",
            specBadgeEn = "PDF Pages → HD Images",
            specBadgeHi = "PDF पेज → HD फ़ोटो",
            descriptionEn = "Render every page of a PDF into high-resolution JPG or PNG image slides.",
            descriptionHi = "PDF के हर पेज को साफ़ HD फ़ोटो (JPG/PNG) में एक्सपोर्ट करें।",
            suite = BenchmarkSuiteCategory.PDF_ENGINE,
            targetToolId = "pdf_to_jpg",
            icon = Icons.Rounded.SwapHoriz,
            accentColor = Color(0xFF2563EB),
        ),
        BenchmarkFeaturePreset(
            id = "bf_25_office_to_pdf",
            numberTag = 25,
            titleEn = "Word, Excel, CSV & Markdown to PDF",
            titleHi = "Word, Excel और टेक्स्ट से PDF",
            specBadgeEn = "DOCX/XLSX/MD → PDF",
            specBadgeHi = "Word/Excel → PDF",
            descriptionEn = "Convert office documents, tables, and markdown into paginated PDFs.",
            descriptionHi = "Word, Excel, CSV और टेक्स्ट फ़ाइलों को प्रिंट-रेडी PDF में बदलें।",
            suite = BenchmarkSuiteCategory.PDF_ENGINE,
            targetToolId = "word_to_pdf",
            icon = Icons.Rounded.Description,
            accentColor = Color(0xFF3B82F6),
        ),
        BenchmarkFeaturePreset(
            id = "bf_26_pdf_to_word_text",
            numberTag = 26,
            titleEn = "PDF to Editable Word / TXT / CSV",
            titleHi = "PDF से एडिटेबल Word और टेक्स्ट",
            specBadgeEn = "PDF → DOCX / TXT",
            specBadgeHi = "PDF → Word / TXT",
            descriptionEn = "Extract structured text and tables from PDFs into editable documents.",
            descriptionHi = "PDF के अंदर का सारा टेक्स्ट Word या TXT फ़ाइल में निकालें।",
            suite = BenchmarkSuiteCategory.PDF_ENGINE,
            targetToolId = "pdf_to_word",
            icon = Icons.Rounded.SwapHoriz,
            accentColor = Color(0xFF0284C7),
        ),

        // --- SUITE 5: SIGN, LOCK, EDIT & AI STUDY VAULT (27..32) ---
        BenchmarkFeaturePreset(
            id = "bf_27_watermark_9point",
            numberTag = 27,
            titleEn = "9-Point & Tiled Brand Watermark",
            titleHi = "9-पॉइंट और टाइल्ड PDF वॉटरमार्क",
            specBadgeEn = "PDF → Branded Stamp",
            specBadgeHi = "PDF → ब्रांड वॉटरमार्क",
            descriptionEn = "Add custom text or logo watermarks with live angle, opacity & tiled repeat.",
            descriptionHi = "PDF के हर पेज पर अपना नाम, लोगो या तिरछा वॉटरमार्क लगाएं।",
            suite = BenchmarkSuiteCategory.VAULT_AI,
            targetToolId = "add_watermark",
            icon = Icons.Rounded.WaterDrop,
            accentColor = Color(0xFF06B6D4),
        ),
        BenchmarkFeaturePreset(
            id = "bf_28_password_lock_unlock",
            numberTag = 28,
            titleEn = "Password Lock & Security Vault",
            titleHi = "PDF पासवर्ड लॉक और अनलॉक",
            specBadgeEn = "Open PDF → Locked PDF",
            specBadgeHi = "खुली PDF → पासवर्ड लॉक",
            descriptionEn = "Protect sensitive documents with password encryption or unlock authorized files.",
            descriptionHi = "अपनी निजी PDF फ़ाइलों पर मज़बूत पासवर्ड लॉक लगाएं।",
            suite = BenchmarkSuiteCategory.VAULT_AI,
            targetToolId = "password_protect_pdf",
            icon = Icons.Rounded.Lock,
            accentColor = Color(0xFF4F46E5),
        ),
        BenchmarkFeaturePreset(
            id = "bf_29_metadata_privacy_wipe",
            numberTag = 29,
            titleEn = "Sensitive Metadata & EXIF Sanitizer",
            titleHi = "हिडन मेटाडेटा और प्राइवेसी क्लीनर",
            specBadgeEn = "Hidden Tags → Sanitized",
            specBadgeHi = "हिडन डेटा → 100% साफ़",
            descriptionEn = "Inspect and strip hidden author, device, and creation metadata before sharing.",
            descriptionHi = "फ़ाइल शेयर करने से पहले उसमें छुपा हिडन मेटाडेटा हटाएं।",
            suite = BenchmarkSuiteCategory.VAULT_AI,
            targetToolId = "remove_sensitive_metadata",
            icon = Icons.Rounded.VerifiedUser,
            accentColor = Color(0xFF7C3AED),
        ),
        BenchmarkFeaturePreset(
            id = "bf_30_page_numbers_stamps",
            numberTag = 30,
            titleEn = "Page Numbering, Headers & Stamps",
            titleHi = "PDF पेज नंबर, हेडर और स्टाम्प",
            specBadgeEn = "Pages → Numbered + Signed",
            specBadgeHi = "पेज → नंबर + स्टाम्प",
            descriptionEn = "Insert automatic page numbering (Page X of Y), headers, and official stamps.",
            descriptionHi = "PDF के सभी पेजों पर ऑटोमैटिक पेज नंबर और हेडर-फ़ुटर लगाएं।",
            suite = BenchmarkSuiteCategory.VAULT_AI,
            targetToolId = "page_numbers",
            icon = Icons.Rounded.FormatListNumbered,
            accentColor = Color(0xFF0284C7),
        ),
        BenchmarkFeaturePreset(
            id = "bf_31_ai_study_reader_tts",
            numberTag = 31,
            titleEn = "AI Summarizer, Quiz & Voice Reader",
            titleHi = "AI PDF समराइज़र, क्विज़ और वॉइस रीडर",
            specBadgeEn = "Long PDF → Summary + TTS",
            specBadgeHi = "बड़ी PDF → सारांश + ऑडियो",
            descriptionEn = "Summarize chapters, generate study flashcards/quizzes, or listen with Read-Aloud TTS.",
            descriptionHi = "बड़ी PDF का सारांश, प्रश्नोत्तरी (Quiz) बनाएं या ऑडियो में सुनें।",
            suite = BenchmarkSuiteCategory.VAULT_AI,
            targetToolId = "ai_pdf_summarizer",
            icon = Icons.Rounded.Quiz,
            accentColor = Color(0xFF9333EA),
        ),
        BenchmarkFeaturePreset(
            id = "bf_32_dpi_print_calc",
            numberTag = 32,
            titleEn = "Print DPI-to-Pixel & KB Calculator",
            titleHi = "प्रिंट DPI-पिक्सेल और KB कैलकुलेटर",
            specBadgeEn = "cm/inch + DPI → Exact px",
            specBadgeHi = "सेमी + DPI → सटीक पिक्सेल",
            descriptionEn = "Built-in studio calculator with cm/inch to 300-DPI pixel & MB/KB unit converters.",
            descriptionHi = "प्रिंटिंग और फ़ॉर्म के लिए सेमी/इंच से पिक्सेल और MB/KB कैलकुलेटर।",
            suite = BenchmarkSuiteCategory.VAULT_AI,
            targetToolId = "quick_calculator",
            icon = Icons.Rounded.Calculate,
            accentColor = Color(0xFF059669),
        ),
    )

    fun featuresForSuite(suite: BenchmarkSuiteCategory): List<BenchmarkFeaturePreset> =
        if (suite == BenchmarkSuiteCategory.ALL) {
            all32BenchmarkFeatures
        } else {
            all32BenchmarkFeatures.filter { it.suite == suite }
        }
}

/**
 * Interactive 1-Tap Smart Studio Pipelines Carousel (inspired by iLovePDF Workflows & PhotoRoom Batch Flows).
 */
@Composable
fun StudioSmartPipelinesDeck(
    isHindi: Boolean,
    onLaunchPipeline: (ToolDefinition) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeaderRow(
                title = if (isHindi) "1-टैप स्मार्ट स्टूडियो वर्कफ़्लो" else "1-Tap Smart Studio Workflows",
                subtitle = if (isHindi) {
                    "टॉप 30 ऐप्स से प्रेरित रेडी-मेड प्रो पाइपलाइन"
                } else {
                    "Pre-tuned pro pipelines • Exam KB, E-Com Cutout, Slim PDF & OCR"
                },
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "6 FLOWS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("smart_pipelines_carousel"),
        ) {
            items(StudioBenchmarkCatalog.smartPipelines, key = { it.id }) { pipeline ->
                SmartPipelineCard(
                    pipeline = pipeline,
                    isHindi = isHindi,
                    onClick = {
                        val tool = ToolCatalog.getById(pipeline.primaryToolId)
                        if (tool != null) onLaunchPipeline(tool)
                    },
                )
            }
        }
    }
}

@Composable
private fun SmartPipelineCard(
    pipeline: StudioSmartPipeline,
    isHindi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    val steps = if (isHindi) pipeline.stepsHi else pipeline.stepsEn

    Surface(
        modifier = modifier
            .width(282.dp)
            .clip(StudioGrid.ShapeLg)
            .clickable(onClick = onClick)
            .testTag("smart_pipeline_card_${pipeline.id}"),
        shape = StudioGrid.ShapeLg,
        color = StudioGlass.glassContainerColor(),
        border = BorderStroke(
            width = 1.dp,
            color = pipeline.accentColor.copy(alpha = if (isDark) 0.55f else 0.38f),
        ),
        shadowElevation = if (isDark) 5.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            pipeline.accentColor.copy(alpha = if (isDark) 0.20f else 0.10f),
                            pipeline.secondaryColor.copy(alpha = if (isDark) 0.08f else 0.04f),
                            Color.Transparent,
                        ),
                    ),
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = pipeline.accentColor.copy(alpha = if (isDark) 0.26f else 0.15f),
                    border = BorderStroke(1.dp, pipeline.accentColor.copy(alpha = 0.55f)),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = pipeline.icon,
                            contentDescription = null,
                            tint = pipeline.accentColor,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = pipeline.accentColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                    border = BorderStroke(StudioGrid.HairlineBorder, pipeline.accentColor.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = pipeline.badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDark) Color.White else pipeline.accentColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (isHindi) pipeline.titleHi else pipeline.titleEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isHindi) pipeline.subtitleHi else pipeline.subtitleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 3-Step Visual Chain Bar
            Surface(
                shape = StudioGrid.ShapeSm,
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.55f else 0.75f),
                border = BorderStroke(StudioGrid.HairlineBorder, pipeline.accentColor.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    steps.forEachIndexed { idx, stepText ->
                        Text(
                            text = "${idx + 1}. $stepText",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (idx == steps.lastIndex) pipeline.accentColor else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (idx < steps.lastIndex) {
                            Text(
                                text = "→",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = pipeline.accentColor,
                                modifier = Modifier.padding(horizontal = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive 32-Feature Benchmark Matrix Component ("Top 30+ App Features Explorer").
 * Allows filtering across the 6 suites and launching any of the 32 benchmarked capabilities with 1 tap.
 */
@Composable
fun Benchmark32FeaturesExplorerSection(
    isHindi: Boolean,
    showAllByDefault: Boolean = false,
    onLaunchFeature: (ToolDefinition) -> Unit,
    onViewAllInToolsHub: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var selectedSuiteId by rememberSaveable { mutableStateOf(BenchmarkSuiteCategory.ALL.id) }
    var isExpandedAll by rememberSaveable { mutableStateOf(showAllByDefault) }

    val activeSuite = remember(selectedSuiteId) {
        BenchmarkSuiteCategory.entries.firstOrNull { it.id == selectedSuiteId } ?: BenchmarkSuiteCategory.ALL
    }
    val suiteFeatures = remember(activeSuite) {
        StudioBenchmarkCatalog.featuresForSuite(activeSuite)
    }
    val displayedFeatures = remember(suiteFeatures, isExpandedAll, activeSuite) {
        if (isExpandedAll || activeSuite != BenchmarkSuiteCategory.ALL) {
            suiteFeatures
        } else {
            suiteFeatures.take(8)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("benchmark_32_features_section"),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
    ) {
        SectionHeaderRow(
            title = if (isHindi) "फ्लैगशिप प्रो फ़ीचर्स सूट" else "Flagship Capabilities Suite",
            subtitle = if (isHindi) {
                "Exam KB, PG कटआउट, ऑफ़लाइन OCR, PDF मर्ज, वॉटरमार्क और AI टूल्स"
            } else {
                "PDF, Scanner, BG Cutout & Exam Form capabilities in one unified studio"
            },
            actionLabel = if (!isExpandedAll && activeSuite == BenchmarkSuiteCategory.ALL) {
                if (isHindi) "सभी देखें" else "Show All"
            } else if (onViewAllInToolsHub != null) {
                if (isHindi) "टूल्स हब" else "Tools Hub"
            } else {
                null
            },
            onAction = {
                if (!isExpandedAll && activeSuite == BenchmarkSuiteCategory.ALL) {
                    isExpandedAll = true
                } else {
                    onViewAllInToolsHub?.invoke()
                }
            },
        )

        // Suite Category Filter Strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("benchmark_32_filter_strip"),
        ) {
            items(BenchmarkSuiteCategory.entries, key = { it.id }) { suite ->
                val isSelected = suite == activeSuite
                val isDark = StudioGlass.isDarkThemeSurface()
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 42.dp)
                        .clip(CircleShape)
                        .clickable { selectedSuiteId = suite.id }
                        .testTag("benchmark_suite_chip_${suite.id}"),
                    shape = CircleShape,
                    color = if (isSelected) {
                        suite.accentColor.copy(alpha = if (isDark) 0.24f else 0.15f)
                    } else {
                        StudioGlass.glassContainerColor()
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.4.dp else StudioGrid.HairlineBorder,
                        color = if (isSelected) suite.accentColor else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = suite.icon,
                            contentDescription = null,
                            tint = if (isSelected && isDark) Color.White else suite.accentColor,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (isHindi) suite.titleHi else suite.titleEn,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isSelected) {
                                if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Surface(
                            shape = CircleShape,
                            color = suite.accentColor.copy(alpha = 0.20f),
                        ) {
                            Text(
                                text = suite.badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color.White else suite.accentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }
        }

        // 2-Column Responsive Bento Matrix of Benchmark Features
        Column(verticalArrangement = Arrangement.spacedBy(StudioGrid.Space10)) {
            displayedFeatures.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space10),
                ) {
                    pair.forEach { feature ->
                        BenchmarkFeatureBentoCard(
                            feature = feature,
                            isHindi = isHindi,
                            onClick = {
                                val targetTool = ToolCatalog.getById(feature.targetToolId)
                                if (targetTool != null) onLaunchFeature(targetTool)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (activeSuite == BenchmarkSuiteCategory.ALL && suiteFeatures.size > 8) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(StudioGrid.ShapeMd)
                    .clickable { isExpandedAll = !isExpandedAll }
                    .testTag("toggle_all_32_features_btn"),
                shape = StudioGrid.ShapeMd,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isExpandedAll) {
                            if (isHindi) "कम फ़ीचर्स दिखाएं" else "Show Compact Highlights"
                        } else {
                            if (isHindi) "सभी प्रो फ़ीचर्स देखें →" else "Explore All Pro Capabilities →"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun BenchmarkFeatureBentoCard(
    feature: BenchmarkFeaturePreset,
    isHindi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = StudioGlass.isDarkThemeSurface()
    Surface(
        modifier = modifier
            .clip(StudioGrid.ShapeMd)
            .clickable(onClick = onClick)
            .testTag("benchmark_feature_card_${feature.id}"),
        shape = StudioGrid.ShapeMd,
        color = StudioGlass.glassContainerColor(),
        border = BorderStroke(
            width = StudioGrid.HairlineBorder,
            color = feature.accentColor.copy(alpha = if (isDark) 0.42f else 0.30f),
        ),
        shadowElevation = if (isDark) 3.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            feature.accentColor.copy(alpha = if (isDark) 0.15f else 0.08f),
                            Color.Transparent,
                        ),
                    ),
                )
                .padding(11.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = feature.accentColor.copy(alpha = if (isDark) 0.24f else 0.14f),
                        border = BorderStroke(StudioGrid.HairlineBorder, feature.accentColor.copy(alpha = 0.55f)),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = feature.icon,
                                contentDescription = null,
                                tint = feature.accentColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = feature.accentColor.copy(alpha = if (isDark) 0.22f else 0.12f),
                    ) {
                        Text(
                            text = "#${feature.numberTag.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) Color.White else feature.accentColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }

                Text(
                    text = if (isHindi) feature.titleHi else feature.titleEn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = if (isHindi) feature.descriptionHi else feature.descriptionEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = feature.accentColor.copy(alpha = if (isDark) 0.18f else 0.10f),
                    border = BorderStroke(StudioGrid.HairlineBorder, feature.accentColor.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Text(
                        text = if (isHindi) feature.specBadgeHi else feature.specBadgeEn,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color.White else feature.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = feature.accentColor,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
