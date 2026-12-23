package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.NearbyError
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.FileExportHelper
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class EasySharePayload(
    val file: File,
    val mimeType: String,
    val displayName: String = file.name,
    val summary: String = "",
)

data class EasyShareOutcome(
    val isSuccess: Boolean,
    val isFallback: Boolean = false,
    val message: String,
)

data class NextChainAction(
    val toolId: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
)

object EasyShareHelper {

    fun detectMimeType(fileName: String, fallback: String = "*/*"): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "txt" -> "text/plain"
            "apk" -> "application/vnd.android.package-archive"
            else -> fallback
        }
    }

    /**
     * Stages a user-picked content Uri into FileProvider-accessible temp storage for fast sharing.
     */
    suspend fun stageUriForEasyShare(context: Context, uri: Uri): Result<EasySharePayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val displayName = FileExportHelper.getDisplayName(context, uri)
                    .ifBlank { "fasynq_share_${System.currentTimeMillis()}" }
                val mime = context.contentResolver.getType(uri) ?: detectMimeType(displayName)
                val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val dest = File(FileExportHelper.getTempDir(context), "easyshare_$safeName")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("Could not read selected file.")
                EasySharePayload(
                    file = dest,
                    mimeType = mime,
                    displayName = displayName,
                    summary = "${FileExportHelper.formatFileSize(dest.length())} · Ready for local share",
                )
            }
        }

    /**
     * Launches Android Quick Share / Nearby / System Share Sheet with graceful automatic local-copy fallback
     * if sharing cannot launch or the file needs to be re-staged.
     */
    fun shareWithFallback(
        context: Context,
        payload: EasySharePayload,
        chooserTitle: String = "Easy Share · Nearby or Apps",
    ): EasyShareOutcome {
        if (!payload.file.exists() || payload.file.length() <= 0L) {
            return EasyShareOutcome(
                isSuccess = false,
                message = "File is no longer available in temporary storage. Re-export and try again.",
            )
        }
        val shareResult = FileExportHelper.shareFile(
            context = context,
            file = payload.file,
            mimeType = payload.mimeType,
            chooserTitle = chooserTitle,
            subject = payload.displayName,
            extraText = "Shared locally via Fasynq",
        )
        if (shareResult.isSuccess) {
            return EasyShareOutcome(
                isSuccess = true,
                isFallback = false,
                message = "System & Nearby Share sheet opened for ${payload.displayName}.",
            )
        }
        // Fallback: save a local copy so the user never hits a dead end
        val saved = FileExportHelper.saveFileToDevice(
            context = context,
            sourceFile = payload.file,
            mimeType = payload.mimeType,
            displayName = payload.displayName,
        )
        return if (saved.isSuccess) {
            EasyShareOutcome(
                isSuccess = true,
                isFallback = true,
                message = "Direct share unavailable on this device. Fallback copy ${saved.getOrNull() ?: "saved to device"}.",
            )
        } else {
            EasyShareOutcome(
                isSuccess = false,
                isFallback = true,
                message = shareResult.exceptionOrNull()?.localizedMessage
                    ?: "Share sheet could not be opened on this device.",
            )
        }
    }

    fun copyFileSummaryToClipboard(context: Context, payload: EasySharePayload): EasyShareOutcome {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return EasyShareOutcome(false, message = "Clipboard service unavailable.")
            val summaryText = "${payload.displayName} (${FileExportHelper.formatFileSize(payload.file.length())}, ${payload.mimeType})"
            clipboard.setPrimaryClip(ClipData.newPlainText("Fasynq File Info", summaryText))
            EasyShareOutcome(true, message = "Copied file details to clipboard.")
        } catch (e: Exception) {
            EasyShareOutcome(false, message = e.localizedMessage ?: "Could not copy details.")
        }
    }
}

