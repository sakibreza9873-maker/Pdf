package com.example.pdfmetadata

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.FileExportHelper
import com.example.ui.components.AdvancedOptionsPanel
import com.example.ui.components.FullPreviewActionPill
import com.example.ui.components.FullScreenImagePreviewModal
import com.example.ui.components.RewardedWatchAdPill
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid

@Composable
fun PdfMetadataEmptyCard(
    isLoading: Boolean,
    requiresAd: Boolean = false,
    isLoadingAd: Boolean = false,
    onSelectPdf: () -> Unit,
    onLoadSample: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = StudioGrid.ShapeXl,
        color = StudioGlass.glassContainerColor(),
        border = StudioGlass.cardBorder(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioGlass.cardBrush())
                .padding(horizontal = StudioGrid.Space24, vertical = StudioGrid.Space32),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(StudioGrid.Space16),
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
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.pdf_metadata_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.pdf_metadata_empty_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Button(
                onClick = onSelectPdf,
                enabled = !isLoading,
                shape = StudioGrid.ShapeMd,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(StudioGrid.PrimaryButtonHeight)
                    .testTag("pdf_metadata_select_btn"),
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space8))
                Text(
                    text = stringResource(R.string.pdf_metadata_select_cta),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (requiresAd) {
                    Spacer(Modifier.width(StudioGrid.Space8))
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
                shape = StudioGrid.ShapeMd,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(StudioGrid.TouchTarget)
                    .testTag("pdf_metadata_sample_btn"),
            ) {
                Text(
                    text = stringResource(R.string.pdf_metadata_sample_cta),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
fun PdfMetadataDocumentCard(
    doc: PdfMetadataDocumentInfo,
    onClear: () -> Unit,
) {
    var showCoverFullPreview by remember { mutableStateOf(false) }
    val cover = doc.coverPreview
    if (showCoverFullPreview && cover != null && !cover.isRecycled) {
        FullScreenImagePreviewModal(
            title = "${doc.displayName} · Page 1",
            primaryBitmap = cover,
            subtitleMeta = "${doc.pdfVersion} · ${doc.pageCount} pages",
            onDismiss = { showCoverFullPreview = false },
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_metadata_doc_card"),
        shape = StudioGrid.ShapeLg,
        color = StudioGlass.glassContainerColor(),
        border = StudioGlass.cardBorder(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioGlass.cardBrush())
                .padding(StudioGrid.CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space12),
        ) {
            Surface(
                shape = StudioGrid.ShapeSm,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .width(52.dp)
                    .height(68.dp)
                    .then(
                        if (cover != null && !cover.isRecycled) {
                            Modifier.clickable { showCoverFullPreview = true }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                if (cover != null && !cover.isRecycled) {
                    Image(
                        bitmap = cover.asImageBitmap(),
                        contentDescription = "Preview of ${doc.displayName}",
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
            ) {
                Text(
                    text = doc.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${doc.pdfVersion} · ${doc.pageCount} ${if (doc.pageCount == 1) "page" else "pages"} · ${FileExportHelper.formatFileSize(doc.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (doc.originalMetadata.modDateDisplay.isNotBlank()) {
                    Text(
                        text = "Last Modified: ${doc.originalMetadata.modDateDisplay}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (cover != null && !cover.isRecycled) {
                    FullPreviewActionPill(
                        onClick = { showCoverFullPreview = true },
                        testTag = "pdf_metadata_cover_full_preview_btn",
                    )
                }
            }

            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .size(StudioGrid.TouchTarget)
                    .testTag("pdf_metadata_clear_doc_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove selected PDF",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun PdfMetadataEditorCard(
    fields: PdfMetadataFields,
    scrubMode: Boolean,
    hasChanges: Boolean,
    onUpdateTitle: (String) -> Unit,
    onUpdateAuthor: (String) -> Unit,
    onUpdateCreationDate: (String) -> Unit,
    onSetCreationDateNow: () -> Unit,
    onUpdateSubject: (String) -> Unit,
    onUpdateKeywords: (String) -> Unit,
    onUpdateCreator: (String) -> Unit,
    onUpdateProducer: (String) -> Unit,
    onToggleScrubMode: (Boolean) -> Unit,
    onReset: () -> Unit,
) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Document Properties",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (scrubMode) "All metadata tags will be wiped cleanly" else "Edit fields directly — updates stay 100% local",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (hasChanges) {
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("pdf_metadata_reset_btn"),
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(StudioGrid.Space4))
                        Text("Reset")
                    }
                }
            }

            // Privacy Scrub Mode Toggle
            Surface(
                shape = StudioGrid.ShapeSm,
                color = if (scrubMode) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(
                    StudioGrid.HairlineBorder,
                    if (scrubMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = StudioGrid.Space12, vertical = StudioGrid.Space8),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CleaningServices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = "Scrub All Metadata",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Remove title, author, dates & software tags",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = scrubMode,
                        onCheckedChange = onToggleScrubMode,
                        modifier = Modifier.testTag("pdf_metadata_scrub_switch"),
                    )
                }
            }

            if (!scrubMode) {
                MetadataTextField(
                    label = "Title",
                    value = fields.title,
                    placeholder = "Document title",
                    onValueChange = onUpdateTitle,
                    testTagName = "pdf_metadata_title_input",
                )
                MetadataTextField(
                    label = "Author",
                    value = fields.author,
                    placeholder = "Author or organization",
                    onValueChange = onUpdateAuthor,
                    testTagName = "pdf_metadata_author_input",
                )

                AdvancedOptionsPanel(
                    title = "Advanced Metadata Fields",
                    summary = "Creation date, subject, keywords, creator & producer",
                    initiallyExpanded = false,
                    testTag = "pdf_metadata_advanced_panel",
                ) {
                    // Creation Date with quick "Now" button
                    OutlinedTextField(
                        value = fields.creationDateDisplay,
                        onValueChange = onUpdateCreationDate,
                        singleLine = true,
                        label = { Text("Creation Date") },
                        placeholder = { Text("YYYY-MM-DD HH:mm") },
                        trailingIcon = {
                            IconButton(
                                onClick = onSetCreationDateNow,
                                modifier = Modifier
                                    .size(StudioGrid.TouchTarget)
                                    .testTag("pdf_metadata_date_now_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = "Set creation date to current time",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                        shape = StudioGrid.ShapeSm,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pdf_metadata_creation_date_input"),
                    )

                    MetadataTextField(
                        label = "Subject",
                        value = fields.subject,
                        placeholder = "Topic or summary",
                        onValueChange = onUpdateSubject,
                        testTagName = "pdf_metadata_subject_input",
                    )
                    MetadataTextField(
                        label = "Keywords",
                        value = fields.keywords,
                        placeholder = "Comma-separated tags",
                        onValueChange = onUpdateKeywords,
                        testTagName = "pdf_metadata_keywords_input",
                    )
                    MetadataTextField(
                        label = "Creator App",
                        value = fields.creator,
                        placeholder = "Authoring software",
                        onValueChange = onUpdateCreator,
                        testTagName = "pdf_metadata_creator_input",
                    )
                    MetadataTextField(
                        label = "PDF Producer",
                        value = fields.producer,
                        placeholder = "PDF generator",
                        onValueChange = onUpdateProducer,
                        testTagName = "pdf_metadata_producer_input",
                    )
                }
            }
        }
    }
}

@Composable
private fun MetadataTextField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    testTagName: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        shape = StudioGrid.ShapeSm,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTagName),
    )
}

@Composable
fun PdfMetadataResultCard(
    result: PdfMetadataWriteResult,
    isSaving: Boolean,
    saveSuccessMessage: String?,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_metadata_result_card"),
        shape = StudioGrid.ShapeLg,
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (result.scrubbedAll) "Metadata Scrubbed PDF Ready" else "Updated Metadata PDF Ready",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val modeTag = when {
                        result.scrubbedAll -> "All Info tags removed"
                        result.usedLosslessUpdate -> "Lossless PDF update"
                        else -> "Clean rebuilt PDF"
                    }
                    Text(
                        text = "$modeTag · ${result.pageCount} pages · ${FileExportHelper.formatFileSize(result.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!result.scrubbedAll) {
                Surface(
                    shape = StudioGrid.ShapeSm,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(StudioGrid.Space12),
                        verticalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                    ) {
                        VerifiedFieldRow("Title", result.appliedMetadata.title)
                        VerifiedFieldRow("Author", result.appliedMetadata.author)
                        VerifiedFieldRow("Creation Date", result.appliedMetadata.creationDateDisplay)
                        if (result.appliedMetadata.subject.isNotBlank()) {
                            VerifiedFieldRow("Subject", result.appliedMetadata.subject)
                        }
                    }
                }
            }

            if (saveSuccessMessage != null) {
                Surface(
                    shape = StudioGrid.ShapeSm,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    border = BorderStroke(StudioGrid.HairlineBorder, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_metadata_save_success_banner"),
                ) {
                    Text(
                        text = saveSuccessMessage,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(StudioGrid.Space12),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space8),
            ) {
                Button(
                    onClick = onSave,
                    enabled = !isSaving,
                    shape = StudioGrid.ShapeSm,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(StudioGrid.PrimaryButtonHeight)
                        .testTag("pdf_metadata_save_btn"),
                ) {
                    Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(StudioGrid.Space8))
                    Text(if (isSaving) "Saving…" else stringResource(R.string.pdf_merge_save_cta))
                }
                OutlinedButton(
                    onClick = onShare,
                    shape = StudioGrid.ShapeSm,
                    modifier = Modifier
                        .weight(0.9f)
                        .height(StudioGrid.PrimaryButtonHeight)
                        .testTag("pdf_metadata_share_btn"),
                ) {
                    Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(StudioGrid.Space8))
                    Text(stringResource(R.string.pdf_merge_share_cta))
                }
            }

            OutlinedButton(
                onClick = onPrint,
                shape = StudioGrid.ShapeSm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(StudioGrid.TouchTarget)
                    .testTag("pdf_metadata_print_btn"),
            ) {
                Icon(Icons.Rounded.Print, null, Modifier.size(18.dp))
                Spacer(Modifier.width(StudioGrid.Space8))
                Text(stringResource(R.string.pdf_merge_print_cta))
            }
        }
    }
}

@Composable
private fun VerifiedFieldRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
