package com.example.pdfmetadata

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.ProcessingPrivacy
import com.example.ui.components.DiscardDraftDialog
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.StandardErrorCard
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

/**
 * Dedicated strictly local, on-device PDF Metadata Viewer & Editor screen.
 * Lets users inspect, edit (Title, Author, Creation Date, Subject, Keywords, Creator, Producer),
 * or completely scrub PDF metadata without ever uploading document content off the device.
 */
@Composable
fun PdfMetadataScreen(
    initialToolId: String = "edit_metadata",
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    metadataViewModel: PdfMetadataViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val uiState by metadataViewModel.uiState.collectAsStateWithLifecycle()
    val rewardedGate = rememberRewardedInputGate()

    LaunchedEffect(initialToolId) {
        metadataViewModel.applyInitialToolDefaults(initialToolId)
    }

    DisposableEffect(Unit) {
        onDispose {
            metadataViewModel.cleanupTempFiles(context)
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            metadataViewModel.loadPdf(
                context = context,
                uri = uri,
                onLoadedHaptic = haptics::performButtonPress,
                onErrorHaptic = haptics::performError,
            )
        }
    }

    var showDiscardDialog by remember { mutableStateOf(false) }

    fun handleBackRequest() {
        haptics.performLightTick()
        if (uiState.isProcessing) {
            metadataViewModel.cancelProcessing()
        } else if (uiState.hasChanges && uiState.result == null) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler {
        handleBackRequest()
    }

    if (showDiscardDialog) {
        DiscardDraftDialog(
            title = "Discard metadata edits?",
            message = "Your updated PDF metadata properties haven't been saved yet. Discard changes and leave?",
            onConfirmDiscard = {
                showDiscardDialog = false
                onBack()
            },
            onKeepEditing = { showDiscardDialog = false },
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("pdf_metadata_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = StudioGrid.ScreenHorizontal, vertical = StudioGrid.Space12),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
            ) {
                // Unified GlassmorphicTopBar
                GlassmorphicTopBar(
                    title = stringResource(R.string.pdf_metadata_title),
                    subtitle = stringResource(R.string.pdf_metadata_subtitle),
                    onBack = { handleBackRequest() },
                    backButtonTestTag = "pdf_metadata_back_btn",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite?.let { toggle ->
                        {
                            haptics.performLightTick()
                            toggle()
                        }
                    },
                    favoriteButtonTestTag = "pdf_metadata_favorite_btn",
                )

                // On-device privacy badge + Change PDF
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)
                    if (uiState.document != null) {
                        OutlinedButton(
                            onClick = {
                                haptics.performButtonPress()
                                rewardedGate.runGatedSelection {
                                    com.example.core.SafePickerLaunchers.launch(
                                        launcher = pdfPicker,
                                        input = arrayOf("application/pdf"),
                                        context = context,
                                        fallbackErrorMessage = "No PDF picker available on this device.",
                                    )
                                }
                            },
                            shape = StudioGrid.ShapeSm,
                            modifier = Modifier.testTag("pdf_metadata_change_btn"),
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(StudioGrid.Space4))
                            Text("Change PDF", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                val doc = uiState.document
                if (doc == null) {
                    PdfMetadataEmptyCard(
                        isLoading = uiState.isLoadingFile,
                        requiresAd = rewardedGate.requiresAd,
                        isLoadingAd = rewardedGate.isLoadingAd,
                        onSelectPdf = {
                            haptics.performButtonPress()
                            rewardedGate.runGatedSelection {
                                com.example.core.SafePickerLaunchers.launch(
                                    launcher = pdfPicker,
                                    input = arrayOf("application/pdf"),
                                    context = context,
                                    fallbackErrorMessage = "No PDF picker available on this device.",
                                )
                            }
                        },
                        onLoadSample = {
                            haptics.performButtonPress()
                            metadataViewModel.loadSamplePdf(
                                context = context,
                                onLoadedHaptic = haptics::performProcessingComplete,
                                onErrorHaptic = haptics::performError,
                            )
                        },
                    )
                } else {
                    PdfMetadataDocumentCard(
                        doc = doc,
                        onClear = {
                            haptics.performHeavyAction()
                            metadataViewModel.clearDocument()
                        },
                    )

                    PdfMetadataEditorCard(
                        fields = uiState.editedMetadata,
                        scrubMode = uiState.scrubMode,
                        hasChanges = uiState.hasChanges,
                        onUpdateTitle = metadataViewModel::updateTitle,
                        onUpdateAuthor = metadataViewModel::updateAuthor,
                        onUpdateCreationDate = metadataViewModel::updateCreationDate,
                        onSetCreationDateNow = {
                            haptics.performLightTick()
                            metadataViewModel.setCreationDateToNow()
                        },
                        onUpdateSubject = metadataViewModel::updateSubject,
                        onUpdateKeywords = metadataViewModel::updateKeywords,
                        onUpdateCreator = metadataViewModel::updateCreator,
                        onUpdateProducer = metadataViewModel::updateProducer,
                        onToggleScrubMode = { enabled ->
                            haptics.performLightTick()
                            metadataViewModel.toggleScrubMode(enabled)
                        },
                        onReset = {
                            haptics.performLightTick()
                            metadataViewModel.resetToOriginal()
                        },
                    )

                    // Output Filename
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = StudioGrid.ShapeLg,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(StudioGlass.cardBrush())
                                .padding(StudioGrid.CardPadding),
                            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        ) {
                            Text(
                                text = stringResource(R.string.pdf_merge_output_name_label),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            OutlinedTextField(
                                value = uiState.outputFileName,
                                onValueChange = metadataViewModel::updateOutputFileName,
                                singleLine = true,
                                suffix = {
                                    Text(
                                        text = ".pdf",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                shape = StudioGrid.ShapeSm,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pdf_metadata_output_name_input"),
                            )
                        }
                    }

                    // Active Processing Banner
                    if (uiState.isProcessing) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = StudioGrid.ShapeMd,
                            color = StudioGlass.glassContainerColor(),
                            border = StudioGlass.cardBorder(highlighted = true),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(StudioGlass.cardBrush(accentHighlight = true))
                                    .padding(StudioGrid.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = uiState.statusMessage.ifBlank { "Updating metadata…" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = {
                                            haptics.performLightTick()
                                            metadataViewModel.cancelProcessing()
                                        },
                                        modifier = Modifier.testTag("pdf_metadata_cancel_btn"),
                                    ) {
                                        Text("Cancel")
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { uiState.progress.coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    // Apply Metadata CTA
                    Button(
                        onClick = {
                            haptics.performButtonPress()
                            metadataViewModel.applyMetadataChanges(
                                context = context,
                                onCompleteHaptic = haptics::performProcessingComplete,
                                onErrorHaptic = haptics::performError,
                            )
                        },
                        enabled = uiState.canApply,
                        shape = StudioGrid.ShapeMd,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(StudioGrid.PrimaryButtonHeight)
                            .testTag("pdf_metadata_run_btn"),
                    ) {
                        if (uiState.isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(StudioGrid.Space12))
                            Text(
                                text = "Writing Metadata Locally…",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Icon(
                                imageVector = if (uiState.scrubMode) Icons.Rounded.CleaningServices else Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(StudioGrid.Space8))
                            Text(
                                text = if (uiState.scrubMode) {
                                    stringResource(R.string.pdf_metadata_scrub_cta)
                                } else {
                                    stringResource(R.string.pdf_metadata_apply_cta)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    val result = uiState.result
                    if (result != null) {
                        PdfMetadataResultCard(
                            result = result,
                            isSaving = uiState.isSaving,
                            saveSuccessMessage = uiState.saveSuccessMessage,
                            onSave = {
                                haptics.performButtonPress()
                                metadataViewModel.saveUpdatedPdf(
                                    context = context,
                                    onSuccessHaptic = haptics::performProcessingComplete,
                                    onErrorHaptic = haptics::performError,
                                )
                            },
                            onShare = {
                                haptics.performButtonPress()
                                metadataViewModel.shareUpdatedPdf(context)
                            },
                            onPrint = {
                                haptics.performButtonPress()
                                metadataViewModel.printUpdatedPdf(context)
                            },
                        )
                    }
                }

                if (uiState.errorMessage != null) {
                    StandardErrorCard(
                        message = uiState.errorMessage ?: "Metadata operation failed.",
                        onRetry = {
                            haptics.performButtonPress()
                            metadataViewModel.clearError()
                            if (uiState.canApply) {
                                metadataViewModel.applyMetadataChanges(
                                    context = context,
                                    onCompleteHaptic = haptics::performProcessingComplete,
                                    onErrorHaptic = haptics::performError,
                                )
                            }
                        },
                        onBack = onBack,
                        onReportIssue = onReportIssue,
                    )
                }

                Spacer(Modifier.height(StudioGrid.Space24))
            }
        }
    }
}
