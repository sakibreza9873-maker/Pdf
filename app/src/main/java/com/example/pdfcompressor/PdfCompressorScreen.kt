package com.example.pdfcompressor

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
import androidx.compose.material.icons.rounded.Compress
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
import com.example.engine.FileExportHelper
import com.example.ui.components.EasyShareModalSheet
import com.example.ui.components.EasySharePayload
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.StandardErrorCard
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

/**
 * Dedicated strictly local, on-device PDF Compressor screen.
 * Reduces PDF size via readability-preserving contrast enhancement and native PDF DCTDecode
 * compression without uploading documents to any server or cloud service.
 */
@Composable
fun PdfCompressorScreen(
    initialToolId: String = "compress_pdf",
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onChainToTool: (String) -> Unit = {},
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    compressorViewModel: PdfCompressorViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val uiState by compressorViewModel.uiState.collectAsStateWithLifecycle()
    val rewardedGate = rememberRewardedInputGate()
    var showEasyShareSheet by remember { mutableStateOf(false) }

    LaunchedEffect(initialToolId) {
        compressorViewModel.applyInitialToolDefaults(initialToolId)
    }

    DisposableEffect(Unit) {
        onDispose {
            compressorViewModel.cleanupTempFiles(context)
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            compressorViewModel.loadPdf(
                context = context,
                uri = uri,
                onLoadedHaptic = haptics::performButtonPress,
                onErrorHaptic = haptics::performError,
            )
        }
    }

    BackHandler {
        if (uiState.isCompressing) {
            haptics.performLightTick()
            compressorViewModel.cancelCompression()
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
            .testTag("pdf_compressor_screen"),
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
                // Header
                GlassmorphicTopBar(
                    title = stringResource(R.string.pdf_compressor_title),
                    subtitle = stringResource(R.string.pdf_compressor_subtitle),
                    onBack = {
                        haptics.performLightTick()
                        if (uiState.isCompressing) compressorViewModel.cancelCompression()
                        onBack()
                    },
                    backButtonTestTag = "pdf_compressor_back_btn",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite?.let { toggle ->
                        {
                            haptics.performLightTick()
                            toggle()
                        }
                    },
                    favoriteButtonTestTag = "pdf_compressor_favorite_btn",
                )

                // On-device privacy badge + Change PDF button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)
                    if (uiState.selectedDocument != null) {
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
                            modifier = Modifier.testTag("pdf_compressor_change_btn"),
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(StudioGrid.Space4))
                            Text("Change PDF", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                val selectedDoc = uiState.selectedDocument
                if (selectedDoc == null) {
                    PdfCompressorEmptyCard(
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
                            compressorViewModel.loadSamplePdf(
                                context = context,
                                onLoadedHaptic = haptics::performProcessingComplete,
                                onErrorHaptic = haptics::performError,
                            )
                        },
                    )
                } else {
                    PdfCompressorDocumentCard(
                        doc = selectedDoc,
                        onChangePdf = {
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
                        onClear = {
                            haptics.performHeavyAction()
                            compressorViewModel.clearDocument()
                        },
                    )

                    PdfCompressorSettingsCard(
                        config = uiState.config,
                        onSelectPreset = { preset ->
                            haptics.performLightTick()
                            compressorViewModel.selectPreset(preset)
                        },
                        onSelectColorMode = { mode ->
                            haptics.performLightTick()
                            compressorViewModel.selectColorMode(mode)
                        },
                        onUpdateDpi = compressorViewModel::updateCustomDpi,
                        onUpdateQuality = compressorViewModel::updateCustomQuality,
                        onToggleStripMetadata = { enabled ->
                            haptics.performLightTick()
                            compressorViewModel.toggleStripMetadata(enabled)
                        },
                        onToggleTargetSize = { enabled ->
                            haptics.performLightTick()
                            compressorViewModel.toggleTargetSize(enabled)
                        },
                        onUpdateTargetSizeKb = compressorViewModel::updateTargetSizeKb,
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
                                onValueChange = compressorViewModel::updateOutputFileName,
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
                                    .testTag("pdf_compressor_output_name_input"),
                            )
                        }
                    }

                    // Active Compression Progress Banner
                    if (uiState.isCompressing) {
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
                                        text = uiState.statusMessage.ifBlank { "Compressing PDF…" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = {
                                            haptics.performLightTick()
                                            compressorViewModel.cancelCompression()
                                        },
                                        modifier = Modifier.testTag("pdf_compressor_cancel_btn"),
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

                    // Primary Compress CTA
                    Button(
                        onClick = {
                            haptics.performButtonPress()
                            compressorViewModel.compressPdf(
                                context = context,
                                onCompleteHaptic = haptics::performProcessingComplete,
                                onErrorHaptic = haptics::performError,
                            )
                        },
                        enabled = uiState.canCompress,
                        shape = StudioGrid.ShapeMd,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(StudioGrid.PrimaryButtonHeight)
                            .testTag("pdf_compressor_run_btn"),
                    ) {
                        if (uiState.isCompressing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(StudioGrid.Space12))
                            Text(
                                text = "Compressing Locally…",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(StudioGrid.Space8))
                            Text(
                                text = stringResource(R.string.pdf_compressor_run_cta),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    val report = uiState.report
                    if (showEasyShareSheet && report != null && report.outputFile.exists()) {
                        EasyShareModalSheet(
                            initialPayload = EasySharePayload(
                                file = report.outputFile,
                                mimeType = "application/pdf",
                                displayName = "${uiState.outputFileName.ifBlank { "Compressed" }}.pdf",
                                summary = "Compressed PDF (-${report.savedPercent}%) · ${FileExportHelper.formatFileSize(report.compressedBytes)}",
                            ),
                            onDismiss = { showEasyShareSheet = false },
                        )
                    }
                    if (report != null) {
                        PdfCompressorResultCard(
                            report = report,
                            isSaving = uiState.isSaving,
                            saveSuccessMessage = uiState.saveSuccessMessage,
                            onSave = {
                                haptics.performButtonPress()
                                compressorViewModel.saveCompressedPdf(
                                    context = context,
                                    onSuccessHaptic = haptics::performProcessingComplete,
                                    onErrorHaptic = haptics::performError,
                                )
                            },
                            onEasyShare = {
                                haptics.performButtonPress()
                                showEasyShareSheet = true
                            },
                            onShare = {
                                haptics.performButtonPress()
                                compressorViewModel.shareCompressedPdf(context)
                            },
                            onPrint = {
                                haptics.performButtonPress()
                                compressorViewModel.printCompressedPdf(context)
                            },
                            onChainToTool = onChainToTool,
                        )
                    }
                }

                if (uiState.errorMessage != null) {
                    StandardErrorCard(
                        message = uiState.errorMessage ?: "Compression failed.",
                        onRetry = {
                            haptics.performButtonPress()
                            compressorViewModel.clearError()
                            if (uiState.canCompress) {
                                compressorViewModel.compressPdf(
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
