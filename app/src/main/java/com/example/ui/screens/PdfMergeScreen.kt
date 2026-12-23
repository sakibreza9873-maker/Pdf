package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.MergeType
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
import androidx.compose.runtime.getValue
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
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PdfMergeEmptyCard
import com.example.ui.components.PdfMergeQueueCard
import com.example.ui.components.PdfMergeResultCard
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.StandardErrorCard
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.viewmodel.PdfMergeViewModel

/**
 * Dedicated on-device Batch Merge PDF screen allowing users to select multiple PDFs via
 * zero-permission Android SAF, drag-and-drop reorder them smoothly, sort/reverse the batch,
 * choose a custom output name, combine them on a background coroutine, and save/share/print.
 */
@Composable
fun PdfMergeScreen(
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    mergeViewModel: PdfMergeViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val uiState by mergeViewModel.uiState.collectAsStateWithLifecycle()
    val rewardedGate = rememberRewardedInputGate()

    DisposableEffect(Unit) {
        onDispose {
            mergeViewModel.cleanupTempFiles(context)
        }
    }

    val multiPdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            mergeViewModel.addPdfUris(
                context = context,
                uris = uris,
                onAddedHaptic = haptics::performButtonPress,
                onErrorHaptic = haptics::performError,
            )
        }
    }

    BackHandler {
        if (uiState.isMerging) {
            haptics.performLightTick()
            mergeViewModel.cancelMerge()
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
            .testTag("pdf_merge_screen"),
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
                GlassmorphicTopBar(
                    title = stringResource(R.string.pdf_merge_title),
                    subtitle = stringResource(R.string.pdf_merge_subtitle),
                    onBack = {
                        haptics.performLightTick()
                        if (uiState.isMerging) mergeViewModel.cancelMerge()
                        onBack()
                    },
                    backButtonTestTag = "pdf_merge_back_btn",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite?.let { toggle ->
                        {
                            haptics.performLightTick()
                            toggle()
                        }
                    },
                    favoriteButtonTestTag = "pdf_merge_favorite_btn",
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)
                    if (uiState.selectedPdfs.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                haptics.performButtonPress()
                                rewardedGate.runGatedSelection {
                                    com.example.core.SafePickerLaunchers.launch(
                                        launcher = multiPdfPicker,
                                        input = arrayOf("application/pdf"),
                                        context = context,
                                        fallbackErrorMessage = "No PDF picker available on this device.",
                                    )
                                }
                            },
                            shape = StudioGrid.ShapeSm,
                            modifier = Modifier.testTag("pdf_merge_add_more_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(StudioGrid.Space4))
                            Text(
                                text = stringResource(R.string.pdf_merge_add_more),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }

                if (uiState.selectedPdfs.isEmpty()) {
                    PdfMergeEmptyCard(
                        isLoading = uiState.isLoadingFiles,
                        requiresAd = rewardedGate.requiresAd,
                        isLoadingAd = rewardedGate.isLoadingAd,
                        onSelectPdfs = {
                            haptics.performButtonPress()
                            rewardedGate.runGatedSelection {
                                com.example.core.SafePickerLaunchers.launch(
                                    launcher = multiPdfPicker,
                                    input = arrayOf("application/pdf"),
                                    context = context,
                                    fallbackErrorMessage = "No PDF picker available on this device.",
                                )
                            }
                        },
                        onLoadSamples = {
                            haptics.performButtonPress()
                            mergeViewModel.loadSamplePdfs(
                                context = context,
                                onLoadedHaptic = haptics::performProcessingComplete,
                                onErrorHaptic = haptics::performError,
                            )
                        },
                    )
                } else {
                    PdfMergeQueueCard(
                        uiState = uiState,
                        onMoveItem = { fromIdx, toIdx ->
                            haptics.performLightTick()
                            mergeViewModel.moveItem(fromIdx, toIdx)
                        },
                        onDragStartHaptic = haptics::performButtonPress,
                        onSortByName = {
                            haptics.performLightTick()
                            mergeViewModel.sortByNameAsc()
                        },
                        onReverseOrder = {
                            haptics.performLightTick()
                            mergeViewModel.reverseOrder()
                        },
                        onMoveUp = { idx ->
                            haptics.performLightTick()
                            mergeViewModel.moveItemUp(idx)
                        },
                        onMoveDown = { idx ->
                            haptics.performLightTick()
                            mergeViewModel.moveItemDown(idx)
                        },
                        onRemove = { id ->
                            haptics.performHeavyAction()
                            mergeViewModel.removeItem(id)
                        },
                        onClearAll = {
                            haptics.performHeavyAction()
                            mergeViewModel.clearAll()
                        },
                    )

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
                                onValueChange = mergeViewModel::updateOutputFileName,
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
                                    .testTag("pdf_merge_output_name_input"),
                            )
                        }
                    }

                    if (uiState.isMerging) {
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
                                        text = uiState.statusMessage.ifBlank { "Merging PDFs…" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = {
                                            haptics.performLightTick()
                                            mergeViewModel.cancelMerge()
                                        },
                                        modifier = Modifier.testTag("pdf_merge_cancel_btn"),
                                    ) {
                                        Text("Cancel")
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { uiState.mergeProgress.coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            haptics.performButtonPress()
                            mergeViewModel.mergePdfs(
                                context = context,
                                onCompleteHaptic = haptics::performProcessingComplete,
                                onErrorHaptic = haptics::performError,
                            )
                        },
                        enabled = uiState.canMerge,
                        shape = StudioGrid.ShapeMd,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(StudioGrid.PrimaryButtonHeight)
                            .testTag("pdf_merge_run_btn"),
                    ) {
                        if (uiState.isMerging) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(StudioGrid.Space12))
                            Text(
                                text = "Combining ${uiState.selectedPdfs.size} PDFs…",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MergeType,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(StudioGrid.Space8))
                            Text(
                                text = if (uiState.selectedPdfs.size >= 2) {
                                    "Batch Merge ${uiState.selectedPdfs.size} PDFs (${uiState.totalInputPages} pages)"
                                } else {
                                    "Select at least 2 PDFs to merge"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    if (uiState.mergedFile != null) {
                        PdfMergeResultCard(
                            uiState = uiState,
                            onSave = {
                                haptics.performButtonPress()
                                mergeViewModel.saveMergedPdf(
                                    context = context,
                                    onSuccessHaptic = haptics::performProcessingComplete,
                                    onErrorHaptic = haptics::performError,
                                )
                            },
                            onShare = {
                                haptics.performButtonPress()
                                mergeViewModel.shareMergedPdf(context)
                            },
                            onPrint = {
                                haptics.performButtonPress()
                                mergeViewModel.printMergedPdf(context)
                            },
                        )
                    }
                }

                if (uiState.errorMessage != null) {
                    StandardErrorCard(
                        message = uiState.errorMessage ?: "An error occurred.",
                        onRetry = {
                            haptics.performButtonPress()
                            mergeViewModel.clearError()
                            if (uiState.canMerge) {
                                mergeViewModel.mergePdfs(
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
