package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.drawable.BitmapDrawable
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.graphics.createBitmap
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.ImageRequest
import coil.request.Options
import coil.size.pxOrElse
import com.example.engine.FileExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Custom Coil Fetcher that renders the first page of any local PDF [Uri] (content:// or file://)
 * into a cached bitmap thumbnail, while letting standard image URIs fall through to Coil's
 * built-in decoders.
 */
class PdfPageCoilFetcher(
    private val context: Context,
    private val uri: Uri,
    private val pageIndex: Int,
    private val options: Options,
) : Fetcher {

    override suspend fun fetch(): FetchResult = withContext(Dispatchers.IO) {
        val pfd = openPdfDescriptor(context, uri)
            ?: throw IllegalStateException("Unable to open PDF descriptor for thumbnail preview.")

        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                if (renderer.pageCount <= 0) {
                    throw IllegalStateException("PDF document contains no renderable pages.")
                }
                val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
                renderer.openPage(safeIndex).use { page ->
                    val maxEdge = max(
                        options.size.width.pxOrElse { 540 },
                        options.size.height.pxOrElse { 720 },
                    ).coerceIn(240, 1080)

                    val pageWidth = max(1, page.width)
                    val pageHeight = max(1, page.height)
                    val scale = maxEdge.toFloat() / max(pageWidth, pageHeight).toFloat()
                    val bmpWidth = (pageWidth * scale).roundToInt().coerceAtLeast(120)
                    val bmpHeight = (pageHeight * scale).roundToInt().coerceAtLeast(120)

                    val bitmap = createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(AndroidColor.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                    DrawableResult(
                        drawable = BitmapDrawable(context.resources, bitmap),
                        isSampled = true,
                        dataSource = DataSource.DISK,
                    )
                }
            }
        }
    }

    class Factory(private val context: Context) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (!isPdfDocumentUri(context, data)) return null
            return PdfPageCoilFetcher(context.applicationContext, data, 0, options)
        }
    }

    class RequestFactory(private val context: Context) : Fetcher.Factory<PdfPageRequest> {
        override fun create(data: PdfPageRequest, options: Options, imageLoader: ImageLoader): Fetcher {
            return PdfPageCoilFetcher(context.applicationContext, data.uri, data.pageIndex, options)
        }
    }
}

object DocumentCoilLoader {
    @Volatile
    private var cachedLoader: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        val existing = cachedLoader
        if (existing != null) return existing
        return synchronized(this) {
            cachedLoader ?: ImageLoader.Builder(context.applicationContext)
                .components {
                    add(PdfPageCoilFetcher.RequestFactory(context.applicationContext))
                    add(PdfPageCoilFetcher.Factory(context.applicationContext))
                }
                .crossfade(true)
                .build()
                .also { cachedLoader = it }
        }
    }
}

internal fun isPdfDocumentUri(context: Context, uri: Uri): Boolean {
    val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()?.lowercase()
    if (mime == "application/pdf") return true
    val segment = uri.lastPathSegment?.lowercase().orEmpty()
    if (segment.endsWith(".pdf")) return true
    val displayName = runCatching { FileExportHelper.getDisplayName(context, uri).lowercase() }.getOrNull().orEmpty()
    return displayName.endsWith(".pdf")
}

internal fun openPdfDescriptor(context: Context, uri: Uri): ParcelFileDescriptor? {
    return when (uri.scheme?.lowercase()) {
        "file" -> uri.path?.let { path ->
            val file = File(path)
            if (file.exists()) ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY) else null
        }
        else -> context.contentResolver.openFileDescriptor(uri, "r")
    }
}

internal suspend fun readPdfPageCount(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
    if (!isPdfDocumentUri(context, uri)) return@withContext 0
    runCatching {
        openPdfDescriptor(context, uri)?.use { descriptor ->
            PdfRenderer(descriptor).use { renderer -> renderer.pageCount }
        } ?: 0
    }.getOrDefault(0)
}

/**
 * Reusable PDF document picker powered by [ActivityResultContracts.GetContent] using `"application/pdf"`.
 * Requires zero storage permissions and invokes [onPdfSelected] whenever the user chooses a PDF.
 */
@Composable
fun rememberPdfDocumentPicker(
    onPdfSelected: (Uri) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri != null) {
            onPdfSelected(uri)
        }
    }
    val openDocFallback = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            onPdfSelected(uri)
        }
    }
    return remember(launcher, openDocFallback, context) {
        {
            com.example.core.SafePickerLaunchers.launch(
                launcher = launcher,
                input = "application/pdf",
                context = context,
                fallbackErrorMessage = "No document picker available to open PDF files.",
                onFallback = { openDocFallback.launch(arrayOf("application/pdf", "*/*")) },
            )
        }
    }
}

