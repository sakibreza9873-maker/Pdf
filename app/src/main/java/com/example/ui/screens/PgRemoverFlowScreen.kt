package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.core.SafePickerLaunchers
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.db.RecentProcessedImageEntity
import com.example.data.model.ProcessingPrivacy
import com.example.engine.FileExportHelper
import com.example.engine.ImageProcessingEngine
import com.example.engine.PgBackgroundMode
import com.example.engine.PgCutoutSession
import com.example.ui.components.DiscardDraftDialog
import com.example.ui.components.PrivacyProcessingBadge
import com.example.ui.components.StandardErrorCard
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.navigation.PgRemoverRoutes
import com.example.ui.navigation.navigateAfterPgOnboarding
import com.example.ui.navigation.navigatePgProcessingToEditor
import com.example.ui.navigation.navigatePgProcessingToResultPreview
import com.example.ui.navigation.navigateToPgEditor
import com.example.ui.navigation.navigateToPgExport
import com.example.ui.navigation.navigateToPgProcessing
import com.example.ui.components.EasyShareModalSheet
import com.example.ui.components.EasySharePayload
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.components.LuminousGlassIconBadge
import com.example.ui.components.LuminousVectorIcon
import com.example.ui.components.RewardedWatchAdPill
import com.example.ui.components.rememberRewardedInputGate
import com.example.ui.navigation.returnToPgSelectionClearingFlow
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.viewmodel.PgEditTab
import com.example.viewmodel.PgNavigationEvent
import com.example.viewmodel.PgPointerTool
import com.example.viewmodel.PgRemoverUiState
import com.example.viewmodel.PgRemoverViewModel
import java.io.File
import java.util.Locale
import kotlin.math.min