@Composable
fun EasyShareActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Easy Share",
    enabled: Boolean = true,
    testTag: String = "easy_share_btn",
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = StudioGrid.ShapeSm,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
        ),
        modifier = modifier
            .heightIn(min = StudioGrid.PrimaryButtonHeight)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = Icons.Rounded.IosShare,
            contentDescription = label,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(StudioGrid.Space8))
        Text(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EasyShareModalSheet(
    initialPayload: EasySharePayload?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var activePayload by remember(initialPayload) { mutableStateOf(initialPayload) }
    var outcome by remember(initialPayload) { mutableStateOf<EasyShareOutcome?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            isBusy = true
            scope.launch {
                val res = EasyShareHelper.stageUriForEasyShare(context, uri)
                res.onSuccess { staged ->
                    activePayload = staged
                    outcome = EasyShareOutcome(
                        isSuccess = true,
                        message = "Ready: ${staged.displayName} (${FileExportHelper.formatFileSize(staged.file.length())})",
                    )
                }.onFailure { err ->
                    outcome = EasyShareOutcome(
                        isSuccess = false,
                        message = err.localizedMessage ?: "Unable to read selected file.",
                    )
                }
                isBusy = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioGlass.modalContainerColor(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = StudioGrid.Space16, vertical = StudioGrid.Space8)
                .testTag("easy_share_modal_sheet"),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                LuminousGlassIconBadge(
                    imageVector = Icons.Rounded.IosShare,
                    contentDescription = "Easy Share",
                    boxSize = StudioGrid.MinTapTarget,
                    iconSize = 22.dp,
                    shape = StudioGrid.ShapeMd,
                    active = true,
                    useSecondaryAccent = true,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Easy Share",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Fast Nearby, Quick Share & local device sharing · Zero cloud upload",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (activePayload != null) {
                val payload = activePayload!!
                Surface(
                    shape = StudioGrid.ShapeMd,
                    color = StudioGlass.glassContainerColor(),
                    border = StudioGlass.cardBorder(highlighted = true),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioGlass.cardBrush(accentHighlight = true))
                            .padding(StudioGrid.CardPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = payload.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = payload.summary.ifBlank {
                                    "${FileExportHelper.formatFileSize(payload.file.length())} · ${payload.mimeType}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Primary: Nearby / Quick Share / Android Share Sheet
                Button(
                    onClick = {
                        outcome = EasyShareHelper.shareWithFallback(
                            context = context,
                            payload = payload,
                            chooserTitle = "Easy Share · Quick Share / Nearby / Apps",
                        )
                    },
                    enabled = !isBusy,
                    shape = StudioGrid.ShapeMd,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(StudioGrid.PrimaryButtonHeight)
                        .testTag("easy_share_nearby_btn"),
                ) {
                    Icon(Icons.Rounded.Devices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(StudioGrid.Space8))
                    Text("Quick Share / Nearby / System Sheet")
                }

                // Secondary: Save local copy + Copy details
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    OutlinedButton(
                        onClick = {
                            isBusy = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    FileExportHelper.saveFileToDevice(
                                        context = context,
                                        sourceFile = payload.file,
                                        mimeType = payload.mimeType,
                                        displayName = payload.displayName,
                                    )
                                }
                                outcome = res.fold(
                                    onSuccess = { EasyShareOutcome(true, message = it) },
                                    onFailure = {
                                        EasyShareOutcome(
                                            false,
                                            message = it.localizedMessage ?: "Failed to save local copy.",
                                        )
                                    },
                                )
                                isBusy = false
                            }
                        },
                        enabled = !isBusy,
                        shape = StudioGrid.ShapeSm,
                        modifier = Modifier
                            .weight(1f)
                            .height(StudioGrid.TouchTarget)
                            .testTag("easy_share_save_copy_btn"),
                    ) {
                        Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(StudioGrid.Space4))
                        Text("Save Copy", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            outcome = EasyShareHelper.copyFileSummaryToClipboard(context, payload)
                        },
                        enabled = !isBusy,
                        shape = StudioGrid.ShapeSm,
                        modifier = Modifier
                            .weight(1f)
                            .height(StudioGrid.TouchTarget)
                            .testTag("easy_share_copy_info_btn"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(StudioGrid.Space4))
                        Text("Copy Info", maxLines = 1)
                    }
                }
            }

            // Pick another local file (or pick first file when opened from Home Quick Actions)
            OutlinedButton(
                onClick = {
                    com.example.core.SafePickerLaunchers.launch(
                        launcher = filePicker,
                        input = arrayOf("*/*"),
                        context = context,
                        fallbackErrorMessage = "No file browser found on this device.",
                    )
                },
                enabled = !isBusy,
                shape = StudioGrid.ShapeSm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(StudioGrid.TouchTarget)
                    .testTag("easy_share_pick_file_btn"),
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space8))
                Text(if (activePayload == null) "Select Any File to Share Locally" else "Pick Different File")
            }

            if (activePayload == null) {
                OutlinedButton(
                    onClick = {
                        isBusy = true
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                FileExportHelper.stageInstalledApkForSharing(context, "Fasynq.apk")
                            }
                            res.onSuccess { apkFile ->
                                val staged = EasySharePayload(
                                    file = apkFile,
                                    mimeType = "application/vnd.android.package-archive",
                                    displayName = "Fasynq.apk",
                                    summary = "${FileExportHelper.formatFileSize(apkFile.length())} · Share app locally",
                                )
                                activePayload = staged
                                outcome = EasyShareHelper.shareWithFallback(context, staged, "Share Fasynq App")
                            }.onFailure { err ->
                                outcome = EasyShareOutcome(
                                    false,
                                    message = err.localizedMessage ?: "App APK staging unavailable.",
                                )
                            }
                            isBusy = false
                        }
                    },
                    enabled = !isBusy,
                    shape = StudioGrid.ShapeSm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(StudioGrid.TouchTarget)
                        .testTag("easy_share_app_apk_btn"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(StudioGrid.Space8))
                    Text("Share Fasynq App (Local APK)")
                }
            }

            if (outcome != null) {
                val status = outcome!!
                val containerColor = when {
                    !status.isSuccess -> MaterialTheme.colorScheme.errorContainer
                    status.isFallback -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                }
                val contentColor = when {
                    !status.isSuccess -> MaterialTheme.colorScheme.onErrorContainer
                    status.isFallback -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                }
                val statusIcon = when {
                    !status.isSuccess -> Icons.Rounded.ErrorOutline
                    status.isFallback -> Icons.Rounded.NearbyError
                    else -> Icons.Rounded.CheckCircle
                }
                Surface(
                    shape = StudioGrid.ShapeSm,
                    color = containerColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("easy_share_status_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(StudioGrid.Space12),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        Icon(statusIcon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
                        Text(
                            text = status.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor,
                        )
                    }
                }
            }

            Spacer(Modifier.height(StudioGrid.Space16))
        }
    }
}

