package com.example.ui.components

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.engine.FileExportHelper
import com.example.ui.haptics.LocalHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class BuildArtifactType {
    APK,
    AAB,
}

@Immutable
data class BuildArtifactEntry(
    val type: BuildArtifactType,
    val fileName: String,
    val formatTag: String,
    val subtitle: String,
    val sizeBytes: Long,
    val timestampMs: Long,
    val artifactPath: String,
    val isLatest: Boolean,
    val isLiveDeviceFallback: Boolean = false,
    val localShareableFile: File? = null,
) {
    val isAvailable: Boolean
        get() = sizeBytes > 0L && timestampMs > 0L

    val hasLocalBinaryForShare: Boolean
        get() = localShareableFile != null && localShareableFile.exists() && localShareableFile.length() > 0L
}

@Immutable
data class BuildArtifactsSnapshot(
    val apk: BuildArtifactEntry,
    val aab: BuildArtifactEntry,
    val latestArtifact: BuildArtifactEntry?,
    val installedApkSizeBytes: Long,
    val installedUpdateTimeMs: Long,
    val buildSnapshotTimestampMs: Long,
    val versionLabel: String,
    val buildTypeLabel: String,
)

private fun findLocalAabFile(context: Context): File? {
    val candidates = listOfNotNull(
        File(FileExportHelper.getBuildArtifactsDir(context), "Fasynq.aab"),
        File(FileExportHelper.getBuildArtifactsDir(context), "EveryTool.aab"),
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let { File(it, "Fasynq.aab") },
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let { File(it, "Fasynq/Fasynq.aab") },
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let { File(it, "EveryTool.aab") },
    )
    return candidates
        .filter { it.exists() && it.isFile && it.length() > 0L }
        .maxByOrNull { it.lastModified() }
}

private fun findLocalApkFile(context: Context): File? {
    val imported = File(FileExportHelper.getBuildArtifactsDir(context), "Fasynq.apk")
        .takeIf { it.exists() && it.isFile && it.length() > 0L }
        ?: File(FileExportHelper.getBuildArtifactsDir(context), "EveryTool.apk")
            .takeIf { it.exists() && it.isFile && it.length() > 0L }
    if (imported != null) return imported

    val installedPath = context.applicationInfo?.sourceDir
    return if (!installedPath.isNullOrBlank()) {
        File(installedPath).takeIf { it.exists() && it.isFile && it.length() > 0L }
    } else {
        null
    }
}

private suspend fun importArtifactFromUri(
    context: Context,
    uri: Uri,
    targetFileName: String,
): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
        val dest = File(FileExportHelper.getBuildArtifactsDir(context), targetFileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Could not open selected artifact file.")
        if (dest.length() <= 0L) {
            dest.delete()
            throw IllegalStateException("Selected artifact file is empty.")
        }
        dest
    }
}

