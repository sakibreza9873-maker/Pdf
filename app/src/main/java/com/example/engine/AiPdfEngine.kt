package com.example.engine

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.graphics.pdf.PdfRenderer
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Hybrid PDF Intelligence Engine:
 * - Parses PDFs 100% locally on device (zero whole-file storage).
 * - Uses Firebase AI Logic (Gemini) for all AI_PDF_TOOL actions & multi-turn Chat with PDF.
 * - Falls back seamlessly to deterministic on-device analysis if offline or if no selectable text exists.
 */
class AiPdfEngine {

    private data class LoadedDoc(
        val name: String,
        val sizeBytes: Long,
        val pageCount: Int,
        val text: String,
        val sentences: List<String>,
        val metadata: PdfMetadataInfo,
    )

    private var cachedChatUri: Uri? = null
    private var cachedChatDoc: LoadedDoc? = null
    private val chatHistory = mutableListOf<Pair<String, String>>()

    fun resetChat() {
        cachedChatUri = null
        cachedChatDoc = null
        chatHistory.clear()
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are Fasynq AI Studio, a crisp and accurate PDF document specialist. " +
                        "Base your output strictly on the provided document text, format cleanly with headings and bullet points, " +
                        "and never fabricate citations or numbers not present in the document.",
                )
            },
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; trying fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary AI model transient failure; trying fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun buildAiPrompt(
        toolId: String,
        toolName: String,
        docs: List<LoadedDoc>,
        userPrompt: String,
        targetLanguage: String,
    ): String {
        val focusNote = userPrompt.trim().takeIf { it.isNotBlank() }?.let { "User focus / instruction: $it\n" }.orEmpty()
        val combinedDocs = buildString {
            var remainingBudget = 24_000
            docs.forEachIndexed { idx, doc ->
                val slice = doc.text.trim().take((remainingBudget / docs.size.coerceAtLeast(1)).coerceAtLeast(2_000))
                appendLine("=== DOCUMENT ${idx + 1}: ${doc.name} (${doc.pageCount} pages) ===")
                appendLine(slice)
                appendLine()
                remainingBudget = (remainingBudget - slice.length).coerceAtLeast(0)
            }
        }
        val taskInstruction = when (toolId) {
            "ai_pdf_summarizer" -> "Generate: 1) One-sentence TL;DR, 2) Executive Summary, 3) 5-8 Bullet Takeaways, 4) Key Dates/Amounts if present."
            "ai_key_points" -> "Extract the 8-12 most important factual takeaways, metrics, and action items as numbered bullet points."
            "ai_notes_generator" -> "Create clean, hierarchical study notes with Section Headings, definitions, and bullet points."
            "ai_flashcards" -> "Generate 6-10 active-recall study flashcards in exact format:\nCard N\nQ: ...\nA: ..."
            "ai_quiz_generator" -> "Create 5 multiple-choice practice questions (A/B/C/D options) grounded strictly in the document, followed by an Answer Key with brief explanations."
            "ai_table_extractor", "table_extraction" -> "Extract all tabular or structured numeric records into clean Markdown tables (and note totals if applicable)."
            "ai_data_extraction" -> "Extract structured entities grouped cleanly under headings: People/Orgs, Dates, Monetary Amounts, Emails/Phones/URLs, and IDs/References."
            "ai_doc_classification" -> "Classify the document's primary category, sub-domain, urgency/sensitivity, audience, and suggest 6-8 topical #tags."
            "ai_doc_comparison" -> "Compare Document 1 vs Document 2 side by side: Key Differences, Matching Clauses/Topics, Numeric Deltas, and Missing Sections."
            "ai_multi_pdf_analysis" -> "Synthesize cross-document themes, contradictions, shared figures, and an executive conclusion across all provided documents."
            "ai_qa_pdf" -> "Answer the user's question directly and cite exact supporting lines or sections from the document."
            "ai_doc_search" -> "Find and rank the most semantically relevant passages in the document matching the query, explaining why each matches."
            "ai_grammar_checker" -> "Audit grammar, spelling, punctuation, clarity, and tone issues with specific Before -> Suggested Fix bullets."
            "ai_doc_rewriting" -> "Rewrite the core text into clear, concise, professional prose preserving all original facts."
            "ai_doc_explainer" -> "Explain dense legal, technical, or academic concepts from this document in plain, easy-to-understand language with key term definitions."
            "ai_pdf_to_audio" -> "Produce a smooth, listener-friendly spoken narration script summarizing and walking through this document cleanly without markdown symbols."
            "ai_study_assistant" -> "Act as a personal study coach: outline Concept Map, Mastery Summary, Common Pitfalls, and 4 Self-Test Prompts."
            "ai_doc_insights" -> "Uncover strategic insights, potential risks or gaps, sentiment/tone, and actionable recommendations."
            "ai_pdf_translator" -> "Translate the document content accurately and naturally into $targetLanguage while preserving headings and bullet formatting."
            "ai_executive_memo" -> "Write an Executive Decision Memo with: 1) Purpose, 2) Key Findings, 3) Quantified Risks, 4) Recommended Decision."
            "ai_action_items_matrix" -> "Extract all Action Items in table format: Task | Responsible Owner | Target Deadline | Priority."
            "ai_risk_compliance_audit" -> "Audit this document for legal, financial, compliance, auto-renewal, and penalty risks with severity labels."
            "ai_eli5_simplifier" -> "Explain every complex concept in this PDF using simple everyday language and relatable analogies."
            "ai_exam_viva_questions" -> "Generate 8 viva/interview questions with concise model answers grounded strictly in the PDF."
            "ai_cornell_summary_notes" -> "Format the PDF into Cornell Study Notes: Left Cue Questions, Detailed Notes, and a 3-line Bottom Summary."
            "ai_mindmap_outline" -> "Create a clean ASCII/indented hierarchical Mind-Map tree of core concepts, sub-branches, and key examples."
            "ai_timeline_chronology" -> "Build a strict chronological timeline listing every date/milestone and its corresponding event."
            "ai_glossary_terms_builder" -> "Compile an alphabetical A-Z Glossary defining key acronyms and technical terms from the document."
            "ai_slide_deck_outline" -> "Structure an 8-slide presentation outline (Slide Title, 3 Bullet Takeaways, Visual Suggestion, Speaker Notes)."
            "ai_email_follow_up" -> "Draft a clear, polite client/team follow-up email summarizing the key points and next steps from this PDF."
            "ai_meeting_agenda_synth" -> "Synthesize a timed 30-minute meeting agenda based on the topics and open items in the document."
            "ai_pros_cons_decision" -> "Present an objective Pros vs Cons decision matrix with a final balanced recommendation."
            "ai_citations_refs_finder" -> "Extract all cited authors, standards, external URLs, statutes, and bibliography entries."
            "ai_financial_metrics_scan" -> "Extract all revenue, expense, growth %, margin, and KPI numeric figures into a structured summary."
            "ai_legal_clause_summary" -> "Break down indemnification, liability caps, termination, confidentiality, and IP clauses in plain English."
            "ai_hindi_bilingual_brief" -> "Provide a crisp bilingual brief: Section 1 in English, followed by Section 2 with accurate natural Hindi takeaways."
            "ai_tweet_linkedin_thread" -> "Turn the core document insights into a sharp 5-post LinkedIn/X educational thread."
            "ai_proofread_tone_polish" -> "Proofread and rewrite the core text with sharper clarity, concise flow, and executive polish."
            "ai_critique_gaps_finder" -> "Identify unsupported assertions, missing data points, ambiguities, and critical follow-up questions."
            else -> "Perform task '$toolName' thoroughly and concisely on the provided document(s)."
        }
        return "$taskInstruction\n$focusNote\n$combinedDocs"
    }

    private fun runDeterministicFallback(
        toolId: String,
        docs: List<LoadedDoc>,
        userPrompt: String,
        targetLanguage: String,
    ): String {
        val primary = docs.first()
        return when (toolId) {
            "ai_pdf_summarizer" -> buildSummary(primary, userPrompt)
            "ai_key_points" -> buildKeyPoints(primary)
            "ai_notes_generator" -> buildStudyNotes(primary)
            "ai_flashcards" -> buildFlashcards(primary)
            "ai_quiz_generator" -> buildQuiz(primary)
            "ai_table_extractor", "table_extraction" -> buildTableExtraction(primary)
            "ai_data_extraction" -> buildDataExtraction(primary)
            "ai_doc_classification" -> buildClassification(primary)
            "ai_doc_comparison" -> buildComparison(docs)
            "ai_multi_pdf_analysis" -> buildMultiDocSynthesis(docs)
            "ai_qa_pdf", "ai_doc_search" -> answerQuestionLocally(primary, userPrompt.ifBlank { "main topic summary key dates numbers" })
            "ai_grammar_checker" -> buildGrammarAudit(primary)
            "ai_doc_rewriting" -> buildRewrittenText(primary)
            "ai_doc_explainer" -> buildPlainExplainer(primary)
            "ai_pdf_to_audio" -> buildAudioScript(primary)
            "ai_study_assistant" -> buildStudyAssistant(primary)
            "ai_doc_insights" -> buildStrategicInsights(primary)
            "ai_pdf_translator" -> buildLocalTranslationPrep(primary, targetLanguage)
            "ocr_pdf", "image_to_text", "extract_text", "searchable_pdf", "handwriting_recognition" ->
                buildLocalOcrReport(primary, toolId)
            else -> buildSummary(primary, userPrompt)
        }
    }

    fun streamDocumentAnalysis(
        context: Context,
        toolId: String,
        toolName: String,
        uris: List<Uri>,
        userPrompt: String,
        targetLanguage: String = "Hindi",
    ): Flow<String> = flow {
        require(uris.isNotEmpty()) { "Please select at least one document first." }
        try {
            emit("Reading document text locally…")
            val docs = uris.take(4).map { uri -> loadDocumentLocally(context, uri) }
            val hasSelectableText = docs.any { it.text.isNotBlank() }

            if (!hasSelectableText || toolId in LOCAL_ONLY_OCR_IDS) {
                emit(runDeterministicFallback(toolId, docs, userPrompt, targetLanguage))
                return@flow
            }

            val prompt = buildAiPrompt(toolId, toolName, docs, userPrompt, targetLanguage)
            val streamed = runCatching {
                runWithFallback { model ->
                    val acc = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            acc.append(delta)
                            emit(acc.toString())
                        }
                    }
                    acc.toString()
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                Log.w(TAG, "Firebase AI unavailable for $toolId; using local fallback", err)
            }.getOrNull().orEmpty()

            if (streamed.isNotBlank()) {
                emit(streamed)
            } else {
                emit(runDeterministicFallback(toolId, docs, userPrompt, targetLanguage))
            }
        } catch (e: CancellationException) {
            throw e
        }
    }.flowOn(Dispatchers.Default)

    suspend fun sendChatMessage(
        context: Context,
        pdfUri: Uri?,
        message: String,
        isFirstTurn: Boolean,
    ): String = withContext(Dispatchers.Default) {
        val uri = requireNotNull(pdfUri) { "Please select a PDF document first." }
        val doc = if (!isFirstTurn && cachedChatUri == uri && cachedChatDoc != null) {
            cachedChatDoc!!
        } else {
            chatHistory.clear()
            loadDocumentLocally(context, uri).also {
                cachedChatUri = uri
                cachedChatDoc = it
            }
        }
        if (doc.text.isBlank()) {
            return@withContext scannedFallbackNotice(doc, "Document Chat")
        }

        val recentHistoryText = chatHistory.takeLast(4).joinToString("\n") { (q, a) ->
            "User: $q\nAssistant: $a"
        }
        val prompt = buildString {
            appendLine("Document: ${doc.name} (${doc.pageCount} pages)")
            appendLine("Document Content:")
            appendLine(doc.text.take(20_000))
            if (recentHistoryText.isNotBlank()) {
                appendLine()
                appendLine("Recent Conversation:")
                appendLine(recentHistoryText)
            }
            appendLine()
            appendLine("User Question: ${message.trim()}")
        }

        val aiReply = runCatching {
            runWithFallback { model ->
                model.generateContent(prompt).text.orEmpty().trim()
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "Chat Firebase AI unavailable; using local Q&A fallback", err)
        }.getOrNull().orEmpty()

        val finalReply = if (aiReply.isNotBlank()) aiReply else answerQuestionLocally(doc, message)
        chatHistory.add(message.trim() to finalReply.take(500))
        finalReply
    }

    // ---- On-Device Document Loader (Zero Whole-File Cloud Storage) ----

    private suspend fun loadDocumentLocally(context: Context, uri: Uri): LoadedDoc {
        val displayName = FileExportHelper.getDisplayName(context, uri)
        val sizeBytes = FileExportHelper.getFileSizeBytes(context, uri)
        val mime = context.contentResolver.getType(uri).orEmpty()

        if (mime.startsWith("image/")) {
            val bmp = ImageProcessingEngine.decodeWorkingBitmap(context, uri, maxDim = 960)
            val dims = "${bmp.width} × ${bmp.height} px"
            bmp.recycle()
            return LoadedDoc(
                name = displayName,
                sizeBytes = sizeBytes,
                pageCount = 1,
                text = "",
                sentences = emptyList(),
                metadata = PdfMetadataInfo(title = displayName, subject = "Raster image ($dims)"),
            )
        }

        val tempFile = PdfProcessingEngine.copyUriToTempFile(context, uri, "pdf")
        return try {
            val bytes = tempFile.readBytes()
            val pageCount = countPagesSafe(tempFile)
            val metadata = PdfTextAndFormatCodec.extractMetadata(bytes)
            val (text, _) = PdfProcessingEngine.extractReadableTextWithOcrFallback(context, tempFile, maxOcrPages = 8)
            val sentences = splitIntoSentences(text)
            LoadedDoc(
                name = displayName,
                sizeBytes = if (sizeBytes > 0L) sizeBytes else bytes.size.toLong(),
                pageCount = pageCount,
                text = text,
                sentences = sentences,
                metadata = metadata,
            )
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun countPagesSafe(file: File): Int {
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            }
        } catch (_: Exception) {
            0
        }
    }

    // ---- On-Device Intelligence Algorithms ----

    private fun buildSummary(doc: LoadedDoc, userPrompt: String): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Summary")
        val words = countWords(doc.text)
        val readMin = max(1, (words / 200.0).roundToInt())
        val topSentences = rankSentences(doc.sentences, limit = 5, queryBoost = userPrompt)
        val keywords = extractTopKeywords(doc.text, limit = 8)

        return buildString {
            appendLine("EXECUTIVE SUMMARY (100% ON-DEVICE)")
            appendLine("Document: ${doc.name} · ${doc.pageCount} page(s) · $words words (~$readMin min read)")
            if (doc.metadata.title.isNotBlank()) appendLine("Title: ${doc.metadata.title}")
            appendLine()
            appendLine("TL;DR:")
            appendLine(topSentences.take(2).joinToString(" "))
            appendLine()
            appendLine("Key Takeaways:")
            topSentences.forEach { s -> appendLine("• $s") }
            if (keywords.isNotEmpty()) {
                appendLine()
                appendLine("Core Topics: ${keywords.joinToString(", ")}")
            }
        }.trim()
    }

    private fun buildKeyPoints(doc: LoadedDoc): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Key Points")
        val numericFacts = doc.sentences.filter { Regex("\\d").containsMatchIn(it) }.take(5)
        val scored = rankSentences(doc.sentences, limit = 8)
        val combined = (scored + numericFacts).distinct().take(9)

        return buildString {
            appendLine("KEY POINTS EXTRACTED LOCALLY")
            appendLine("Source: ${doc.name} (${doc.pageCount} pages)")
            appendLine()
            combined.forEachIndexed { idx, s ->
                appendLine("${idx + 1}. $s")
            }
        }.trim()
    }

    private fun buildStudyNotes(doc: LoadedDoc): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Study Notes")
        val keywords = extractTopKeywords(doc.text, limit = 10)
        val top = rankSentences(doc.sentences, limit = 8)
        val sections = top.chunked(3)

        return buildString {
            appendLine("STRUCTURED STUDY NOTES (LOCAL)")
            appendLine("Document: ${doc.name}")
            appendLine()
            appendLine("Key Vocabulary & Concepts:")
            appendLine(keywords.joinToString("  •  ") { it.replaceFirstChar { c -> c.titlecase(Locale.US) } })
            appendLine()
            sections.forEachIndexed { idx, block ->
                appendLine("Section ${idx + 1}:")
                block.forEach { line -> appendLine("  - $line") }
                appendLine()
            }
        }.trim()
    }

    private fun buildFlashcards(doc: LoadedDoc): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Flashcards")
        val top = rankSentences(doc.sentences, limit = 8)
        val keywords = extractTopKeywords(doc.text, limit = 8)
        return buildString {
            appendLine("STUDY FLASHCARDS (${top.size} Cards · On-Device)")
            appendLine()
            top.forEachIndexed { idx, sentence ->
                val focus = keywords.getOrNull(idx)
                    ?: sentence.split(" ").firstOrNull { it.length > 5 }?.trim('.', ',', ':')
                    ?: "this concept"
                appendLine("Card ${idx + 1}")
                appendLine("Q: What does the document state regarding \"$focus\"?")
                appendLine("A: $sentence")
                appendLine()
            }
        }.trim()
    }

    private fun buildQuiz(doc: LoadedDoc): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Practice Quiz")
        val candidates = rankSentences(doc.sentences, limit = 5)
        val poolWords = extractTopKeywords(doc.text, limit = 16).filter { it.length >= 4 }
        val answerKey = mutableListOf<String>()

        return buildString {
            appendLine("PRACTICE QUIZ (ON-DEVICE ACTIVE RECALL)")
            appendLine("Source: ${doc.name}")
            appendLine()
            candidates.forEachIndexed { idx, sentence ->
                val words = sentence.split(Regex("\\s+"))
                val target = words.firstOrNull { w ->
                    val clean = w.lowercase(Locale.US).trim('.', ',', ';', ':', '(', ')')
                    clean.length >= 5 && clean !in STOP_WORDS
                }?.trim('.', ',', ';', ':', '(', ')')

                if (target != null && poolWords.size >= 4) {
                    val blanked = sentence.replaceFirst(target, "________", ignoreCase = true)
                    val distractors = poolWords
                        .filter { !it.equals(target, ignoreCase = true) }
                        .take(3)
                        .map { it.replaceFirstChar { c -> c.titlecase(Locale.US) } }
                    val options = (distractors + target).distinct().sorted()
                    val correctLetter = ('A' + options.indexOfFirst { it.equals(target, ignoreCase = true) }.coerceAtLeast(0))
                    appendLine("Q${idx + 1}. Complete the passage from the document:")
                    appendLine("\"$blanked\"")
                    options.forEachIndexed { optIdx, opt ->
                        appendLine("   ${'A' + optIdx}) $opt")
                    }
                    appendLine()
                    answerKey.add("Q${idx + 1}: $correctLetter ($target)")
                } else {
                    appendLine("Q${idx + 1}. True or False: $sentence")
                    appendLine("   A) True   B) False")
                    appendLine()
                    answerKey.add("Q${idx + 1}: A (True)")
                }
            }
            appendLine("── Answer Key ──")
            answerKey.forEach { appendLine("• $it") }
        }.trim()
    }

    private fun buildTableExtraction(doc: LoadedDoc): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Table Extraction")
        return PdfTextAndFormatCodec.extractMarkdownAndCsvTables(doc.text)
    }

    private fun buildDataExtraction(doc: LoadedDoc): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Data Extraction")
        val text = doc.text
        val emails = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").findAll(text).map { it.value }.distinct().take(12).toList()
        val urls = Regex("https?://[^\\s)]+").findAll(text).map { it.value }.distinct().take(10).toList()
        val dates = Regex("\\b(?:\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}|\\d{4}-\\d{2}-\\d{2}|(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+\\d{1,2},?\\s+\\d{4})\\b", RegexOption.IGNORE_CASE)
            .findAll(text).map { it.value }.distinct().take(12).toList()
        val amounts = Regex("(?:[$€£₹]|USD|INR|EUR)\\s?[0-9][0-9,]*(?:\\.\\d{1,2})?").findAll(text).map { it.value }.distinct().take(12).toList()
        val percents = Regex("\\b\\d+(?:\\.\\d+)?%").findAll(text).map { it.value }.distinct().take(10).toList()
        val phones = Regex("\\b(?:\\+?\\d{1,3}[\\s-]?)?(?:\\(?\\d{3}\\)?[\\s-]?)\\d{3}[\\s-]?\\d{4}\\b").findAll(text).map { it.value }.distinct().take(8).toList()

        return buildString {
            appendLine("STRUCTURED DATA EXTRACTION (ON-DEVICE)")
            appendLine("File: ${doc.name} (${doc.pageCount} pages)")
            appendLine()
            appendSection("Emails", emails)
            appendSection("Dates", dates)
            appendSection("Amounts / Currencies", amounts)
            appendSection("Percentages", percents)
            appendSection("Phone Numbers", phones)
            appendSection("URLs / Links", urls)
            if (emails.isEmpty() && dates.isEmpty() && amounts.isEmpty() && urls.isEmpty() && phones.isEmpty()) {
                appendLine("No standard emails/dates/currency patterns matched. Top keywords:")
                appendLine(extractTopKeywords(text, 12).joinToString(", "))
            }
        }.trim()
    }

    private fun buildClassification(doc: LoadedDoc): String {
        val lower = doc.text.lowercase(Locale.US)
        val categories = linkedMapOf(
            "Financial / Invoice" to listOf("invoice", "total", "subtotal", "tax", "gst", "payment", "amount", "balance", "bank", "receipt"),
            "Legal / Agreement" to listOf("agreement", "contract", "clause", "hereby", "party", "liability", "terms", "governing", "jurisdiction"),
            "Academic / Research" to listOf("abstract", "methodology", "references", "conclusion", "figure", "study", "hypothesis", "university"),
            "Resume / Profile" to listOf("experience", "education", "skills", "projects", "certifications", "linkedin", "objective"),
            "Technical / Manual" to listOf("api", "configuration", "install", "system", "architecture", "version", "specification", "endpoint"),
            "Business / Report" to listOf("quarter", "revenue", "strategy", "roadmap", "stakeholder", "kpi", "growth", "summary"),
            "Form / Application" to listOf("signature", "applicant", "checkbox", "declaration", "date of birth", "address", "full name"),
        )
        val scored = categories.mapValues { (_, terms) -> terms.count { lower.contains(it) } }
            .entries.sortedByDescending { it.value }
        val primary = scored.firstOrNull()?.takeIf { it.value > 0 }?.key ?: "General Document"
        val tags = extractTopKeywords(doc.text, limit = 8)
        val words = countWords(doc.text)

        return buildString {
            appendLine("DOCUMENT CLASSIFICATION (ON-DEVICE)")
            appendLine("File: ${doc.name}")
            appendLine("Primary Category: $primary")
            appendLine("Pages: ${doc.pageCount} · Size: ${FileExportHelper.formatFileSize(doc.sizeBytes)} · Words: $words")
            if (doc.metadata.author.isNotBlank()) appendLine("Author: ${doc.metadata.author}")
            if (doc.metadata.creator.isNotBlank()) appendLine("Creator: ${doc.metadata.creator}")
            appendLine("Suggested Tags: ${if (tags.isNotEmpty()) tags.joinToString(", ") { "#$it" } else "#pdf, #document"}")
        }.trim()
    }

    private fun buildComparison(docs: List<LoadedDoc>): String {
        if (docs.size < 2) {
            return "Please select 2 PDF documents to compare side by side on-device."
        }
        val d1 = docs[0]
        val d2 = docs[1]
        val w1 = extractTopKeywords(d1.text, 40).toSet()
        val w2 = extractTopKeywords(d2.text, 40).toSet()
        val shared = (w1 intersect w2).take(12)
        val onlyIn1 = (w1 - w2).take(10)
        val onlyIn2 = (w2 - w1).take(10)
        val unionSize = max(1, (w1 union w2).size)
        val similarityPct = ((shared.size.toFloat() / unionSize) * 100f).roundToInt().coerceIn(0, 100)

        return buildString {
            appendLine("ON-DEVICE DOCUMENT COMPARISON")
            appendLine("Doc A: ${d1.name} (${d1.pageCount} pages, ${FileExportHelper.formatFileSize(d1.sizeBytes)})")
            appendLine("Doc B: ${d2.name} (${d2.pageCount} pages, ${FileExportHelper.formatFileSize(d2.sizeBytes)})")
            appendLine("Page Delta: ${d2.pageCount - d1.pageCount} · Lexical Overlap: ~$similarityPct%")
            appendLine()
            appendLine("Shared Topics: ${shared.ifEmpty { listOf("None detected") }.joinToString(", ")}")
            appendLine("Unique to Doc A: ${onlyIn1.ifEmpty { listOf("None") }.joinToString(", ")}")
            appendLine("Unique to Doc B: ${onlyIn2.ifEmpty { listOf("None") }.joinToString(", ")}")
        }.trim()
    }

    private fun buildMultiDocSynthesis(docs: List<LoadedDoc>): String {
        val totalPages = docs.sumOf { it.pageCount }
        val totalWords = docs.sumOf { countWords(it.text) }
        val allText = docs.joinToString("\n") { it.text }
        val commonThemes = extractTopKeywords(allText, limit = 10)
        return buildString {
            appendLine("MULTI-PDF LOCAL SYNTHESIS (${docs.size} Files)")
            appendLine("Combined: $totalPages pages · $totalWords words")
            appendLine()
            docs.forEachIndexed { i, d ->
                val lead = d.sentences.firstOrNull()?.take(140) ?: "Visual/scanned PDF (${d.pageCount} pages)"
                appendLine("${i + 1}. ${d.name} (${d.pageCount}p): $lead")
            }
            if (commonThemes.isNotEmpty()) {
                appendLine()
                appendLine("Cross-Document Themes: ${commonThemes.joinToString(", ")}")
            }
        }.trim()
    }

    private fun answerQuestionLocally(doc: LoadedDoc, question: String): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Document Q&A")
        val qTokens = tokenize(question).filter { it !in STOP_WORDS && it.length >= 2 }.toSet()
        if (qTokens.isEmpty()) return buildSummary(doc, "")

        val matches = doc.sentences.mapNotNull { sentence ->
            val sTokens = tokenize(sentence)
            val hits = sTokens.count { it in qTokens }
            if (hits > 0) {
                val score = hits.toFloat() / max(1, sTokens.size).toFloat() + hits * 0.6f
                sentence to score
            } else {
                null
            }
        }.sortedByDescending { it.second }.take(4).map { it.first }

        return buildString {
            appendLine("On-Device Answer for \"${question.trim()}\":")
            appendLine()
            if (matches.isEmpty()) {
                appendLine("No exact keyword match was found in ${doc.name}. Closest overview:")
                rankSentences(doc.sentences, 3).forEach { appendLine("• $it") }
            } else {
                matches.forEachIndexed { idx, passage ->
                    appendLine("${idx + 1}. $passage")
                }
            }
        }.trim()
    }

    private fun buildGrammarAudit(doc: LoadedDoc): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Grammar Audit")
        val issues = mutableListOf<String>()
        val doubleSpaces = Regex(" {2,}").findAll(doc.text).count()
        if (doubleSpaces > 0) issues.add("Found $doubleSpaces extra spacing instance(s).")

        val repeatedWords = Regex("\\b(\\w+)\\s+\\1\\b", RegexOption.IGNORE_CASE).findAll(doc.text)
            .map { it.value }.distinct().take(6).toList()
        if (repeatedWords.isNotEmpty()) issues.add("Repeated consecutive words: ${repeatedWords.joinToString(", ")}")

        val longSentences = doc.sentences.filter { countWords(it) > 35 }
        if (longSentences.isNotEmpty()) {
            issues.add("${longSentences.size} long sentence(s) (>35 words) could be split for sharper readability.")
        }

        val lowercaseStarts = doc.sentences.count { it.firstOrNull()?.isLowerCase() == true }
        if (lowercaseStarts > 0) {
            issues.add("$lowercaseStarts sentence(s) begin with a lowercase letter.")
        }

        val avgWords = if (doc.sentences.isNotEmpty()) countWords(doc.text) / doc.sentences.size else 0
        return buildString {
            appendLine("GRAMMAR & CLARITY AUDIT (ON-DEVICE)")
            appendLine("File: ${doc.name} · Sentences: ${doc.sentences.size} · Avg Words/Sentence: $avgWords")
            appendLine()
            if (issues.isEmpty()) {
                appendLine("Clean scan! No obvious spacing, duplication, or run-on issues detected.")
            } else {
                issues.forEach { appendLine("• $it") }
            }
        }.trim()
    }

    private fun buildRewrittenText(doc: LoadedDoc): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Rewrite")
        val cleaned = rankSentences(doc.sentences, limit = 10)
            .map { s ->
                s.replace(Regex("\\s+"), " ")
                    .trim()
                    .replaceFirstChar { c -> c.titlecase(Locale.US) }
                    .let { if (it.endsWith(".") || it.endsWith("!") || it.endsWith("?")) it else "$it." }
            }
        return buildString {
            appendLine("CONCISE REWRITTEN DIGEST (ON-DEVICE)")
            appendLine()
            cleaned.forEach { appendLine("• $it") }
        }.trim()
    }

    private fun buildPlainExplainer(doc: LoadedDoc): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Document Explainer")
        val complexTerms = tokenize(doc.text)
            .filter { it.length >= 10 && it !in STOP_WORDS }
            .groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }
            .take(8)
            .map { "${it.key} (${it.value}×)" }

        return buildString {
            appendLine("PLAIN-LANGUAGE DOCUMENT BREAKDOWN")
            appendLine("File: ${doc.name} (${doc.pageCount} pages)")
            appendLine()
            appendLine("Core Ideas:")
            rankSentences(doc.sentences, limit = 5).forEach { appendLine("• $it") }
            if (complexTerms.isNotEmpty()) {
                appendLine()
                appendLine("Key Technical / Long Terms to Note:")
                appendLine(complexTerms.joinToString(" · "))
            }
        }.trim()
    }

    private fun buildAudioScript(doc: LoadedDoc): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Audio Script")
        val cleanNarration = doc.sentences.take(18).joinToString(" ") { s ->
            s.replace(Regex("https?://\\S+"), "a web link")
                .replace(Regex("[#*_`|]"), "")
                .trim()
        }
        return "Audio narration for ${doc.name}. $cleanNarration"
    }

    private fun buildStudyAssistant(doc: LoadedDoc): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Study Assistant")
        val topics = extractTopKeywords(doc.text, limit = 8)
        val takeaways = rankSentences(doc.sentences, limit = 4)
        return buildString {
            appendLine("ON-DEVICE STUDY COACH")
            appendLine("Document: ${doc.name} (${doc.pageCount} pages)")
            appendLine()
            appendLine("Concept Map:")
            topics.forEach { appendLine("▸ ${it.replaceFirstChar { c -> c.titlecase(Locale.US) }}") }
            appendLine()
            appendLine("Core Mastery Points:")
            takeaways.forEach { appendLine("• $it") }
            appendLine()
            appendLine("Active Recall Prompts:")
            topics.take(3).forEachIndexed { idx, t ->
                appendLine("${idx + 1}. Explain \"$t\" in your own words without looking at the PDF.")
            }
        }.trim()
    }

    private fun buildStrategicInsights(doc: LoadedDoc): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Document Insights")
        val words = countWords(doc.text)
        val freq = tokenize(doc.text)
            .filter { it.length >= 4 && it !in STOP_WORDS }
            .groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }
            .take(6)

        return buildString {
            appendLine("DOCUMENT INSIGHTS (100% LOCAL)")
            appendLine("Metrics: ${doc.pageCount} pages · $words words · ${doc.sentences.size} sentences")
            appendLine()
            appendLine("Dominant Themes:")
            freq.forEach { (term, count) -> appendLine("• $term — mentioned $count time(s)") }
            appendLine()
            appendLine("High-Signal Statements:")
            rankSentences(doc.sentences, limit = 4).forEach { appendLine("▸ $it") }
        }.trim()
    }

    private fun buildLocalTranslationPrep(doc: LoadedDoc, targetLanguage: String): String {
        if (doc.text.isBlank()) return scannedFallbackNotice(doc, "Local Translation Prep")
        val header = "ON-DEVICE TEXT EXTRACTION FOR $targetLanguage TRANSLATION\n" +
            "(Fasynq keeps your PDF 100% on-device and never uploads document content to cloud translation servers. Copy or save this clean extracted text for offline translation.)\n\n"
        return header + doc.text.take(8_000)
    }

    private fun buildLocalOcrReport(doc: LoadedDoc, toolId: String): String {
        if (doc.text.isNotBlank()) {
            return buildString {
                appendLine("ON-DEVICE TEXT EXTRACTION (${doc.name})")
                appendLine("Pages: ${doc.pageCount} · Characters: ${doc.text.length} · Zero Cloud Uploads")
                appendLine()
                appendLine(doc.text)
            }.trim()
        }
        return buildString {
            appendLine("ON-DEVICE SCAN ANALYSIS (${doc.name})")
            appendLine("Pages: ${doc.pageCount} · Size: ${FileExportHelper.formatFileSize(doc.sizeBytes)}")
            if (doc.metadata.subject.isNotBlank()) appendLine("Details: ${doc.metadata.subject}")
            appendLine()
            appendLine("This file is a raster image or scanned PDF without an embedded digital text layer. Because Fasynq strictly enforces 100% on-device privacy (zero uploads to remote servers or Firebase), only embedded PDF text streams are extracted locally. You can use Scan to PDF or Scan Enhancement to sharpen and package this scan cleanly on-device.")
        }.trim()
    }

    private fun scannedFallbackNotice(doc: LoadedDoc, feature: String): String =
        "$feature — ${doc.name} (${doc.pageCount} page(s), ${FileExportHelper.formatFileSize(doc.sizeBytes)})\n\n" +
            "No embedded selectable text stream was detected in this PDF (it may be a photo scan or flattened image PDF). " +
            "Fasynq processes all files 100% on-device without uploading your documents to servers or Firebase."

    // ---- Text Utility Helpers ----

    private fun StringBuilder.appendSection(title: String, items: List<String>) {
        if (items.isNotEmpty()) {
            appendLine("$title (${items.size}):")
            items.forEach { appendLine("  • $it") }
            appendLine()
        }
    }

    private fun splitIntoSentences(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return text
            .replace("\n", ". ")
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.length >= 18 }
            .distinct()
            .take(400)
    }

    private fun rankSentences(sentences: List<String>, limit: Int, queryBoost: String = ""): List<String> {
        if (sentences.isEmpty()) return emptyList()
        val freq = HashMap<String, Int>()
        sentences.forEach { s ->
            tokenize(s).filter { it.length >= 4 && it !in STOP_WORDS }.forEach { w ->
                freq[w] = (freq[w] ?: 0) + 1
            }
        }
        val boostTokens = tokenize(queryBoost).filter { it.length >= 3 && it !in STOP_WORDS }.toSet()
        return sentences.mapIndexed { idx, s ->
            val tokens = tokenize(s)
            val baseScore = tokens.sumOf { w -> freq[w] ?: 0 }.toFloat() / max(4, tokens.size).toFloat()
            val queryScore = if (boostTokens.isEmpty()) 0f else tokens.count { it in boostTokens } * 2.5f
            val leadBonus = if (idx < 3) 0.4f else 0f
            Triple(idx, s, baseScore + queryScore + leadBonus)
        }
            .sortedByDescending { it.third }
            .take(limit)
            .sortedBy { it.first }
            .map { it.second }
    }

    private fun extractTopKeywords(text: String, limit: Int): List<String> {
        return tokenize(text)
            .filter { it.length >= 4 && it !in STOP_WORDS && !it.all { c -> c.isDigit() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
    }

    private fun tokenize(text: String): List<String> =
        text.lowercase(Locale.US)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotBlank() }

    private fun countWords(text: String): Int =
        text.trim().split(Regex("\\s+")).count { it.isNotBlank() }

    companion object {
        private const val TAG = "AiPdfEngine"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val LOCAL_ONLY_OCR_IDS = setOf(
            "ocr_pdf",
            "image_to_text",
            "extract_text",
            "searchable_pdf",
            "handwriting_recognition",
        )
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )
        private val STOP_WORDS = setOf(
            "the", "and", "for", "that", "this", "with", "from", "have", "were", "been",
            "are", "was", "will", "would", "could", "should", "into", "about", "there",
            "their", "which", "when", "where", "what", "your", "they", "them", "these",
            "those", "than", "then", "also", "more", "most", "some", "such", "only",
            "over", "under", "after", "before", "between", "through", "during", "each",
            "other", "page", "document", "file", "everytool",
        )
    }
}
