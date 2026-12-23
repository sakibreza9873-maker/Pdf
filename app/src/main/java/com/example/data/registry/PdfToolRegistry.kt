package com.example.data.registry

import com.example.data.model.PdfCategory
import com.example.data.model.ProcessingPrivacy
import com.example.data.model.ToolDefinition
import com.example.data.model.ToolExecutionKind
import com.example.data.model.ToolWorkspace

object PdfToolRegistry {

    private fun pdfTool(
        id: String,
        name: String,
        category: PdfCategory,
        subGroup: String,
        desc: String,
        formats: List<String>,
        kind: ToolExecutionKind,
        keywords: List<String> = emptyList(),
        privacy: ProcessingPrivacy = ProcessingPrivacy.ON_DEVICE,
        popular: Boolean = false,
        isNew: Boolean = false,
        multi: Boolean = false,
    ): ToolDefinition = ToolDefinition(
        id = id,
        name = name,
        shortName = name,
        description = desc,
        workspace = ToolWorkspace.PDF,
        pdfCategory = category,
        subGroup = subGroup,
        supportedFormats = formats,
        keywords = (keywords + name.lowercase().split(" ", "/", "&", "-").filter { it.length > 1 } +
            category.title.lowercase().split(" ") + formats.map { it.lowercase() }).distinct(),
        privacy = privacy,
        executionKind = kind,
        isPopular = popular,
        isNew = isNew,
        allowsMultiFile = multi,
    )