fun loadBuildArtifactsSnapshot(context: Context): BuildArtifactsSnapshot {
    val installedApkFile = findLocalApkFile(context)
    val installedApkSizeBytes = runCatching {
        val sourcePath = context.applicationInfo?.sourceDir
        if (!sourcePath.isNullOrBlank()) {
            File(sourcePath).takeIf { it.exists() && it.isFile }?.length() ?: 0L
        } else {
            0L
        }
    }.getOrDefault(0L)

    val installedUpdateTimeMs = runCatching {
        val pm = context.packageManager
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        pkgInfo.lastUpdateTime
    }.getOrDefault(0L)

    val configApkSize = BuildConfig.APK_ARTIFACT_SIZE_BYTES
    val configApkModified = BuildConfig.APK_ARTIFACT_MODIFIED_MS
    val useInstalledFallback = configApkSize <= 0L && installedApkSizeBytes > 0L

    val resolvedApkSize = if (useInstalledFallback) installedApkSizeBytes else configApkSize
    val resolvedApkModified = when {
        useInstalledFallback && installedUpdateTimeMs > 0L -> installedUpdateTimeMs
        useInstalledFallback -> BuildConfig.BUILD_SNAPSHOT_TIMESTAMP_MS
        else -> configApkModified
    }

    val localAabFile = findLocalAabFile(context)
    val useLocalAab = localAabFile != null && localAabFile.lastModified() >= BuildConfig.AAB_ARTIFACT_MODIFIED_MS
    val resolvedAabSize = if (useLocalAab) localAabFile.length() else BuildConfig.AAB_ARTIFACT_SIZE_BYTES
    val resolvedAabModified = if (useLocalAab) localAabFile.lastModified() else BuildConfig.AAB_ARTIFACT_MODIFIED_MS
    val resolvedAabPath = if (useLocalAab) {
        "Device Storage · Fasynq.aab"
    } else {
        BuildConfig.AAB_ARTIFACT_PATH
    }

    val apkAvailable = resolvedApkSize > 0L && resolvedApkModified > 0L
    val aabAvailable = resolvedAabSize > 0L && resolvedAabModified > 0L

    val apkIsLatest = when {
        apkAvailable && aabAvailable -> resolvedApkModified >= resolvedAabModified
        apkAvailable -> true
        else -> false
    }
    val aabIsLatest = when {
        apkAvailable && aabAvailable -> resolvedAabModified > resolvedApkModified
        aabAvailable -> true
        else -> false
    }

    val apkEntry = BuildArtifactEntry(
        type = BuildArtifactType.APK,
        fileName = "Fasynq.apk",
        formatTag = "APK",
        subtitle = "Android Package",
        sizeBytes = resolvedApkSize,
        timestampMs = resolvedApkModified,
        artifactPath = if (useInstalledFallback) "Installed Package (Device)" else BuildConfig.APK_ARTIFACT_PATH,
        isLatest = apkIsLatest,
        isLiveDeviceFallback = useInstalledFallback,
        localShareableFile = installedApkFile,
    )

    val aabEntry = BuildArtifactEntry(
        type = BuildArtifactType.AAB,
        fileName = "Fasynq.aab",
        formatTag = "AAB",
        subtitle = "Android App Bundle",
        sizeBytes = resolvedAabSize,
        timestampMs = resolvedAabModified,
        artifactPath = resolvedAabPath,
        isLatest = aabIsLatest,
        localShareableFile = localAabFile,
    )

    val latestArtifact = when {
        aabEntry.isLatest && aabEntry.isAvailable -> aabEntry
        apkEntry.isLatest && apkEntry.isAvailable -> apkEntry
        else -> null
    }

    return BuildArtifactsSnapshot(
        apk = apkEntry,
        aab = aabEntry,
        latestArtifact = latestArtifact,
        installedApkSizeBytes = installedApkSizeBytes,
        installedUpdateTimeMs = installedUpdateTimeMs,
        buildSnapshotTimestampMs = BuildConfig.BUILD_SNAPSHOT_TIMESTAMP_MS,
        versionLabel = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        buildTypeLabel = BuildConfig.BUILD_TYPE.uppercase(Locale.US),
    )
}

