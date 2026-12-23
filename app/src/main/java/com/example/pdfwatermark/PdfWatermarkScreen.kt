package com.example.pdfwatermark

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WaterDrop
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
import com.example.ads.FasynqAdManager
import com.example.data.model.ProcessingPrivacy
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.StandardErrorCard
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

/**
 * Dedicated strictly local, on-device PDF Watermarking screen.
 * Lets users overlay custom text or images (via zero-permission Photo Picker) onto PDF pages with
 * live WYSIWYG preview, opacity, 9-point/tiled positioning, rotation, and page-scope controls.
 */
@Composable
fun PdfWatermarkScreen(
    hapticEnabled: Boolean = true,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onBack: () -> Unit,
    onReportIssue: () -> Unit = {},
    watermarkViewModel: PdfWatermarkViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val uiState by watermarkViewModel.uiState.collectAsStateWithLifecycle()
    val rewardedGate = rememberRewardedInputGate()

    DisposableEffect(Unit) {
        onDispose {
            watermarkViewModel.cleanupTempFiles(context)
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            watermarkViewModel.loadPdf(
                context = context,
                uri = uri,
                onLoadedHaptic = haptics::performButtonPress,
                onErrorHaptic = haptics::performError,
            )
        }
    }

    // Zero-permission Android Photo Picker for custom logo/image watermark overlays
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            watermarkViewModel.loadWatermarkImage(
                context = context,
                uri = uri,
                onLoadedHaptic = haptics::performButtonPress,
                onErrorHaptic = haptics::performError,
            )
        }
    }

    BackHandler {
        if (uiState.isProcessing) {
            haptics.performLightTick()
            watermarkViewModel.cancelProcessing()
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
            .testTag("pdf_watermark_screen"),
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
                    title = stringResource(R.string.pdf_watermark_title),
                    subtitle = stringResource(R.string.pdf_watermark_subtitle),
                    onBack = {
                        haptics.performLightTick()
                        if (uiState.isProcessing) watermarkViewModel.cancelProcessing()
                        onBack()
                    },
                    backButtonTestTag = "pdf_watermark_back_btn",
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite?.let { toggle ->
                        {
                            haptics.performLightTick()
                            toggle()
                        }
                    },
                    favoriteButtonTestTag = "pdf_watermark_favorite_btn",
                )

                // On-device privacy badge + Change PDF
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)
                    if (uiState.sourceDocument != null) {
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
                            modifier = Modifier.testTag("pdf_watermark_change_btn"),
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(StudioGrid.Space4))
                            Text("Change PDF", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                val sourceDoc = uiState.sourceDocument
                if (sourceDoc == null) {
                    PdfWatermarkEmptyCard(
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
                            watermarkViewModel.loadSamplePdf(
                                context = context,
                                onLoadedHaptic = haptics::performProcessingComplete,
                                onErrorHaptic = haptics::performError,
                            )
                        },
                    )
                } else {
                    PdfWatermarkLivePreviewCard(
                        doc = sourceDoc,
                        config = uiState.config,
                        overlayBitmap = uiState.overlayPreviewBitmap,
                        onClear = {
                            haptics.performHeavyAction()
                            watermarkViewModel.clearDocument()
                        },
                    )

                    PdfWatermarkControlsCard(
                        config = uiState.config,
                        overlayBitmap = uiState.overlayPreviewBitmap,
                        onSelectType = { type ->
                            haptics.performLightTick()
                            watermarkViewModel.selectOverlayType(type)
                        },
                        onUpdateText = watermarkViewModel::updateText,
                        onUpdateFontSize = watermarkViewModel::updateFontSize,
                        onToggleBold = { bold ->
                            haptics.performLightTick()
                            watermarkViewModel.toggleBold(bold)
                        },
                        onSelectColor = { argb ->
                            haptics.performLightTick()
                            watermarkViewModel.selectColor(argb)
                        },
                        onPickImage = {
                            haptics.performButtonPress()
                            com.example.core.SafePickerLaunchers.launch(
                                launcher = imagePicker,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                context = context,
                                fallbackErrorMessage = "No image picker available on this device.",
                            )
                        },
                        onUpdateImageScale = watermarkViewModel::updateImageScale,
                        onUpdateOpacity = watermarkViewModel::updateOpacity,
                        onUpdateRotation = watermarkViewModel::updateRotation,
                        onSelectPosition = { pos ->
                            haptics.performLightTick()
                            watermarkViewModel.selectPosition(pos)
                        },
                        onSelectPageScope = { scope ->
                            haptics.performLightTick()
                            watermarkViewModel.selectPageScope(scope)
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
                                onValueChange = watermarkViewModel::updateOutputFileName,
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
                                    .testTag("pdf_watermark_output_name_input"),
                            )
                        }
                    }

                    // Active Processing Progress Banner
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
                                        text = uiState.statusMessage.ifBlank { "Applying watermark…" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        onClick = {
                                            haptics.performLightTick()
                                            watermarkViewModel.cancelProcessing()
                                        },
                                        modifier = Modifier.testTag("pdf_watermark_cancel_btn"),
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

                    // Apply Watermark CTA
                    Button(
                        onClick = {
                            haptics.performButtonPress()
                            watermarkViewModel.applyWatermark(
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
                            .testTag("pdf_watermark_run_btn"),
                    ) {
                        if (uiState.isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(StudioGrid.Space12))
                            Text(
                                text = "Stamping Watermark…",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(StudioGrid.Space8))
                            Text(
                                text = stringResource(R.string.pdf_watermark_run_cta),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    val result = uiState.result
                    if (result != null) {
                        PdfWatermarkResultCard(
                            result = result,
                            isSaving = uiState.isSaving,
                            saveSuccessMessage = uiState.saveSuccessMessage,
                            onSave = {
                                haptics.performButtonPress()
                                watermarkViewModel.saveWatermarkedPdf(
                                    context = context,
                                    onSuccessHaptic = haptics::performProcessingComplete,
                                    onErrorHaptic = haptics::performError,
                                )
                            },
                            onShare = {
                                haptics.performButtonPress()
                                watermarkViewModel.shareWatermarkedPdf(context)
                            },
                            onPrint = {
                                haptics.performButtonPress()
                                watermarkViewModel.printWatermarkedPdf(context)
                            },
                        )
                    }
                }

                if (uiState.errorMessage != null) {
                    StandardErrorCard(
                        message = uiState.errorMessage ?: "Watermarking failed.",
                        onRetry = {
                            haptics.performButtonPress()
                            watermarkViewModel.clearError()
                            if (uiState.canApply) {
                                watermarkViewModel.applyWatermark(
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