/**
 * Convenience PDF document picker button built on [ActivityResultContracts.GetContent].
 */
@Composable
fun PdfDocumentPickerButton(
    onPdfSelected: (Uri) -> Unit,
    label: String = "Select PDF File",
    modifier: Modifier = Modifier,
) {
    val launchPdfPicker = rememberPdfDocumentPicker(onPdfSelected = onPdfSelected)
    Button(
        onClick = launchPdfPicker,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("pdf_get_content_picker_btn"),
        shape = MaterialTheme.shapes.medium,
    ) {
        Icon(
            imageVector = Icons.Rounded.FolderOpen,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}

/**
 * Displays a Coil-loaded thumbnail preview of a local document (PDF first page or image) from its [Uri].
 * Delegates directly to [DocumentThumbnail] so loading, error, and retry states stay consistent.
 */
@Composable
fun DocumentThumbnailPreview(
    documentUri: Uri,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    showTypeBadge: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    DocumentThumbnail(
        pdfUri = documentUri,
        modifier = modifier,
        contentDescription = contentDescription,
        showTypeBadge = showTypeBadge,
        onClick = onClick,
    )
}

/**
 * Displays Coil-powered thumbnail previews of all uploaded documents before processing,
 * with filename, file size, optional remove button, and tap-to-inspect preview modal.
 */
@Composable
fun UploadedDocumentsPreviewStrip(
    uris: List<Uri>,
    onRemoveUri: ((Uri) -> Unit)? = null,
    onMoveLeft: ((Int) -> Unit)? = null,
    onMoveRight: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (uris.isEmpty()) return

    val context = LocalContext.current
    var inspectingUri by remember { mutableStateOf<Uri?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("uploaded_documents_preview_strip"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = if (uris.size == 1) "Document Preview" else "Document Previews (${uris.size}) · In Order",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            itemsIndexed(uris, key = { index, uri -> "${index}_${uri}" }) { index, uri ->
                val name = remember(uri) { FileExportHelper.getDisplayName(context, uri) }
                val sizeLabel = remember(uri) {
                    FileExportHelper.formatFileSize(FileExportHelper.getFileSizeBytes(context, uri))
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .width(if (uris.size == 1) 224.dp else 172.dp)
                        .testTag("uploaded_doc_card_$index"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box {
                            DocumentThumbnailPreview(
                                documentUri = uri,
                                contentDescription = "Preview of $name",
                                onClick = { inspectingUri = uri },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.78f),
                            )
                            if (uris.size > 1) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp),
                                ) {
                                    Text(
                                        text = "#${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            if (onRemoveUri != null) {
                                IconButton(
                                    onClick = { onRemoveUri(uri) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(48.dp)
                                        .testTag("remove_uploaded_doc_$index"),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove $name",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { inspectingUri = uri }
                                .testTag("full_preview_uploaded_doc_$index"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Full Preview",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = sizeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        if (uris.size > 1 && (onMoveLeft != null || onMoveRight != null)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { onMoveLeft?.invoke(index) },
                                    enabled = index > 0 && onMoveLeft != null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("move_uploaded_doc_left_$index"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Move $name earlier",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = "Page ${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                IconButton(
                                    onClick = { onMoveRight?.invoke(index) },
                                    enabled = index < uris.lastIndex && onMoveRight != null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("move_uploaded_doc_right_$index"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Move $name later",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val previewTarget = inspectingUri
    if (previewTarget != null) {
        val previewName = remember(previewTarget) { FileExportHelper.getDisplayName(context, previewTarget) }
        val previewSize = remember(previewTarget) {
            FileExportHelper.formatFileSize(FileExportHelper.getFileSizeBytes(context, previewTarget))
        }
        Dialog(onDismissRequest = { inspectingUri = null }) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = previewName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$previewSize · Full Document Preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { inspectingUri = null },
                            modifier = Modifier.testTag("close_doc_preview_dialog_btn"),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close preview")
                        }
                    }
                    DocumentThumbnailPreview(
                        documentUri = previewTarget,
                        contentDescription = "Full preview of $previewName",
                        showTypeBadge = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 320.dp, max = 520.dp),
                    )
                }
            }
        }
    }
}
