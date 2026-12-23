package com.example.ui.navigation

import android.content.Intent
import android.net.Uri
import com.example.data.model.MainTab
import com.example.data.model.PdfCategory
import com.example.data.model.ToolWorkspace
import com.example.data.registry.ToolCatalog
import java.util.Locale

/**
 * Strongly-typed navigation targets resolved from custom `fasynq://` deep links.
 */
sealed interface DeepLinkDestination {
    data object Home : DeepLinkDestination
    data class WorkspaceTab(val tab: MainTab) : DeepLinkDestination
    data class PdfCategoryScreen(val category: PdfCategory) : DeepLinkDestination
    data class Tool(val toolId: String, val parentTab: MainTab) : DeepLinkDestination
}

/**
 * Centralized, crash-safe, and extensible router for Fasynq custom deep links (`fasynq://...`).
 *
 * Core routes:
 * - `fasynq://home` -> Home Dashboard
 * - `fasynq://pdf` -> PDF Tools tab
 * - `fasynq://pdf/compress` -> PDF Compress tool
 * - `fasynq://image` -> Image Tools tab
 * - `fasynq://image/bg-remover` -> PG Remover
 * - `fasynq://account` -> Account / Settings screen
 *
 * All malformed, empty, or unsupported `fasynq://` links fall back safely to [DeepLinkDestination.Home].
 * No referral links or referral code logic are supported or processed.
 */
object DeepLinkRouter {

    const val SCHEME: String = "fasynq"
    private const val MAX_URI_LENGTH: Int = 512

    private val SAFE_TOKEN_REGEX = Regex("^[a-z0-9_-]{1,64}$")

    /**
     * Extensible PDF sub-route table (`fasynq://pdf/<slug>` -> catalog tool ID).
     * Add future PDF tool deep links here in one place.
     */
    private val pdfToolSlugMap: Map<String, String> = mapOf(
        "compress" to "compress_pdf",
        "merge" to "merge_pdf",
        "batch-merge" to "batch_merge_pdf",
        "split" to "split_pdf",
        "scan" to "scan_to_pdf",
        "ocr" to "ocr_scanner",
        "watermark" to "add_watermark",
        "metadata" to "edit_metadata",
        "viewer" to "pdf_viewer",
        "reader" to "pdf_viewer",
        "notes" to "quick_notes_pdf",
        "scanner-pro" to "doc_scanner_pro",
        "ai-assistant" to "ai_doc_assistant",
        "workflow" to "workflow_studio",
    )

    /**
     * Extensible Image sub-route table (`fasynq://image/<slug>` -> catalog tool ID).
     * Add future Image tool deep links here in one place.
     */
    private val imageToolSlugMap: Map<String, String> = mapOf(
        "bg-remover" to "pg_remover",
        "pg-remover" to "pg_remover",
        "background-remover" to "pg_remover",
        "compress" to "image_compressor",
        "resize" to "image_resizer",
        "crop" to "image_cropper",
        "text-editor" to "in_image_text_editor",
        "exam-resizer" to "exam_photo_resizer",
        "qr" to "qr_barcode_studio",
        "qr-barcode" to "qr_barcode_studio",
        "ocr" to "instant_copy_ocr",
        "copy-text" to "instant_copy_ocr",
        "word-counter" to "text_case_word_counter",
        "case-converter" to "text_case_word_counter",
        "text-counter" to "text_case_word_counter",
        "calculator" to "quick_calculator",
        "passport-sheet" to "passport_sheet_maker",
        "batch" to "batch_file_processor",
        "workflow" to "workflow_studio",
    )

    /**
     * Returns `true` when [scheme] matches `fasynq` (case-insensitive).
     */
    fun isFasynqScheme(scheme: String?): Boolean =
        scheme != null && scheme.equals(SCHEME, ignoreCase = true)

    /**
     * Parses an incoming Android [Intent].
     * Returns `null` for non-deep-link intents (such as standard `ACTION_MAIN` launcher starts).
     * Returns a resolved [DeepLinkDestination] (falling back to [DeepLinkDestination.Home] on any
     * invalid/unknown `fasynq://` URI) for incoming `ACTION_VIEW` deep links.
     */
    fun parseIntent(intent: Intent?): DeepLinkDestination? {
        if (intent == null) return null
        if (intent.action != Intent.ACTION_VIEW) return null
        val data = intent.data ?: return null
        if (!isFasynqScheme(data.scheme)) return null
        return parseUri(data)
    }

    /**
     * Safely parses an Android [Uri] into a [DeepLinkDestination].
     * Never throws; invalid or unsupported links fall back to [DeepLinkDestination.Home].
     */
    fun parseUri(uri: Uri?): DeepLinkDestination {
        if (uri == null) return DeepLinkDestination.Home
        return runCatching { parse(uri.toString()) }
            .getOrDefault(DeepLinkDestination.Home)
    }

    /**
     * Pure-Kotlin, crash-safe parser for `fasynq://` deep link strings.
     * Supports case-insensitive scheme/host/path matching, safely strips query strings and fragments,
     * validates against malformed or path-traversal inputs, and falls back to [DeepLinkDestination.Home].
     */
    fun parse(rawUri: String?): DeepLinkDestination = runCatching {
        val trimmed = rawUri?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > MAX_URI_LENGTH) {
            return@runCatching DeepLinkDestination.Home
        }
        if (trimmed.any { it.isISOControl() }) {
            return@runCatching DeepLinkDestination.Home
        }

