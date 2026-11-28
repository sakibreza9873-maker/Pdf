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
            name = "PG Remover",
            shortName = "PG Remover",
            description = "Precision one-click background removal with manual Erase/Restore brush, feather smoothing, studio templates & HD PNG export.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.PG_REMOVER,
            subGroup = "Featured Studio",
            supportedFormats = listOf("JPG", "PNG", "WEBP", "HEIC"),
            keywords = listOf("pg", "pg remover", "bg remover", "background remover", "cutout", "transparent", "png", "erase", "remove background"),
            privacy = ProcessingPrivacy.ON_DEVICE,
            executionKind = ToolExecutionKind.PG_REMOVER_STUDIO,
            isPopular = true,
            isNew = true,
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
            description = "Snap or pick any photo to extract and auto-copy clean text offline with one-tap PDF export.",
            workspace = ToolWorkspace.IMAGE,
            imageCategory = ImageCategory.IMAGE_UTILITIES,
            subGroup = "Smart Utilities",
            supportedFormats = listOf("JPG", "PNG", "TXT", "PDF"),
            keywords = listOf("copy text", "ocr", "extract text", "image to text", "instant copy", "clipboard"),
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
    )
}

object ToolCatalog {
    val allTools: List<ToolDefinition> by lazy {
        ImageToolRegistry.allImageTools + PdfToolRegistry.allPdfTools
    }

    private val byId: Map<String, ToolDefinition> by lazy {
        allTools.associateBy { it.id }
    }

    fun getById(id: String): ToolDefinition? = byId[id]

    fun pdfToolsByCategory(category: PdfCategory): List<ToolDefinition> =
        PdfToolRegistry.allPdfTools.filter { it.pdfCategory == category }

    fun imageToolsByCategory(category: ImageCategory): List<ToolDefinition> =
        ImageToolRegistry.allImageTools.filter { it.imageCategory == category }

    fun defaultPopularTools(): List<ToolDefinition> =
        allTools.filter { it.isPopular }

    fun popularToolsRanked(usageCounts: Map<String, Int>): List<ToolDefinition> {
        val base = defaultPopularTools()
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
        "image" to listOf("image", "photo", "pic", "picture", "jpg", "jpeg", "png", "webp", "pg remover", "cutout", "background", "collage", "crop", "resize", "watermark"),
        "photo" to listOf("photo", "image", "jpg", "png", "webp", "pg remover", "cutout", "crop", "resize", "compress", "collage", "editor"),
        "picture" to listOf("picture", "photo", "image", "jpg", "png", "webp"),
        "bg" to listOf("bg", "background", "pg remover", "cutout", "transparent", "erase", "png"),
        "background" to listOf("background", "bg", "pg remover", "cutout", "transparent", "erase"),
        "cutout" to listOf("cutout", "pg remover", "background", "transparent", "png"),
        "remove" to listOf("remove", "pg remover", "erase", "delete", "background", "password", "unlock", "redact"),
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
        "text" to listOf("text", "in-image text", "replace text", "ocr", "copy text", "notes", "txt"),
        "note" to listOf("note", "notes", "quick notes", "memo", "checklist", "pdf"),
        "calc" to listOf("calc", "calculator", "math", "dpi", "kb", "mb"),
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

        val workspaceLabel = if (tool.workspace == ToolWorkspace.IMAGE) "Image" else "PDF"
        return "Match · $workspaceLabel"
    }

    fun search(query: String, workspaceFilter: ToolWorkspace? = null): List<ToolDefinition> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return emptyList()
        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        val expandedPerToken = tokens.map { it to expandTokenAliases(it) }

        val pool = if (workspaceFilter == null) allTools else allTools.filter { it.workspace == workspaceFilter }

        return pool.mapNotNull { tool ->
            val nameLower = tool.name.lowercase()
            val descLower = tool.description.lowercase()
            val workspaceLower = tool.workspace.name.lowercase()
            val categoryLower = (tool.pdfCategory?.title ?: tool.imageCategory?.title ?: "").lowercase()
            val subGroupLower = tool.subGroup.lowercase()
            val formatsLower = tool.supportedFormats.joinToString(" ").lowercase()
            val kwLower = tool.keywords.joinToString(" ").lowercase()
            val searchableBlob = "$nameLower $workspaceLower $categoryLower $subGroupLower $formatsLower $kwLower $descLower"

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
                    nameLower.contains(alias) ||
                        workspaceLower.contains(alias) ||
                        categoryLower.contains(alias) ||
                        formatsLower.contains(alias) ||
                        kwLower.contains(alias) ||
                        descLower.contains(alias)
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
    }

    val highDemandUtilityIds: List<String> = listOf(
        "in_image_text_editor",
        "exam_photo_resizer",
        "qr_barcode_studio",
        "instant_copy_ocr",
        "quick_notes_pdf",
        "quick_calculator",
    )

    fun highDemandUtilities(): List<ToolDefinition> =
        highDemandUtilityIds.mapNotNull { byId[it] }

    val searchSuggestions: List<String> = listOf(
        "Image",
        "PG Remover",
        "In-Image Text",
        "Exam Photo",
        "QR & Barcode",
        "Compress PDF",
        "Copy Text",
        "Notes to PDF",
        "Calculator",
    )
}