@Composable
fun BuildArtifactsDashboardCard(
    modifier: Modifier = Modifier,
    isHindi: Boolean = false,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedbackManager.current
    val scope = rememberCoroutineScope()

    var refreshNonce by remember { mutableIntStateOf(0) }
    val snapshot = remember(context, refreshNonce) {
        loadBuildArtifactsSnapshot(context)
    }

    var selectedType by remember(snapshot.latestArtifact?.type) {
        mutableStateOf(snapshot.latestArtifact?.type ?: BuildArtifactType.APK)
    }
    var isPreparingShare by remember { mutableStateOf(false) }
    var shareFeedback by remember { mutableStateOf<String?>(null) }
    var showAabLocatorHint by remember { mutableStateOf(false) }

    val selectedEntry = if (selectedType == BuildArtifactType.AAB) snapshot.aab else snapshot.apk

    fun triggerShareArtifact(entry: BuildArtifactEntry) {
        if (isPreparingShare) return
        shareFeedback = null

        if (entry.type == BuildArtifactType.AAB && !entry.hasLocalBinaryForShare) {
            haptics.performLightTick()
            showAabLocatorHint = true
            return
        }

        showAabLocatorHint = false
        isPreparingShare = true
        haptics.performButtonPress()

        scope.launch {
            val stagedResult = withContext(Dispatchers.IO) {
                when (entry.type) {
                    BuildArtifactType.APK -> {
                        FileExportHelper.stageInstalledApkForSharing(
                            context = context,
                            targetFileName = entry.fileName,
                        )
                    }
                    BuildArtifactType.AAB -> {
                        runCatching {
                            val src = entry.localShareableFile
                                ?: throw IllegalStateException("Local Fasynq.aab file was not found.")
                            val dest = File(FileExportHelper.getTempDir(context), entry.fileName)
                            src.copyTo(dest, overwrite = true)
                            dest
                        }
                    }
                }
            }

            isPreparingShare = false
            stagedResult
                .onSuccess { stagedFile ->
                    val mimeType = if (entry.type == BuildArtifactType.APK) {
                        "application/vnd.android.package-archive"
                    } else {
                        "application/octet-stream"
                    }
                    val shareSummary = buildString {
                        append("${entry.fileName} (${snapshot.versionLabel} · ${snapshot.buildTypeLabel})\n")
                        append("Size: ${FileExportHelper.formatFileSize(stagedFile.length())}")
                        if (entry.timestampMs > 0L) {
                            append("\nBuilt: ${formatArtifactTimestamp(entry.timestampMs)}")
                        }
                    }
                    FileExportHelper.shareFile(
                        context = context,
                        file = stagedFile,
                        mimeType = mimeType,
                        chooserTitle = "Share ${entry.fileName}",
                        subject = "${entry.fileName} — ${snapshot.versionLabel}",
                        extraText = shareSummary,
                    ).onSuccess {
                        haptics.performProcessingComplete()
                        shareFeedback = "Ready to share ${entry.fileName} (${FileExportHelper.formatFileSize(stagedFile.length())})."
                    }.onFailure { err ->
                        haptics.performError()
                        shareFeedback = err.localizedMessage ?: "Unable to open system share sheet."
                    }
                }
                .onFailure { err ->
                    haptics.performError()
                    shareFeedback = err.localizedMessage ?: "Unable to prepare ${entry.fileName} for sharing."
                }
        }
    }

    val aabFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            isPreparingShare = true
            shareFeedback = null
            showAabLocatorHint = false
            scope.launch {
                val imported = importArtifactFromUri(
                    context = context,
                    uri = uri,
                    targetFileName = "Fasynq.aab",
                )
                isPreparingShare = false
                imported
                    .onSuccess { cachedAab ->
                        refreshNonce += 1
                        val updatedEntry = BuildArtifactEntry(
                            type = BuildArtifactType.AAB,
                            fileName = "Fasynq.aab",
                            formatTag = "AAB",
                            subtitle = "Android App Bundle",
                            sizeBytes = cachedAab.length(),
                            timestampMs = cachedAab.lastModified(),
                            artifactPath = "Device Storage · Fasynq.aab",
                            isLatest = true,
                            localShareableFile = cachedAab,
                        )
                        triggerShareArtifact(updatedEntry)
                    }
                    .onFailure { err ->
                        haptics.performError()
                        shareFeedback = err.localizedMessage ?: "Could not load selected Fasynq.aab file."
                    }
            }
        }
    }

    val primary = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("build_artifacts_dashboard_card"),
        shape = StudioGrid.ShapeLg,
        color = StudioGlass.glassContainerColor(),
        border = StudioGlass.cardBorder(),
    ) {
        Column(
            modifier = Modifier
                .background(StudioGlass.cardBrush(accentHighlight = true))
                .padding(StudioGrid.CardPadding),
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = stringResource(R.string.build_artifacts_title),
                        tint = primary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (isHindi) "बिल्ड आर्टिफैक्ट्स" else stringResource(R.string.build_artifacts_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = "${snapshot.versionLabel} · ${snapshot.buildTypeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                maxLines = 1,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.build_artifacts_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Quick Share Latest Artifact Action
                IconButton(
                    onClick = {
                        val target = snapshot.latestArtifact ?: snapshot.apk
                        selectedType = target.type
                        triggerShareArtifact(target)
                    },
                    enabled = !isPreparingShare,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("build_artifacts_quick_share_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.build_artifacts_share_latest_desc),
                        tint = primary,
                    )
                }

                IconButton(
                    onClick = {
                        haptics.performLightTick()
                        shareFeedback = null
                        showAabLocatorHint = false
                        refreshNonce += 1
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("build_artifacts_refresh_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.build_artifacts_refresh_desc),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Latest Generated Artifact Spotlight
            val latest = snapshot.latestArtifact
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("build_artifact_latest_banner"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = primary,
                            ) {
                                Text(
                                    text = stringResource(R.string.build_artifacts_latest_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = latest?.fileName ?: stringResource(R.string.build_artifacts_not_generated),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        if (latest != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${formatArtifactTimestamp(latest.timestampMs)} (${formatRelativeAge(latest.timestampMs)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Text(
                                text = "Run a Gradle assemble or bundle build to populate artifacts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (latest != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = FileExportHelper.formatFileSize(latest.sizeBytes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = primary,
                            )
                            Text(
                                text = latest.formatTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // APK & AAB Artifact Comparison Tiles
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val useSideBySide = maxWidth >= 300.dp
                if (useSideBySide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                    ) {
                        ArtifactSummaryTile(
                            entry = snapshot.apk,
                            icon = Icons.Rounded.Android,
                            isSelected = selectedType == BuildArtifactType.APK,
                            onClick = {
                                haptics.performLightTick()
                                selectedType = BuildArtifactType.APK
                                showAabLocatorHint = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("build_artifact_apk_tile"),
                        )
                        ArtifactSummaryTile(
                            entry = snapshot.aab,
                            icon = Icons.Rounded.Archive,
                            isSelected = selectedType == BuildArtifactType.AAB,
                            onClick = {
                                haptics.performLightTick()
                                selectedType = BuildArtifactType.AAB
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("build_artifact_aab_tile"),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ArtifactSummaryTile(
                            entry = snapshot.apk,
                            icon = Icons.Rounded.Android,
                            isSelected = selectedType == BuildArtifactType.APK,
                            onClick = {
                                haptics.performLightTick()
                                selectedType = BuildArtifactType.APK
                                showAabLocatorHint = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("build_artifact_apk_tile"),
                        )
                        ArtifactSummaryTile(
                            entry = snapshot.aab,
                            icon = Icons.Rounded.Archive,
                            isSelected = selectedType == BuildArtifactType.AAB,
                            onClick = {
                                haptics.performLightTick()
                                selectedType = BuildArtifactType.AAB
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("build_artifact_aab_tile"),
                        )
                    }
                }
            }

            // Selected Artifact Detail & Live Device Package Footer
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = stringResource(R.string.build_artifacts_source_label),
                                tint = primary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = selectedEntry.artifactPath,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (selectedEntry.isAvailable) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${NumberFormat.getIntegerInstance().format(selectedEntry.sizeBytes)} B",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (snapshot.installedApkSizeBytes > 0L) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.build_artifacts_installed_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = FileExportHelper.formatFileSize(snapshot.installedApkSizeBytes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // System Share Intent Action Row
            val shareButtonLabel = when {
                isPreparingShare -> stringResource(R.string.build_artifacts_preparing_share)
                selectedEntry.type == BuildArtifactType.AAB -> stringResource(R.string.build_artifacts_share_aab_cta)
                else -> stringResource(R.string.build_artifacts_share_apk_cta)
            }

            Button(
                onClick = { triggerShareArtifact(selectedEntry) },
                enabled = !isPreparingShare,
                shape = StudioGrid.ShapeSm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(StudioGrid.TouchTarget)
                    .testTag("build_artifacts_share_selected_btn"),
            ) {
                if (isPreparingShare) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = shareButtonLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            // Inline guidance if user taps Share EveryTool.aab and no .aab binary is cached locally yet
            if (showAabLocatorHint) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("build_artifacts_aab_locator_banner"),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.build_artifacts_aab_missing_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.performButtonPress()
                                    aabFilePicker.launch(arrayOf("application/octet-stream", "*/*"))
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("build_artifacts_locate_aab_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.build_artifacts_locate_aab_cta),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    selectedType = BuildArtifactType.APK
                                    triggerShareArtifact(snapshot.apk)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("build_artifacts_share_apk_fallback_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Android,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Share APK",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            if (shareFeedback != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("build_artifacts_share_feedback"),
                    shape = RoundedCornerShape(10.dp),
                    color = primary.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = shareFeedback.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtifactSummaryTile(
    entry: BuildArtifactEntry,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val borderColor = when {
        isSelected -> primary
        entry.isLatest -> primary.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        modifier = modifier
            .heightIn(min = 104.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (entry.isAvailable) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = entry.fileName,
                            tint = if (entry.isAvailable) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        text = entry.formatTag,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (entry.isLatest && entry.isAvailable) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.build_artifacts_latest_badge),
                        tint = primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Text(
                text = entry.fileName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (entry.isAvailable) {
                Text(
                    text = FileExportHelper.formatFileSize(entry.sizeBytes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = primary,
                )
                Text(
                    text = formatCompactTimestamp(entry.timestampMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.build_artifacts_not_generated),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatArtifactTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return "Unknown"
    val formatter = SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault())
    return formatter.format(Date(epochMs))
}

private fun formatCompactTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return "—"
    val formatter = SimpleDateFormat("MMM dd · hh:mm a", Locale.getDefault())
    return formatter.format(Date(epochMs))
}

private fun formatRelativeAge(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val diffMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 1L -> "Just now"
        minutes < 60L -> "${minutes}m ago"
        hours < 24L -> "${hours}h ago"
        days < 30L -> "${days}d ago"
        else -> "${days / 30L}mo ago"
    }
}
