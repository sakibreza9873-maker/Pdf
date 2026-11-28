package com.example.pdfmetadata

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.FileExportHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel for the strictly on-device PDF Metadata Viewer & Editor module.
 */
class PdfMetadataViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PdfMetadataUiState())
    val uiState: StateFlow<PdfMetadataUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun applyInitialToolDefaults(toolId: String) {
        val shouldScrub = toolId in setOf("remove_metadata", "remove_sensitive_metadata")
        if (shouldScrub && _uiState.value.document == null) {
            _uiState.update { it.copy(scrubMode = true) }
        }
    }

    fun loadPdf(
        context: Context,
        uri: Uri,
        onLoadedHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val appContext = context.applicationContext
        activeJob?.cancel()
        recycleCoverBitmap()
        _uiState.update {
            it.copy(
                isLoadingFile = true,
                result = null,
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val info = PdfMetadataEngine.inspectPdf(appContext, uri)
                val base = info.displayName.substringBeforeLast(".").take(48).ifBlank { "Document" }
                _uiState.update { state ->
                    state.copy(
                        document = info,
                        editedMetadata = info.originalMetadata,
                        outputFileName = if (state.scrubMode) "${base}_scrubbed" else "${base}_metadata",
                        isLoadingFile = false,
                        errorMessage = null,
                    )
                }
                onLoadedHaptic()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isLoadingFile = false,
                        errorMessage = e.localizedMessage ?: "Unable to inspect the selected PDF.",
                    )
                }
            }
        }
    }

    fun loadSamplePdf(
        context: Context,
        onLoadedHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val appContext = context.applicationContext
        activeJob?.cancel()
        recycleCoverBitmap()
        _uiState.update {
            it.copy(
                isLoadingFile = true,
                result = null,
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }
        activeJob = viewModelScope.launch {
            try {
                val sample = PdfMetadataEngine.createSamplePdfWithMetadata(appContext)
                val info = PdfMetadataEngine.inspectPdf(appContext, Uri.fromFile(sample))
                _uiState.update { state ->
                    state.copy(
                        document = info,
                        editedMetadata = info.originalMetadata,
                        outputFileName = if (state.scrubMode) "Sample_Annual_Brief_scrubbed" else "Sample_Annual_Brief_edited",
                        isLoadingFile = false,
                        errorMessage = null,
                    )
                }
                onLoadedHaptic()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isLoadingFile = false,
                        errorMessage = e.localizedMessage ?: "Could not create sample PDF.",
                    )
                }
            }
        }
    }

    fun updateTitle(value: String) = updateFields { copy(title = value.take(120)) }
    fun updateAuthor(value: String) = updateFields { copy(author = value.take(120)) }
    fun updateCreationDate(value: String) = updateFields { copy(creationDateDisplay = value.take(40)) }
    fun setCreationDateToNow() = updateFields { copy(creationDateDisplay = PdfMetadataDateCodec.nowDisplay()) }
    fun updateSubject(value: String) = updateFields { copy(subject = value.take(180)) }
    fun updateKeywords(value: String) = updateFields { copy(keywords = value.take(200)) }
    fun updateCreator(value: String) = updateFields { copy(creator = value.take(120)) }
    fun updateProducer(value: String) = updateFields { copy(producer = value.take(120)) }

    private fun updateFields(transform: PdfMetadataFields.() -> PdfMetadataFields) {
        _uiState.update { state ->
            state.copy(
                scrubMode = false,
                editedMetadata = state.editedMetadata.transform(),
                saveSuccessMessage = null,
            )
        }
    }

    fun toggleScrubMode(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                scrubMode = enabled,
                saveSuccessMessage = null,
            )
        }
    }

    fun resetToOriginal() {
        _uiState.update { state ->
            val orig = state.document?.originalMetadata ?: return@update state
            state.copy(
                scrubMode = false,
                editedMetadata = orig,
                saveSuccessMessage = null,
            )
        }
    }

    fun updateOutputFileName(raw: String) {
        val cleaned = raw.replace(Regex("[/\\\\:*?\"<>|]"), "").take(64)
        _uiState.update { it.copy(outputFileName = cleaned) }
    }

    fun applyMetadataChanges(
        context: Context,
        onCompleteHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val state = _uiState.value
        val doc = state.document ?: return
        val appContext = context.applicationContext

        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isProcessing = true,
                progress = 0.08f,
                statusMessage = if (state.scrubMode) "Scrubbing metadata locally…" else "Writing metadata locally…",
                result = null,
                saveSuccessMessage = null,
                errorMessage = null,
            )
        }

        activeJob = viewModelScope.launch {
            try {
                val res = PdfMetadataEngine.writeUpdatedMetadata(
                    context = appContext,
                    uri = doc.uri,
                    metadata = state.editedMetadata,
                    scrubAll = state.scrubMode,
                    outputBaseName = state.outputFileName,
                    onProgress = { prog, msg ->
                        _uiState.update { curr ->
                            curr.copy(progress = prog.coerceIn(0.08f, 0.99f), statusMessage = msg)
                        }
                    },
                )
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        progress = 1f,
                        statusMessage = if (res.scrubbedAll) "Metadata scrubbed locally" else "Metadata updated locally",
                        result = res,
                        errorMessage = null,
                    )
                }
                onCompleteHaptic()
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isProcessing = false, progress = 0f, statusMessage = "") }
                throw e
            } catch (e: Exception) {
                onErrorHaptic()
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        progress = 0f,
                        errorMessage = e.localizedMessage ?: "Failed to update PDF metadata.",
                    )
                }
            }
        }
    }

    fun cancelProcessing() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update { it.copy(isProcessing = false, progress = 0f, statusMessage = "") }
    }

    fun saveUpdatedPdf(
        context: Context,
        onSuccessHaptic: () -> Unit = {},
        onErrorHaptic: () -> Unit = {},
    ) {
        val file = _uiState.value.result?.outputFile ?: return
        val appContext = context.applicationContext
        val desiredName = _uiState.value.outputFileName
            .trim()
            .removeSuffix(".pdf")
            .ifBlank { "EveryTool_Metadata_Updated" } + ".pdf"

        _uiState.update { it.copy(isSaving = true, errorMessage = null, saveSuccessMessage = null) }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                FileExportHelper.saveFileToDevice(
                    context = appContext,
                    sourceFile = file,
                    mimeType = "application/pdf",
                    displayName = desiredName,
                )
            }
            res
                .onSuccess { msg ->
                    onSuccessHaptic()
                    _uiState.update { it.copy(isSaving = false, saveSuccessMessage = msg, errorMessage = null) }
                }
                .onFailure { err ->
                    onErrorHaptic()
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = err.localizedMessage ?: "Could not save PDF.")
                    }
                }
        }
    }

    fun shareUpdatedPdf(context: Context) {
        val file = _uiState.value.result?.outputFile ?: return
        FileExportHelper.shareFile(
            context = context,
            file = file,
            mimeType = "application/pdf",
            chooserTitle = "Share Updated PDF",
        ).onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Could not open share sheet.") }
        }
    }

    fun printUpdatedPdf(context: Context) {
        val file = _uiState.value.result?.outputFile ?: return
        FileExportHelper.printPdfFile(
            context = context,
            pdfFile = file,
            jobName = file.nameWithoutExtension,
        ).onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Unable to start print job.") }
        }
    }

    fun clearDocument() {
        activeJob?.cancel()
        recycleCoverBitmap()
        _uiState.update { PdfMetadataUiState() }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun cleanupTempFiles(context: Context) {
        activeJob?.cancel()
        recycleCoverBitmap()
        FileExportHelper.cleanupTempFiles(context.applicationContext)
    }

    private fun recycleCoverBitmap() {
        _uiState.value.document?.coverPreview?.let { if (!it.isRecycled) it.recycle() }
    }

    override fun onCleared() {
        activeJob?.cancel()
        recycleCoverBitmap()
        super.onCleared()
    }
}
