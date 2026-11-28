package com.example.diagnostics

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.FileExportHelper
import com.example.ui.components.EveryToolBrandLogo
import com.example.ui.components.GlassTopBarActionIconButton
import com.example.ui.components.GlassmorphicTopBar
import com.example.ui.haptics.rememberHapticFeedbackManager
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

/**
 * Internal Build & Feature Diagnostics screen for Fasynq.
 * Performs live on-device verification of bundled APK/AAB modules, PDF processor smoke test,
 * offline ML Kit OCR models, PG Remover, Firebase Auth status, and FileProvider integrity.
 */
@Composable
fun BuildDiagnosticsScreen(
    hapticEnabled: Boolean = true,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = rememberHapticFeedbackManager(enabled = hapticEnabled)

    var runNonce by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(true) }
    var summary by remember { mutableStateOf<BuildDiagnosticsSummary?>(null) }

    LaunchedEffect(runNonce) {
        isRunning = true
        summary = DiagnosticsRunner.runAllChecks(context)
        isRunning = false
    }

    BackHandler {
        haptics.performLightTick()
        onBack()
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("build_diagnostics_screen"),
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
                    title = stringResource(R.string.diagnostics_title),
                    subtitle = stringResource(R.string.diagnostics_subtitle),
                    onBack = {
                        haptics.performLightTick()
                        onBack()
                    },
                    backButtonTestTag = "diagnostics_back_btn",
                    actions = {
                        GlassTopBarActionIconButton(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Re-run build diagnostics",
                            onClick = {
                                haptics.performButtonPress()
                                runNonce += 1
                            },
                            enabled = !isRunning,
                            active = !isRunning,
                            testTag = "diagnostics_rerun_btn",
                        )
                    },
                )

                val activeSummary = summary
                if (isRunning && activeSummary == null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = StudioGrid.ShapeLg,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(StudioGrid.Space32),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Verifying bundled APK/AAB modules…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else if (activeSummary != null) {
                    // Bundle Summary Hero Card
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diagnostics_summary_card"),
                        shape = StudioGrid.ShapeLg,
                        color = StudioGlass.glassContainerColor(),
                        border = StudioGlass.cardBorder(highlighted = activeSummary.failCount == 0),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(StudioGlass.cardBrush(accentHighlight = activeSummary.failCount == 0))
                                .padding(StudioGrid.CardPadding),
                            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                            ) {
                                EveryToolBrandLogo(size = 52.dp, cornerRadius = StudioGrid.RadiusSm)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${activeSummary.appName} v${activeSummary.versionName} (${activeSummary.buildType})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = activeSummary.packageName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    val sizeLabel = if (activeSummary.installedApkSizeBytes > 0L) {
                                        "Installed APK: ${FileExportHelper.formatFileSize(activeSummary.installedApkSizeBytes)} · "
                                    } else {
                                        ""
                                    }
                                    Text(
                                        text = "${sizeLabel}${activeSummary.totalPdfToolsCount} PDF · ${activeSummary.totalImageToolsCount} Image tools",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                            ) {
                                StatusCountPill(
                                    label = "${activeSummary.passCount} PASS",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                StatusCountPill(
                                    label = "${activeSummary.warnCount} WARN",
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.weight(1f),
                                )
                                StatusCountPill(
                                    label = "${activeSummary.failCount} FAIL",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Grouped Category Check Cards
                    DiagnosticCategory.entries.forEach { category ->
                        val items = activeSummary.checks.filter { it.category == category }
                        if (items.isNotEmpty()) {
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
                                    verticalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
                                ) {
                                    Text(
                                        text = category.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )

                                    items.forEachIndexed { idx, check ->
                                        if (idx > 0) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        }
                                        DiagnosticCheckRow(item = check)
                                    }
                                }
                            }
                        }
                    }

                    // Copy Report CTA
                    Button(
                        onClick = {
                            haptics.performProcessingComplete()
                            val report = DiagnosticsRunner.formatDiagnosticReport(activeSummary)
                            clipboard.setText(AnnotatedString(report))
                            Toast.makeText(context, "Diagnostic report copied", Toast.LENGTH_SHORT).show()
                        },
                        shape = StudioGrid.ShapeMd,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(StudioGrid.PrimaryButtonHeight)
                            .testTag("diagnostics_copy_report_btn"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(StudioGrid.Space8))
                        Text(
                            text = stringResource(R.string.diagnostics_copy_report_cta),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(Modifier.height(StudioGrid.Space24))
            }
        }
    }
}

@Composable
private fun StatusCountPill(
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(StudioGrid.HairlineBorder, tint.copy(alpha = 0.35f)),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = StudioGrid.Space8, vertical = StudioGrid.Space4),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DiagnosticCheckRow(item: DiagnosticCheckItem) {
    val (icon, tint) = when (item.status) {
        DiagnosticStatus.PASS -> Icons.Rounded.CheckCircle to MaterialTheme.colorScheme.primary
        DiagnosticStatus.WARN -> Icons.Rounded.WarningAmber to Color(0xFFF59E0B)
        DiagnosticStatus.FAIL -> Icons.Rounded.ErrorOutline to MaterialTheme.colorScheme.error
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("diagnostic_check_${item.id}"),
        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = item.status.name,
            tint = tint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${item.status.name} · ${item.latencyMs}ms",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tint,
                )
            }
            Text(
                text = item.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
