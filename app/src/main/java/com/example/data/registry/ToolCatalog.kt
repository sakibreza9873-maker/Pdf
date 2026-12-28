package com.example.data.registry

import com.example.data.model.ImageCategory
import com.example.data.model.PdfCategory
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolExecutionKind
import com.example.data.model.ToolWorkspace

object ImageToolRegistry {

    val allImageTools: List<ToolDefinition> = listOf(
        ToolDefinition(
            id = "pg_remover",
            name = "BG Remover",
            shortName = "BG Remover",
            description = "Precision one-click background removal with manual Erase/Restore brush, feather smoothing, studio templates & HD PNG export.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.PG_REMOVER,
            subGroup = "Featured Studio",
            supportedFormats = listOf("JPG", "PNG", "WEBP", "HEIC"),
            keywords = listOf("bg", "bg remover", "pg", "pg remover", "background remover", "cutout", "transparent", "png", "erase", "remove background"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.PG_REMOVER_STUDIO,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "workflow_studio",
            name = "Custom Multi-Step Workflows",
            shortName = "Workflows",
            description = "Build and pin reusable 1-tap tool chains like BG Remover → Exam Resize → Compress ≤ 50 KB or Images → PDF → Watermark.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Featured Studio",
            supportedFormats = listOf("JPG", "PNG", "PDF"),
            keywords = listOf("workflow", "tool chain", "automation", "pipeline", "batch", "shortcut", "preset"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
            allowsMultiFile = true,
        ),
        ToolDefinition(
            id = "passport_sheet_maker",
            name = "Passport & ID Sheet Maker",
            shortName = "Passport Sheet",
            description = "Turn any photo or BG Remover cutout into a 300 DPI print-ready A4 or 4×6 passport sheet with cut lines.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.PG_REMOVER,
            subGroup = "Exam & Form",
            supportedFormats = listOf("PNG", "JPG", "PDF"),
            keywords = listOf("passport", "id sheet", "4x6", "a4", "print", "copies", "visa", "exam photo", "cutout"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "doc_scanner_pro",
            name = "Document Scanner Pro",
            shortName = "Doc Scanner",
            description = "Multi-page camera & gallery scanner with auto-crop, perspective fix, Magic Scan glare removal, and searchable OCR PDF.",
            workspace = ToolWorkspace.PDF,
            pdfCategory = PdfCategory.SCANNER_OCR,
            subGroup = "Scanner & OCR",
            supportedFormats = listOf("CAM", "JPG", "PNG", "PDF"),
            keywords = listOf("scan", "scanner", "document scanner", "auto crop", "perspective", "magic scan", "ocr", "camera"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.PDF_SCANNER_OCR,
            isPopular = true,
            isNew = true,
            allowsMultiFile = true,
        ),
        ToolDefinition(
            id = "ai_doc_assistant",
            name = "AI Document Assistant",
            shortName = "AI Assistant",
            description = "Summarize PDFs & scanned notes into bullets, translate between Hindi, English & regional languages, and ask Q&A.",
            workspace = ToolWorkspace.PDF,
            pdfCategory = PdfCategory.AI_PDF,
            subGroup = "AI PDF Tools",
            supportedFormats = listOf("PDF", "IMG", "TXT"),
            keywords = listOf("ai", "assistant", "summarize", "summary", "translate", "hindi", "qa", "chat", "pdf ai", "gemini"),
            privacy = ProcessingPrivacy.ONLINE_AI,
            executionKind = ToolExecutionKind.AI_PDF_TOOL,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "batch_file_processor",
            name = "Batch File Processor",
            shortName = "Batch Queue",
            description = "Select multiple photos or PDFs to compress, watermark, convert format, or strip EXIF metadata in one fast queue.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Smart Utilities",
            supportedFormats = listOf("JPG", "PNG", "WEBP", "PDF"),
            keywords = listOf("batch", "bulk", "queue", "multiple", "exif", "watermark", "compress", "convert"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
            allowsMultiFile = true,
        ),
        ToolDefinition(
            id = "image_compressor",
            name = "Image Compressor",
            description = "Compress photos and graphics locally with live quality control and Before/After size savings.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_COMPRESSION,
            subGroup = "Compression",
            supportedFormats = listOf("JPG", "PNG", "WEBP"),
            keywords = listOf("compress", "shrink", "reduce", "size", "kb", "mb", "image compressor"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
        ),
        ToolDefinition(
            id = "image_converter",
            name = "Image Converter",
            description = "Convert images cleanly between PNG, JPG, and WEBP formats on-device.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_CONVERSION,
            subGroup = "Conversion",
            supportedFormats = listOf("PNG", "JPG", "WEBP", "BMP"),
            keywords = listOf("convert", "format", "png to jpg", "jpg to png", "webp", "image converter"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
        ),
        ToolDefinition(
            id = "image_format_converter",
            name = "Image Format Converter",
            description = "Batch-ready format conversion preserving transparency or optimizing for web.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_CONVERSION,
            subGroup = "Conversion",
            supportedFormats = listOf("PNG", "JPG", "WEBP"),
            keywords = listOf("format converter", "export", "png", "jpg", "webp"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
        ),
        ToolDefinition(
            id = "image_resizer",
            name = "Image Resizer",
            description = "Resize images to exact pixel dimensions or percentage scale while preserving aspect ratio.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Editing",
            supportedFormats = listOf("JPG", "PNG", "WEBP"),
            keywords = listOf("resize", "dimensions", "width", "height", "scale", "pixel"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
        ),
        ToolDefinition(
            id = "image_cropper",
            name = "Image Cropper",
            description = "Crop images cleanly using 1:1, 4:3, 16:9, 3:4, or 9:16 studio aspect presets.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Editing",
            supportedFormats = listOf("JPG", "PNG", "WEBP"),
            keywords = listOf("crop", "trim", "aspect ratio", "square", "portrait"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
        ),
        ToolDefinition(
            id = "image_editor",
            name = "Image Editor",
            description = "Tune brightness, contrast, saturation, rotate 90°, flip, and apply studio filters locally.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Editing",
            supportedFormats = listOf("JPG", "PNG", "WEBP"),
            keywords = listOf("edit", "filter", "brightness", "contrast", "rotate", "flip", "enhance"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_collage_maker",
            name = "Image Collage Maker",
            description = "Combine 2 to 4 photos into a crisp grid collage with customizable spacing and dark/light borders.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Editing",
            supportedFormats = listOf("JPG", "PNG", "WEBP"),
            keywords = listOf("collage", "grid", "combine photos", "layout"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            allowsMultiFile = true,
        ),
        ToolDefinition(
            id = "add_text_to_image",
            name = "Add Text to Image",
            description = "Place bold typography captions, labels, or titles onto photos with clean styling.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Editing",
            supportedFormats = listOf("JPG", "PNG", "WEBP"),
            keywords = listOf("text", "caption", "typography", "label", "meme"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
        ),
        ToolDefinition(
            id = "image_watermark",
            name = "Image Watermark",
            description = "Protect your photography with subtle diagonal or corner brand watermarks.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Utilities",
            supportedFormats = listOf("JPG", "PNG", "WEBP"),
            keywords = listOf("watermark", "copyright", "brand", "stamp", "protect"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
        ),
        ToolDefinition(
            id = "image_metadata_viewer",
            name = "Image Metadata Viewer",
            description = "Inspect resolution, file size, MIME type, color config, and EXIF properties locally.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Utilities",
            supportedFormats = listOf("JPG", "PNG", "WEBP", "HEIC"),
            keywords = listOf("metadata", "exif", "info", "details", "resolution", "inspect"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
        ),
        ToolDefinition(
            id = "in_image_text_editor",
            name = "In-Image Text Editor",
            shortName = "Image Text Edit",
            description = "Detect and replace exact words/characters in photos with background inpainting, original ink picker & X/Y nudge.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Editing",
            supportedFormats = listOf("JPG", "PNG", "WEBP"),
            keywords = listOf("in-image text", "edit text", "replace text", "word replace", "inpaint", "nudge", "color picker", "photo text"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "exam_photo_resizer",
            name = "Exam & Form Photo Resizer",
            shortName = "Exam Resizer",
            description = "Resize passport photos & signatures to exact UPSC/SSC/PAN dimensions and strict KB size budgets offline.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_COMPRESSION,
            subGroup = "Exam & Form",
            supportedFormats = listOf("JPG", "PNG"),
            keywords = listOf("exam", "form", "passport", "upsc", "ssc", "signature", "kb", "dimension", "resizer", "pan", "aadhaar"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "qr_barcode_studio",
            name = "QR & Barcode Scanner + Generator",
            shortName = "QR & Barcode",
            description = "Scan barcodes/codes and generate crisp QR codes & Code-128 barcodes for URLs, Wi-Fi, and UPI offline.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Smart Utilities",
            supportedFormats = listOf("QR", "CODE-128", "PNG"),
            keywords = listOf("qr", "barcode", "scanner", "generator", "code128", "wifi", "upi", "scan"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "instant_copy_ocr",
            name = "Instant Copy Text (OCR)",
            shortName = "Copy Text OCR",
            description = "Snap or pick any photo to extract and auto-copy clean text offline with live word counts, case converter & PDF export.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Smart Utilities",
            supportedFormats = listOf("JPG", "PNG", "TXT", "PDF"),
            keywords = listOf("copy text", "ocr", "extract text", "image to text", "instant copy", "clipboard", "word count", "case converter"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "text_case_word_counter",
            name = "Text Case & Word Counter",
            shortName = "Case & Words",
            description = "Count words, characters, sentences & reading time live, convert UPPERCASE/Title/Sentence case, and extract OCR text offline.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Smart Utilities",
            supportedFormats = listOf("TXT", "OCR", "PDF"),
            keywords = listOf("word counter", "character count", "case converter", "uppercase", "lowercase", "title case", "sentence case", "ocr", "text"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "quick_notes_pdf",
            name = "Quick Notes to PDF",
            shortName = "Notes to PDF",
            description = "Write or paste structured notes with templates and export clean A4 PDF documents offline.",
            workspace = ToolWorkspace.PDF,
            pdfCategory = PdfCategory.CONVERTERS,
            subGroup = "Smart Utilities",
            supportedFormats = listOf("TXT", "PDF"),
            keywords = listOf("notes", "quick notes", "memo", "checklist", "notes to pdf", "write pdf"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.DOC_TEXT_TO_PDF,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "quick_calculator",
            name = "Quick Calculator",
            shortName = "Calculator",
            description = "Fast mathematical calculator with history plus built-in print DPI-to-px and MB/KB converters.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Smart Utilities",
            supportedFormats = listOf("MATH", "DPI", "KB"),
            keywords = listOf("calculator", "math", "calc", "percent", "dpi", "kb", "mb", "converter"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isNew = true,
        ),
        ToolDefinition(
            id = "passport_backdrop_studio",
            name = "Passport White & Blue BG Studio",
            shortName = "Passport BG",
            description = "Replace photo backgrounds with official Passport White, Royal Blue, or light grey studio backdrops offline.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.PG_REMOVER,
            subGroup = "Exam & Form",
            supportedFormats = listOf("JPG", "PNG", "WEBP"),
            keywords = listOf("passport", "white background", "blue background", "id photo", "backdrop", "bg remover", "pg remover", "cutout"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.PG_REMOVER_STUDIO,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "ecom_product_cutout",
            name = "E-Com Product Cutout Studio",
            shortName = "Product Cutout",
            description = "Create clean 1:1 marketplace product cutouts with studio white canvas, edge feathering & HD PNG export.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.PG_REMOVER,
            subGroup = "Featured Studio",
            supportedFormats = listOf("PNG", "JPG", "WEBP"),
            keywords = listOf("product", "ecommerce", "amazon", "flipkart", "shopify", "cutout", "white background", "bg remover", "pg remover"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.PG_REMOVER_STUDIO,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "exam_signature_resizer",
            name = "Exam Signature Resizer (10–20 KB)",
            shortName = "Signature KB",
            description = "Resize handwritten signatures to 140×60 px and strict 10–20 KB portal limits for UPSC, SSC, IBPS & PAN.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_COMPRESSION,
            subGroup = "Exam & Form",
            supportedFormats = listOf("JPG", "PNG"),
            keywords = listOf("signature", "sign", "10kb", "20kb", "140x60", "upsc", "ssc", "ibps", "exam", "form"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "photo_name_date_stamper",
            name = "Photo Name & Date (DOP) Slate",
            shortName = "Name & DOP Bar",
            description = "Add Candidate Name and Date of Photograph (DOP) slate bar on passport photos for SSC/UPSC exams.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Exam & Form",
            supportedFormats = listOf("JPG", "PNG"),
            keywords = listOf("dop", "date on photo", "name on photo", "slate", "passport date", "ssc photo", "upsc photo"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "id_card_a4_combiner",
            name = "ID Card Front + Back 1-Page Print",
            shortName = "ID Front+Back",
            description = "Combine front and back photos of Aadhaar, PAN, or Voter ID onto a single aligned print-ready sheet.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Exam & Form",
            supportedFormats = listOf("JPG", "PNG"),
            keywords = listOf("id card", "aadhaar", "pan", "front and back", "combine", "collage", "print sheet"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            allowsMultiFile = true,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "upi_wifi_qr_generator",
            name = "UPI, Wi-Fi & Link QR Code Maker",
            shortName = "UPI/Wi-Fi QR",
            description = "Generate high-resolution QR codes and Code-128 barcodes for UPI payments, Wi-Fi login & URLs offline.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Smart Utilities",
            supportedFormats = listOf("QR", "PNG", "CODE-128"),
            keywords = listOf("upi qr", "wifi qr", "qr generator", "barcode", "payment qr", "custom qr"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isNew = true,
        ),
        // ============================================================
        // EXTENDED IMAGE & PHOTO STUDIO (13 New Tools)
        // ============================================================
        ToolDefinition(
            id = "image_blur_pixelate",
            name = "Privacy Blur & Mosaic Pixelate",
            shortName = "Mosaic Blur",
            description = "Hide faces, number plates, or sensitive regions using crisp privacy mosaic blocks.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Privacy & Effects",
            supportedFormats = listOf("JPG", "PNG"),
            keywords = listOf("blur", "pixelate", "mosaic", "censor", "privacy", "face blur"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_circle_avatar_crop",
            name = "Circle Avatar & DP Cropper",
            shortName = "Circle Avatar",
            description = "Cut any portrait into a transparent circular PNG profile avatar with optional teal ring.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Frames & Social",
            supportedFormats = listOf("PNG", "TRANSPARENT"),
            keywords = listOf("circle", "avatar", "dp", "profile pic", "round crop", "ring"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_rounded_corner_frame",
            name = "Rounded Corner PNG Frame",
            shortName = "Round Corners",
            description = "Smooth sharp photo edges into transparent rounded-corner PNG cards.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Frames & Social",
            supportedFormats = listOf("PNG"),
            keywords = listOf("rounded", "corner", "radius", "card", "frame"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_polaroid_frame",
            name = "Polaroid Instant Frame + Caption",
            shortName = "Polaroid Frame",
            description = "Wrap memories in a classic white Polaroid border with custom bottom caption text.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Frames & Social",
            supportedFormats = listOf("JPG", "PNG"),
            keywords = listOf("polaroid", "frame", "caption", "retro print", "border"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_palette_extractor",
            name = "Color Palette HEX Extractor",
            shortName = "Color Palette",
            description = "Extract dominant photo colors into exact HEX swatch cards for UI & graphic design.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Design Utilities",
            supportedFormats = listOf("HEX", "PNG"),
            keywords = listOf("palette", "colors", "hex", "swatch", "eyedropper", "dominant"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_aspect_padding",
            name = "No-Crop Aspect Ratio Pad",
            shortName = "No-Crop Pad",
            description = "Fit photos into 1:1, 4:5, 16:9, or 9:16 social frames with blur or clean canvas padding.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Frames & Social",
            supportedFormats = listOf("JPG", "1:1", "4:5", "9:16"),
            keywords = listOf("no crop", "square fit", "instagram", "aspect ratio", "blur border", "pad"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_flip_rotate_studio",
            name = "Flip & Rotate Photo Studio",
            shortName = "Flip & Rotate",
            description = "Mirror horizontally/vertically and rotate images cleanly in exact 90° increments.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Basic Edits",
            supportedFormats = listOf("JPG", "PNG"),
            keywords = listOf("flip", "mirror", "rotate", "turn", "orientation"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_grayscale_sepia",
            name = "B&W, Sepia & Negative Filter",
            shortName = "Classic Tones",
            description = "Transform photos into crisp Black & White, vintage Sepia, or inverted Negative tones.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Privacy & Effects",
            supportedFormats = listOf("JPG", "PNG"),
            keywords = listOf("grayscale", "black and white", "sepia", "negative", "vintage", "filter"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_vignette_enhancer",
            name = "Studio Vignette Enhancer",
            shortName = "Vignette",
            description = "Draw focus to the center of portraits and product shots with adjustable edge darkening.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Privacy & Effects",
            supportedFormats = listOf("JPG"),
            keywords = listOf("vignette", "spotlight", "focus", "portrait", "darken edges"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_split_tiles_grid",
            name = "2×2 & 3×1 Photo Grid Splitter",
            shortName = "Grid Splitter",
            description = "Preview and slice wide panoramas or portraits into seamless 2×2 or 3×1 social grid tiles.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Frames & Social",
            supportedFormats = listOf("PNG", "2x2", "3x1"),
            keywords = listOf("grid split", "instagram grid", "3x1", "2x2", "tiles", "panorama"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_exif_stripper",
            name = "EXIF GPS & Camera Stripper",
            shortName = "EXIF Stripper",
            description = "Scrub hidden GPS coordinates, phone model, and EXIF metadata before sharing photos online.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Privacy & Effects",
            supportedFormats = listOf("JPG", "CLEAN"),
            keywords = listOf("exif", "gps", "strip metadata", "privacy photo", "clean jpg"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isPopular = true,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_meme_captioner",
            name = "Meme Top/Bottom Captioner",
            shortName = "Meme Maker",
            description = "Add classic bold stroked top & bottom Impact-style captions directly onto any photo.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_EDITING,
            subGroup = "Frames & Social",
            supportedFormats = listOf("JPG", "PNG"),
            keywords = listOf("meme", "caption", "top text", "bottom text", "funny"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isNew = true,
        ),
        ToolDefinition(
            id = "image_dpi_print_checker",
            name = "Print DPI & Size Readiness",
            shortName = "DPI Print Check",
            description = "Calculate exact max inches/cm print dimensions at 300, 150 & 72 DPI for any photo.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Design Utilities",
            supportedFormats = listOf("DPI", "IN", "CM"),
            keywords = listOf("dpi", "ppi", "print size", "resolution", "inches", "passport check"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.IMAGE_UTILITY_OP,
            isNew = true,
        ),
    )
}

object ToolCatalog {
    val allTools: List<ToolDefinition> by lazy {
        ImageToolRegistry.allImageTools +
            PdfToolRegistry.allPdfTools +
            DevAndUtilityToolRegistry.allDevAndUtilityTools +
            ExpandedPdfAndImageRegistry.allTools +
            ExpandedDevAndAiRegistry.allTools +
            ExpandedFinanceDailyMediaRegistry.allTools +
            ProVideoAndUtilitySuiteRegistry.allTools
    }

    private val byId: Map<String, ToolDefinition> by lazy {
        allTools.associateBy { it.id }
    }

    private val pdfByCategoryMap: Map<PdfCategory, List<ToolDefinition>> by lazy {
        val allPdf = PdfToolRegistry.allPdfTools +
            ExpandedPdfAndImageRegistry.expandedPdfTools +
            ExpandedDevAndAiRegistry.expandedAiTools +
            ProVideoAndUtilitySuiteRegistry.pdfOfficeProTools
        PdfCategory.entries.associateWith { cat ->
            allPdf.filter { it.pdfCategory == cat }
        }
    }

    private val imageByCategoryMap: Map<ImageCategory, List<ToolDefinition>> by lazy {
        val allImg = ImageToolRegistry.allImageTools +
            DevAndUtilityToolRegistry.allDevAndUtilityTools +
            ExpandedPdfAndImageRegistry.expandedImageTools +
            ExpandedDevAndAiRegistry.expandedDevTools +
            ExpandedFinanceDailyMediaRegistry.allTools +
            ProVideoAndUtilitySuiteRegistry.designColorLabTools
        ImageCategory.entries.associateWith { cat ->
            allImg.filter { it.imageCategory == cat }
        }
    }

    private val popularToolsCached: List<ToolDefinition> by lazy {
        allTools.filter { it.isPopular }
    }

    private data class PreIndexedToolEntry(
        val tool: ToolDefinition,
        val nameLower: String,
        val descLower: String,
        val workspaceLower: String,
        val categoryLower: String,
        val subGroupLower: String,
        val formatsLower: String,
        val kwLower: String,
        val searchableBlob: String,
    )

    private val preIndexedEntries: List<PreIndexedToolEntry> by lazy {
        allTools.map { tool ->
            val nameLower = tool.name.lowercase()
            val descLower = tool.description.lowercase()
            val workspaceLower = tool.workspace.name.lowercase()
            val categoryLower = (tool.pdfCategory?.title ?: tool.imageCategory?.title ?: "").lowercase()
            val subGroupLower = tool.subGroup.lowercase()
            val formatsLower = tool.supportedFormats.joinToString(" ").lowercase()
            val kwLower = tool.keywords.joinToString(" ").lowercase()
            PreIndexedToolEntry(
                tool = tool,
                nameLower = nameLower,
                descLower = descLower,
                workspaceLower = workspaceLower,
                categoryLower = categoryLower,
                subGroupLower = subGroupLower,
                formatsLower = formatsLower,
                kwLower = kwLower,
                searchableBlob = "$nameLower $workspaceLower $categoryLower $subGroupLower $formatsLower $kwLower $descLower",
            )
        }
    }

    private val searchCache = java.util.concurrent.ConcurrentHashMap<String, List<ToolDefinition>>()

    fun getById(id: String): ToolDefinition? = byId[id]

    fun pdfToolsByCategory(category: PdfCategory): List<ToolDefinition> =
        pdfByCategoryMap[category] ?: emptyList()

    fun imageToolsByCategory(category: ImageCategory): List<ToolDefinition> =
        imageByCategoryMap[category] ?: emptyList()

    fun defaultPopularTools(): List<ToolDefinition> = popularToolsCached

    fun popularToolsRanked(usageCounts: Map<String, Int>): List<ToolDefinition> {
        val base = popularToolsCached
        if (usageCounts.isEmpty()) return base
        val usedTools = usageCounts.entries
            .sortedByDescending { it.value }
            .mapNotNull { byId[it.key] }
        return (usedTools + base).distinctBy { it.id }.take(12)
    }

    fun smartSuggestions(recentIds: List<String>, favoriteIds: Set<String>): List<ToolDefinition> {
        val recentSet = recentIds.toSet()
        val hasUsedPdf = recentIds.any { byId[it]?.workspace == ToolWorkspace.PDF }
        val hasUsedImage = recentIds.any { byId[it]?.workspace == ToolWorkspace.IMAGE }
        val recommendedIds = buildList {
            if (hasUsedImage) {
                addAll(listOf("pg_remover", "image_compressor", "jpg_to_pdf", "image_editor"))
            }
            if (hasUsedPdf) {
                addAll(listOf("compress_pdf", "merge_pdf", "ai_pdf_summarizer", "scan_to_pdf"))
            }
            addAll(listOf("pg_remover", "jpg_to_pdf", "compress_pdf", "ai_chat_pdf", "scan_to_pdf", "pdf_viewer"))
        }
        return recommendedIds
            .distinct()
            .filter { it !in recentSet.take(2) || it in favoriteIds }
            .mapNotNull { byId[it] }
            .take(5)
    }

    private val searchAliasMap: Map<String, List<String>> = mapOf(
        "image" to listOf("image", "photo", "pic", "picture", "jpg", "jpeg", "png", "webp", "bg remover", "pg remover", "cutout", "background", "collage", "crop", "resize", "watermark"),
        "photo" to listOf("photo", "image", "jpg", "png", "webp", "bg remover", "pg remover", "cutout", "crop", "resize", "compress", "collage", "editor"),
        "picture" to listOf("picture", "photo", "image", "jpg", "png", "webp"),
        "bg" to listOf("bg", "background", "bg remover", "pg remover", "cutout", "transparent", "erase", "png"),
        "background" to listOf("background", "bg", "bg remover", "pg remover", "cutout", "transparent", "erase"),
        "cutout" to listOf("cutout", "bg remover", "pg remover", "background", "transparent", "png"),
        "remove" to listOf("remove", "bg remover", "pg remover", "erase", "delete", "background", "password", "unlock", "redact"),
        "pdf" to listOf("pdf", "document", "page", "pages", "merge", "split", "compress", "convert", "scan", "reader"),
        "doc" to listOf("doc", "docx", "word", "pdf", "document", "text", "convert"),
        "word" to listOf("word", "doc", "docx", "text", "convert", "pdf"),
        "excel" to listOf("excel", "xls", "xlsx", "csv", "sheet", "spreadsheet", "pdf"),
        "ppt" to listOf("ppt", "pptx", "powerpoint", "slides", "presentation", "pdf"),
        "size" to listOf("size", "compress", "shrink", "reduce", "kb", "mb", "resize", "optimize"),
        "small" to listOf("small", "compress", "shrink", "reduce", "kb", "optimize"),
        "compress" to listOf("compress", "shrink", "reduce", "optimize", "kb", "mb", "size"),
        "join" to listOf("join", "merge", "combine", "collage", "batch"),
        "combine" to listOf("combine", "merge", "join", "collage", "batch"),
        "cut" to listOf("cut", "split", "crop", "trim", "extract", "delete"),
        "split" to listOf("split", "extract", "separate", "pages", "divide"),
        "scan" to listOf("scan", "scanner", "camera", "ocr", "document", "text"),
        "ocr" to listOf("ocr", "scan", "text", "extract", "searchable", "recognize"),
        "lock" to listOf("lock", "protect", "password", "encrypt", "secure"),
        "password" to listOf("password", "protect", "lock", "unlock", "encrypt", "decrypt"),
        "unlock" to listOf("unlock", "decrypt", "remove password", "open"),
        "ai" to listOf("ai", "chat", "summarize", "summary", "translate", "ask", "explain", "study", "notes"),
        "chat" to listOf("chat", "ai", "ask", "qa", "summarize"),
        "summary" to listOf("summary", "summarize", "ai", "brief", "notes"),
        "meta" to listOf("metadata", "exif", "info", "details", "author", "title", "properties"),
        "exif" to listOf("exif", "metadata", "info", "details", "resolution"),
        "sign" to listOf("sign", "signature", "form", "stamp", "fill"),
        "read" to listOf("read", "reader", "viewer", "view", "tts", "voice", "aloud"),
        "web" to listOf("web", "url", "html", "webpage", "website"),
        "convert" to listOf("convert", "converter", "to pdf", "from pdf", "jpg", "png", "webp", "word", "excel"),
        "exam" to listOf("exam", "form", "passport", "upsc", "ssc", "signature", "kb", "resizer"),
        "qr" to listOf("qr", "barcode", "scanner", "generator", "code128", "upi", "wifi"),
        "barcode" to listOf("barcode", "qr", "scanner", "generator", "code128"),
        "text" to listOf("text", "in-image text", "replace text", "ocr", "copy text", "notes", "txt", "case", "word counter", "character"),
        "case" to listOf("case", "case converter", "uppercase", "lowercase", "title case", "sentence case", "word counter"),
        "counter" to listOf("counter", "word counter", "character count", "case converter", "words", "ocr"),
        "note" to listOf("note", "notes", "quick notes", "memo", "checklist", "pdf", "scratchpad", "notepad"),
        "calc" to listOf("calc", "calculator", "math", "dpi", "kb", "mb"),
        "dev" to listOf("json", "html", "css", "js", "javascript", "xml", "yaml", "sql", "regex", "jwt", "cron", "subnet", "svg"),
        "json" to listOf("json", "csv", "xml", "yaml", "jwt", "mock", "formatter", "validator"),
        "hash" to listOf("hash", "md5", "sha1", "sha256", "sha512", "checksum", "password", "uuid"),
        "jwt" to listOf("jwt", "token", "header", "payload", "base64", "decode"),
        "regex" to listOf("regex", "regexp", "pattern", "match", "test"),
        "cron" to listOf("cron", "schedule", "crontab", "timer"),
        "subnet" to listOf("subnet", "cidr", "ip", "ipv4", "netmask", "network"),
        "audio" to listOf("audio", "mp3", "m4a", "wav", "aac", "voice", "mic", "trim", "recorder"),
        "video" to listOf("video", "mp4", "frame", "thumbnail", "aspect ratio", "resolution", "4k", "1080p"),
        "pomodoro" to listOf("pomodoro", "focus", "timer", "countdown", "productivity"),
        "habit" to listOf("habit", "checklist", "streak", "daily", "routine"),
        "expense" to listOf("expense", "budget", "money", "tracker", "spending"),
        "flashcard" to listOf("flashcard", "study", "revision", "quiz", "deck"),
        "zip" to listOf("zip", "archive", "compress", "extract", "unzip"),
        "mosaic" to listOf("mosaic", "blur", "pixelate", "censor", "privacy"),
        "avatar" to listOf("avatar", "circle", "dp", "profile", "round crop"),
        "invoice" to listOf("invoice", "receipt", "gst", "bill", "pdf"),
        "certificate" to listOf("certificate", "award", "diploma", "pdf"),
        "resume" to listOf("resume", "cv", "biodata", "ats", "pdf"),
        "base64" to listOf("base64", "encode", "decode", "utf8", "hex", "binary"),
        "diff" to listOf("diff", "compare", "json diff", "text diff"),
        "hmac" to listOf("hmac", "sha256", "signature", "webhook"),
        "toml" to listOf("toml", "ini", "json", "config"),
        "semver" to listOf("semver", "version", "bump", "compare"),
        "sip" to listOf("sip", "emi", "loan", "compound", "interest", "finance"),
        "bmi" to listOf("bmi", "bmr", "calories", "health", "weight"),
        "morse" to listOf("morse", "dot dash", "telegraph", "code"),
        "stopwatch" to listOf("stopwatch", "lap", "timer", "chronograph"),
        "reduce" to listOf("reduce", "compress", "shrink", "smaller", "kb", "mb", "size", "optimize"),
        "shrink" to listOf("shrink", "compress", "reduce", "smaller", "kb", "size", "optimize"),
        "smaller" to listOf("smaller", "compress", "shrink", "reduce", "kb", "size"),
        "file" to listOf("pdf", "image", "document", "compress", "merge", "split", "zip"),
        "documents" to listOf("document", "pdf", "word", "merge", "split", "scan", "ocr"),
        "passport" to listOf("passport", "exam", "photo", "sheet", "crop", "resize", "id"),
        "erase" to listOf("erase", "remove", "bg remover", "pg remover", "cutout", "transparent", "redact", "signature"),
        "transparent" to listOf("transparent", "png", "bg remover", "pg remover", "cutout", "signature"),
        "make" to listOf("create", "maker", "generator", "convert", "build", "pdf", "quote", "poster"),
        "create" to listOf("create", "maker", "generator", "build", "pdf", "quote", "card"),
        "viral" to listOf("viral", "nocrop", "carousel", "signature", "mask", "palette", "quote", "reels", "upi", "wifi", "vcard", "split", "brown noise"),
        "dp" to listOf("dp", "nocrop", "square fit", "whatsapp", "instagram", "avatar", "blur"),
        "carousel" to listOf("carousel", "panorama", "slice", "slides", "instagram", "linkedin"),
        "upi" to listOf("upi", "pay", "gpay", "phonepe", "paytm", "qr", "collect", "poster"),
        "wifi" to listOf("wifi", "wi-fi", "hotspot", "password", "qr", "guest"),
        "split" to listOf("split", "splitwise", "bill", "trip", "dinner", "settlement", "friends"),
        "noise" to listOf("brown noise", "pink noise", "rain", "white noise", "focus", "sleep", "ambient"),
    )

    private val naturalLanguageStopWords = setOf(
        "a", "an", "the", "to", "in", "on", "of", "for", "with", "into", "from", "my", "and", "or", "is",
    )

    private fun expandTokenAliases(token: String): List<String> {
        if (token.isBlank()) return emptyList()
        val expanded = LinkedHashSet<String>()
        expanded.add(token)
        if (token.length >= 2) {
            for ((key, aliases) in searchAliasMap) {
                if (key == token || key.startsWith(token) || (token.length >= 3 && token.startsWith(key))) {
                    expanded.addAll(aliases)
                }
            }
        }
        return expanded.toList()
    }

    /**
     * Returns prioritized terms to highlight in yellow inside rendered tool titles/descriptions.
     * Exact user tokens come first, followed by short matched alias roots.
     */
    fun highlightTermsForQuery(query: String): List<String> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return emptyList()
        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        val terms = LinkedHashSet<String>()
        terms.add(trimmed)
        terms.addAll(tokens)
        tokens.filter { it.length >= 3 }.forEach { token ->
            expandTokenAliases(token).take(6).forEach { alias ->
                if (alias.length >= 3) terms.add(alias)
            }
        }
        return terms.sortedByDescending { it.length }
    }

    /**
     * Returns a short human-readable badge label explaining how a tool matched the query
     * (e.g., "Matched · Image" or "Matched · JPG") for the yellow match tick indicator.
     */
    fun matchedAliasLabel(tool: ToolDefinition, query: String): String {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return "Match"

        val nameLower = tool.name.lowercase()
        if (nameLower.contains(trimmed)) return "Match"

        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.any { nameLower.contains(it) }) return "Match"

        val matchedFormat = tool.supportedFormats.firstOrNull { fmt ->
            val fl = fmt.lowercase()
            tokens.any { t -> fl.contains(t) || expandTokenAliases(t).any { a -> fl == a } }
        }
        if (matchedFormat != null) return "Match · $matchedFormat"

        val matchedKeyword = tool.keywords.firstOrNull { kw ->
            val kl = kw.lowercase()
            tokens.any { t -> kl.contains(t) || expandTokenAliases(t).any { a -> kl.contains(a) } }
        }
        if (matchedKeyword != null) {
            val cleanKw = matchedKeyword.replaceFirstChar { it.uppercase() }
            return if (cleanKw.length <= 14) "Match · $cleanKw" else "Match"
        }

        val workspaceLabel = when (tool.workspace) {
            ToolWorkspace.IMAGE -> "Image"
            ToolWorkspace.DEV_WEB -> "Dev"
            ToolWorkspace.AV_UTILITY -> "Utility"
            ToolWorkspace.PDF -> "PDF"
        }
        return "Match · $workspaceLabel"
    }

    fun search(query: String, workspaceFilter: ToolWorkspace? = null): List<ToolDefinition> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return emptyList()
        val cacheKey = "${workspaceFilter?.name ?: "ALL"}::$trimmed"
        searchCache[cacheKey]?.let { return it }

        val rawTokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        val tokens = rawTokens.filterNot { it in naturalLanguageStopWords }.ifEmpty { rawTokens }
        val expandedPerToken = tokens.map { it to expandTokenAliases(it) }

        val pool = if (workspaceFilter == null) {
            preIndexedEntries
        } else {
            preIndexedEntries.filter { it.tool.workspace == workspaceFilter }
        }

        val computed = pool.mapNotNull { entry ->
            val tool = entry.tool
            val nameLower = entry.nameLower
            val descLower = entry.descLower
            val workspaceLower = entry.workspaceLower
            val categoryLower = entry.categoryLower
            val subGroupLower = entry.subGroupLower
            val formatsLower = entry.formatsLower
            val kwLower = entry.kwLower
            val searchableBlob = entry.searchableBlob

            var score = 0
            // 1. Direct exact / prefix / substring matches on tool name
            if (nameLower == trimmed) score += 260
            else if (nameLower.startsWith(trimmed)) score += 170
            else if (nameLower.contains(trimmed)) score += 120

            // 2. Direct matches on metadata, workspace, category, formats, keywords, description
            if (workspaceLower == trimmed || workspaceLower.startsWith(trimmed)) score += 65
            if (categoryLower.contains(trimmed)) score += 55
            if (subGroupLower.contains(trimmed)) score += 45
            if (formatsLower.contains(trimmed)) score += 45
            if (kwLower.contains(trimmed)) score += 40
            if (descLower.contains(trimmed)) score += 25

            // 3. Token & smart alias expansion matching
            var matchedTokens = 0
            for ((token, aliases) in expandedPerToken) {
                val directTokenHit = searchableBlob.contains(token)
                val aliasHit = !directTokenHit && aliases.any { alias ->
                    searchableBlob.contains(alias)
                }
                if (directTokenHit) {
                    matchedTokens++
                    score += if (nameLower.contains(token)) 50 else 30
                } else if (aliasHit) {
                    matchedTokens++
                    score += 22
                }
            }

            val allTokensMatched = matchedTokens == tokens.size
            if (allTokensMatched) {
                score += 40 * tokens.size
            }
            if (tool.isPopular && score > 0) {
                score += 8
            }

            if (score > 0 && (allTokensMatched || score >= 45)) {
                tool to score
            } else {
                null
            }
        }
            .sortedWith(compareByDescending<Pair<ToolDefinition, Int>> { it.second }.thenBy { it.first.name })
            .map { it.first }

        if (searchCache.size > 256) {
            searchCache.clear()
        }
        searchCache[cacheKey] = computed
        return computed
    }

    val highDemandUtilityIds: List<String> = listOf(
        "image_compressor",
        "qr_barcode_studio",
        "instant_copy_ocr",
        "text_case_word_counter",
        "in_image_text_editor",
        "exam_photo_resizer",
        "quick_notes_pdf",
        "quick_calculator",
    )

    fun highDemandUtilities(): List<ToolDefinition> =
        highDemandUtilityIds.mapNotNull { byId[it] }

    val searchSuggestions: List<String> = listOf(
        "Workflows",
        "Passport Sheet",
        "Doc Scanner",
        "AI Assistant",
        "Batch Queue",
        "BG Remover",
        "Exam Photo",
        "Compress PDF",
        "Copy Text",
    )
}