    val allPdfTools: List<ToolDefinition> by lazy { buildList {
        // ============================================================
        // A. PDF CONVERTERS — Image to PDF
        // ============================================================
        listOf(
            Triple("jpg_to_pdf", "JPG to PDF", true),
            Triple("jpeg_to_pdf", "JPEG to PDF", false),
            Triple("png_to_pdf", "PNG to PDF", true),
            Triple("webp_to_pdf", "WEBP to PDF", false),
            Triple("heic_to_pdf", "HEIC to PDF", false),
            Triple("tiff_to_pdf", "TIFF to PDF", false),
            Triple("svg_to_pdf", "SVG to PDF", false),
            Triple("bmp_to_pdf", "BMP to PDF", false),
            Triple("gif_to_pdf", "GIF to PDF", false),
        ).forEach { (id, name, popular) ->
            val fmt = name.substringBefore(" ")
            add(
                pdfTool(
                    id = id,
                    name = name,
                    category = PdfCategory.CONVERTERS,
                    subGroup = "Image to PDF",
                    desc = "Convert one or multiple $fmt images into a clean, print-ready PDF on your device.",
                    formats = listOf(fmt, "PDF"),
                    kind = ToolExecutionKind.IMAGE_TO_PDF,
                    keywords = listOf("image to pdf", "photo to pdf", "picture", fmt.lowercase()),
                    popular = popular,
                    multi = true,
                ),
            )
        }

        // A. PDF CONVERTERS — Documents to PDF
        listOf(
            Triple("word_to_pdf", "Word to PDF", listOf("DOC", "DOCX", "PDF")),
            Triple("doc_to_pdf", "DOC to PDF", listOf("DOC", "PDF")),
            Triple("docx_to_pdf", "DOCX to PDF", listOf("DOCX", "PDF")),
            Triple("excel_to_pdf", "Excel to PDF", listOf("XLS", "XLSX", "PDF")),
            Triple("xls_to_pdf", "XLS to PDF", listOf("XLS", "PDF")),
            Triple("xlsx_to_pdf", "XLSX to PDF", listOf("XLSX", "PDF")),
            Triple("ppt_suite_to_pdf", "PowerPoint to PDF", listOf("PPT", "PPTX", "PDF")),
            Triple("ppt_to_pdf", "PPT to PDF", listOf("PPT", "PDF")),
            Triple("pptx_to_pdf", "PPTX to PDF", listOf("PPTX", "PDF")),
            Triple("txt_to_pdf", "TXT to PDF", listOf("TXT", "PDF")),
            Triple("rtf_to_pdf", "RTF to PDF", listOf("RTF", "PDF")),
            Triple("odt_to_pdf", "ODT to PDF", listOf("ODT", "PDF")),
            Triple("ods_to_pdf", "ODS to PDF", listOf("ODS", "PDF")),
            Triple("odp_to_pdf", "ODP to PDF", listOf("ODP", "PDF")),
            Triple("csv_to_pdf", "CSV to PDF", listOf("CSV", "PDF")),
            Triple("markdown_to_pdf", "Markdown to PDF", listOf("MD", "PDF")),
        ).forEach { (id, name, fmts) ->
            add(
                pdfTool(
                    id = id,
                    name = name,
                    category = PdfCategory.CONVERTERS,
                    subGroup = "Documents to PDF",
                    desc = "Convert ${name.substringBefore(" to")} files or structured text into a formatted PDF document.",
                    formats = fmts,
                    kind = ToolExecutionKind.DOC_TEXT_TO_PDF,
                    keywords = listOf("document to pdf", "office", "text"),
                    popular = id == "word_to_pdf" || id == "txt_to_pdf",
                ),
            )
        }

        // A. PDF CONVERTERS — Web & Other Formats
        add(
            pdfTool(
                id = "html_to_pdf",
                name = "HTML to PDF",
                category = PdfCategory.CONVERTERS,
                subGroup = "Web to PDF",
                desc = "Render local HTML files or markup snippets into paginated PDF documents.",
                formats = listOf("HTML", "HTM", "PDF"),
                kind = ToolExecutionKind.WEB_URL_TO_PDF,
                keywords = listOf("web", "markup", "html"),
            ),
        )
        add(
            pdfTool(
                id = "url_to_pdf",
                name = "URL / Webpage to PDF",
                category = PdfCategory.CONVERTERS,
                subGroup = "Web to PDF",
                desc = "Fetch a webpage URL and archive its readable content as a clean PDF.",
                formats = listOf("URL", "HTML", "PDF"),
                kind = ToolExecutionKind.WEB_URL_TO_PDF,
                keywords = listOf("website", "webpage", "link", "url"),
                privacy = ProcessingPrivacy.INTERNET_REQUIRED,
            ),
        )
        add(
            pdfTool(
                id = "epub_to_pdf",
                name = "EPUB to PDF",
                category = PdfCategory.CONVERTERS,
                subGroup = "Other Formats",
                desc = "Convert EPUB e-book chapters into a portable PDF document locally.",
                formats = listOf("EPUB", "PDF"),
                kind = ToolExecutionKind.DOC_TEXT_TO_PDF,
                keywords = listOf("ebook", "book", "epub"),
            ),
        )
        add(
            pdfTool(
                id = "pdf_to_pdfa",
                name = "PDF to PDF/A",
                category = PdfCategory.CONVERTERS,
                subGroup = "Other Formats",
                desc = "Standardize PDF pages for archival compatibility with flattened fonts and graphics.",
                formats = listOf("PDF", "PDF/A"),
                kind = ToolExecutionKind.PDF_COMPRESS_OPT,
                keywords = listOf("archive", "compliance", "pdfa"),
            ),
        )

        // A. PDF CONVERTERS — PDF to Other Formats
        listOf("JPG", "PNG", "WEBP", "TIFF", "SVG").forEach { fmt ->
            add(
                pdfTool(
                    id = "pdf_to_${fmt.lowercase()}",
                    name = "PDF to $fmt",
                    category = PdfCategory.CONVERTERS,
                    subGroup = "PDF to Other Formats",
                    desc = "Render selected PDF pages into crisp high-resolution $fmt image files.",
                    formats = listOf("PDF", fmt),
                    kind = ToolExecutionKind.PDF_TO_IMAGE,
                    keywords = listOf("pdf to image", "export pages", fmt.lowercase()),
                    popular = fmt == "JPG" || fmt == "PNG",
                ),
            )
        }
        listOf(
            Triple("pdf_to_word", "PDF to Word", listOf("PDF", "DOCX")),
            Triple("pdf_to_excel", "PDF to Excel", listOf("PDF", "CSV", "XLSX")),
            Triple("pdf_to_powerpoint", "PDF to PowerPoint", listOf("PDF", "PPTX")),
            Triple("pdf_to_txt", "PDF to TXT", listOf("PDF", "TXT")),
            Triple("pdf_to_html", "PDF to HTML", listOf("PDF", "HTML")),
            Triple("pdf_to_csv", "PDF to CSV", listOf("PDF", "CSV")),
            Triple("pdf_to_epub", "PDF to EPUB", listOf("PDF", "EPUB")),
            Triple("pdf_to_markdown", "PDF to Markdown", listOf("PDF", "MD")),
        ).forEach { (id, name, fmts) ->
            add(
                pdfTool(
                    id = id,
                    name = name,
                    category = PdfCategory.CONVERTERS,
                    subGroup = "PDF to Other Formats",
                    desc = "Extract structured document content from PDF into ${fmts.last()} format.",
                    formats = fmts,
                    kind = ToolExecutionKind.PDF_TO_DOCUMENT,
                    keywords = listOf("export", "convert", "extract"),
                    popular = id == "pdf_to_word",
                ),
            )
        }

        // ============================================================
        // B. PDF EDITORS (All 26 PRD Tools)
        // ============================================================
        listOf(
            "edit_pdf_text" to ("Edit PDF Text" to "Overlay or update text blocks directly on PDF pages with Undo/Redo."),
            "add_text" to ("Add Text" to "Place custom typography annotations anywhere on your PDF pages."),
            "add_image" to ("Add Image" to "Insert photos, logos, or stamps onto selected PDF pages."),
            "replace_pdf_image" to ("Replace PDF Image" to "Cover and replace image areas on PDF pages with a new visual."),
            "add_shapes" to ("Add Shapes" to "Draw rectangles, callout frames, arrows, and geometric shapes."),
            "draw_on_pdf" to ("Draw on PDF" to "Freehand pen and ink sketching directly over document pages."),
            "highlight_pdf" to ("Highlight" to "Add translucent highlighter bands over key document passages."),
            "underline_pdf" to ("Underline" to "Mark critical phrases with clean crisp underline strokes."),
            "strikeout_pdf" to ("Strikeout" to "Strike through outdated lines for clear document review."),
            "comments_pdf" to ("Comments" to "Attach review comment banners to specific PDF pages."),
            "sticky_notes" to ("Sticky Notes" to "Place color-coded sticky note markers on pages."),
            "stamps_pdf" to ("Stamps" to "Apply APPROVED, CONFIDENTIAL, DRAFT, or custom stamps."),
            "add_watermark" to ("Add Watermark" to "Add custom text or image overlays with live opacity, 9-point/tiled positioning & rotation."),
            "remove_watermark" to ("Remove Watermark" to "Clean light background watermark artifacts during page re-rendering."),
            "page_numbers" to ("Page Numbers" to "Insert formatted page numbering in header or footer corners."),
            "header_footer" to ("Header & Footer" to "Apply consistent running headers and footers across all pages."),
            "crop_pdf" to ("Crop PDF" to "Trim page margins uniformly across selected or all pages."),
            "resize_pages" to ("Resize Pages" to "Standardize pages to A4, Letter, Legal, or custom dimensions."),
            "change_page_bg" to ("Change Page Background" to "Apply subtle warm paper, cream, or dark slate page backdrops."),
            "change_page_color" to ("Change Page Color" to "Tint document page surface color for comfortable reading."),
            "pdf_overlay" to ("PDF Overlay" to "Blend a letterhead or template page over your target PDF."),
            "add_background" to ("Add Background" to "Place a subtle background tint or pattern behind PDF pages."),
            "flatten_pdf" to ("Flatten PDF" to "Bake all annotations, marks, and overlays permanently into pages."),
            "add_bookmarks" to ("Add Bookmarks" to "Create a clean table-of-contents bookmark index page for your PDF."),
            "edit_bookmarks" to ("Edit Bookmarks" to "Update and organize section bookmark titles and page references."),
            "edit_metadata" to ("Edit Metadata" to "Inspect and rewrite PDF title, author, subject, and keywords."),
        ).forEach { (id, pair) ->
            val (name, desc) = pair
            add(
                pdfTool(
                    id = id,
                    name = name,
                    category = PdfCategory.EDITORS,
                    subGroup = "Editing Workspace",
                    desc = desc,
                    formats = listOf("PDF"),
                    kind = ToolExecutionKind.PDF_EDIT_OVERLAY,
                    keywords = listOf("edit", "annotate", "editor"),
                    popular = id in setOf("add_watermark", "add_text", "page_numbers", "edit_pdf_text"),
                ),
            )
        }

        // ============================================================
        // C. PDF PAGE MANAGEMENT (All PRD Tools + Batch Merge)
        // ============================================================
        listOf(
            Triple("batch_merge_pdf", "Batch Merge PDF", true),
            Triple("merge_pdf", "Merge PDF", true),
            Triple("split_pdf", "Split PDF", true),
            Triple("organize_pdf", "Organize PDF", false),
            Triple("reorder_pages", "Reorder Pages", false),
            Triple("rotate_pages", "Rotate Pages", true),
            Triple("delete_pages", "Delete Pages", false),
            Triple("extract_pages", "Extract Pages", false),
            Triple("insert_pages", "Insert Pages", true),
            Triple("duplicate_pages", "Duplicate Pages", false),
            Triple("replace_pages", "Replace Pages", true),
            Triple("reverse_page_order", "Reverse Page Order", false),
            Triple("move_pages", "Move Pages", false),
            Triple("select_specific_pages", "Select Specific Pages", false),
            Triple("extract_images", "Extract Images", false),
            Triple("extract_attachments", "Extract Attachments", false),
            Triple("split_by_range", "Split by Page Range", false),
            Triple("split_individual_pages", "Split into Individual Pages", false),
            Triple("combine_pdf_images", "Combine PDF and Images", true),
            Triple("create_pdf_booklet", "Create PDF Booklet", false),
            Triple("pdf_pages_per_sheet", "PDF Pages per Sheet", false),
            Triple("split_double_page", "Split Double-page Scans", false),
        ).forEach { (id, name, multi) ->
            add(
                pdfTool(
                    id = id,
                    name = name,
                    category = PdfCategory.PAGE_MANAGEMENT,
                    subGroup = "Page Operations",
                    desc = if (id == "batch_merge_pdf") {
                        "Select multiple PDF files, drag-and-drop to arrange order, and combine into one PDF on-device."
                    } else {
                        "$name cleanly on-device with exact page selection and instant preview."
                    },
                    formats = if (id == "combine_pdf_images") listOf("PDF", "JPG", "PNG") else listOf("PDF"),
                    kind = ToolExecutionKind.PDF_PAGE_OPS,
                    keywords = listOf("pages", "manage", "organize", "merge", "batch", "drag", "reorder", "combine", "split"),
                    popular = id in setOf("batch_merge_pdf", "merge_pdf", "split_pdf", "rotate_pages"),
                    multi = multi,
                ),
            )
        }

        // ============================================================
        // D. PDF COMPRESSION & OPTIMIZATION (All 12 PRD Tools)
        // ============================================================
        listOf(
            "compress_pdf" to ("Compress PDF" to "Shrink PDF file size using Low, Recommended, High, or Custom quality with Before/After stats."),
            "advanced_compression" to ("Advanced Compression" to "Fine-tune DPI scale and JPEG compression ratio per page."),
            "reduce_image_quality" to ("Reduce Image Quality" to "Lower embedded raster image quality to save storage space."),
            "reduce_resolution" to ("Reduce Resolution" to "Downsample oversized page scans to crisp 120–150 DPI."),
            "optimize_for_web" to ("Optimize for Web" to "Compact pages for fast mobile viewing and lightweight sharing."),
            "grayscale_pdf" to ("Grayscale Conversion" to "Convert color PDFs into crisp monochrome grayscale documents."),
            "bw_pdf" to ("Black & White Conversion" to "High-contrast threshold B&W conversion ideal for printing and scanning."),
            "invert_pdf_colors" to ("Invert PDF Colors" to "Invert page luminance for night reading or specialized printing."),
            "remove_unused_objects" to ("Remove Unused Objects" to "Rebuild clean PDF stream stripping redundant incremental bloat."),
            "remove_metadata" to ("Remove Metadata" to "Scrub document metadata and rebuild a clean privacy-safe PDF."),
            "optimize_fonts" to ("Optimize Embedded Fonts" to "Raster-optimize heavy embedded font pages for smaller sharing."),
            "linearize_pdf" to ("Linearize PDF" to "Rebuild streamlined page-ordered PDF structure for faster opening."),
        ).forEach { (id, pair) ->
            val (name, desc) = pair
            add(
                pdfTool(
                    id = id,
                    name = name,
                    category = PdfCategory.COMPRESSION,
                    subGroup = "Compression & Optimization",
                    desc = desc,
                    formats = listOf("PDF"),
                    kind = ToolExecutionKind.PDF_COMPRESS_OPT,
                    keywords = listOf("compress", "shrink", "size", "optimize", "mb", "kb"),
                    popular = id in setOf("compress_pdf", "grayscale_pdf"),
                ),
            )
        }

        // ============================================================
        // E. PDF SECURITY (All 13 PRD Tools)
        // ============================================================
        listOf(
            "password_protect_pdf" to ("Password Protection" to "Protect sensitive PDF exports with local AES-256 encrypted wrapper."),
            "unlock_pdf" to ("Unlock PDF (Authorized Access)" to "Unlock PDFs you own using your authorized password locally."),
            "change_password" to ("Change Password" to "Re-encrypt an authorized protected document with a new password."),
            "remove_permissions" to ("Remove Permissions (Authorized)" to "Export a clean editable copy of your authorized document."),
            "encrypt_pdf" to ("Encrypt PDF" to "Encrypt PDF payload with AES-256-GCM using a user-chosen passphrase."),
            "decrypt_pdf" to ("Decrypt PDF (Authorized Access)" to "Decrypt a Fasynq-encrypted document locally with your passphrase."),
            "redact_pdf" to ("Redact PDF" to "Permanently burn solid black redaction bars over confidential areas."),
            "remove_hidden_info" to ("Remove Hidden Information" to "Flatten pages to eliminate hidden layers, notes, and revision artifacts."),
            "remove_sensitive_metadata" to ("Remove Sensitive Metadata" to "Strip author, software, and creation metadata into a clean PDF."),
            "digital_signature" to ("Digital Signature" to "Generate a cryptographic SHA-256 signature stamp & verification certificate."),
            "verify_digital_signature" to ("Verify Digital Signature" to "Verify document SHA-256 integrity hash and signature markers."),
            "electronic_signature" to ("Electronic Signature" to "Draw and place your handwritten electronic signature onto PDF pages."),
            "fill_and_sign" to ("Fill & Sign" to "Fill text fields, date stamp, and sign your document in one workspace."),
        ).forEach { (id, pair) ->
            val (name, desc) = pair
            add(
                pdfTool(
                    id = id,
                    name = name,
                    category = PdfCategory.SECURITY,
                    subGroup = "Security & Signing",
                    desc = desc,
                    formats = listOf("PDF"),
                    kind = ToolExecutionKind.PDF_SECURITY_OPS,
                    keywords = listOf("security", "lock", "password", "sign", "redact", "encrypt"),
                    popular = id in setOf("password_protect_pdf", "electronic_signature", "fill_and_sign"),
                ),
            )
        }

        // ============================================================
        // F. SCANNER & OCR (All 14 PRD Tools + Dedicated Offline OCR Scanner)
        // ============================================================
        listOf(
            "ocr_scanner" to ("OCR Scanner" to "Capture documents with camera and convert offline into searchable, text-editable PDFs."),
            "scan_to_pdf" to ("Scan to PDF" to "Capture documents with camera or gallery and enhance into crisp searchable PDF."),
            "camera_to_pdf" to ("Camera to PDF" to "Snap multi-page photos directly from your camera into one searchable PDF."),
            "image_scanner" to ("Image Scanner" to "Transform photos of paper receipts or notes into clean scans."),
            "ocr_pdf" to ("OCR PDF" to "Extract selectable text from scanned PDF pages offline with live editing."),
            "image_to_text" to ("Image to Text" to "Recognize printed text from images offline for copy and editable PDF export."),
            "extract_text" to ("Extract Text" to "Pull full readable text out of PDF documents into TXT or clipboard."),
            "searchable_pdf" to ("Searchable PDF" to "Convert scanned documents into clean text-backed searchable PDF offline."),
            "handwriting_recognition" to ("Handwriting Recognition" to "Transcribe handwritten notes from scanned sheets into editable text."),
            "table_extraction" to ("Table Extraction" to "Detect tabular grids in scans and export structured CSV/Markdown."),
            "auto_doc_detection" to ("Automatic Document Detection" to "Detect document edges and trim surrounding clutter automatically."),
            "auto_crop_scan" to ("Auto Crop" to "Automatically crop dark borders around scanned paper sheets."),
            "deskew_scan" to ("Deskew" to "Straighten tilted document scans cleanly before saving to PDF."),
            "remove_scan_noise" to ("Remove Scan Noise" to "Clean shadows, speckles, and background grain from scanned pages."),
            "scan_enhancement" to ("Scan Enhancement" to "Boost document text legibility and paper whiteness with one tap."),
        ).forEach { (id, pair) ->
            val (name, desc) = pair
            val isTextOcr = id in setOf("ocr_scanner", "ocr_pdf", "image_to_text", "handwriting_recognition", "table_extraction")
            add(
                pdfTool(
                    id = id,
                    name = name,
                    category = PdfCategory.SCANNER_OCR,
                    subGroup = if (isTextOcr) "OCR & Extraction" else "Document Scanner",
                    desc = desc,
                    formats = listOf("JPG", "PNG", "PDF"),
                    kind = ToolExecutionKind.PDF_SCANNER_OCR,
                    keywords = listOf("scan", "camera", "ocr", "text", "receipt", "offline", "searchable"),
                    privacy = ProcessingPrivacy.ON_DEVICE,
                    popular = id in setOf("ocr_scanner", "scan_to_pdf", "ocr_pdf", "image_to_text"),
                    isNew = id == "ocr_scanner",
                    multi = id in setOf("ocr_scanner", "scan_to_pdf", "camera_to_pdf", "searchable_pdf"),
                ),
            )
        }

        // ============================================================
        // G. PDF FORMS (All 13 PRD Tools)
        // ============================================================
        listOf(
            "fill_pdf_forms" to ("Fill PDF Forms" to "Type responses into form sections and export your completed PDF."),
            "create_pdf_forms" to ("Create PDF Forms" to "Build clean structured PDF forms with labels, lines, and fields."),
            "edit_pdf_forms" to ("Edit PDF Forms" to "Modify existing form text overlays and field placement."),
            "form_text_fields" to ("Text Fields" to "Add styled text input boxes to your PDF layout."),
            "form_checkbox" to ("Checkbox" to "Insert interactive-style checked or unchecked boxes onto pages."),
            "form_radio_buttons" to ("Radio Buttons" to "Add clean single-choice radio option groups to forms."),
            "form_dropdown_fields" to ("Dropdown Fields" to "Add selection field boxes with default choice labels."),
            "form_date_fields" to ("Date Fields" to "Insert formatted date stamps and date boxes onto forms."),
            "form_signature_fields" to ("Digital Signature Fields" to "Place dedicated signature lines and authorization blocks."),
            "export_form_data" to ("Export Form Data" to "Export filled form entries cleanly into JSON/CSV summary."),
            "import_form_data" to ("Import Form Data" to "Populate form templates quickly from structured key-value text."),
            "create_fillable_pdf" to ("Create Fillable PDF" to "Generate clean ready-to-fill application or intake form PDFs."),
            "flatten_pdf_forms" to ("Flatten PDF Forms" to "Lock filled form entries permanently into non-editable PDF pages."),
        ).forEach { (id, pair) ->
            val (name, desc) = pair
            add(
                pdfTool(
                    id = id,
                    name = name,
                    category = PdfCategory.FORMS,
                    subGroup = "Forms Workspace",
                    desc = desc,
                    formats = listOf("PDF", "JSON"),
                    kind = ToolExecutionKind.PDF_FORMS_OPS,
                    keywords = listOf("form", "fill", "checkbox", "field"),
                    popular = id == "fill_pdf_forms",
                ),
            )
        }

        // ============================================================
        // H. PDF READER & VIEWER (All 16 PRD Tools)
        // ============================================================
        listOf(
            "pdf_viewer" to ("PDF Viewer" to "Fast crisp local PDF viewer with pinch zoom and page scrubber."),
            "pdf_reader" to ("PDF Reader" to "Distraction-free reading mode with dark theme and bookmarks."),
            "pdf_fullscreen" to ("Full Screen" to "Immersive edge-to-edge document viewing mode."),
            "pdf_search_text" to ("Search Text" to "Locate keywords inside your PDF document quickly."),
            "pdf_find_replace" to ("Find & Replace" to "Locate terms and generate an updated text-replaced PDF copy."),
            "pdf_zoom" to ("Zoom In / Out" to "Inspect fine print and blueprints with smooth 400% zoom."),
            "pdf_page_nav" to ("Page Navigation" to "Jump directly to any page number or browse thumbnail strips."),
            "pdf_single_page" to ("Single Page View" to "Focus on one crisp page at a time with swipe navigation."),
            "pdf_two_page" to ("Two Page View" to "Side-by-side book spread layout ideal for tablets and foldables."),
            "pdf_continuous_scroll" to ("Continuous Scroll" to "Fluid vertical scrolling across every page of your PDF."),
            "pdf_dark_mode" to ("Dark Mode" to "Smart inverted luminance dark reading mode for late-night study."),
            "print_pdf" to ("Print PDF" to "Send your PDF directly to Android Print Service / AirPrint printers."),
            "download_save_pdf" to ("Download / Save" to "Save a local copy directly into your Downloads directory."),
            "share_pdf" to ("Share PDF" to "Share PDF documents securely via Android Share Sheet."),
            "read_aloud_pdf" to ("Read Aloud" to "Listen to document text hands-free using on-device Text-to-Speech."),
            "presentation_mode" to ("Presentation Mode" to "Present PDF slides full-screen with crisp tap-to-advance controls."),
        ).forEach { (id, pair) ->
            val (name, desc) = pair
            add(
                pdfTool(
                    id = id,
                    name = name,
                    category = PdfCategory.READER_VIEWER,
                    subGroup = "Reader & Presentation",
                    desc = desc,
                    formats = listOf("PDF"),
                    kind = ToolExecutionKind.PDF_READER_VIEWER,
                    keywords = listOf("read", "view", "open", "print", "speak", "slides"),
                    popular = id in setOf("pdf_viewer", "read_aloud_pdf", "print_pdf"),
                ),
            )
        }

        // ============================================================
        // I. PDF REPAIR & VALIDATION (All 10 PRD Tools)
        // ============================================================
        listOf(
            "repair_corrupted_pdf" to ("Repair Corrupted PDF" to "Best-effort local recovery rebuilding readable pages into a healthy PDF."),
            "validate_pdf" to ("Validate PDF" to "Check PDF header, EOF trailer, cross-reference markers, and renderability."),
            "compare_two_pdfs" to ("Compare Two PDFs" to "Compare page counts, file sizes, hashes, and visual page previews side by side."),
            "check_pdf_version" to ("Check PDF Version" to "Inspect exact PDF specification header (1.4, 1.7, 2.0) and structure."),
            "check_pdfa_compliance" to ("Check PDF/A Compliance" to "Best-effort inspection for archival PDF/A metadata and structure markers."),
            "check_pdfua_accessibility" to ("Check PDF/UA Accessibility" to "Audit structural tagging and accessibility readiness indicators."),
            "check_pdf_metadata" to ("Check PDF Metadata" to "Inspect embedded Info dictionary, Producer, Creator, and dates."),
            "verify_pdf_integrity" to ("Verify PDF Integrity" to "Compute SHA-256 digest and confirm clean page rendering without errors."),
            "check_digital_certificates" to ("Check Digital Certificates" to "Scan PDF byte stream for ByteRange / Sig digital certificate entries."),
            "validate_pdf_signatures" to ("Validate PDF Signatures" to "Best-effort check of signature blocks and document tamper indicators."),
        ).forEach { (id, pair) ->
            val (name, desc) = pair
            add(
                pdfTool(
                    id = id,
                    name = name,
                    category = PdfCategory.REPAIR_VALIDATION,
                    subGroup = "Diagnostics & Validation",
                    desc = desc,
                    formats = listOf("PDF"),
                    kind = ToolExecutionKind.PDF_REPAIR_VALIDATE,
                    keywords = listOf("repair", "fix", "validate", "compare", "check", "verify"),
                    multi = id == "compare_two_pdfs",
                ),
            )
        }

        // ============================================================
        // J. AI PDF TOOLS (All 20 PRD Tools — Powered by Firebase AI Logic)
        // ============================================================
        listOf(
            "ai_chat_pdf" to ("Chat with PDF" to "Have a multi-turn conversation with your PDF document using AI."),
            "ai_pdf_summarizer" to ("AI PDF Summarizer" to "Generate executive summaries, bullet digests, and TL;DR takeaways."),
            "ai_qa_pdf" to ("AI Question Answer" to "Ask specific questions and get cited answers straight from your PDF."),
            "ai_pdf_translator" to ("AI PDF Translator" to "Translate document pages cleanly into Hindi, English, Spanish & more."),
            "ai_doc_explainer" to ("AI Document Explainer" to "Break down dense legal, technical, or academic PDFs into plain language."),
            "ai_key_points" to ("AI Key Points Extractor" to "Pull out every critical metric, action item, and headline takeaway."),
            "ai_notes_generator" to ("AI Notes Generator" to "Turn lengthy chapters into crisp structured study notes."),
            "ai_flashcards" to ("AI Flashcards Generator" to "Generate Q&A study flashcards automatically from your PDF."),
            "ai_quiz_generator" to ("AI Quiz Generator" to "Create interactive multiple-choice practice quizzes from document material."),
            "ai_table_extractor" to ("AI Table Extractor" to "Extract complex visual tables from PDFs into clean Markdown/CSV."),
            "ai_doc_comparison" to ("AI Document Comparison" to "Compare two PDFs to spot subtle clause, number, and text differences."),
            "ai_doc_classification" to ("AI Document Classification" to "Automatically classify document type, domain, urgency, and topics."),
            "ai_data_extraction" to ("AI Data Extraction" to "Extract structured dates, names, amounts, and invoice fields cleanly."),
            "ai_doc_search" to ("AI Document Search" to "Perform semantic meaning-based search across document concepts."),
            "ai_doc_rewriting" to ("AI Document Rewriting" to "Rewrite sections into clearer, more concise, or formal language."),
            "ai_grammar_checker" to ("AI Grammar Checker" to "Audit PDF text for grammar, spelling, clarity, and tone improvements."),
            "ai_pdf_to_audio" to ("AI PDF to Audio" to "Generate a clean spoken audio script and narrate it via Text-to-Speech."),
            "ai_study_assistant" to ("AI Study Assistant" to "Personal exam coach with summaries, concepts, and practice questions."),
            "ai_doc_insights" to ("AI Document Insights" to "Uncover risks, key themes, sentiment, and strategic insights."),
            "ai_multi_pdf_analysis" to ("AI Multiple PDF Analysis" to "Synthesize insights and cross-reference themes across multiple PDFs."),
        ).forEach { (id, pair) ->
            val (name, desc) = pair
            add(
                pdfTool(
                    id = id,
                    name = name,
                    category = PdfCategory.AI_PDF,
                    subGroup = "Firebase AI Studio",
                    desc = desc,
                    formats = listOf("PDF"),
                    kind = ToolExecutionKind.AI_PDF_TOOL,
                    keywords = listOf("ai", "smart", "chat", "summary", "translate", "study"),
                    privacy = ProcessingPrivacy.ONLINE_AI,
                    popular = id in setOf("ai_chat_pdf", "ai_pdf_summarizer", "ai_pdf_translator"),
                    isNew = id in setOf("ai_chat_pdf", "ai_flashcards", "ai_multi_pdf_analysis"),
                    multi = id in setOf("ai_doc_comparison", "ai_multi_pdf_analysis"),
                ),
            )
        }

        // ============================================================
        // K. EXTENDED PDF STUDIO & PRINTABLE GENERATORS (15 New Tools)
        // ============================================================
        add(
            pdfTool(
                id = "pdf_blank_page_remover",
                name = "Blank Page Remover",
                category = PdfCategory.PAGE_MANAGEMENT,
                subGroup = "Page Operations",
                desc = "Automatically detect near-white empty pages and export a clean trimmed PDF.",
                formats = listOf("PDF"),
                kind = ToolExecutionKind.PDF_PAGE_OPS,
                keywords = listOf("blank", "empty page", "clean", "trim", "remove blank"),
                popular = true,
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_split_even_odd",
                name = "Split Odd / Even Pages",
                category = PdfCategory.PAGE_MANAGEMENT,
                subGroup = "Page Operations",
                desc = "Extract only Odd (1,3,5…) or Even (2,4,6…) pages for duplex printing workflows.",
                formats = listOf("PDF"),
                kind = ToolExecutionKind.PDF_PAGE_OPS,
                keywords = listOf("odd", "even", "duplex", "split pages"),
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_n_up_2page",
                name = "2-Up Pages per Sheet",
                category = PdfCategory.PAGE_MANAGEMENT,
                subGroup = "Page Operations",
                desc = "Place 2 PDF pages side-by-side onto landscape A4 sheets to save paper when printing.",
                formats = listOf("PDF", "A4"),
                kind = ToolExecutionKind.PDF_PAGE_OPS,
                keywords = listOf("2-up", "nup", "two pages", "sheet", "handout"),
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_mirror_flip",
                name = "Mirror / Flip PDF Pages",
                category = PdfCategory.PAGE_MANAGEMENT,
                subGroup = "Page Operations",
                desc = "Flip PDF pages horizontally or vertically for iron-on transfers & reverse prints.",
                formats = listOf("PDF"),
                kind = ToolExecutionKind.PDF_PAGE_OPS,
                keywords = listOf("mirror", "flip", "reverse", "reflect"),
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_split_half_page",
                name = "Split Half-Page / Booklet",
                category = PdfCategory.PAGE_MANAGEMENT,
                subGroup = "Page Operations",
                desc = "Slice double-page book scans down the center fold into clean individual portrait pages.",
                formats = listOf("PDF"),
                kind = ToolExecutionKind.PDF_PAGE_OPS,
                keywords = listOf("half page", "booklet", "double spread", "center split"),
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_poster_tile_splitter",
                name = "Poster 2×2 Tile Splitter",
                category = PdfCategory.PAGE_MANAGEMENT,
                subGroup = "Page Operations",
                desc = "Tile any PDF page into 4 crisp A4 quadrant sheets for oversized wall poster printing.",
                formats = listOf("PDF", "POSTER"),
                kind = ToolExecutionKind.PDF_PAGE_OPS,
                keywords = listOf("poster", "tile", "2x2", "wall print", "enlarge"),
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_margins_adder",
                name = "Add Page Margins",
                category = PdfCategory.EDITORS,
                subGroup = "Editing Workspace",
                desc = "Add balanced whitespace borders around cramped PDF pages for binding & note-taking.",
                formats = listOf("PDF"),
                kind = ToolExecutionKind.PDF_EDIT_OVERLAY,
                keywords = listOf("margin", "padding", "border", "whitespace", "binding"),
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_bates_numbering",
                name = "Bates Legal Numbering",
                category = PdfCategory.EDITORS,
                subGroup = "Editing Workspace",
                desc = "Stamp sequential Bates IDs (e.g. EXH-0001) on every page for legal & audit filings.",
                formats = listOf("PDF"),
                kind = ToolExecutionKind.PDF_EDIT_OVERLAY,
                keywords = listOf("bates", "legal", "stamp", "sequence", "exhibits"),
                popular = true,
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_sepia_reading_tint",
                name = "Sepia Eye-Care PDF Tint",
                category = PdfCategory.EDITORS,
                subGroup = "Editing Workspace",
                desc = "Re-tone harsh white PDFs into warm Kindle-style sepia paper to reduce eye strain.",
                formats = listOf("PDF"),
                kind = ToolExecutionKind.PDF_EDIT_OVERLAY,
                keywords = listOf("sepia", "warm tint", "eye care", "ebook", "night read"),
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_high_contrast_boost",
                name = "High-Contrast Print Boost",
                category = PdfCategory.EDITORS,
                subGroup = "Editing Workspace",
                desc = "Darken faded ink & faint pencil scans into sharp high-contrast pages before printing.",
                formats = listOf("PDF"),
                kind = ToolExecutionKind.PDF_EDIT_OVERLAY,
                keywords = listOf("contrast", "darken", "faded scan", "sharp print", "boost"),
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_word_stats",
                name = "PDF Page & Word Inspector",
                category = PdfCategory.SCANNER_OCR,
                subGroup = "Scanner & Text",
                desc = "Inspect page dimensions, total word & character counts, reading time & file density.",
                formats = listOf("PDF", "TXT"),
                kind = ToolExecutionKind.PDF_SCANNER_OCR,
                keywords = listOf("word count", "stats", "reading time", "inspect", "page size"),
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_grid_lined_paper_gen",
                name = "Printable Grid / Ruled Paper",
                category = PdfCategory.CONVERTERS,
                subGroup = "Print Templates",
                desc = "Generate crisp multi-page A4 Ruled, Graph Grid, or Dot-Grid notebook PDFs instantly.",
                formats = listOf("PDF", "A4"),
                kind = ToolExecutionKind.DOC_TEXT_TO_PDF,
                keywords = listOf("grid paper", "ruled paper", "dot grid", "notebook", "printable", "a4"),
                popular = true,
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_invoice_receipt_maker",
                name = "GST Invoice / Receipt PDF",
                category = PdfCategory.CONVERTERS,
                subGroup = "Print Templates",
                desc = "Create clean tax invoices and customer payment receipts as print-ready A4 PDFs offline.",
                formats = listOf("PDF", "GST", "INVOICE"),
                kind = ToolExecutionKind.DOC_TEXT_TO_PDF,
                keywords = listOf("invoice", "receipt", "gst", "bill", "maker", "payment"),
                popular = true,
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_certificate_maker",
                name = "Certificate PDF Generator",
                category = PdfCategory.CONVERTERS,
                subGroup = "Print Templates",
                desc = "Design framed landscape completion & achievement certificates as instant vector PDFs.",
                formats = listOf("PDF", "A4"),
                kind = ToolExecutionKind.DOC_TEXT_TO_PDF,
                keywords = listOf("certificate", "award", "diploma", "achievement", "maker"),
                isNew = true,
            ),
        )
        add(
            pdfTool(
                id = "pdf_resume_layout_builder",
                name = "Clean Resume PDF Builder",
                category = PdfCategory.CONVERTERS,
                subGroup = "Print Templates",
                desc = "Generate an ATS-friendly single-page A4 resume PDF from your name, role & skills.",
                formats = listOf("PDF", "CV"),
                kind = ToolExecutionKind.DOC_TEXT_TO_PDF,
                keywords = listOf("resume", "cv", "biodata", "ats", "job"),
                isNew = true,
            ),
        )
    } }
}