@Composable
fun PgRemoverFlowScreen(
    onboardingCompleted: Boolean,
    hapticEnabled: Boolean,
    onMarkOnboardingComplete: () -> Unit,
    onChainToTool: (String) -> Unit = {},
    onClose: () -> Unit,
    onReportIssue: () -> Unit,
    videoBgStudioEnabled: Boolean = true,
    pgViewModel: PgRemoverViewModel = viewModel(factory = PgRemoverViewModel.Factory),
) {
    val context = LocalContext.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)
    val navController = rememberNavController()
    val rewardedGate = rememberRewardedInputGate()

    val coreState by pgViewModel.uiState.collectAsStateWithLifecycle()
    val editorState by pgViewModel.editorState.collectAsStateWithLifecycle()
    val exportState by pgViewModel.exportState.collectAsStateWithLifecycle()
    val recentProcessedImages by pgViewModel.recentProcessedImages.collectAsStateWithLifecycle()

    // Camera capture temp file holder
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    fun triggerHaptic() {
        haptics.performProcessingComplete()
    }

    DisposableEffect(Unit) {
        onDispose {
            pgViewModel.cleanupOnExit(context)
        }
    }

    // Collect one-shot ViewModel navigation events to drive the 5-screen NavHost cleanly
    LaunchedEffect(pgViewModel, navController) {
        pgViewModel.navigationEvents.collect { event ->
            when (event) {
                PgNavigationEvent.ToProcessing -> {
                    haptics.performButtonPress()
                    navController.navigateToPgProcessing()
                }
                PgNavigationEvent.ToResultPreview -> {
                    haptics.performProcessingComplete()
                    navController.navigatePgProcessingToResultPreview()
                }
                PgNavigationEvent.ProcessingCompleteToEditor -> {
                    haptics.performProcessingComplete()
                    navController.navigatePgProcessingToEditor()
                }
                PgNavigationEvent.ToEditor -> {
                    haptics.performButtonPress()
                    navController.navigateToPgEditor()
                }
                PgNavigationEvent.ToExport -> {
                    haptics.performButtonPress()
                    navController.navigateToPgExport()
                }
                PgNavigationEvent.BackToSelection -> {
                    if (coreState is PgRemoverUiState.Error) {
                        haptics.performError()
                    }
                    navController.returnToPgSelectionClearingFlow()
                }
            }
        }
    }

    // Zero-permission Android Photo Picker & File Upload launchers (auto-start removal immediately)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            pgViewModel.startBackgroundRemoval(context, uri)
        }
    }

    val fileUploadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            pgViewModel.startBackgroundRemoval(context, uri)
        }
    }

    val customBgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            pgViewModel.loadCustomBackground(context, uri)
        }
    }

    val customBgFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            pgViewModel.loadCustomBackground(context, uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null && file.exists() && file.length() > 0) {
            pgViewModel.startBackgroundRemoval(context, Uri.fromFile(file))
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            runCatching {
                val file = FileExportHelper.createTempFile(context, "pg_cam", "jpg")
                pendingCameraFile = file
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                SafePickerLaunchers.launch(
                    launcher = takePictureLauncher,
                    input = uri,
                    context = context,
                    onError = { msg -> pgViewModel.reportSelectionError(msg) },
                )
            }.onFailure { err ->
                pgViewModel.reportSelectionError(
                    err.localizedMessage ?: "Camera capture is unavailable on this device.",
                )
            }
        } else {
            pgViewModel.reportSelectionError(
                "Camera permission denied. You can still choose any image from your Gallery.",
            )
        }
    }

    val startDestination = remember(onboardingCompleted) {
        if (onboardingCompleted) PgRemoverRoutes.ROUTE_PG_SELECTION
        else PgRemoverRoutes.ROUTE_PG_ONBOARDING
    }

    var activeStudioTab by androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableIntStateOf(0)
    }
    val effectiveStudioTab = if (videoBgStudioEnabled) activeStudioTab else 0

    Surface(
        modifier = StudioGlass.ambientBackdropModifier(Modifier.fillMaxSize())
            .safeDrawingPadding(),
        color = Color.Transparent,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (videoBgStudioEnabled) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("bg_studio_mode_switcher"),
                    shape = RoundedCornerShape(16.dp),
                    color = SplashAuthColors.current.cardSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SplashAuthColors.current.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val photoSelected = effectiveStudioTab == 0
                        val videoSelected = effectiveStudioTab == 1
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.performLightTick()
                                    activeStudioTab = 0
                                }
                                .testTag("bg_tab_photo"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (photoSelected) Color(0xFF0891B2) else Color.Transparent,
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = if (photoSelected) Color.White else SplashAuthColors.current.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Photo Background",
                                    fontWeight = FontWeight.Bold,
                                    color = if (photoSelected) Color.White else SplashAuthColors.current.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.performLightTick()
                                    activeStudioTab = 1
                                }
                                .testTag("bg_tab_video"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (videoSelected) Color(0xFF7C3AED) else Color.Transparent,
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = if (videoSelected) Color.White else SplashAuthColors.current.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Video Background",
                                    fontWeight = FontWeight.Bold,
                                    color = if (videoSelected) Color.White else SplashAuthColors.current.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (effectiveStudioTab == 1) {
                BackHandler(onBack = { activeStudioTab = 0 })
                VideoBackgroundStudioPanel(
                    modifier = Modifier.weight(1f),
                )
            } else {
                NavHost(
                    navController = navController,
                    startDestination = startDestination,
            enterTransition = {
                fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 }
            },
            exitTransition = {
                fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 16 }
            },
            popEnterTransition = {
                fadeIn(tween(200)) + slideInHorizontally(tween(200)) { -it / 12 }
            },
            popExitTransition = {
                fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 12 }
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("pg_remover_nav_host"),
        ) {
            // Screen 1 — Onboarding (4-slide HorizontalPager)
            composable(PgRemoverRoutes.ROUTE_PG_ONBOARDING) {
                BackHandler(onBack = onClose)
                PgOnboardingScreen(
                    hapticEnabled = hapticEnabled,
                    onFinish = {
                        onMarkOnboardingComplete()
                        navController.navigateAfterPgOnboarding()
                    },
                    onBack = onClose,
                )
            }

            // Screen 2 — Image Selection (Gallery, Camera, Local Room Recents, Sample Demo)
            composable(PgRemoverRoutes.ROUTE_PG_SELECTION) {
                BackHandler(onBack = onClose)
                val errorMessage = (coreState as? PgRemoverUiState.Error)?.message
                PgImageSelectionScreen(
                    recentImages = recentProcessedImages,
                    errorMessage = errorMessage,
                    requiresAd = rewardedGate.requiresAd,
                    isLoadingAd = rewardedGate.isLoadingAd,
                    onPickGallery = {
                        haptics.performButtonPress()
                        pgViewModel.clearSelectionError()
                        rewardedGate.runGatedSelection {
                            SafePickerLaunchers.launch(
                                launcher = photoPickerLauncher,
                                input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                context = context,
                                onError = { msg -> pgViewModel.reportSelectionError(msg) },
                                onFallback = { fileUploadLauncher.launch(arrayOf("image/*")) },
                            )
                        }
                    },
                    onUploadFile = {
                        haptics.performButtonPress()
                        pgViewModel.clearSelectionError()
                        rewardedGate.runGatedSelection {
                            SafePickerLaunchers.launch(
                                launcher = fileUploadLauncher,
                                input = arrayOf("image/*"),
                                context = context,
                                onError = { msg -> pgViewModel.reportSelectionError(msg) },
                            )
                        }
                    },
                    onOpenCamera = {
                        haptics.performButtonPress()
                        pgViewModel.clearSelectionError()
                        rewardedGate.runGatedSelection {
                            val hasCam = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) {
                                runCatching {
                                    val file = FileExportHelper.createTempFile(context, "pg_cam", "jpg")
                                    pendingCameraFile = file
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    SafePickerLaunchers.launch(
                                        launcher = takePictureLauncher,
                                        input = uri,
                                        context = context,
                                        onError = { msg -> pgViewModel.reportSelectionError(msg) },
                                    )
                                }.onFailure { err ->
                                    pgViewModel.reportSelectionError(
                                        err.localizedMessage ?: "Camera capture is unavailable on this device.",
                                    )
                                }
                            } else {
                                SafePickerLaunchers.launch(
                                    launcher = cameraPermissionLauncher,
                                    input = Manifest.permission.CAMERA,
                                    context = context,
                                    onError = { msg -> pgViewModel.reportSelectionError(msg) },
                                )
                            }
                        }
                    },
                    onTryDemoCutout = {
                        haptics.performButtonPress()
                        pgViewModel.clearSelectionError()
                        pgViewModel.startPlaceholderDemoRemoval(context)
                    },
                    onPickRecentImage = { recentItem ->
                        haptics.performLightTick()
                        val file = File(recentItem.filePath)
                        if (file.exists()) {
                            pgViewModel.startBackgroundRemoval(context, Uri.fromFile(file))
                        } else {
                            pgViewModel.removeRecentProcessedImage(recentItem)
                        }
                    },
                    onRemoveRecentImage = pgViewModel::removeRecentProcessedImage,
                    onClearRecentImages = pgViewModel::clearRecentProcessedImages,
                    onRetry = { pgViewModel.retryLastAction(context) },
                    onReportIssue = onReportIssue,
                    onBack = onClose,
                )
            }

            // Screen 3 — Processing (Animated Scan + Circular/Linear Progress + 4-Step Pipeline)
            composable(PgRemoverRoutes.ROUTE_PG_PROCESSING) {
                BackHandler {
                    pgViewModel.cancelProcessing(context)
                }
                val proc = coreState as? PgRemoverUiState.Processing
                PgProcessingScreen(
                    previewBitmap = proc?.previewBitmap,
                    progress = proc?.progress ?: 0.08f,
                    status = proc?.statusMessage ?: "Initializing on-device cutout engine…",
                    stageLabel = proc?.stageLabel ?: "PROCESSING",
                    isPlaceholderSimulation = proc?.isPlaceholderSimulation ?: false,
                    onCancel = { pgViewModel.cancelProcessing(context) },
                )
            }

            // Result Preview Handoff -> Full Editor
            composable(PgRemoverRoutes.ROUTE_PG_RESULT_PREVIEW) {
                BackHandler {
                    pgViewModel.resetToSelection()
                }
                val previewState = coreState as? PgRemoverUiState.ResultPreview
                if (previewState != null) {
                    PgRemoverResultPreviewScreen(
                        originalBitmap = previewState.originalPreview,
                        cutoutBitmap = previewState.cutoutPreview,
                        widthPx = previewState.session.width,
                        heightPx = previewState.session.height,
                        processingTimeMs = previewState.processingTimeMs,
                        isPlaceholderDemo = previewState.isPlaceholderDemo,
                        onOpenFullEditor = {
                            triggerHaptic()
                            pgViewModel.proceedToFullEditor(context)
                        },
                        onRerun = { pgViewModel.retryLastAction(context) },
                        onPickAnother = { pgViewModel.resetToSelection() },
                        onBack = { pgViewModel.resetToSelection() },
                    )
                }
            }

            // Screen 4 — Result & Editing Studio (Brush, Backdrops, Adjustments, Undo/Redo, Zoom/Pan)
            composable(PgRemoverRoutes.ROUTE_PG_EDITOR) {
                var showDiscardEditorDialog by remember { mutableStateOf(false) }
                val hasUnsavedCutoutEdits = editorState.canUndo ||
                    editorState.bgMode != PgBackgroundMode.TRANSPARENT ||
                    editorState.hasCropOrAdjustmentEdits
                val requestLeaveEditor = {
                    if (hasUnsavedCutoutEdits) {
                        showDiscardEditorDialog = true
                    } else {
                        pgViewModel.resetToSelection()
                    }
                }
                BackHandler {
                    requestLeaveEditor()
                }
                if (showDiscardEditorDialog) {
                    DiscardDraftDialog(
                        title = "Discard cutout edits?",
                        message = "Leaving the studio now will discard your unsaved brush strokes, backdrop, and framing adjustments.",
                        confirmLabel = "Discard",
                        dismissLabel = "Keep Editing",
                        onConfirmDiscard = {
                            showDiscardEditorDialog = false
                            pgViewModel.resetToSelection()
                        },
                        onKeepEditing = { showDiscardEditorDialog = false },
                    )
                }
                val (targetHdW, targetHdH) = editorState.computeTargetOutputSize(exportState.hdExportEnabled)
                PgEditorStudioScreen(
                    session = editorState.session,
                    renderedBitmap = editorState.renderedBitmap,
                    activeTab = editorState.activeTab,
                    onSelectTab = {
                        haptics.performLightTick()
                        pgViewModel.selectEditTab(it)
                    },
                    pointerTool = editorState.pointerTool,
                    onSelectPointerTool = {
                        haptics.performLightTick()
                        pgViewModel.selectPointerTool(it)
                    },
                    brushSize = editorState.brushSize,
                    onBrushSizeChange = pgViewModel::updateBrushSize,
                    brushHardness = editorState.brushHardness,
                    onBrushHardnessChange = pgViewModel::updateBrushHardness,
                    fingerOffsetDp = editorState.fingerOffsetDp,
                    onFingerOffsetChange = pgViewModel::updateFingerOffset,
                    onResetMaskToAuto = {
                        haptics.performLightTick()
                        pgViewModel.resetMaskToAuto(context)
                    },
                    bgMode = editorState.bgMode,
                    onBgModeChange = {
                        haptics.performLightTick()
                        pgViewModel.selectBackgroundMode(context, it)
                    },
                    solidColor = Color(editorState.solidColorArgb),
                    onSolidColorChange = {
                        haptics.performLightTick()
                        pgViewModel.selectSolidColor(context, it.toArgb())
                    },
                    bgBlurRadius = editorState.bgBlurRadius,
                    onBgBlurRadiusChange = { pgViewModel.updateBgBlurRadius(context, it) },
                    subjectShadowEnabled = editorState.subjectShadowEnabled,
                    onToggleSubjectShadow = {
                        haptics.performLightTick()
                        pgViewModel.toggleSubjectShadow(context, it)
                    },
                    hasCustomBg = editorState.customBgBitmap != null,
                    onPickCustomBg = {
                        haptics.performButtonPress()
                        SafePickerLaunchers.launch(
                            launcher = customBgPickerLauncher,
                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            context = context,
                            onFallback = { customBgFallbackLauncher.launch(arrayOf("image/*")) },
                        )
                    },
                    aspectRatio = editorState.aspectRatio,
                    onAspectRatioChange = {
                        haptics.performLightTick()
                        pgViewModel.selectAspectRatio(context, it)
                    },
                    scalePercent = editorState.scalePercent,
                    onScalePercentChange = { pgViewModel.updateScalePercent(context, it) },
                    cropZoom = editorState.cropZoom,
                    onCropZoomChange = { pgViewModel.updateCropZoom(context, it) },
                    cropOffsetX = editorState.cropOffsetX,
                    onCropOffsetXChange = { pgViewModel.updateCropOffsetX(context, it) },
                    cropOffsetY = editorState.cropOffsetY,
                    onCropOffsetYChange = { pgViewModel.updateCropOffsetY(context, it) },
                    edgeSmooth = editorState.edgeSmooth,
                    onEdgeSmoothChange = { pgViewModel.updateEdgeSmooth(context, it) },
                    featherLevel = editorState.featherLevel,
                    onFeatherLevelChange = { pgViewModel.updateFeatherLevel(context, it) },
                    autoSensitivity = editorState.autoSensitivity,
                    onAutoSensitivityChange = { pgViewModel.updateAutoSensitivityAndRecut(context, it) },
                    targetOutputWidth = targetHdW,
                    targetOutputHeight = targetHdH,
                    hasAdjustmentEdits = editorState.hasCropOrAdjustmentEdits,
                    onResetAdjustments = {
                        haptics.performLightTick()
                        pgViewModel.resetAdjustments(context)
                    },
                    processingTimeMs = editorState.processingTimeMs,
                    isComparingOriginal = editorState.isComparingOriginal,
                    onToggleCompareOriginal = {
                        haptics.performLightTick()
                        pgViewModel.setCompareOriginal(!editorState.isComparingOriginal)
                    },
                    showAutoCutoutBanner = editorState.showAutoCutoutBanner,
                    onDismissAutoBanner = pgViewModel::dismissAutoCutoutBanner,
                    isReCutting = editorState.isReCutting,
                    canUndo = editorState.canUndo,
                    canRedo = editorState.canRedo,
                    onUndo = {
                        if (pgViewModel.undo(context)) haptics.performLightTick()
                    },
                    onRedo = {
                        if (pgViewModel.redo(context)) haptics.performLightTick()
                    },
                    onStartStroke = pgViewModel::beginBrushStroke,
                    onBrushSegment = { fx, fy, tx, ty ->
                        pgViewModel.applyBrushSegment(context, fx, fy, tx, ty)
                    },
                    onUploadNewPhoto = {
                        haptics.performButtonPress()
                        SafePickerLaunchers.launch(
                            launcher = photoPickerLauncher,
                            input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            context = context,
                            onFallback = { fileUploadLauncher.launch(arrayOf("image/*")) },
                        )
                    },
                    onProceedExport = pgViewModel::prepareExport,
                    onBack = requestLeaveEditor,
                )
            }

            // Screen 5 — Export & Error Handling
            composable(PgRemoverRoutes.ROUTE_PG_EXPORT) {
                BackHandler {
                    navController.popBackStack()
                }
                var easyShareFile by remember { mutableStateOf<File?>(null) }
                if (easyShareFile != null && easyShareFile!!.exists()) {
                    EasyShareModalSheet(
                        initialPayload = EasySharePayload(
                            file = easyShareFile!!,
                            mimeType = "image/png",
                            displayName = easyShareFile!!.name,
                            summary = "BG Cutout PNG · ${com.example.engine.FileExportHelper.formatFileSize(easyShareFile!!.length())}",
                        ),
                        onDismiss = { easyShareFile = null },
                    )
                }
                val (targetW, targetH) = editorState.computeTargetOutputSize(exportState.hdExportEnabled)
                PgExportScreen(
                    renderedBitmap = editorState.renderedBitmap,
                    originalBitmap = editorState.session?.originalBitmap,
                    hdExportEnabled = exportState.hdExportEnabled,
                    onToggleHdExport = {
                        haptics.performLightTick()
                        pgViewModel.setHdExportEnabled(it)
                    },
                    jpgQuality = exportState.jpgQuality,
                    onJpgQualityChange = pgViewModel::updateJpgQuality,
                    targetWidthPx = targetW,
                    targetHeightPx = targetH,
                    isExporting = exportState.isExporting,
                    exportSuccessMsg = exportState.successMessage,
                    errorMessage = exportState.errorMessage,
                    onExport = { asPng, whiteBg, forceTransparent ->
                        haptics.performButtonPress()
                        pgViewModel.exportImage(
                            context = context,
                            asPng = asPng,
                            whiteBg = whiteBg,
                            forceTransparent = forceTransparent,
                            onSuccessHaptic = { triggerHaptic() },
                        )
                    },
                    onRetryExport = {
                        pgViewModel.retryExport(context, onSuccessHaptic = { triggerHaptic() })
                    },
                    onEasyShare = {
                        haptics.performButtonPress()
                        val bmp = editorState.renderedBitmap
                        if (bmp != null) {
                            val staged = com.example.engine.FileExportHelper.createTempFile(context, "fasynq_pg_cutout", "png")
                            runCatching {
                                java.io.FileOutputStream(staged).use { fos ->
                                    bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos)
                                }
                                easyShareFile = staged
                            }.onFailure {
                                pgViewModel.shareCurrentResult(context)
                            }
                        } else {
                            pgViewModel.shareCurrentResult(context)
                        }
                    },
                    onShare = {
                        haptics.performButtonPress()
                        pgViewModel.shareCurrentResult(context)
                    },
                    onChainToTool = onChainToTool,
                    onNewImage = {
                        haptics.performButtonPress()
                        pgViewModel.startNewImageSession(context)
                    },
                    onBack = { navController.popBackStack() },
                    onReportIssue = onReportIssue,
                )
            }
        }
            }
        }
    }
}

