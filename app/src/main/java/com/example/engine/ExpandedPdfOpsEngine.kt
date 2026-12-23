package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Real on-device PDF transformation + A4 template generator engine
 * for all 27 expanded PDF tools (`pdf_*`).
 */
object ExpandedPdfOpsEngine {

    private const val A4_W = 595
    private const val A4_H = 842

    val expandedPdfTransformIds: Set<String> = setOf(
        "pdf_reverse_odd_pages",
        "pdf_duplicate_every_page",
        "pdf_n_up_4page_grid",
        "pdf_handout_notes_lines",
        "pdf_booklet_half_fold",
        "pdf_crop_half_top",
        "pdf_crop_half_bottom",
        "pdf_grayscale_ink_saver",
        "pdf_invert_night_reader",
        "pdf_stamp_confidential_band",
        "pdf_stamp_draft_copy",
        "pdf_stamp_paid_verified",
        "pdf_blue_blueprint_tint",
        "pdf_warm_cream_ebook",
    )

    val expandedNoInputGeneratorIds: Set<String> = setOf(
        "pdf_gen_cornell_notes",
        "pdf_gen_weekly_planner",
        "pdf_gen_daily_timeblock",
        "pdf_gen_habit_30day_grid",
        "pdf_gen_music_staff_sheet",
        "pdf_gen_isometric_dot_grid",
        "pdf_gen_meeting_minutes",
        "pdf_gen_rent_receipt",
        "pdf_gen_packing_checklist",
        "pdf_gen_flashcard_cutsheet",
        "pdf_gen_expense_ledger",
        "pdf_gen_project_brief",
        "pdf_gen_exam_omr_sheet",
    )

    val allExpandedPdfIds: Set<String> = expandedPdfTransformIds + expandedNoInputGeneratorIds

    fun isExpandedPdfTool(toolId: String): Boolean = toolId in allExpandedPdfIds
    fun isNoInputGenerator(toolId: String): Boolean = toolId in expandedNoInputGeneratorIds

    suspend fun execute(
        context: Context,
        toolId: String,
        uris: List<Uri>,
        overlayText: String = "",
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): PdfProcessResult = withContext(Dispatchers.IO) {
        if (toolId in expandedNoInputGeneratorIds) {
            return@withContext generateTemplatePdf(context, toolId, overlayText, onProgress)
        }
        require(uris.isNotEmpty()) { "Select a PDF file first." }
        val uri = uris.first()
        val beforeBytes = FileExportHelper.getFileSizeBytes(context, uri)
        val tempIn = PdfProcessingEngine.copyUriToTempFile(context, uri, "pdf")
        try {
            transformPdf(context, toolId, tempIn, beforeBytes, onProgress)
        } finally {
            runCatching { tempIn.delete() }
        }
    }