@Composable
fun NextActionChainSection(
    actions: List<NextChainAction>,
    onSelectTool: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Next Actions · Continue Workflow",
) {
    if (actions.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
        ) {
            items(actions, key = { it.toolId }) { action ->
                Surface(
                    shape = StudioGrid.ShapeMd,
                    color = StudioGlass.glassContainerColor(),
                    border = StudioGlass.cardBorder(),
                    modifier = Modifier
                        .clip(StudioGrid.ShapeMd)
                        .clickable { onSelectTool(action.toolId) }
                        .testTag("next_chain_${action.toolId}"),
                ) {
                    Row(
                        modifier = Modifier
                            .background(StudioGlass.cardBrush())
                            .heightIn(min = StudioGrid.MinTapTarget)
                            .padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        LuminousGlassIconBadge(
                            imageVector = action.icon,
                            contentDescription = null,
                            boxSize = StudioGrid.IconBoxSm,
                            iconSize = 16.dp,
                            shape = StudioGrid.ShapeXs,
                            active = true,
                        )
                        Column {
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                text = action.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        LuminousVectorIcon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            size = 14.dp,
                            active = true,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveBeforeAfterComparisonCard(
    beforeLabel: String,
    afterLabel: String,
    beforeSizeBytes: Long,
    afterSizeBytes: Long,
    beforeBitmap: Bitmap? = null,
    afterBitmap: Bitmap? = null,
    beforeMeta: String = "",
    afterMeta: String = "",
    modifier: Modifier = Modifier,
) {
    var showBefore by remember { mutableStateOf(false) }
    var showFullPreview by remember { mutableStateOf(false) }
    val savingsPct = if (beforeSizeBytes > 0L && afterSizeBytes > 0L) {
        (((beforeSizeBytes - afterSizeBytes).toDouble() / beforeSizeBytes.toDouble()) * 100.0).toInt()
    } else null

    val primaryBmpForFullPreview = afterBitmap ?: beforeBitmap
    if (showFullPreview && primaryBmpForFullPreview != null && !primaryBmpForFullPreview.isRecycled) {
        FullScreenImagePreviewModal(
            title = "Live Before / After · Full Preview",
            primaryBitmap = primaryBmpForFullPreview,
            originalBitmap = if (afterBitmap != null && beforeBitmap != null && !beforeBitmap.isRecycled) beforeBitmap else null,
            primaryLabel = afterLabel,
            originalLabel = beforeLabel,
            subtitleMeta = buildString {
                if (afterSizeBytes > 0L) append("${FileExportHelper.formatFileSize(afterSizeBytes)} · ")
                append(afterMeta.ifBlank { "${primaryBmpForFullPreview.width}×${primaryBmpForFullPreview.height} px" })
            },
            onDismiss = { showFullPreview = false },
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_before_after_card"),
        shape = StudioGrid.ShapeMd,
        color = StudioGlass.glassContainerColor(),
        border = StudioGlass.cardBorder(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(StudioGrid.CardPadding),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    LuminousVectorIcon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = null,
                        size = 18.dp,
                        active = true,
                    )
                    Text(
                        text = "Live Before / After",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (savingsPct != null && savingsPct != 0) {
                        Surface(
                            shape = CircleShape,
                            color = if (savingsPct > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = if (savingsPct > 0) "-$savingsPct% smaller" else "+${-savingsPct}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (savingsPct > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = StudioGrid.Space8, vertical = 3.dp),
                            )
                        }
                    }
                    if (primaryBmpForFullPreview != null && !primaryBmpForFullPreview.isRecycled) {
                        FullPreviewActionPill(
                            onClick = { showFullPreview = true },
                            label = "Full Preview",
                            testTag = "before_after_full_preview_btn",
                        )
                    }
                }
            }

            if (beforeBitmap != null || afterBitmap != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                ) {
                    FilterChip(
                        selected = !showBefore,
                        onClick = { showBefore = false },
                        label = {
                            Text(
                                text = afterLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = showBefore,
                        onClick = { showBefore = true },
                        label = {
                            Text(
                                text = beforeLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }

                val activeBmp = if (showBefore) beforeBitmap ?: afterBitmap else afterBitmap ?: beforeBitmap
                if (activeBmp != null && !activeBmp.isRecycled) {
                    Surface(
                        shape = StudioGrid.ShapeSm,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(186.dp)
                            .clickable { showFullPreview = true },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                bitmap = activeBmp.asImageBitmap(),
                                contentDescription = if (showBefore) beforeLabel else afterLabel,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(StudioGrid.Space8),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                Surface(
                    shape = StudioGrid.ShapeSm,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(StudioGrid.Space12)) {
                        Text(
                            text = beforeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (beforeSizeBytes > 0L) FileExportHelper.formatFileSize(beforeSizeBytes) else "—",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (beforeMeta.isNotBlank()) {
                            Text(
                                text = beforeMeta,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Surface(
                    shape = StudioGrid.ShapeSm,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(StudioGrid.Space12)) {
                        Text(
                            text = afterLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = if (afterSizeBytes > 0L) FileExportHelper.formatFileSize(afterSizeBytes) else "—",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (afterMeta.isNotBlank()) {
                            Text(
                                text = afterMeta,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