        val schemeDelimiter = trimmed.indexOf(':')
        if (schemeDelimiter <= 0) {
            return@runCatching DeepLinkDestination.Home
        }
        val scheme = trimmed.substring(0, schemeDelimiter)
        if (!isFasynqScheme(scheme)) {
            return@runCatching DeepLinkDestination.Home
        }

        // Extract remainder after "fasynq:" and strip optional "//"
        var remainder = trimmed.substring(schemeDelimiter + 1)
        if (remainder.startsWith("//")) {
            remainder = remainder.substring(2)
        } else {
            // Require standard custom-scheme authority form `fasynq://...`
            return@runCatching DeepLinkDestination.Home
        }

        // Safely strip fragment (#...) and query (?...) without throwing on malformed encodings
        val fragmentIdx = remainder.indexOf('#')
        if (fragmentIdx >= 0) {
            remainder = remainder.substring(0, fragmentIdx)
        }
        val queryIdx = remainder.indexOf('?')
        if (queryIdx >= 0) {
            remainder = remainder.substring(0, queryIdx)
        }

        // Reject userinfo/port spoofing characters or backslashes before splitting
        if (remainder.isEmpty() || remainder.contains('@') || remainder.contains('\\') || remainder.contains(':')) {
            return@runCatching DeepLinkDestination.Home
        }

        val slashIdx = remainder.indexOf('/')
        val rawHost = if (slashIdx >= 0) remainder.substring(0, slashIdx) else remainder
        val rawPath = if (slashIdx >= 0) remainder.substring(slashIdx + 1) else ""

        val host = rawHost.lowercase(Locale.ROOT)
        if (!SAFE_TOKEN_REGEX.matches(host)) {
            return@runCatching DeepLinkDestination.Home
        }

        val pathSegments = rawPath
            .split('/')
            .filter { it.isNotEmpty() }
            .map { it.lowercase(Locale.ROOT) }

        // Block path traversal or non-whitelisted characters in any segment
        if (pathSegments.any { it == "." || it == ".." || !SAFE_TOKEN_REGEX.matches(it) }) {
            return@runCatching DeepLinkDestination.Home
        }

        resolveRoute(host = host, pathSegments = pathSegments)
    }.getOrDefault(DeepLinkDestination.Home)

    private fun resolveRoute(
        host: String,
        pathSegments: List<String>,
    ): DeepLinkDestination {
        return when (host) {
            "home", "dashboard" -> {
                DeepLinkDestination.Home
            }

            "pdf" -> {
                if (pathSegments.isEmpty()) {
                    DeepLinkDestination.WorkspaceTab(MainTab.SUBSCRIPTION)
                } else if (pathSegments.size == 1) {
                    resolvePdfSubRoute(pathSegments[0])
                } else {
                    DeepLinkDestination.Home
                }
            }

            "image", "images" -> {
                if (pathSegments.isEmpty()) {
                    DeepLinkDestination.WorkspaceTab(MainTab.SUBSCRIPTION)
                } else if (pathSegments.size == 1) {
                    resolveImageSubRoute(pathSegments[0])
                } else {
                    DeepLinkDestination.Home
                }
            }

            "account", "settings" -> {
                if (pathSegments.isEmpty()) {
                    DeepLinkDestination.WorkspaceTab(MainTab.ACCOUNT)
                } else {
                    DeepLinkDestination.Home
                }
            }

            else -> DeepLinkDestination.Home
        }
    }

    private fun resolvePdfSubRoute(slug: String): DeepLinkDestination {
        val mappedToolId = pdfToolSlugMap[slug]
        if (mappedToolId != null && ToolCatalog.getById(mappedToolId) != null) {
            return DeepLinkDestination.Tool(toolId = mappedToolId, parentTab = MainTab.HOME)
        }
        // Extensible direct catalog lookup by normalized tool ID (e.g., `merge_pdf` or `merge-pdf`)
        val normalizedId = slug.replace('-', '_')
        val catalogTool = ToolCatalog.getById(normalizedId)
        if (catalogTool != null && catalogTool.workspace == ToolWorkspace.PDF) {
            return DeepLinkDestination.Tool(toolId = catalogTool.id, parentTab = MainTab.HOME)
        }
        return DeepLinkDestination.Home
    }

    private fun resolveImageSubRoute(slug: String): DeepLinkDestination {
        val mappedToolId = imageToolSlugMap[slug]
        if (mappedToolId != null && ToolCatalog.getById(mappedToolId) != null) {
            return DeepLinkDestination.Tool(toolId = mappedToolId, parentTab = MainTab.HOME)
        }
        // Extensible direct catalog lookup by normalized tool ID (e.g., `image_cropper` or `image-cropper`)
        val normalizedId = slug.replace('-', '_')
        val catalogTool = ToolCatalog.getById(normalizedId)
        if (catalogTool != null && catalogTool.workspace == ToolWorkspace.IMAGE) {
            return DeepLinkDestination.Tool(toolId = catalogTool.id, parentTab = MainTab.HOME)
        }
        return DeepLinkDestination.Home
    }
}