@Composable
private fun PgImageSelectionScreen(
    recentImages: List<RecentProcessedImageEntity>,
    errorMessage: String?,
    requiresAd: Boolean = false,
    isLoadingAd: Boolean = false,
    onPickGallery: () -> Unit,
    onUploadFile: () -> Unit,
    onOpenCamera: () -> Unit,
    onTryDemoCutout: () -> Unit,
    onPickRecentImage: (RecentProcessedImageEntity) -> Unit,
    onRemoveRecentImage: (RecentProcessedImageEntity) -> Unit,
    onClearRecentImages: () -> Unit,
    onRetry: () -> Unit,
    onReportIssue: () -> Unit,
    onBack: () -> Unit,
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = StudioGrid.ScreenHorizontal, vertical = StudioGrid.ScreenVertical),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("pg_select_back"),
            ) {
                LuminousGlassIconBadge(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    boxSize = StudioGrid.IconBoxMd,
                    iconSize = 20.dp,
                    shape = CircleShape,
                    active = false,
                )
            }
            Column {
                Text("BG Remover", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Instant automatic background removal on-device",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)

        if (!errorMessage.isNullOrBlank()) {
            StandardErrorCard(
                title = "Could Not Process Image",
                message = errorMessage,
                onRetry = onRetry,
                onBack = null,
                onReportIssue = onReportIssue,
            )
        }

        // Main Upload CTA Card (strict 4/8/16/24dp grid + light glassmorphism)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(StudioGrid.ShapeXl)
                .clickable(onClick = onPickGallery)
                .testTag("pg_upload_cta"),
            shape = StudioGrid.ShapeXl,
            color = StudioGlass.glassContainerColor(),
            border = StudioGlass.cardBorder(highlighted = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioGlass.cardBrush(accentHighlight = true))
                    .padding(StudioGrid.Space24),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                LuminousGlassIconBadge(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = "Choose photo",
                    boxSize = 64.dp,
                    iconSize = 30.dp,
                    shape = StudioGrid.ShapeMd,
                    active = true,
                )
                Text(
                    text = "Select Photo from Gallery",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Background removes automatically the moment you pick a photo · JPG, PNG, WEBP, HEIC",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onPickGallery,
                    shape = StudioGrid.ShapeSm,
                    modifier = Modifier
                        .height(StudioGrid.PrimaryButtonHeight)
                        .testTag("pg_gallery_btn"),
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(StudioGrid.Space8))
                    Text("Upload & Auto-Remove")
                    if (requiresAd) {
                        Spacer(Modifier.width(StudioGrid.Space8))
                        RewardedWatchAdPill(
                            visible = true,
                            isLoading = isLoadingAd,
                            onPrimaryContainer = true,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
        ) {
            OutlinedButton(
                onClick = onUploadFile,
                modifier = Modifier
                    .weight(1f)
                    .height(StudioGrid.PrimaryButtonHeight)
                    .testTag("pg_upload_file_btn"),
                shape = StudioGrid.ShapeMd,
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space4))
                Text("Files", maxLines = 1)
            }

            OutlinedButton(
                onClick = onOpenCamera,
                modifier = Modifier
                    .weight(1f)
                    .height(StudioGrid.PrimaryButtonHeight)
                    .testTag("pg_camera_btn"),
                shape = StudioGrid.ShapeMd,
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space4))
                Text("Camera", maxLines = 1)
            }

            OutlinedButton(
                onClick = onTryDemoCutout,
                modifier = Modifier
                    .weight(1f)
                    .height(StudioGrid.PrimaryButtonHeight)
                    .testTag("pg_try_demo_btn"),
                shape = StudioGrid.ShapeMd,
                border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(StudioGrid.Space4))
                Text(
                    text = "Sample",
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
        }

        // Room-backed 'Recent Processed' horizontal scrollable history strip (strictly local on-device)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.pg_recent_processed_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (recentImages.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = "${recentImages.size} local",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.pg_recent_processed_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (recentImages.isNotEmpty()) {
                    TextButton(
                        onClick = onClearRecentImages,
                        modifier = Modifier.testTag("pg_recent_clear_btn"),
                    ) {
                        Text(
                            text = stringResource(R.string.pg_recent_processed_clear),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (recentImages.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pg_recent_processed_empty"),
                ) {
                    Text(
                        text = stringResource(R.string.pg_recent_processed_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    )
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pg_recent_processed_strip"),
                ) {
                    items(recentImages, key = { it.id }) { item ->
                        val surfaceColor = MaterialTheme.colorScheme.surface
                        val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
                        val sizeLabel = item.fileSizeBytes
                            .takeIf { it > 0L }
                            ?.let { FileExportHelper.formatFileSize(it) }
                            ?: ""
                        val dimLabel = if (item.widthPx > 0 && item.heightPx > 0) {
                            "${item.widthPx}×${item.heightPx}"
                        } else {
                            ""
                        }
                        val metaLine = listOf(dimLabel, sizeLabel)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        val timeAgoLabel = formatRelativeProcessedTime(item.processedAt)

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = surfaceColor,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .width(154.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onPickRecentImage(item) }
                                .testTag("pg_recent_thumb_${item.id}"),
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp),
                                ) {
                                    // Checkerboard backdrop so transparent cutouts are immediately visible
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val cell = 14f
                                        val cols = (size.width / cell).toInt() + 1
                                        val rows = (size.height / cell).toInt() + 1
                                        for (r in 0 until rows) {
                                            for (c in 0 until cols) {
                                                drawRect(
                                                    color = if ((r + c) % 2 == 0) surfaceColor else surfaceVariantColor,
                                                    topLeft = Offset(c * cell, r * cell),
                                                    size = Size(cell, cell),
                                                )
                                            }
                                        }
                                    }
                                    AsyncImage(
                                        model = File(item.filePath),
                                        contentDescription = "Re-open recent processed cutout ${item.displayName}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    // Format badge top-left
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xCC0B0F17),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp),
                                    ) {
                                        Text(
                                            text = item.format,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF14B8A6),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    // Remove button top-right
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xB80B0F17),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .clickable { onRemoveRecentImage(item) }
                                            .testTag("pg_recent_remove_${item.id}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = stringResource(R.string.pg_recent_processed_remove_desc),
                                                tint = Color(0xFFF8FAFC),
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 9.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = item.displayName,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (metaLine.isNotBlank()) {
                                        Text(
                                            text = metaLine,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = item.backgroundStyle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = timeAgoLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatRelativeProcessedTime(processedAtMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - processedAtMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86400L}d ago"
    }
}

@Composable
private fun PgProcessingScreen(
    previewBitmap: Bitmap?,
    progress: Float,
    status: String,
    stageLabel: String,
    isPlaceholderSimulation: Boolean,
    onCancel: () -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0.05f, 1f),
        animationSpec = tween(durationMillis = 280),
        label = "pg_animated_progress",
    )
    val infiniteTransition = rememberInfiniteTransition(label = "pg_scan")
    val scanY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scan_line",
    )
    val teal = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, teal.copy(alpha = 0.45f)),
            modifier = Modifier.padding(bottom = 16.dp),
        ) {
            Text(
                text = if (isPlaceholderSimulation) "$stageLabel · DEMO SIMULATION" else stageLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = teal,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, teal.copy(alpha = 0.5f), MaterialTheme.shapes.extraLarge),
            contentAlignment = Alignment.Center,
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Scanning image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // Futuristic laser scan sweep overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val yPos = size.height * scanY
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, teal.copy(alpha = 0.25f), Color.Transparent),
                        startY = (yPos - 48f).coerceAtLeast(0f),
                        endY = (yPos + 48f).coerceAtMost(size.height),
                    ),
                )
                drawLine(
                    color = teal,
                    start = Offset(0f, yPos),
                    end = Offset(size.width, yPos),
                    strokeWidth = 4f,
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.size(74.dp),
                color = teal,
                strokeWidth = 5.dp,
            )
            Text(
                text = "${(animatedProgress * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Spacer(modifier = Modifier.height(StudioGrid.Space16))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .height(6.dp)
                .clip(CircleShape),
            color = teal,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Spacer(modifier = Modifier.height(StudioGrid.Space12))
        // 4-step automatic pipeline stage indicator
        Row(
            modifier = Modifier.fillMaxWidth(0.88f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val steps = listOf(
                0.10f to "Decode",
                0.35f to "Detect",
                0.65f to "Remove",
                0.90f to "Refine",
            )
            steps.forEach { (threshold, label) ->
                val reached = animatedProgress >= threshold
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (reached) teal else MaterialTheme.colorScheme.outlineVariant),
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (reached) teal else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(StudioGrid.Space16))
        Text(
            text = status,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(StudioGrid.Space8))
        Text(
            text = "Removing background automatically on-device · Zero cloud upload",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(StudioGrid.Space24))
        TextButton(
            onClick = onCancel,
            modifier = Modifier.testTag("pg_processing_cancel_btn"),
        ) {
            Text("Cancel")
        }
    }
}