    private fun transformPdf(
        context: Context,
        toolId: String,
        inputFile: File,
        beforeBytes: Long,
        onProgress: (Float, String) -> Unit,
    ): PdfProcessResult {
        val doc = PdfDocument()
        val previews = mutableListOf<Bitmap>()
        var outPageNum = 0
        try {
            ParcelFileDescriptor.open(inputFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount
                    require(count > 0) { "PDF has zero readable pages." }
                    when (toolId) {
                        "pdf_n_up_4page_grid" -> {
                            val chunks = (0 until count).chunked(4)
                            chunks.forEachIndexed { cIdx, group ->
                                onProgress((cIdx + 0.4f) / max(1, chunks.size), "Composing 4-Up sheet ${cIdx + 1}…")
                                outPageNum++
                                val pInfo = PdfDocument.PageInfo.Builder(A4_W, A4_H, outPageNum).create()
                                val page = doc.startPage(pInfo)
                                val cv = page.canvas
                                cv.drawColor(Color.WHITE)
                                val cw = A4_W / 2f
                                val ch = A4_H / 2f
                                group.forEachIndexed { slot, srcIdx ->
                                    renderer.openPage(srcIdx).use { src ->
                                        val bmp = renderPage(src, 780)
                                        val col = slot % 2
                                        val row = slot / 2
                                        val box = RectF(col * cw + 12f, row * ch + 12f, (col + 1) * cw - 12f, (row + 1) * ch - 12f)
                                        drawFitBitmap(cv, bmp, box, null)
                                        bmp.recycle()
                                    }
                                }
                                if (previews.size < 3) {
                                    // Render quick preview on finish after flush via file later or snapshot small
                                }
                                doc.finishPage(page)
                            }
                        }

                        "pdf_booklet_half_fold" -> {
                            val padded = if (count % 2 == 0) count else count + 1
                            var lo = 0
                            var hi = padded - 1
                            while (lo < hi) {
                                outPageNum++
                                val pInfo = PdfDocument.PageInfo.Builder(A4_H, A4_W, outPageNum).create()
                                val page = doc.startPage(pInfo)
                                val cv = page.canvas
                                cv.drawColor(Color.WHITE)
                                listOf(hi, lo).forEachIndexed { slot, idx ->
                                    if (idx in 0 until count) {
                                        renderer.openPage(idx).use { src ->
                                            val bmp = renderPage(src, 900)
                                            val left = slot * (A4_H / 2f) + 12f
                                            drawFitBitmap(cv, bmp, RectF(left, 14f, left + (A4_H / 2f) - 24f, A4_W - 14f), null)
                                            bmp.recycle()
                                        }
                                    }
                                }
                                doc.finishPage(page)
                                lo++; hi--
                            }
                        }

                        else -> {
                            val order: List<Int> = when (toolId) {
                                "pdf_reverse_odd_pages" -> (count - 1 downTo 0).toList()
                                "pdf_duplicate_every_page" -> (0 until count).flatMap { listOf(it, it) }
                                else -> (0 until count).toList()
                            }
                            order.forEachIndexed { idx, srcIdx ->
                                onProgress((idx + 0.4f) / max(1, order.size), "Processing page ${idx + 1} of ${order.size}…")
                                renderer.openPage(srcIdx).use { src ->
                                    val bmp = renderPage(src, 1180)
                                    outPageNum++
                                    val outW = A4_W
                                    val outH = if (toolId == "pdf_crop_half_top" || toolId == "pdf_crop_half_bottom") A4_H / 2 else A4_H
                                    val pInfo = PdfDocument.PageInfo.Builder(outW, outH, outPageNum).create()
                                    val page = doc.startPage(pInfo)
                                    val cv = page.canvas
                                    drawTransformedPage(cv, bmp, toolId, outW.toFloat(), outH.toFloat())
                                    doc.finishPage(page)
                                    bmp.recycle()
                                }
                            }
                        }
                    }
                }
            }
            val outFile = FileExportHelper.createTempFile(context, "fasynq_${toolId}", "pdf")
            FileOutputStream(outFile).use { doc.writeTo(it) }
            val (finalPages, renderedPreviews) = PdfProcessingEngine.renderPdfFilePages(outFile, maxPages = 4, targetWidth = 480)
            previews.addAll(renderedPreviews)
            onProgress(1f, "Done")
            return PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = beforeBytes,
                afterSizeBytes = outFile.length(),
                pageCount = finalPages,
                summaryReport = "$finalPages page(s) processed • ${FileExportHelper.formatFileSize(beforeBytes)} → ${FileExportHelper.formatFileSize(outFile.length())}",
            )
        } finally {
            doc.close()
        }
    }

    private fun drawTransformedPage(cv: Canvas, bmp: Bitmap, toolId: String, pw: Float, ph: Float) {
        when (toolId) {
            "pdf_handout_notes_lines" -> {
                cv.drawColor(Color.WHITE)
                drawFitBitmap(cv, bmp, RectF(24f, 24f, pw - 24f, ph * 0.50f), null)
                val linePaint = Paint().apply { color = Color.rgb(203, 213, 225); strokeWidth = 1f }
                val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0, 95, 85); textSize = 11f; typeface = Typeface.DEFAULT_BOLD }
                cv.drawText("LECTURE NOTES:", 28f, ph * 0.535f, headPaint)
                var y = ph * 0.57f
                while (y < ph - 28f) {
                    cv.drawLine(28f, y, pw - 28f, y, linePaint)
                    y += 26f
                }
            }
            "pdf_crop_half_top" -> {
                cv.drawColor(Color.WHITE)
                val srcRect = Rect(0, 0, bmp.width, bmp.height / 2)
                cv.drawBitmap(bmp, srcRect, RectF(10f, 10f, pw - 10f, ph - 10f), Paint(Paint.FILTER_BITMAP_FLAG))
            }
            "pdf_crop_half_bottom" -> {
                cv.drawColor(Color.WHITE)
                val srcRect = Rect(0, bmp.height / 2, bmp.width, bmp.height)
                cv.drawBitmap(bmp, srcRect, RectF(10f, 10f, pw - 10f, ph - 10f), Paint(Paint.FILTER_BITMAP_FLAG))
            }
            "pdf_grayscale_ink_saver" -> {
                cv.drawColor(Color.WHITE)
                val cm = ColorMatrix().apply { setSaturation(0f) }
                drawFitBitmap(cv, bmp, RectF(0f, 0f, pw, ph), Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(cm) })
            }
            "pdf_invert_night_reader" -> {
                cv.drawColor(Color.rgb(15, 23, 42))
                val inv = ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
                drawFitBitmap(cv, bmp, RectF(0f, 0f, pw, ph), Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = ColorMatrixColorFilter(inv) })
            }
            "pdf_blue_blueprint_tint" -> {
                cv.drawColor(Color.rgb(16, 46, 92))
                val p = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(
                        ColorMatrix(
                            floatArrayOf(
                                -0.35f, 0f, 0f, 0f, 210f,
                                0f, -0.25f, 0f, 0f, 230f,
                                0f, 0f, 0.25f, 0f, 240f,
                                0f, 0f, 0f, 0.92f, 0f,
                            ),
                        ),
                    )
                }
                drawFitBitmap(cv, bmp, RectF(0f, 0f, pw, ph), p)
            }
            "pdf_warm_cream_ebook" -> {
                cv.drawColor(Color.rgb(252, 244, 224))
                val p = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(
                        ColorMatrix(
                            floatArrayOf(
                                1.0f, 0f, 0f, 0f, 0f,
                                0f, 0.96f, 0f, 0f, 0f,
                                0f, 0f, 0.86f, 0f, 0f,
                                0f, 0f, 0f, 1f, 0f,
                            ),
                        ),
                    )
                }
                drawFitBitmap(cv, bmp, RectF(0f, 0f, pw, ph), p)
            }
            "pdf_stamp_confidential_band", "pdf_stamp_draft_copy", "pdf_stamp_paid_verified" -> {
                cv.drawColor(Color.WHITE)
                drawFitBitmap(cv, bmp, RectF(0f, 0f, pw, ph), null)
                val (label, col) = when (toolId) {
                    "pdf_stamp_confidential_band" -> "CONFIDENTIAL" to Color.argb(120, 220, 38, 38)
                    "pdf_stamp_draft_copy" -> "DRAFT REVIEW" to Color.argb(110, 29, 78, 216)
                    else -> "PAID · VERIFIED" to Color.argb(135, 0, 122, 95)
                }
                val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = col
                    textSize = 54f
                    typeface = Typeface.DEFAULT_BOLD
                    textAlign = Paint.Align.CENTER
                }
                val boxP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = col
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                }
                cv.save()
                cv.rotate(-34f, pw / 2f, ph / 2f)
                cv.drawRoundRect(RectF(pw * 0.14f, ph * 0.44f, pw * 0.86f, ph * 0.54f), 10f, 10f, boxP)
                cv.drawText(label, pw / 2f, ph * 0.505f, sp)
                cv.restore()
            }
            else -> {
                cv.drawColor(Color.WHITE)
                drawFitBitmap(cv, bmp, RectF(0f, 0f, pw, ph), null)
            }
        }
    }

    private fun generateTemplatePdf(
        context: Context,
        toolId: String,
        noteText: String,
        onProgress: (Float, String) -> Unit,
    ): PdfProcessResult {
        onProgress(0.45f, "Drawing vector A4 PDF template…")
        val doc = PdfDocument()
        try {
            val info = PdfDocument.PageInfo.Builder(A4_W, A4_H, 1).create()
            val page = doc.startPage(info)
            val cv = page.canvas
            cv.drawColor(Color.WHITE)

            val tealP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0, 95, 85); textSize = 18f; typeface = Typeface.DEFAULT_BOLD }
            val inkP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(24, 28, 27); textSize = 11f }
            val mutedP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(90, 108, 103); textSize = 9.5f }
            val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(200, 214, 210); strokeWidth = 1f }
            val boxP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0, 95, 85); style = Paint.Style.STROKE; strokeWidth = 1.4f }

            val customTitle = noteText.trim().take(48)
            when (toolId) {
                "pdf_gen_cornell_notes" -> {
                    cv.drawText(customTitle.ifBlank { "CORNELL STUDY NOTES" }, 36f, 44f, tealP)
                    cv.drawText("Topic: ___________________________   Date: ____________", 36f, 66f, mutedP)
                    cv.drawRect(36f, 82f, A4_W - 36f, A4_H - 130f, boxP)
                    cv.drawLine(190f, 82f, 190f, A4_H - 130f, boxP)
                    var y = 110f
                    while (y < A4_H - 140f) { cv.drawLine(194f, y, A4_W - 42f, y, lineP); y += 22f }
                    cv.drawRect(36f, A4_H - 120f, A4_W - 36f, A4_H - 36f, boxP)
                    cv.drawText("SUMMARY:", 46f, A4_H - 102f, tealP.apply { textSize = 11f })
                }
                "pdf_gen_weekly_planner" -> {
                    cv.drawText(customTitle.ifBlank { "WEEKLY PLANNER (MON – SUN)" }, 36f, 44f, tealP)
                    val days = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
                    val rowH = 104f
                    days.forEachIndexed { i, day ->
                        val top = 66f + i * rowH
                        cv.drawRect(36f, top, A4_W - 36f, top + rowH - 8f, boxP)
                        cv.drawText(day, 46f, top + 18f, inkP.apply { typeface = Typeface.DEFAULT_BOLD })
                        cv.drawLine(46f, top + 46f, A4_W - 46f, top + 46f, lineP)
                        cv.drawLine(46f, top + 72f, A4_W - 46f, top + 72f, lineP)
                    }
                }
                "pdf_gen_daily_timeblock" -> {
                    cv.drawText(customTitle.ifBlank { "DAILY TIME-BLOCK PLANNER" }, 36f, 44f, tealP)
                    for (hr in 6..21) {
                        val idx = hr - 6
                        val y = 76f + idx * 45f
                        cv.drawText(String.format("%02d:00", hr), 36f, y + 14f, inkP)
                        cv.drawLine(82f, y + 20f, A4_W - 36f, y + 20f, lineP)
                    }
                }
                "pdf_gen_habit_30day_grid" -> {
                    cv.drawText(customTitle.ifBlank { "30-DAY HABIT TRACKER" }, 36f, 44f, tealP)
                    val startX = 160f
                    val colW = (A4_W - 36f - startX) / 30f
                    for (d in 1..30) {
                        if (d == 1 || d % 5 == 0) cv.drawText("$d", startX + (d - 1) * colW + 2f, 70f, mutedP)
                    }
                    for (r in 0 until 14) {
                        val y = 82f + r * 48f
                        cv.drawText("Habit ${r + 1}: __________", 36f, y + 20f, inkP)
                        for (c in 0 until 30) {
                            cv.drawRect(startX + c * colW, y + 4f, startX + (c + 1) * colW - 2f, y + 22f, lineP)
                        }
                    }
                }
                "pdf_gen_music_staff_sheet" -> {
                    cv.drawText(customTitle.ifBlank { "SHEET MUSIC MANUSCRIPT" }, 36f, 44f, tealP)
                    for (stave in 0 until 10) {
                        val baseY = 78f + stave * 74f
                        for (ln in 0 until 5) {
                            cv.drawLine(36f, baseY + ln * 7f, A4_W - 36f, baseY + ln * 7f, inkP)
                        }
                    }
                }
                "pdf_gen_isometric_dot_grid" -> {
                    cv.drawText(customTitle.ifBlank { "ISOMETRIC 3D DOT GRID" }, 36f, 38f, tealP)
                    val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(120, 148, 140) }
                    var row = 0
                    var y = 62f
                    while (y < A4_H - 36f) {
                        var x = if (row % 2 == 0) 40f else 54f
                        while (x < A4_W - 36f) { cv.drawCircle(x, y, 1.4f, dotP); x += 28f }
                        y += 24f; row++
                    }
                }
                "pdf_gen_exam_omr_sheet" -> {
                    cv.drawText(customTitle.ifBlank { "50-QUESTION OMR PRACTICE SHEET" }, 36f, 44f, tealP)
                    val opts = listOf("A", "B", "C", "D")
                    for (q in 1..50) {
                        val col = (q - 1) / 25
                        val row = (q - 1) % 25
                        val bx = 42f + col * 268f
                        val by = 78f + row * 29f
                        cv.drawText(String.format("%02d.", q), bx, by + 4f, inkP)
                        opts.forEachIndexed { oi, ch ->
                            val cx = bx + 42f + oi * 46f
                            cv.drawCircle(cx, by, 9.5f, boxP)
                            cv.drawText(ch, cx - 3.5f, by + 3.5f, mutedP)
                        }
                    }
                }
                else -> {
                    val heading = when (toolId) {
                        "pdf_gen_meeting_minutes" -> "MEETING MINUTES (MoM)"
                        "pdf_gen_rent_receipt" -> "HOUSE RENT RECEIPT (HRA)"
                        "pdf_gen_packing_checklist" -> "TRAVEL PACKING CHECKLIST"
                        "pdf_gen_flashcard_cutsheet" -> "PRINTABLE FLASHCARD CUT SHEET"
                        "pdf_gen_expense_ledger" -> "MONTHLY EXPENSE LEDGER"
                        else -> "ONE-PAGE PROJECT BRIEF"
                    }
                    cv.drawText(customTitle.ifBlank { heading }, 36f, 44f, tealP)
                    if (toolId == "pdf_gen_flashcard_cutsheet") {
                        val cw = (A4_W - 72f) / 2f
                        val ch = (A4_H - 96f) / 4f
                        for (r in 0 until 4) for (c in 0 until 2) {
                            val left = 36f + c * cw + 4f
                            val top = 66f + r * ch + 4f
                            cv.drawRect(left, top, left + cw - 8f, top + ch - 8f, boxP)
                            cv.drawText("Card ${r * 2 + c + 1} · Q:", left + 10f, top + 22f, mutedP)
                            cv.drawLine(left + 10f, top + ch * 0.52f, left + cw - 18f, top + ch * 0.52f, lineP)
                            cv.drawText("A:", left + 10f, top + ch * 0.65f, mutedP)
                        }
                    } else {
                        val labels = when (toolId) {
                            "pdf_gen_rent_receipt" -> listOf("Receipt No:", "Date:", "Received From (Tenant):", "Amount Paid (INR):", "Property Address:", "Rental Period:", "Landlord Name:", "Landlord PAN:", "Signature:")
                            "pdf_gen_meeting_minutes" -> listOf("Meeting Title:", "Date & Time:", "Facilitator:", "Attendees:", "Agenda Topics:", "Key Decisions:", "Action Item #1 (Owner & Due):", "Action Item #2 (Owner & Due):", "Next Review Date:")
                            "pdf_gen_packing_checklist" -> listOf("[ ] Passport / ID / Boarding Pass", "[ ] Phone, Charger & Power Bank", "[ ] Laptop & Adapters", "[ ] Outfits & Innerwear", "[ ] Footwear & Rain Jacket", "[ ] Toiletries & Medications", "[ ] Emergency Cash & Cards", "[ ] Keys & Locks")
                            "pdf_gen_expense_ledger" -> List(18) { idx -> if (idx == 0) "DATE          | CATEGORY            | MODE        | AMOUNT" else "____/____/____| ____________________| ____________| _________" }
                            else -> listOf("Project Name:", "Owner & Stakeholders:", "Problem Statement:", "Success Metrics (KPIs):", "Milestone 1:", "Milestone 2:", "Risks & Mitigation:", "Sign-Off:")
                        }
                        labels.forEachIndexed { idx, rowLabel ->
                            val y = 84f + idx * if (labels.size > 12) 40f else 74f
                            cv.drawText(rowLabel, 36f, y, inkP)
                            cv.drawLine(36f, y + 18f, A4_W - 36f, y + 18f, lineP)
                        }
                    }
                }
            }
            doc.finishPage(page)
            val outFile = FileExportHelper.createTempFile(context, "fasynq_${toolId}", "pdf")
            FileOutputStream(outFile).use { doc.writeTo(it) }
            val (pages, previews) = PdfProcessingEngine.renderPdfFilePages(outFile, maxPages = 2, targetWidth = 480)
            onProgress(1f, "Template generated")
            return PdfProcessResult(
                outputFile = outFile,
                mimeType = "application/pdf",
                previewBitmaps = previews,
                beforeSizeBytes = 0L,
                afterSizeBytes = outFile.length(),
                pageCount = pages,
                summaryReport = "Generated crisp A4 printable PDF (${FileExportHelper.formatFileSize(outFile.length())}).",
            )
        } finally {
            doc.close()
        }
    }

    private fun renderPage(page: PdfRenderer.Page, targetW: Int): Bitmap {
        val h = max(1, (targetW.toFloat() * page.height / max(1, page.width)).toInt())
        val bmp = Bitmap.createBitmap(targetW, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(Color.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return bmp
    }

    private fun drawFitBitmap(cv: Canvas, bmp: Bitmap, box: RectF, paint: Paint?) {
        val sc = min(box.width() / max(1, bmp.width), box.height() / max(1, bmp.height))
        val dw = bmp.width * sc
        val dh = bmp.height * sc
        val left = box.left + (box.width() - dw) / 2f
        val top = box.top + (box.height() - dh) / 2f
        cv.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), paint ?: Paint(Paint.FILTER_BITMAP_FLAG))
    }
}
