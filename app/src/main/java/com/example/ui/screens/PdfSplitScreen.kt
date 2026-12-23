package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.ProcessingPrivacy
import com.example.engine.FileExportHelper
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.RewardedWatchAdPill
import com.example.ui.components.StandardErrorCard
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.viewmodel.ExtractedPdfFile
import com.example.viewmodel.PageSelectionPreset
import com.example.viewmodel.PdfSplitUiState
import com.example.viewmodel.PdfSplitViewModel
import com.example.viewmodel.SplitPageItem

/**
 * Dedicated on-device PDF Split & Extract Pages screen allowing users to load a PDF via SAF,
 * visually select specific pages or type page ranges (e.g. "1, 3-5"), extract each page into
 * an individual standalone PDF file on a background coroutine, and save/share/print them with
 * full HapticFeedbackManager tactile feedback.
 */
@Composable
fun PdfSplitScreen(
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    splitViewModel: PdfSplitViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val uiState by splitViewModel.uiState.collectAsStateWithLifecycle()
    val rewardedGate = rememberRewardedInputGate()

    DisposableEffect(Unit) {
        onDispose {
            splitViewModel.cleanupTempFiles(context)
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            splitViewModel.loadPdfUri(
                context = context,
                uri = uri,
                onLoadedHaptic = haptics::performProcessingComplete,
                onErrorHaptic = haptics::performError,
            )
        }
    }

    BackHandler {
        if (uiState.isSplitting) {
            haptics.performLightTick()
            splitViewModel.cancelSplit()
        } else {
            haptics.performLightTick()
            onBack()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("pdf_split_screen"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Unified GlassmorphicTopBar
                GlassmorphicTopBar(
                    title = stringResource(R.string.pdf_split_title),
                    subtitle = stringResource(R.string.pdf_split_subtitle),
                    onBack = {
                        haptics.performLightTick()
                        if (uiState.isSplitting) splitViewModel.cancelSplit()
                        onBack()
                    },
                    backButtonTestTag = "pdf_split_back_btn",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite?.let { toggle ->
                        {
                            haptics.performLightTick()
                            toggle()
                        }
                    },
                    favoriteButtonTestTag = "pdf_split_favorite_btn",
                )

                // Local-first privacy badge + Replace PDF action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)
                    if (uiState.hasDocument) {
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
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("pdf_split_change_pdf_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pdf_split_change_pdf),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }

                // Empty State vs Loaded Document Workspace
                if (!uiState.hasDocument) {
                    PdfSplitEmptyCard(
                        isLoading = uiState.isLoadingDocument,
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
                            splitViewModel.loadSamplePdf(
                                context = context,
                                onLoadedHaptic = haptics::performProcessingComplete,
                                onErrorHaptic = haptics::performError,
                            )
                        },
                    )
                } else {
                    // Loaded Source Document Summary Card
                    SourcePdfSummaryCard(
                        uiState = uiState,
                        onClear = {
                            haptics.performHeavyAction()
                            splitViewModel.clearDocument()
                        },
                    )

                    // Page Range & Quick Preset Selection Card
                    PageSelectionControlsCard(
                        uiState = uiState,
                        onRangeChange = splitViewModel::updateRangeInput,
                        onPresetClick = { preset ->
                            if (preset == PageSelectionPreset.CLEAR) {
                                haptics.performHeavyAction()
                            } else {
                                haptics.performLightTick()
                            }
                            splitViewModel.selectPreset(preset)
                        },
                    )

                    // Interactive Visual Page Picker Grid
                    VisualPagePickerCard(
                        uiState = uiState,
                        onTogglePage = { pageNum ->
                            haptics.performLightTick()
                            splitViewModel.togglePage(pageNum)
                        },
                    )

                    // Individual File Naming Prefix Card
                    OutputNamingPrefixCard(
                        prefix = uiState.filePrefix,
                        samplePageNumber = uiState.sortedSelectedPages.firstOrNull() ?: 1,
                        onPrefixChange = splitViewModel::updateFilePrefix,
                    )

                    // Active Extraction Progress Banner
                    if (uiState.isSplitting) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = uiState.statusMessage.ifBlank { "Splitting selected pages…" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = {
                                            haptics.performLightTick()
                                            splitViewModel.cancelSplit()
                                        },
                                        modifier = Modifier.testTag("pdf_split_cancel_btn"),
                                    ) {
                                        Text("Cancel")
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { uiState.splitProgress.coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    // Primary Split / Extract CTA
                    val selectedCount = uiState.sortedSelectedPages.size
                    Button(
                        onClick = {
                            haptics.performButtonPress()
                            splitViewModel.splitSelectedPages(
                                context = context,
                                onCompleteHaptic = haptics::performProcessingComplete,
                                onErrorHaptic = haptics::performError,
                            )
                        },
                        enabled = uiState.canSplit,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("pdf_split_run_btn"),
                    ) {
                        if (uiState.isSplitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Extracting Pages…",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CallSplit,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (selectedCount > 0) {
                                    "Extract $selectedCount ${if (selectedCount == 1) "Page" else "Pages"} as Individual PDFs"
                                } else {
                                    "Select at least 1 page to extract"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    if (selectedCount >= 1) {
                        OutlinedButton(
                            onClick = {
                                haptics.performButtonPress()
                                splitViewModel.extractCombinedSelectedPdf(
                                    context = context,
                                    onCompleteHaptic = haptics::performProcessingComplete,
                                    onErrorHaptic = haptics::performError,
                                )
                            },
                            enabled = uiState.canSplit,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pdf_split_combined_btn"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Extract & Save Selected ($selectedCount) as 1 Combined PDF",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (uiState.combinedPdfFile != null && uiState.combinedSavedBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_split_combined_result_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = uiState.combinedPdfFile!!.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = uiState.combinedSavedBanner!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        FileExportHelper.shareFile(
                                            context = context,
                                            file = uiState.combinedPdfFile!!,
                                            mimeType = "application/pdf",
                                            chooserTitle = "Share Combined PDF",
                                        )
                                    },
                                    modifier = Modifier.testTag("pdf_split_combined_share_btn"),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share Combined PDF")
                                }
                            }
                        }
                    }

                    // Extracted Individual Files Result Card
                    if (uiState.extractedFiles.isNotEmpty()) {
                        ExtractedFilesResultCard(
                            uiState = uiState,
                            onSaveAll = {
                                haptics.performButtonPress()
                                splitViewModel.saveAllExtractedFiles(
                                    context = context,
                                    onSuccessHaptic = haptics::performProcessingComplete,
                                    onErrorHaptic = haptics::performError,
                                )
                            },
                            onSaveSingle = { pageNum ->
                                haptics.performButtonPress()
                                splitViewModel.saveSingleExtractedFile(
                                    context = context,
                                    pageNumber = pageNum,
                                    onSuccessHaptic = haptics::performProcessingComplete,
                                    onErrorHaptic = haptics::performError,
                                )
                            },
                            onShareSingle = { item ->
                                haptics.performButtonPress()
                                splitViewModel.shareExtractedFile(context, item)
                            },
                            onPrintSingle = { item ->
                                haptics.performButtonPress()
                                splitViewModel.printExtractedFile(context, item)
                            },
                        )
                    }
                }

                if (uiState.errorMessage != null) {
                    StandardErrorCard(
                        message = uiState.errorMessage ?: "An error occurred.",
                        onRetry = {
                            haptics.performButtonPress()
                            splitViewModel.clearError()
                            if (uiState.canSplit) {
                                splitViewModel.splitSelectedPages(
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

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun PdfSplitEmptyCard(
    isLoading: Boolean,
    requiresAd: Boolean = false,
    isLoadingAd: Boolean = false,
    onSelectPdf: () -> Unit,
    onLoadSample: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CallSplit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }

            Text(
                text = "Split PDF Into Individual Pages",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Open any PDF document, tap the exact pages or enter a page range (like 1, 3-5), and save every extracted page as its own standalone PDF file — 100% on-device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Button(
                onClick = onSelectPdf,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pdf_split_select_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureAsPdf,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pdf_split_select_pdf),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (requiresAd) {
                    Spacer(Modifier.width(8.dp))
                    RewardedWatchAdPill(
                        visible = true,
                        isLoading = isLoadingAd,
                        onPrimaryContainer = true,
                    )
                }
            }

            OutlinedButton(
                onClick = onLoadSample,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pdf_split_sample_btn"),
            ) {
                Text(
                    text = stringResource(R.string.pdf_split_try_sample),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun SourcePdfSummaryCard(
    uiState: PdfSplitUiState,
    onClear: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_split_source_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = uiState.sourceDisplayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${uiState.totalPageCount} ${if (uiState.totalPageCount == 1) "page" else "pages"} · ${FileExportHelper.formatFileSize(uiState.sourceSizeBytes)} · ${uiState.sortedSelectedPages.size} selected",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("pdf_split_clear_doc_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = stringResource(R.string.pdf_split_clear_doc_desc),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PageSelectionControlsCard(
    uiState: PdfSplitUiState,
    onRangeChange: (String) -> Unit,
    onPresetClick: (PageSelectionPreset) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.pdf_split_range_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "${uiState.sortedSelectedPages.size} / ${uiState.totalPageCount} selected",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            OutlinedTextField(
                value = uiState.rangeInput,
                onValueChange = onRangeChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = stringResource(R.string.pdf_split_range_hint),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                isError = uiState.rangeError != null,
                supportingText = if (uiState.rangeError != null) {
                    { Text(uiState.rangeError) }
                } else {
                    { Text("Tap pages below or type page numbers & ranges (e.g. 1, 3-5).") }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_split_range_input"),
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(PageSelectionPreset.entries) { preset ->
                    val isSelected = when (preset) {
                        PageSelectionPreset.ALL -> uiState.sortedSelectedPages.size == uiState.totalPageCount && uiState.totalPageCount > 0
                        PageSelectionPreset.ODD -> uiState.totalPageCount > 0 && uiState.sortedSelectedPages == (1..uiState.totalPageCount).filter { it % 2 == 1 }
                        PageSelectionPreset.EVEN -> uiState.totalPageCount >= 2 && uiState.sortedSelectedPages == (1..uiState.totalPageCount).filter { it % 2 == 0 }
                        PageSelectionPreset.CLEAR -> uiState.sortedSelectedPages.isEmpty()
                        else -> false
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { onPresetClick(preset) },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.testTag("pdf_split_preset_${preset.name.lowercase()}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun VisualPagePickerCard(
    uiState: PdfSplitUiState,
    onTogglePage: (Int) -> Unit,
) {
    var inspectedPage by remember { mutableStateOf<SplitPageItem?>(null) }
    val activePreviewItem = inspectedPage
    if (activePreviewItem?.previewBitmap != null) {
        FullScreenImagePreviewModal(
            title = "PDF Page ${activePreviewItem.pageNumber} Preview",
            primaryBitmap = activePreviewItem.previewBitmap,
            subtitleMeta = "${uiState.totalPageCount} pages · ${activePreviewItem.previewBitmap.width} × ${activePreviewItem.previewBitmap.height} px",
            onDismiss = { inspectedPage = null },
        )
    }

    val firstInspectable = uiState.pageThumbnails.firstOrNull {
        it.pageNumber in uiState.selectedPages && it.previewBitmap != null
    } ?: uiState.pageThumbnails.firstOrNull { it.previewBitmap != null }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.pdf_split_pick_pages_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (firstInspectable != null) {
                    FullPreviewActionPill(
                        onClick = { inspectedPage = firstInspectable },
                        testTag = "pdf_split_full_preview_btn",
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = when {
                    maxWidth >= 560.dp -> 4
                    maxWidth >= 340.dp -> 3
                    else -> 2
                }
                val rows = uiState.pageThumbnails.chunked(columns)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowItems.forEach { item ->
                                val selected = item.pageNumber in uiState.selectedPages
                                SplitPageThumbnailTile(
                                    item = item,
                                    isSelected = selected,
                                    onClick = { onTogglePage(item.pageNumber) },
                                    onFullPreview = item.previewBitmap?.let { { inspectedPage = item } },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pdf_split_page_tile_${item.pageNumber}"),
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitPageThumbnailTile(
    item: SplitPageItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onFullPreview: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val borderColor = if (isSelected) primary else MaterialTheme.colorScheme.outlineVariant
    val containerColor = if (isSelected) {
        primary.copy(alpha = 0.10f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.74f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                if (item.previewBitmap != null) {
                    Image(
                        bitmap = item.previewBitmap.asImageBitmap(),
                        contentDescription = "Page ${item.pageNumber} preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = "Page ${item.pageNumber}",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = "P.${item.pageNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF334155),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Selection checkmark badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) primary else Color.Black.copy(alpha = 0.45f),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (isSelected) "Page ${item.pageNumber} selected" else "Page ${item.pageNumber} unselected",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }

                if (onFullPreview != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .clickable(onClick = onFullPreview)
                            .testTag("pdf_split_tile_preview_${item.pageNumber}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Full Preview page ${item.pageNumber}",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Text(
                text = "Page ${item.pageNumber}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OutputNamingPrefixCard(
    prefix: String,
    samplePageNumber: Int,
    onPrefixChange: (String) -> Unit,
) {
    val cleanPreviewPrefix = prefix.trim().ifBlank { "EveryTool_Split" }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.pdf_split_prefix_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = prefix,
                onValueChange = onPrefixChange,
                singleLine = true,
                suffix = {
                    Text(
                        text = "_page_N.pdf",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_split_prefix_input"),
            )
            Text(
                text = "Example: ${cleanPreviewPrefix}_page_${samplePageNumber}.pdf",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ExtractedFilesResultCard(
    uiState: PdfSplitUiState,
    onSaveAll: () -> Unit,
    onSaveSingle: (Int) -> Unit,
    onShareSingle: (ExtractedPdfFile) -> Unit,
    onPrintSingle: (ExtractedPdfFile) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_split_result_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Extracted Individual PDFs Ready",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${uiState.extractedFiles.size} ${if (uiState.extractedFiles.size == 1) "file" else "files"} · ${FileExportHelper.formatFileSize(uiState.totalExtractedBytes)} total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (uiState.saveAllBanner != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_split_save_success_banner"),
                ) {
                    Text(
                        text = uiState.saveAllBanner,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = onSaveAll,
                enabled = !uiState.isSavingAll && uiState.savingPageNumber == null,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pdf_split_save_all_btn"),
            ) {
                if (uiState.isSavingAll) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Saving Individual Files…")
                } else {
                    Icon(
                        imageVector = if (uiState.allSaved) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (uiState.allSaved) {
                            "Saved All ${uiState.extractedFiles.size} Individual PDFs"
                        } else {
                            "Save All ${uiState.extractedFiles.size} Individual PDFs"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Individual Extracted Page Rows
            var previewExtracted by remember { mutableStateOf<ExtractedPdfFile?>(null) }
            val activeExt = previewExtracted
            if (activeExt?.previewBitmap != null) {
                FullScreenImagePreviewModal(
                    title = activeExt.displayName,
                    primaryBitmap = activeExt.previewBitmap,
                    subtitleMeta = "Page ${activeExt.pageNumber} · ${FileExportHelper.formatFileSize(activeExt.sizeBytes)}",
                    onDismiss = { previewExtracted = null },
                )
            }
            val firstExtractedPreview = uiState.extractedFiles.firstOrNull { it.previewBitmap != null }
            if (firstExtractedPreview != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Extracted Pages (${uiState.extractedFiles.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FullPreviewActionPill(
                        onClick = { previewExtracted = firstExtractedPreview },
                        testTag = "pdf_split_extracted_full_preview_btn",
                    )
                }
            }
            uiState.extractedFiles.forEach { item ->
                ExtractedPageFileRow(
                    item = item,
                    isSaving = uiState.savingPageNumber == item.pageNumber,
                    onSave = { onSaveSingle(item.pageNumber) },
                    onShare = { onShareSingle(item) },
                    onPrint = { onPrintSingle(item) },
                    onPreview = item.previewBitmap?.let { { previewExtracted = item } },
                )
            }
        }
    }
}

@Composable
private fun ExtractedPageFileRow(
    item: ExtractedPdfFile,
    isSaving: Boolean,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onPreview: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_split_output_row_${item.pageNumber}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isSaved) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .then(if (onPreview != null) Modifier.clickable(onClick = onPreview) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (item.previewBitmap != null) {
                    Image(
                        bitmap = item.previewBitmap.asImageBitmap(),
                        contentDescription = "Extracted page ${item.pageNumber} thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Page ${item.pageNumber} · ${FileExportHelper.formatFileSize(item.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (item.isSaved) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = "Saved",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onSave,
                    enabled = !isSaving,
                    modifier = Modifier.testTag("pdf_split_save_page_${item.pageNumber}"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Icon(
                            imageVector = if (item.isSaved) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                            contentDescription = stringResource(R.string.pdf_split_save_single_desc),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("pdf_split_share_page_${item.pageNumber}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.pdf_split_share_single_desc),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onPrint,
                    modifier = Modifier.testTag("pdf_split_print_page_${item.pageNumber}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Print,
                        contentDescription = stringResource(R.string.pdf_split_print_single_desc),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