@Composable
private fun PgEditorStudioScreen(
    session: PgCutoutSession?,
    renderedBitmap: Bitmap?,
    activeTab: PgEditTab,
    onSelectTab: (PgEditTab) -> Unit,
    pointerTool: PgPointerTool,
    onSelectPointerTool: (PgPointerTool) -> Unit,
    brushSize: Float,
    onBrushSizeChange: (Float) -> Unit,
    brushHardness: Float,
    onBrushHardnessChange: (Float) -> Unit,
    fingerOffsetDp: Float,
    onFingerOffsetChange: (Float) -> Unit,
    onResetMaskToAuto: () -> Unit,
    bgMode: PgBackgroundMode,
    onBgModeChange: (PgBackgroundMode) -> Unit,
    solidColor: Color,
    onSolidColorChange: (Color) -> Unit,
    bgBlurRadius: Float,
    onBgBlurRadiusChange: (Float) -> Unit,
    subjectShadowEnabled: Boolean,
    onToggleSubjectShadow: (Boolean) -> Unit,
    hasCustomBg: Boolean,
    onPickCustomBg: () -> Unit,
    aspectRatio: String,
    onAspectRatioChange: (String) -> Unit,
    scalePercent: Int,
    onScalePercentChange: (Int) -> Unit,
    cropZoom: Float,
    onCropZoomChange: (Float) -> Unit,
    cropOffsetX: Float,
    onCropOffsetXChange: (Float) -> Unit,
    cropOffsetY: Float,
    onCropOffsetYChange: (Float) -> Unit,
    edgeSmooth: Int,
    onEdgeSmoothChange: (Int) -> Unit,
    featherLevel: Int,
    onFeatherLevelChange: (Int) -> Unit,
    autoSensitivity: Float,
    onAutoSensitivityChange: (Float) -> Unit,
    targetOutputWidth: Int,
    targetOutputHeight: Int,
    hasAdjustmentEdits: Boolean,
    onResetAdjustments: () -> Unit,
    processingTimeMs: Long,
    isComparingOriginal: Boolean,
    onToggleCompareOriginal: () -> Unit,
    showAutoCutoutBanner: Boolean,
    onDismissAutoBanner: () -> Unit,
    isReCutting: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onStartStroke: () -> Unit,
    onBrushSegment: (Float, Float, Float, Float) -> Unit,
    onUploadNewPhoto: () -> Unit,
    onProceedExport: () -> Unit,
    onBack: () -> Unit,
) {
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var activeCursor by remember { mutableStateOf<Offset?>(null) }
    var activeTouchPoint by remember { mutableStateOf<Offset?>(null) }
    var isDistractionFree by remember { mutableStateOf(false) }
    var isSplitCompareMode by remember { mutableStateOf(false) }
    var splitRatio by remember { mutableFloatStateOf(0.5f) }
    var showFullScreenPreviewModal by remember { mutableStateOf(false) }
    val teal = MaterialTheme.colorScheme.primary
    val displayedBitmap = if (isComparingOriginal) session?.originalBitmap ?: renderedBitmap else renderedBitmap

    if (showFullScreenPreviewModal && renderedBitmap != null) {
        FullScreenImagePreviewModal(
            primaryBitmap = renderedBitmap,
            originalBitmap = session?.originalBitmap,
            title = "BG Remover Before / After Preview",
            subtitleMeta = if (session != null) "${session.width}×${session.height}px · Transparent PNG Cutout" else "On-device subject cutout",
            primaryLabel = "Cutout (After)",
            originalLabel = "Original (Before)",
            onDismiss = { showFullScreenPreviewModal = false },
        )
    }

    BackHandler(enabled = isDistractionFree) {
        isDistractionFree = false
    }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        // Top Studio Bar (frosted glass toolbar + symmetric 48dp touch targets + Focus Canvas + Export CTA)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space8),
            shape = StudioGrid.ShapeLg,
            color = StudioGlass.glassContainerColor(),
            border = StudioGlass.cardBorder(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioGlass.cardBrush())
                    .padding(horizontal = StudioGrid.Space4, vertical = StudioGrid.Space4),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = {
                        if (isDistractionFree) isDistractionFree = false else onBack()
                    },
                    modifier = Modifier.testTag("pg_editor_back_btn"),
                ) {
                    LuminousVectorIcon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", size = 20.dp, active = false)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("pg_undo_btn")) {
                        LuminousVectorIcon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", size = 20.dp, active = canUndo)
                    }
                    IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("pg_redo_btn")) {
                        LuminousVectorIcon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", size = 20.dp, active = canRedo)
                    }
                    IconButton(
                        onClick = onToggleCompareOriginal,
                        modifier = Modifier.testTag("pg_compare_original_btn"),
                    ) {
                        LuminousVectorIcon(
                            imageVector = Icons.Rounded.Compare,
                            contentDescription = if (isComparingOriginal) "Show cutout" else "Compare with original",
                            size = 20.dp,
                            active = isComparingOriginal,
                        )
                    }
                    IconButton(
                        onClick = {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        },
                        modifier = Modifier.testTag("pg_reset_zoom_btn"),
                    ) {
                        LuminousVectorIcon(Icons.Rounded.ZoomIn, contentDescription = "Reset zoom", size = 20.dp, active = zoomScale > 1.03f)
                    }
                    IconButton(
                        onClick = { showFullScreenPreviewModal = true },
                        modifier = Modifier.testTag("pg_fullscreen_preview_btn"),
                    ) {
                        LuminousVectorIcon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Full-screen before/after preview",
                            size = 20.dp,
                            active = showFullScreenPreviewModal,
                        )
                    }
                    IconButton(
                        onClick = onUploadNewPhoto,
                        modifier = Modifier.testTag("pg_editor_new_photo_btn"),
                    ) {
                        LuminousVectorIcon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Upload new photo", size = 20.dp, active = false)
                    }
                }
                Button(
                    onClick = onProceedExport,
                    shape = StudioGrid.ShapeSm,
                    contentPadding = PaddingValues(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space8),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("pg_next_export_btn"),
                ) {
                    Text("Export")
                }
            }
        }

        // Image-focused Interactive Canvas with Transparency Checkerboard, Pinch-Zoom & Exact Crop-Aware Brushing
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(
                    start = StudioGrid.ScreenHorizontal,
                    end = StudioGrid.ScreenHorizontal,
                    bottom = if (isDistractionFree) StudioGrid.Space12 else 0.dp,
                )
                .clip(StudioGrid.ShapeLg)
                .border(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant, StudioGrid.ShapeLg)
                .onSizeChanged { canvasSize = it }
                .pointerInput(
                    pointerTool,
                    fingerOffsetDp,
                    session,
                    aspectRatio,
                    cropZoom,
                    cropOffsetX,
                    cropOffsetY,
                    isComparingOriginal,
                ) {
                    fun mapPointerToSessionNormalized(pos: Offset): Pair<Offset, Offset> {
                        val cw = canvasSize.width.coerceAtLeast(1).toFloat()
                        val ch = canvasSize.height.coerceAtLeast(1).toFloat()
                        val offsetY = pos.y - fingerOffsetDp * density
                        val reticle = Offset(pos.x.coerceIn(0f, cw), offsetY.coerceIn(0f, ch))
                        val unX = (reticle.x - cw / 2f - panOffset.x) / zoomScale + cw / 2f
                        val unY = (reticle.y - ch / 2f - panOffset.y) / zoomScale + ch / 2f

                        val srcW = (session?.width ?: 1).coerceAtLeast(1)
                        val srcH = (session?.height ?: 1).coerceAtLeast(1)
                        val cropRect = ImageProcessingEngine.computeCropRect(
                            srcW = srcW,
                            srcH = srcH,
                            aspectRatio = aspectRatio,
                            cropZoom = cropZoom,
                            cropOffsetX = cropOffsetX,
                            cropOffsetY = cropOffsetY,
                        )
                        val cropW = cropRect.width().coerceAtLeast(1).toFloat()
                        val cropH = cropRect.height().coerceAtLeast(1).toFloat()

                        val fitScale = min(cw / cropW, ch / cropH)
                        val imgW = (cropW * fitScale).coerceAtLeast(1f)
                        val imgH = (cropH * fitScale).coerceAtLeast(1f)
                        val imgLeft = (cw - imgW) / 2f
                        val imgTop = (ch - imgH) / 2f

                        val cropNormX = ((unX - imgLeft) / imgW).coerceIn(0f, 1f)
                        val cropNormY = ((unY - imgTop) / imgH).coerceIn(0f, 1f)

                        val sessionNormX = ((cropRect.left + cropNormX * cropW) / srcW.toFloat()).coerceIn(0f, 1f)
                        val sessionNormY = ((cropRect.top + cropNormY * cropH) / srcH.toFloat()).coerceIn(0f, 1f)
                        return reticle to Offset(sessionNormX, sessionNormY)
                    }

                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val canPaint = pointerTool != PgPointerTool.ZOOM_PAN && !isComparingOriginal
                        var isMultiTouchZoom = false
                        var strokeStarted = false
                        var lastBrushNorm: Offset? = null

                        if (canPaint) {
                            // Delay committing paint until single-finger movement or release so 2-finger pinch never smears mask
                            val (initReticle, initNorm) = mapPointerToSessionNormalized(firstDown.position)
                            activeTouchPoint = firstDown.position
                            activeCursor = initReticle
                            lastBrushNorm = initNorm
                        }

                        do {
                            val event = awaitPointerEvent()
                            val activePointers = event.changes.filter { it.pressed }
                            if (activePointers.size >= 2 || !canPaint) {
                                if (!isMultiTouchZoom && activePointers.size >= 2) {
                                    isMultiTouchZoom = true
                                    activeCursor = null
                                    activeTouchPoint = null
                                    lastBrushNorm = null
                                }
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                if (zoomChange != 1f || panChange != Offset.Zero) {
                                    val newZoom = (zoomScale * zoomChange).coerceIn(1f, 5f)
                                    zoomScale = newZoom
                                    val maxPanX = (canvasSize.width * (newZoom - 1f) * 0.6f).coerceAtLeast(0f)
                                    val maxPanY = (canvasSize.height * (newZoom - 1f) * 0.6f).coerceAtLeast(0f)
                                    panOffset = if (newZoom > 1.01f) {
                                        Offset(
                                            x = (panOffset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                            y = (panOffset.y + panChange.y).coerceIn(-maxPanY, maxPanY),
                                        )
                                    } else {
                                        Offset.Zero
                                    }
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            } else if (activePointers.size == 1 && canPaint && !isMultiTouchZoom) {
                                val p = activePointers.first()
                                if (!strokeStarted) {
                                    onStartStroke()
                                    strokeStarted = true
                                    val initNorm = lastBrushNorm
                                    if (initNorm != null) {
                                        onBrushSegment(initNorm.x, initNorm.y, initNorm.x, initNorm.y)
                                    }
                                }
                                if (p.positionChanged()) {
                                    p.consume()
                                    val (reticle, norm) = mapPointerToSessionNormalized(p.position)
                                    activeTouchPoint = p.position
                                    activeCursor = reticle
                                    val prev = lastBrushNorm ?: norm
                                    onBrushSegment(prev.x, prev.y, norm.x, norm.y)
                                    lastBrushNorm = norm
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        // Handle single tap (dot paint) without drag
                        if (canPaint && !isMultiTouchZoom && !strokeStarted) {
                            val initNorm = lastBrushNorm
                            if (initNorm != null) {
                                onStartStroke()
                                onBrushSegment(initNorm.x, initNorm.y, initNorm.x, initNorm.y)
                            }
                        }
                        activeCursor = null
                        activeTouchPoint = null
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            // Transparency checkerboard backdrop (theme-adaptive)
            val isDarkChecker = StudioGlass.isDarkThemeSurface()
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cell = 24f
                val cols = (size.width / cell).toInt() + 1
                val rows = (size.height / cell).toInt() + 1
                val c1 = if (isDarkChecker) Color(0xFF1A202C) else Color(0xFFEEF5F2)
                val c2 = if (isDarkChecker) Color(0xFF252E3E) else Color(0xFFDCEBE5)
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        drawRect(
                            color = if ((r + c) % 2 == 0) c1 else c2,
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell),
                        )
                    }
                }
            }

            if (displayedBitmap != null) {
                val origBmp = session?.originalBitmap
                if (isSplitCompareMode && !isComparingOriginal && origBmp != null) {
                    // Before (Original) clipped to left of splitRatio
                    Image(
                        bitmap = origBmp.asImageBitmap(),
                        contentDescription = "Original before background removal",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                clipRect(right = size.width * splitRatio) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                            .graphicsLayer(
                                scaleX = zoomScale,
                                scaleY = zoomScale,
                                translationX = panOffset.x,
                                translationY = panOffset.y,
                            ),
                    )
                    // After (Cutout) clipped to right of splitRatio
                    Image(
                        bitmap = displayedBitmap.asImageBitmap(),
                        contentDescription = "BG Remover cutout after background removal",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                clipRect(left = size.width * splitRatio) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                            .graphicsLayer(
                                scaleX = zoomScale,
                                scaleY = zoomScale,
                                translationX = panOffset.x,
                                translationY = panOffset.y,
                            ),
                    )
                    // Vertical split line
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val splitX = size.width * splitRatio
                        drawLine(
                            color = Color.White,
                            start = Offset(splitX, 0f),
                            end = Offset(splitX, size.height),
                            strokeWidth = 3.5f,
                        )
                        drawCircle(
                            color = teal,
                            radius = 16f,
                            center = Offset(splitX, size.height * 0.5f),
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 16f,
                            center = Offset(splitX, size.height * 0.5f),
                            style = Stroke(width = 3f),
                        )
                    }
                } else {
                    Image(
                        bitmap = displayedBitmap.asImageBitmap(),
                        contentDescription = if (isComparingOriginal) "Original uploaded photo" else "BG Remover live cutout preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = zoomScale,
                                scaleY = zoomScale,
                                translationX = panOffset.x,
                                translationY = panOffset.y,
                            ),
                    )
                }
            }

            // Bottom-Start Before/After Split Slider & Full-Screen Preview Strip
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(StudioGrid.Space12),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSplitCompareMode) teal else Color(0xD90B0F17),
                    border = BorderStroke(StudioGrid.HairlineBorder, teal.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { isSplitCompareMode = !isSplitCompareMode }
                        .testTag("pg_split_slider_toggle_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Compare,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (isSplitCompareMode) "Split Slider ON" else "Before/After Split",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }
                if (isSplitCompareMode) {
                    listOf(0.25f to "25%", 0.5f to "50%", 0.75f to "75%").forEach { (ratio, label) ->
                        Surface(
                            shape = CircleShape,
                            color = if (kotlin.math.abs(splitRatio - ratio) < 0.05f) teal else Color(0xD90B0F17),
                            border = BorderStroke(StudioGrid.HairlineBorder, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { splitRatio = ratio },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            // Subtle Rule-of-Thirds framing guide when adjusting crop/aspect ratio
            if (activeTab == PgEditTab.ADJUST && !isComparingOriginal && (cropZoom > 1.01f || aspectRatio != "ORIGINAL")) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridColor = teal.copy(alpha = 0.42f)
                    val w = size.width
                    val h = size.height
                    drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.5f)
                    drawLine(gridColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), strokeWidth = 1.5f)
                    drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.5f)
                    drawLine(gridColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), strokeWidth = 1.5f)
                }
            }

            // Live Zoom Reset Pill when zoomed in, or visible Full Preview pill at rest
            if (zoomScale > 1.03f) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xD90B0F17),
                    border = BorderStroke(StudioGrid.HairlineBorder, teal.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(StudioGrid.Space12)
                        .clickable {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        }
                        .testTag("pg_zoom_pill"),
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.1fx", zoomScale)} · Reset",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFF8FAFC),
                        modifier = Modifier.padding(horizontal = StudioGrid.Space12, vertical = 6.dp),
                    )
                }
            } else if (!isDistractionFree && renderedBitmap != null) {
                FullPreviewActionPill(
                    onClick = { showFullScreenPreviewModal = true },
                    label = "Full Preview",
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(StudioGrid.Space12),
                    testTag = "pg_editor_full_preview_pill",
                )
            }

            // Top canvas status pills (Auto cutout ready / Comparing original / Re-cutting)
            when {
                isReCutting -> {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xD90B0F17),
                        border = BorderStroke(StudioGrid.HairlineBorder, teal.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = StudioGrid.Space12),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = StudioGrid.Space12, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = teal,
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = "Refining auto cutout…",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF8FAFC),
                            )
                        }
                    }
                }
                isComparingOriginal -> {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xD90B0F17),
                        border = BorderStroke(StudioGrid.HairlineBorder, teal.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = StudioGrid.Space12)
                            .clickable(onClick = onToggleCompareOriginal)
                            .testTag("pg_comparing_badge"),
                    ) {
                        Text(
                            text = "ORIGINAL PHOTO · Tap to return to cutout",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = teal,
                            modifier = Modifier.padding(horizontal = StudioGrid.Space12, vertical = 6.dp),
                        )
                    }
                }
                showAutoCutoutBanner -> {
                    val secText = if (processingTimeMs > 0L) {
                        String.format(Locale.US, "%.1fs", processingTimeMs / 1000f)
                    } else {
                        "instant"
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xD90B0F17),
                        border = BorderStroke(StudioGrid.HairlineBorder, teal.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = StudioGrid.Space12)
                            .clickable(onClick = onDismissAutoBanner)
                            .testTag("pg_auto_cutout_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = StudioGrid.Space12, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = teal,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Background removed ($secText) · Refine or Export HD",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF8FAFC),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Zoom-accurate dual-ring brush cursor reticle (outer size + inner hardness + finger offset guide)
            activeCursor?.let { cursor ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeColor = if (pointerTool == PgPointerTool.ERASE) Color(0xFFEF4444) else teal
                    val s = session
                    val trueRadiusPx = if (s != null) {
                        val cropRect = ImageProcessingEngine.computeCropRect(
                            srcW = s.width,
                            srcH = s.height,
                            aspectRatio = aspectRatio,
                            cropZoom = cropZoom,
                            cropOffsetX = cropOffsetX,
                            cropOffsetY = cropOffsetY,
                        )
                        val fitScale = min(
                            size.width / cropRect.width().coerceAtLeast(1).toFloat(),
                            size.height / cropRect.height().coerceAtLeast(1).toFloat(),
                        )
                        val maskRadius = (brushSize / 100f) * min(s.width, s.height) * 0.22f
                        (maskRadius * fitScale * zoomScale).coerceIn(10f, 160f)
                    } else {
                        (brushSize * 1.4f).coerceIn(14f, 80f)
                    }
                    val innerHardnessRadius = (trueRadiusPx * brushHardness.coerceIn(0.15f, 0.98f)).coerceAtLeast(4f)

                    activeTouchPoint?.let { touch ->
                        if (fingerOffsetDp > 4f) {
                            drawLine(
                                color = strokeColor.copy(alpha = 0.45f),
                                start = touch,
                                end = cursor,
                                strokeWidth = 2f,
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.7f),
                                radius = 7f,
                                center = touch,
                                style = Stroke(width = 2f),
                            )
                        }
                    }
                    drawCircle(
                        color = strokeColor.copy(alpha = 0.14f),
                        radius = trueRadiusPx,
                        center = cursor,
                    )
                    drawCircle(
                        color = strokeColor.copy(alpha = 0.5f),
                        radius = innerHardnessRadius,
                        center = cursor,
                        style = Stroke(width = 1.5f),
                    )
                    drawCircle(
                        color = strokeColor,
                        radius = trueRadiusPx,
                        center = cursor,
                        style = Stroke(width = 3f),
                    )
                }
            }

            if (isDistractionFree) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xD90B0F17),
                    border = BorderStroke(StudioGrid.HairlineBorder, teal.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = StudioGrid.Space12)
                        .clickable { isDistractionFree = false }
                        .testTag("pg_exit_focus_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FullscreenExit,
                            contentDescription = "Show editing tools",
                            tint = teal,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Focus Canvas · Show Tools",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFF8FAFC),
                        )
                    }
                }
            }
        }

        // Studio Control Deck (hidden in distraction-free mode; modular panels + strict StudioGrid + light glass)
        AnimatedVisibility(
            visible = !isDistractionFree,
            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp)
                    .padding(top = StudioGrid.Space12),
                color = StudioGlass.glassContainerColor(),
                tonalElevation = 2.dp,
                border = StudioGlass.cardBorder(highlighted = false),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioGlass.cardBrush(accentHighlight = false))
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space12),
                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    // Studio Tabs: Brush / Background / Adjust
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        listOf(
                            Triple(PgEditTab.BRUSH, "Brush", Icons.Rounded.Brush),
                            Triple(PgEditTab.BACKGROUND, "Background", Icons.Rounded.Layers),
                            Triple(PgEditTab.ADJUST, "Adjust", Icons.Rounded.Tune),
                        ).forEach { (tab, label, icon) ->
                            FilterChip(
                                selected = activeTab == tab,
                                onClick = { onSelectTab(tab) },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = {
                                    LuminousVectorIcon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        size = 16.dp,
                                        active = activeTab == tab,
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pg_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }

                    when (activeTab) {
                        PgEditTab.BRUSH -> PgBrushControlPanel(
                            pointerTool = pointerTool,
                            onSelectPointerTool = onSelectPointerTool,
                            brushSize = brushSize,
                            onBrushSizeChange = onBrushSizeChange,
                            brushHardness = brushHardness,
                            onBrushHardnessChange = onBrushHardnessChange,
                            fingerOffsetDp = fingerOffsetDp,
                            onFingerOffsetChange = onFingerOffsetChange,
                            onResetMaskToAuto = onResetMaskToAuto,
                        )

                        PgEditTab.BACKGROUND -> PgBackgroundControlPanel(
                            bgMode = bgMode,
                            onBgModeChange = onBgModeChange,
                            solidColor = solidColor,
                            onSolidColorChange = onSolidColorChange,
                            bgBlurRadius = bgBlurRadius,
                            onBgBlurRadiusChange = onBgBlurRadiusChange,
                            subjectShadowEnabled = subjectShadowEnabled,
                            onToggleSubjectShadow = onToggleSubjectShadow,
                            hasCustomBg = hasCustomBg,
                            onPickCustomBg = onPickCustomBg,
                        )

                        PgEditTab.ADJUST -> PgAdjustControlPanel(
                            aspectRatio = aspectRatio,
                            onAspectRatioChange = onAspectRatioChange,
                            scalePercent = scalePercent,
                            onScalePercentChange = onScalePercentChange,
                            cropZoom = cropZoom,
                            onCropZoomChange = onCropZoomChange,
                            cropOffsetX = cropOffsetX,
                            onCropOffsetXChange = onCropOffsetXChange,
                            cropOffsetY = cropOffsetY,
                            onCropOffsetYChange = onCropOffsetYChange,
                            edgeSmooth = edgeSmooth,
                            onEdgeSmoothChange = onEdgeSmoothChange,
                            featherLevel = featherLevel,
                            onFeatherLevelChange = onFeatherLevelChange,
                            autoSensitivity = autoSensitivity,
                            onAutoSensitivityChange = onAutoSensitivityChange,
                            targetOutputWidth = targetOutputWidth,
                            targetOutputHeight = targetOutputHeight,
                            hasEdits = hasAdjustmentEdits,
                            onResetAdjustments = onResetAdjustments,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PgExportScreen(
    renderedBitmap: Bitmap?,
    originalBitmap: Bitmap? = null,
    hdExportEnabled: Boolean,
    onToggleHdExport: (Boolean) -> Unit,
    jpgQuality: Int,
    onJpgQualityChange: (Int) -> Unit,
    targetWidthPx: Int,
    targetHeightPx: Int,
    isExporting: Boolean,
    exportSuccessMsg: String?,
    errorMessage: String?,
    onExport: (asPng: Boolean, whiteBg: Boolean, forceTransparent: Boolean) -> Unit,
    onRetryExport: () -> Unit,
    onEasyShare: () -> Unit,
    onShare: () -> Unit,
    onChainToTool: (String) -> Unit,
    onNewImage: () -> Unit,
    onBack: () -> Unit,
    onReportIssue: () -> Unit,
) {
    var showExportFullPreview by remember { mutableStateOf(false) }

    if (showExportFullPreview && renderedBitmap != null) {
        FullScreenImagePreviewModal(
            title = "Export Cutout Full Preview",
            primaryBitmap = renderedBitmap,
            originalBitmap = originalBitmap,
            primaryLabel = "Edited Cutout",
            originalLabel = "Original",
            onDismiss = { showExportFullPreview = false },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = StudioGrid.ScreenHorizontal, vertical = StudioGrid.ScreenVertical),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("pg_export_back_btn"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to editor")
            }
            Text("Export Studio Result", style = MaterialTheme.typography.headlineSmall)
        }

        PrivacyProcessingBadge(privacy = ProcessingPrivacy.ON_DEVICE)

        if (renderedBitmap != null) {
            Surface(
                shape = StudioGrid.ShapeLg,
                border = StudioGlass.cardBorder(highlighted = true),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.25f),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Theme-adaptive checkerboard behind final preview so transparent cutouts remain crisp
                    val isDarkExportChecker = StudioGlass.isDarkThemeSurface()
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cell = 20f
                        val cols = (size.width / cell).toInt() + 1
                        val rows = (size.height / cell).toInt() + 1
                        val c1 = if (isDarkExportChecker) Color(0xFF1A202C) else Color(0xFFEEF5F2)
                        val c2 = if (isDarkExportChecker) Color(0xFF252E3E) else Color(0xFFDCEBE5)
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                drawRect(
                                    color = if ((r + c) % 2 == 0) c1 else c2,
                                    topLeft = Offset(c * cell, r * cell),
                                    size = Size(cell, cell),
                                )
                            }
                        }
                    }
                    Image(
                        bitmap = renderedBitmap.asImageBitmap(),
                        contentDescription = "Final export preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    FullPreviewActionPill(
                        onClick = { showExportFullPreview = true },
                        label = "Full Preview",
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(StudioGrid.Space12),
                        testTag = "pg_export_full_preview_btn",
                    )
                }
            }
        }

        if (isExporting) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (!exportSuccessMsg.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pg_export_success_banner"),
                shape = StudioGrid.ShapeMd,
                color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(StudioGrid.CardPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.tertiary)
                    Text(
                        text = exportSuccessMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            StandardErrorCard(
                title = "Export Interrupted",
                message = errorMessage,
                onRetry = onRetryExport,
                onBack = onBack,
                onReportIssue = onReportIssue,
            )
        }

        PgExportOptionsPanel(
            hdExportEnabled = hdExportEnabled,
            onToggleHdExport = onToggleHdExport,
            jpgQuality = jpgQuality,
            onJpgQualityChange = onJpgQualityChange,
            targetWidthPx = targetWidthPx,
            targetHeightPx = targetHeightPx,
            isExporting = isExporting,
            onExport = onExport,
            onEasyShare = onEasyShare,
            onShare = onShare,
            onChainToTool = onChainToTool,
        )

        TextButton(
            onClick = onNewImage,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("pg_export_new_image_btn"),
        ) {
            Text("Process Another Image")
        }
    }
}
