package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val AI_DOC_TAG = "AiDocAssistantVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

sealed interface AiDocUiState {
    data object Idle : AiDocUiState
    data object Loading : AiDocUiState
    data class Streaming(val text: String) : AiDocUiState
    data class Success(val text: String) : AiDocUiState
    data class Error(val message: String) : AiDocUiState
}

class AiDocumentAssistantViewModel : ViewModel() {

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
                    "You are Fasynq's concise, accurate Document Assistant. " +
                        "Answer strictly based on the provided document text when possible, use crisp headings and bullet points, " +
                        "and respond in the exact language requested by the user.",
                )
            },
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<AiDocUiState>(AiDocUiState.Idle)
    val uiState: StateFlow<AiDocUiState> = _uiState.asStateFlow()

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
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
            Log.w(AI_DOC_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(AI_DOC_TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun summarizeDocument(documentText: String) {
        val trimmed = documentText.trim().take(24_000)
        if (trimmed.isBlank()) {
            _uiState.value = AiDocUiState.Error("Please load a PDF/image or paste document text first.")
            return
        }
        runPrompt(
            "Summarize the following document clearly into:\n1) One-sentence Executive Overview\n2) Key Bullet Points\n3) Action Items / Important Dates or Figures (if any).\n\nDOCUMENT:\n$trimmed",
        )
    }

    fun translateDocument(documentText: String, targetLanguage: String) {
        val trimmed = documentText.trim().take(24_000)
        if (trimmed.isBlank()) {
            _uiState.value = AiDocUiState.Error("Please load a PDF/image or paste document text first.")
            return
        }
        runPrompt(
            "Translate the following document naturally and accurately into $targetLanguage. Preserve paragraph and list structure:\n\n$trimmed",
        )
    }

    fun askQuestion(documentText: String, question: String) {
        val trimmedDoc = documentText.trim().take(24_000)
        val trimmedQ = question.trim()
        if (trimmedDoc.isBlank()) {
            _uiState.value = AiDocUiState.Error("Please load a PDF/image or paste document text first.")
            return
        }
        if (trimmedQ.isBlank()) {
            _uiState.value = AiDocUiState.Error("Please enter a question about the document.")
            return
        }
        runPrompt(
            "Answer the user's question based on the document below. If the answer is not in the document, state that clearly.\n\nQUESTION: $trimmedQ\n\nDOCUMENT:\n$trimmedDoc",
        )
    }

    fun resetOutput() {
        _uiState.value = AiDocUiState.Idle
    }

    private fun runPrompt(prompt: String) {
        viewModelScope.launch {
            try {
                val fullText = runWithFallback { model ->
                    _uiState.value = AiDocUiState.Loading
                    val acc = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            acc.append(delta)
                            _uiState.value = AiDocUiState.Streaming(acc.toString())
                        }
                    }
                    acc.toString()
                }
                if (fullText.isNotBlank()) {
                    _uiState.value = AiDocUiState.Success(fullText)
                } else {
                    _uiState.value = AiDocUiState.Error("AI returned an empty response. Please retry.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_DOC_TAG, "AI request timed out after fallback", e)
                _uiState.value = AiDocUiState.Error("Request timed out. Please check internet connectivity and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_DOC_TAG, "AI Document Assistant request failed", e)
                _uiState.value = AiDocUiState.Error(e.localizedMessage ?: "AI analysis failed.")
            }
        }
    }
}
