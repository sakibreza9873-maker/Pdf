package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.Base64
import android.view.WindowManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.store.CourseLesson
import com.example.data.store.StoreItem
import com.example.data.store.StoreItemType
import com.example.data.store.StorePromoEngine
import com.example.data.store.StoreUrlSanitizer
import com.example.ui.components.EbookReadAndListenDock
import com.example.ui.components.extractPageTextFromBitmap
import com.example.ui.theme.StudioGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private fun Context.findActivity(): Activity? {
    var cur = this
    while (cur is ContextWrapper) {
        if (cur is Activity) return cur
        cur = cur.baseContext
    }
    return null
}

/**
 * Renders both remote https:// thumbnails (via Coil) and uploaded base64 image data URIs.
 */
@Composable
fun StoreThumbnailImage(
    url: String,
    itemType: StoreItemType,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val trimmed = url.trim()
    val dataBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = trimmed) {
        if (trimmed.startsWith("data:image", ignoreCase = true) && trimmed.contains(",")) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    val b64 = trimmed.substringAfter(",")
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
            }
        } else {
            value = null
        }
    }

    val palette = SplashAuthColors.current
    Box(
        modifier = modifier.background(palette.surfaceContainerLow),
        contentAlignment = Alignment.Center,
    ) {
        when {
            dataBitmap != null -> {
                Image(
                    bitmap = dataBitmap!!,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            StoreUrlSanitizer.safeHttpUrl(trimmed) != null -> {
                AsyncImage(
                    model = trimmed,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                val icon = when (itemType) {
                    StoreItemType.SHOPPING -> Icons.Rounded.ShoppingBag
                    StoreItemType.EBOOK -> Icons.Rounded.AutoStories
                    StoreItemType.COURSE -> Icons.Rounded.PlayCircle
                }
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = palette.primary.copy(alpha = 0.72f),
                    modifier = Modifier.size(34.dp),
                )
            }
        }
    }
}

private enum class ReaderThemeMode(val label: String, val bg: Color, val fg: Color, val chrome: Color) {
    LIGHT("Light", Color(0xFFFAF9F6), Color(0xFF1A1C1E), Color(0xFFFFFFFF)),
    SEPIA("Sepia", Color(0xFFF4ECD8), Color(0xFF3E2F1C), Color(0xFFEBE0C7)),
    DARK("Dark", Color(0xFF121417), Color(0xFFE6E8EC), Color(0xFF1B1F24)),
}

/**
 * Dual-mode Protected In-App E-book Reader:
 * 1) In-App PDF Reader Mode (native Android PdfRenderer supporting 3–6 MB+ chunked Firestore PDFs,
 *    inline PDFs, and remote PDF URLs with full images/formatting, zoom, and saved page).
 * 2) Rich Text / Chapters Mode (Light/Sepia/Dark themes, font-size control, saved page progress).
 * Enforces WindowManager.LayoutParams.FLAG_SECURE when protection is enabled.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ProtectedEbookReaderScreen(
    item: StoreItem,
    initialPage: Int,
    onLoadChunkedPdf: (suspend (StoreItem, (Float) -> Unit) -> Result<File>)? = null,
    onLoadChunkedAudio: (suspend (StoreItem, (Float) -> Unit) -> Result<File>)? = null,
    onSaveProgress: (pageIndex: Int, progressFraction: Double) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    // Enforce screenshot & screen-recording protection strictly while this reader is active
    DisposableEffect(item.itemId, item.protectScreenshots) {
        val activity = context.findActivity()
        if (item.protectScreenshots) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    BackHandler(onBack = onBack)

    var themeMode by remember { mutableStateOf(ReaderThemeMode.SEPIA) }
    var fontSizeSp by remember { mutableFloatStateOf(17f) }
    var pdfZoom by remember { mutableFloatStateOf(1f) }
    val showListenOption = item.enableReadAloud || item.hasAttachedAudio
    var showReadListenDock by remember(item.itemId) { mutableStateOf(false) }

    val hasPdfSource = remember(item.itemId, item.ebookReaderType, item.pdfChunkCount, item.downloadUrl, item.readerUrl) {
        item.usesInAppPdfReader ||
            item.readerUrl.trim().lowercase().substringBefore("?").endsWith(".pdf")
    }
    val hasRichText = item.readerContent.isNotBlank()
    var readerMode by remember(item.itemId, hasPdfSource, hasRichText) {
        mutableStateOf(
            when {
                hasPdfSource && (item.usesInAppPdfReader || !hasRichText) -> "PDF"
                hasRichText -> "TEXT"
                hasPdfSource -> "PDF"
                else -> "TEXT"
            },
        )
    }

    // PDF file loading state (supports chunked Firestore 15–25MB+ PDFs, data: URI, or https:// PDF)
    var pdfFile by remember(item.itemId) { mutableStateOf<File?>(null) }
    var pdfLoading by remember(item.itemId) { mutableStateOf(false) }
    var pdfLoadProgress by remember(item.itemId) { mutableFloatStateOf(0f) }
    var pdfError by remember(item.itemId) { mutableStateOf<String?>(null) }
    var pdfPageCount by remember(item.itemId) { mutableIntStateOf(0) }
    var pdfPageBitmap by remember(item.itemId) { mutableStateOf<ImageBitmap?>(null) }
    var pdfPageRawBitmap by remember(item.itemId) { mutableStateOf<Bitmap?>(null) }
    val extractedPdfTextCache = remember(item.itemId) { mutableMapOf<Int, String>() }
    var activeExtractedPdfText by remember(item.itemId) { mutableStateOf("") }
    var isExtractingPdfText by remember(item.itemId) { mutableStateOf(false) }

    val textPages = remember(item.itemId, item.readerContent) {
        paginateEbookContent(item.readerContent, item.title)
    }
    val totalPages = if (readerMode == "PDF") pdfPageCount.coerceAtLeast(1) else textPages.size.coerceAtLeast(1)
    var currentPage by remember(item.itemId, readerMode) {
        mutableIntStateOf(initialPage.coerceAtLeast(0))
    }
    LaunchedEffect(totalPages) {
        if (currentPage >= totalPages) currentPage = (totalPages - 1).coerceAtLeast(0)
    }

    // Load PDF file into app cache when in PDF mode
    LaunchedEffect(item.itemId, readerMode) {
        if (readerMode != "PDF" || pdfFile != null) return@LaunchedEffect
        pdfLoading = true
        pdfError = null
        pdfLoadProgress = 0.08f
        val res = resolvePdfFileForReader(
            context = context,
            item = item,
            onLoadChunkedPdf = onLoadChunkedPdf,
            onProgress = { p -> pdfLoadProgress = p },
        )
        res.onSuccess { file ->
            pdfFile = file
            val count = withContext(Dispatchers.IO) {
                runCatching {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { it.pageCount }
                    }
                }.getOrDefault(0)
            }
            if (count <= 0) {
                pdfError = "PDF could not be opened. Ask Admin to re-upload a valid PDF."
            } else {
                pdfPageCount = count
                if (currentPage >= count) currentPage = count - 1
            }
        }.onFailure { err ->
            pdfError = err.message ?: "Could not load E-book PDF."
        }
        pdfLoading = false
    }

    // Render active PDF page crisply via native PdfRenderer
    LaunchedEffect(pdfFile, currentPage, pdfZoom, readerMode) {
        if (readerMode != "PDF") return@LaunchedEffect
        val file = pdfFile ?: return@LaunchedEffect
        if (pdfPageCount <= 0) return@LaunchedEffect
        val safeIdx = currentPage.coerceIn(0, pdfPageCount - 1)
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        renderer.openPage(safeIdx).use { page ->
                            val targetWidth = (1080f * pdfZoom.coerceIn(1f, 2.2f)).toInt().coerceIn(720, 2200)
                            val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1).toFloat()
                            val targetHeight = (page.height * scale).toInt().coerceIn(400, 3200)
                            val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        }
                    }
                }
            }.getOrNull()
        }
        pdfPageRawBitmap = rendered
        pdfPageBitmap = rendered?.asImageBitmap()
    }

    // Automatic on-device PDF page text extraction for Read & Listen whenever the dock is active
    LaunchedEffect(readerMode, currentPage, pdfPageRawBitmap, showReadListenDock) {
        if (readerMode != "PDF" || !showReadListenDock) return@LaunchedEffect
        val cached = extractedPdfTextCache[currentPage]
        if (cached != null) {
            activeExtractedPdfText = cached
            isExtractingPdfText = false
            return@LaunchedEffect
        }
        val rawBmp = pdfPageRawBitmap
        if (rawBmp == null) {
            activeExtractedPdfText = ""
            isExtractingPdfText = true
            return@LaunchedEffect
        }
        isExtractingPdfText = true
        val extracted = extractPageTextFromBitmap(rawBmp)
        val fallbackText = if (extracted.isBlank() && hasRichText) {
            textPages.getOrElse(currentPage) { "" }
        } else {
            extracted
        }
        extractedPdfTextCache[currentPage] = fallbackText
        activeExtractedPdfText = fallbackText
        isExtractingPdfText = false
    }

    val speakablePageText = if (readerMode == "PDF") {
        activeExtractedPdfText
    } else {
        textPages.getOrElse(currentPage) { "" }
    }

    LaunchedEffect(currentPage, totalPages, readerMode) {
        if (readerMode == "PDF" && pdfPageCount <= 0) return@LaunchedEffect
        val frac = if (totalPages <= 1) 1.0 else (currentPage + 1).toDouble() / totalPages.toDouble()
        onSaveProgress(currentPage, frac)
    }

    val safeReaderUrl = remember(item.readerUrl) { StoreUrlSanitizer.safeHttpUrl(item.readerUrl) }
    val useWebReader = readerMode == "TEXT" && item.readerContent.isBlank() && safeReaderUrl != null

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("store_protected_ebook_reader"),
        color = themeMode.bg,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar (no duplicate statusBarsPadding — parent Scaffold handles top inset)
            Surface(color = themeMode.chrome, shadowElevation = 2.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("reader_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Close Reader",
                                tint = themeMode.fg,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = themeMode.fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (readerMode == "PDF") Icons.Rounded.PictureAsPdf else Icons.Rounded.Shield,
                                    contentDescription = "Protected Reader",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = buildString {
                                        append(if (readerMode == "PDF") "In-App PDF Reader" else "Protected In-App Reader")
                                        if (item.protectScreenshots) append(" · Screenshots Blocked")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = themeMode.fg.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        // Read & Listen toggle pill (Automatic TTS Voice Selector + optional Audio Track)
                        if (showListenOption) {
                            Surface(
                                onClick = { showReadListenDock = !showReadListenDock },
                                shape = RoundedCornerShape(999.dp),
                                color = if (showReadListenDock) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                },
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .testTag("reader_toggle_listen_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Headphones,
                                        contentDescription = "Read & Listen",
                                        tint = if (showReadListenDock) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = "Listen",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (showReadListenDock) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        // Mode switcher when both PDF and Rich Text exist
                        if (hasPdfSource && hasRichText) {
                            Surface(
                                onClick = { readerMode = if (readerMode == "PDF") "TEXT" else "PDF" },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier.testTag("reader_toggle_mode_btn"),
                            ) {
                                Text(
                                    text = if (readerMode == "PDF") "Text" else "PDF",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    // Theme & Font / Zoom controls bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReaderThemeMode.entries.forEach { mode ->
                                val selected = mode == themeMode
                                Surface(
                                    onClick = { themeMode = mode },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else themeMode.bg,
                                    border = BorderStroke(1.dp, themeMode.fg.copy(alpha = 0.25f)),
                                    modifier = Modifier.testTag("reader_theme_${mode.name.lowercase()}"),
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else themeMode.fg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                        if (readerMode == "PDF") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { pdfZoom = (pdfZoom - 0.25f).coerceAtLeast(1f) },
                                    modifier = Modifier.testTag("reader_pdf_zoom_out"),
                                ) {
                                    Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom Out", tint = themeMode.fg)
                                }
                                Text(
                                    text = "${(pdfZoom * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = themeMode.fg,
                                )
                                IconButton(
                                    onClick = { pdfZoom = (pdfZoom + 0.25f).coerceAtMost(2.25f) },
                                    modifier = Modifier.testTag("reader_pdf_zoom_in"),
                                ) {
                                    Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom In", tint = themeMode.fg)
                                }
                            }
                        } else if (!useWebReader) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(13f) },
                                    modifier = Modifier.testTag("reader_font_decrease"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TextDecrease,
                                        contentDescription = "Decrease Font Size",
                                        tint = themeMode.fg,
                                    )
                                }
                                Text(
                                    text = "${fontSizeSp.toInt()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = themeMode.fg,
                                )
                                IconButton(
                                    onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(28f) },
                                    modifier = Modifier.testTag("reader_font_increase"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TextIncrease,
                                        contentDescription = "Increase Font Size",
                                        tint = themeMode.fg,
                                    )
                                }
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = {
                            if (totalPages <= 1) 1f else (currentPage + 1).toFloat() / totalPages.toFloat()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Reader body
            when {
                readerMode == "PDF" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            pdfLoading -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(24.dp),
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = "Loading E-book PDF (${(pdfLoadProgress * 100).toInt()}%)...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = themeMode.fg,
                                    )
                                    LinearProgressIndicator(
                                        progress = { pdfLoadProgress.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth(0.75f),
                                    )
                                }
                            }
                            pdfError != null -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(24.dp),
                                ) {
                                    Text(
                                        text = pdfError ?: "Unable to render PDF.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                    if (hasRichText) {
                                        Button(onClick = { readerMode = "TEXT" }) {
                                            Text("Switch to Rich Text View")
                                        }
                                    }
                                }
                            }
                            pdfPageBitmap != null -> {
                                val vScroll = rememberScrollState()
                                val hScroll = rememberScrollState()
                                LaunchedEffect(currentPage) { vScroll.scrollTo(0) }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(vScroll)
                                        .horizontalScroll(hScroll)
                                        .padding(12.dp),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    val bmp = pdfPageBitmap!!
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        shadowElevation = 4.dp,
                                        color = Color.White,
                                    ) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = "${item.title} page ${currentPage + 1}",
                                            contentScale = ContentScale.FillWidth,
                                            modifier = Modifier.width((350f * pdfZoom).dp),
                                        )
                                    }
                                }
                            }
                            else -> {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    // Automatic Read & Listen Dock (Voice Selector + optional Audio Track)
                    if (showReadListenDock && showListenOption) {
                        EbookReadAndListenDock(
                            item = item,
                            currentPage = currentPage,
                            totalPages = totalPages,
                            currentPageText = speakablePageText,
                            isExtractingPageText = isExtractingPdfText,
                            chromeColor = themeMode.chrome,
                            fgColor = themeMode.fg,
                            onLoadChunkedAudio = onLoadChunkedAudio,
                            onRequestNextPage = {
                                if (currentPage < totalPages - 1) {
                                    currentPage += 1
                                    true
                                } else {
                                    false
                                }
                            },
                            onCloseDock = { showReadListenDock = false },
                        )
                    }

                    // Bottom PDF page navigation bar
                    Surface(color = themeMode.chrome, shadowElevation = 4.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { if (currentPage > 0) currentPage -= 1 },
                                enabled = currentPage > 0,
                                modifier = Modifier.testTag("reader_prev_page"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Prev")
                            }
                            Text(
                                text = "Page ${currentPage + 1} of $totalPages",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = themeMode.fg,
                            )
                            Button(
                                onClick = { if (currentPage < totalPages - 1) currentPage += 1 },
                                enabled = currentPage < totalPages - 1,
                                modifier = Modifier.testTag("reader_next_page"),
                            ) {
                                Text("Next")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                useWebReader && safeReaderUrl != null -> {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                isLongClickable = false
                                setOnLongClickListener { true }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val next = request?.url?.toString().orEmpty()
                                        return StoreUrlSanitizer.safeHttpUrl(next) == null
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?,
                                    ): Boolean {
                                        view?.let {
                                            it.stopLoading()
                                            it.destroy()
                                        }
                                        return true
                                    }
                                }
                                loadUrl(safeReaderUrl)
                            }
                        },
                        onRelease = { webView ->
                            runCatching {
                                webView.stopLoading()
                                webView.loadUrl("about:blank")
                                webView.destroy()
                            }
                        },
                    )
                }
                else -> {
                    val scrollState = rememberScrollState()
                    LaunchedEffect(currentPage) { scrollState.scrollTo(0) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                    ) {
                        Text(
                            text = textPages.getOrElse(currentPage) { "" },
                            color = themeMode.fg,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.62f).sp,
                        )
                        Spacer(Modifier.height(24.dp))
                    }

                    // Automatic Read & Listen Dock in Rich Text Mode
                    if (showReadListenDock && showListenOption) {
                        EbookReadAndListenDock(
                            item = item,
                            currentPage = currentPage,
                            totalPages = textPages.size,
                            currentPageText = speakablePageText,
                            isExtractingPageText = false,
                            chromeColor = themeMode.chrome,
                            fgColor = themeMode.fg,
                            onLoadChunkedAudio = onLoadChunkedAudio,
                            onRequestNextPage = {
                                if (currentPage < textPages.lastIndex) {
                                    currentPage += 1
                                    true
                                } else {
                                    false
                                }
                            },
                            onCloseDock = { showReadListenDock = false },
                        )
                    }

                    // Bottom page navigation bar
                    Surface(color = themeMode.chrome, shadowElevation = 4.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { if (currentPage > 0) currentPage -= 1 },
                                enabled = currentPage > 0,
                                modifier = Modifier.testTag("reader_prev_page"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Prev")
                            }
                            Text(
                                text = "Page ${currentPage + 1} of ${textPages.size}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = themeMode.fg,
                            )
                            Button(
                                onClick = { if (currentPage < textPages.lastIndex) currentPage += 1 },
                                enabled = currentPage < textPages.lastIndex,
                                modifier = Modifier.testTag("reader_next_page"),
                            ) {
                                Text("Next")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun resolvePdfFileForReader(
    context: Context,
    item: StoreItem,
    onLoadChunkedPdf: (suspend (StoreItem, (Float) -> Unit) -> Result<File>)?,
    onProgress: (Float) -> Unit,
): Result<File> {
    // 1. Chunked 3-6MB+ Firestore PDF
    if (item.pdfChunkCount > 0 && onLoadChunkedPdf != null) {
        return onLoadChunkedPdf(item, onProgress)
    }
    // 2. Inline data:application/pdf URI
    val rawCandidate = item.downloadUrl.trim().ifBlank { item.readerUrl.trim() }
    if (rawCandidate.startsWith("data:", ignoreCase = true) && rawCandidate.contains(",")) {
        return withContext(Dispatchers.IO) {
            runCatching {
                onProgress(0.4f)
                val bytes = Base64.decode(rawCandidate.substringAfter(","), Base64.DEFAULT)
                val dir = File(context.cacheDir, "store_pdfs").apply { mkdirs() }
                val out = File(dir, "${item.itemId}_inline.pdf")
                FileOutputStream(out).use { it.write(bytes) }
                onProgress(1f)
                out
            }
        }
    }
    // 3. Direct https:// PDF URL downloaded into app cache
    val safeUrl = StoreUrlSanitizer.safeHttpUrl(rawCandidate)
        ?: return Result.failure(IllegalStateException("No PDF file attached to this E-book yet."))
    return withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "store_pdfs").apply { mkdirs() }
            val out = File(dir, "${item.itemId}_${safeUrl.hashCode()}.pdf")
            if (out.exists() && out.length() > 100L) {
                onProgress(1f)
                return@runCatching out
            }
            val conn = (java.net.URL(safeUrl).openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            try {
                val total = conn.contentLengthLong.coerceAtLeast(0L)
                conn.inputStream.use { input ->
                    FileOutputStream(out).use { output ->
                        val buf = ByteArray(16 * 1024)
                        var copied = 0L
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            copied += read
                            if (total > 0L) {
                                onProgress((copied.toFloat() / total.toFloat()).coerceIn(0.1f, 0.98f))
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
            onProgress(1f)
            out
        }
    }
}

private fun paginateEbookContent(raw: String, fallbackTitle: String): List<String> {
    val clean = raw.trim()
    if (clean.isEmpty()) {
        return listOf("$fallbackTitle\n\nContent is ready in your library. Ask the creator if chapters are being updated.")
    }
    // Support explicit page breaks (`---PAGE---`) or clean paragraph-based ~1800-char pages
    if (clean.contains("---PAGE---")) {
        return clean.split("---PAGE---").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf(clean) }
    }
    val paragraphs = clean.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
    val result = mutableListOf<String>()
    val buf = StringBuilder()
    for (p in paragraphs) {
        if (buf.length + p.length > 1800 && buf.isNotEmpty()) {
            result += buf.toString().trim()
            buf.clear()
        }
        if (buf.isNotEmpty()) buf.append("\n\n")
        buf.append(p)
    }
    if (buf.isNotEmpty()) result += buf.toString().trim()
    return result.ifEmpty { listOf(clean) }
}

/**
 * Full-Screen In-App Course Classroom & Video Player supporting direct video streams
 * (MP4/M3U8/WebM via VideoView + MediaController) and YouTube/Vimeo/Drive embeds (sandboxed WebView),
 * with Prev/Next lesson controls, live course progress saving, and tabbed Curriculum/Overview panels.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppCoursePlayerScreen(
    item: StoreItem,
    isUnlocked: Boolean,
    demoOnly: Boolean,
    initialLessonIndex: Int = -1,
    onSaveProgress: (lessonIndex: Int, progressFraction: Double) -> Unit = { _, _ -> },
    onBuyClick: () -> Unit,
    onAddToCartClick: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val allLessons = remember(item) {
        val list = mutableListOf<CourseLesson>()
        if (item.hasFreeDemo && item.demoVideoUrl.isNotBlank()) {
            list += CourseLesson(
                title = "Free Demo Preview",
                videoUrl = item.demoVideoUrl,
                durationLabel = "Demo",
                isDemo = true,
            )
        }
        if (item.lessons.isNotEmpty()) {
            list += item.lessons
        } else if (item.videoUrl.isNotBlank()) {
            list += CourseLesson(
                title = "Full Course Video",
                videoUrl = item.videoUrl,
                durationLabel = item.durationLabel.ifBlank { "Full" },
                isDemo = item.effectiveFree,
            )
        }
        list
    }

    var selectedIndex by remember(item.itemId, demoOnly, isUnlocked, initialLessonIndex) {
        val requestedValid = initialLessonIndex in allLessons.indices &&
            (isUnlocked || item.effectiveFree || allLessons[initialLessonIndex].isDemo)
        val startIdx = when {
            requestedValid -> initialLessonIndex
            !isUnlocked || demoOnly -> allLessons.indexOfFirst { it.isDemo }.takeIf { it >= 0 } ?: 0
            else -> allLessons.indexOfFirst { !it.isDemo }.takeIf { it >= 0 } ?: 0
        }
        mutableIntStateOf(startIdx)
    }

    var playerPanelTab by remember(item.itemId) { mutableIntStateOf(0) } // 0 = Playlist, 1 = Course Info
    var isVideoBuffering by remember(item.itemId, selectedIndex) { mutableStateOf(false) }

    val activeLesson = allLessons.getOrNull(selectedIndex)
    val canPlayActive = activeLesson != null && (isUnlocked || item.effectiveFree || activeLesson.isDemo)
    val activeUrl = activeLesson?.videoUrl.orEmpty()

    LaunchedEffect(selectedIndex, allLessons.size, isUnlocked) {
        if ((isUnlocked || item.effectiveFree) && allLessons.isNotEmpty() && selectedIndex in allLessons.indices) {
            val frac = (selectedIndex + 1).toDouble() / allLessons.size.toDouble()
            onSaveProgress(selectedIndex, frac.coerceIn(0.0, 1.0))
        }
    }

    val prevPlayableIndex = remember(selectedIndex, allLessons, isUnlocked, item.effectiveFree) {
        ((selectedIndex - 1) downTo 0).firstOrNull { idx ->
            isUnlocked || item.effectiveFree || allLessons[idx].isDemo
        }
    }
    val nextPlayableIndex = remember(selectedIndex, allLessons, isUnlocked, item.effectiveFree) {
        ((selectedIndex + 1) until allLessons.size).firstOrNull { idx ->
            isUnlocked || item.effectiveFree || allLessons[idx].isDemo
        }
    }

    val isDark = StudioGlass.isDarkThemeSurface()
    val palette = SplashAuthColors.current

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("store_course_player_screen"),
        color = palette.surface,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Contextual Player Header matching fasynq_store_course_player.html
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag("course_player_back_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier.size(38.dp),
                        shape = CircleShape,
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Store",
                                tint = palette.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = AccountType.TitleMd,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(
                                when {
                                    isUnlocked -> "Enrolled • Full Access"
                                    item.effectiveFree -> "Free Course"
                                    else -> "Free Demo Preview"
                                },
                            )
                            if (allLessons.isNotEmpty()) {
                                append(" • Lesson ${selectedIndex + 1}/${allLessons.size}")
                            }
                        },
                        style = AccountType.BodySm,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Scrollable Player, Tabs & Lesson List matching fasynq_store_course_player.html
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Elevated In-App Video Player Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        shadowElevation = 1.dp,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(Color(0xFF101413)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!canPlayActive || activeUrl.isBlank()) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(20.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Locked Lesson",
                                            tint = Color.White,
                                            modifier = Modifier.size(34.dp),
                                        )
                                        Text(
                                            text = if (activeUrl.isBlank()) {
                                                "Video link not attached yet for this lesson."
                                            } else {
                                                "Unlock the full course to watch this lesson."
                                            },
                                            color = Color.White,
                                            style = AccountType.BodyMd,
                                        )
                                        if (!canPlayActive && !item.effectiveFree && !isUnlocked) {
                                            Button(
                                                onClick = onBuyClick,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = palette.primary,
                                                    contentColor = palette.onPrimary,
                                                ),
                                            ) {
                                                Text(
                                                    text = "Unlock Full Course • ${StorePromoEngine.formatInr(item.priceInr)}",
                                                    style = AccountType.LabelMd,
                                                )
                                            }
                                        }
                                    }
                                } else if (StoreUrlSanitizer.isDirectVideoStream(activeUrl)) {
                                    AndroidView(
                                        modifier = Modifier.fillMaxSize(),
                                        factory = { ctx ->
                                            VideoView(ctx).apply {
                                                val controller = MediaController(ctx)
                                                controller.setAnchorView(this)
                                                setMediaController(controller)
                                            }
                                        },
                                        update = { view ->
                                            if (view.tag != activeUrl) {
                                                view.tag = activeUrl
                                                isVideoBuffering = true
                                                view.setVideoURI(Uri.parse(activeUrl))
                                                view.setOnPreparedListener { mp ->
                                                    isVideoBuffering = false
                                                    mp.isLooping = false
                                                    view.start()
                                                }
                                                view.setOnErrorListener { _, _, _ ->
                                                    isVideoBuffering = false
                                                    false
                                                }
                                            }
                                        },
                                    )
                                    if (isVideoBuffering) {
                                        CircularProgressIndicator(color = Color.White)
                                    }
                                } else {
                                    val embedUrl = StoreUrlSanitizer.toEmbeddableVideoUrl(activeUrl)
                                    if (embedUrl != null) {
                                        AndroidView(
                                            modifier = Modifier.fillMaxSize(),
                                            factory = { ctx ->
                                                WebView(ctx).apply {
                                                    settings.javaScriptEnabled = true
                                                    settings.domStorageEnabled = true
                                                    settings.mediaPlaybackRequiresUserGesture = false
                                                    settings.allowFileAccess = false
                                                    settings.allowContentAccess = false
                                                    webChromeClient = WebChromeClient()
                                                    webViewClient = object : WebViewClient() {
                                                        override fun shouldOverrideUrlLoading(
                                                            view: WebView?,
                                                            request: WebResourceRequest?,
                                                        ): Boolean {
                                                            val next = request?.url?.toString().orEmpty()
                                                            return StoreUrlSanitizer.safeHttpUrl(next) == null
                                                        }

                                                        override fun onRenderProcessGone(
                                                            view: WebView?,
                                                            detail: RenderProcessGoneDetail?,
                                                        ): Boolean {
                                                            view?.let {
                                                                it.stopLoading()
                                                                it.destroy()
                                                            }
                                                            return true
                                                        }
                                                    }
                                                }
                                            },
                                            update = { webView ->
                                                if (webView.tag != embedUrl) {
                                                    webView.tag = embedUrl
                                                    webView.loadUrl(embedUrl)
                                                }
                                            },
                                            onRelease = { webView ->
                                                runCatching {
                                                    webView.stopLoading()
                                                    webView.loadUrl("about:blank")
                                                    webView.destroy()
                                                }
                                            },
                                        )
                                    } else {
                                        Text(
                                            text = "Unsupported video URL format.",
                                            color = Color.White,
                                            style = AccountType.BodyMd,
                                        )
                                    }
                                }
                            }

                            if (allLessons.isNotEmpty()) {
                                LinearProgressIndicator(
                                    progress = { ((selectedIndex + 1).toFloat() / allLessons.size.toFloat()).coerceIn(0f, 1f) },
                                    color = palette.primary,
                                    trackColor = palette.progressTrack,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp),
                                )
                                HorizontalDivider(color = palette.outlineVariant)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        onClick = { prevPlayableIndex?.let { selectedIndex = it } },
                                        enabled = prevPlayableIndex != null,
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.surfaceContainerLow,
                                        border = BorderStroke(1.dp, palette.outlineVariant),
                                        modifier = Modifier.testTag("course_prev_lesson_btn"),
                                    ) {
                                        Text(
                                            text = "Prev",
                                            style = AccountType.LabelMd,
                                            color = if (prevPlayableIndex != null) palette.onSurface else palette.onSurfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        val idxLabel = String.format(java.util.Locale.US, "%02d", selectedIndex + 1)
                                        Text(
                                            text = "$idxLabel • ${activeLesson?.title ?: item.title}",
                                            style = AccountType.LabelMd,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val dur = activeLesson?.durationLabel.orEmpty()
                                        Text(
                                            text = buildString {
                                                append("Playing ${selectedIndex + 1} of ${allLessons.size}")
                                                if (dur.isNotBlank()) append(" • $dur")
                                            },
                                            style = AccountType.BodySm,
                                            color = palette.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    Surface(
                                        onClick = { nextPlayableIndex?.let { selectedIndex = it } },
                                        enabled = nextPlayableIndex != null,
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (nextPlayableIndex != null) palette.primary else palette.surfaceContainerLow,
                                        modifier = Modifier.testTag("course_next_lesson_btn"),
                                    ) {
                                        Text(
                                            text = "Next",
                                            style = AccountType.LabelMd,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (nextPlayableIndex != null) palette.onPrimary else palette.onSurfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Inline Enroll Banner when course is paid & locked (never covered by bottom nav)
                if (!isUnlocked && !item.effectiveFree) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            shadowElevation = 1.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = StorePromoEngine.formatInr(item.priceInr),
                                        style = AccountType.HeadlineMd,
                                        color = palette.primary,
                                    )
                                    Text(
                                        text = "Unlock all ${allLessons.size} lesson(s)",
                                        style = AccountType.BodySm,
                                        color = palette.onSurfaceVariant,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onAddToCartClick,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, palette.outlineVariant),
                                    modifier = Modifier.testTag("course_player_add_cart"),
                                ) {
                                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Cart", style = AccountType.LabelMd, color = palette.onSurface)
                                }
                                Button(
                                    onClick = onBuyClick,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primary,
                                        contentColor = palette.onPrimary,
                                    ),
                                    modifier = Modifier.testTag("course_player_buy_now"),
                                ) {
                                    Text("Unlock Now", style = AccountType.LabelMd)
                                }
                            }
                        }
                    }
                }

                // Lessons & Course Info Tabs matching fasynq_store_course_player.html
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceContainerLow,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf("Lessons (${allLessons.size})", "Course Info").forEachIndexed { idx, label ->
                                val active = playerPanelTab == idx
                                Surface(
                                    onClick = { playerPanelTab = idx },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (active) palette.primary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("course_player_tab_$idx"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            style = AccountType.LabelMd,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (active) palette.onPrimary else palette.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Classroom Tab Content
                if (playerPanelTab == 0) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                allLessons.forEachIndexed { idx, lesson ->
                                    val unlockedLesson = isUnlocked || item.effectiveFree || lesson.isDemo
                                    val selected = idx == selectedIndex
                                    if (idx > 0) {
                                        HorizontalDivider(color = palette.outlineVariant)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (selected) palette.secondaryContainer else Color.Transparent)
                                            .clickable {
                                                if (unlockedLesson) {
                                                    selectedIndex = idx
                                                }
                                            }
                                            .padding(16.dp)
                                            .testTag("course_lesson_$idx"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(32.dp),
                                            shape = CircleShape,
                                            color = if (selected) palette.primary else palette.surfaceContainerLow,
                                            border = if (selected) null else BorderStroke(1.dp, palette.outlineVariant),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = String.format(java.util.Locale.US, "%02d", idx + 1),
                                                    style = AccountType.LabelSm,
                                                    color = if (selected) palette.onPrimary else palette.onSurface,
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = lesson.title,
                                                style = AccountType.LabelLg,
                                                color = if (selected) palette.onSecondaryContainer else palette.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val subtitle = buildString {
                                                if (selected) append("NOW PLAYING")
                                                else if (lesson.isDemo) append("FREE DEMO")
                                                else if (!unlockedLesson) append("LOCKED")
                                                if (lesson.durationLabel.isNotBlank()) {
                                                    if (isNotEmpty()) append(" • ")
                                                    append(lesson.durationLabel)
                                                }
                                            }
                                            if (subtitle.isNotBlank()) {
                                                Text(
                                                    text = subtitle,
                                                    style = AccountType.BodySm,
                                                    color = if (selected) palette.onSecondaryContainer else palette.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = if (unlockedLesson) Icons.Rounded.PlayCircle else Icons.Rounded.Lock,
                                            contentDescription = if (unlockedLesson) "Play Lesson" else "Locked Lesson",
                                            tint = if (selected || unlockedLesson) palette.primary else palette.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.outlineVariant),
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = item.title,
                                    style = AccountType.TitleLg,
                                    color = palette.onSurface,
                                )
                                if (item.instructorName.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = null,
                                            tint = palette.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Instructor: ${item.instructorName}",
                                            style = AccountType.LabelMd,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onSurface,
                                        )
                                    }
                                }
                                if (item.highlights.isNotEmpty()) {
                                    HorizontalDivider(color = palette.outlineVariant)
                                    Text("What You'll Learn", style = AccountType.TitleMd, color = palette.onSurface)
                                    item.highlights.forEach { hl ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = palette.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(hl, style = AccountType.BodyMd, color = palette.onSurfaceVariant)
                                        }
                                    }
                                }
                                if (item.description.isNotBlank()) {
                                    HorizontalDivider(color = palette.outlineVariant)
                                    Text("Course Description", style = AccountType.TitleMd, color = palette.onSurface)
                                    Text(
                                        text = item.description,
                                        style = AccountType.BodyMd,
                                        color = palette.onSurfaceVariant,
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

/**
 * Exports a cached chunked PDF file into the user's Downloads/Fasynq folder.
 */
fun exportCachedPdfToDownloads(
    context: Context,
    cachedFile: File,
    title: String,
    onFeedback: (String, Boolean) -> Unit,
) {
    runCatching {
        val safeName = title.replace(Regex("[^A-Za-z0-9._-]"), "_").take(42).ifBlank { "Fasynq_Ebook" }
        val fileName = "${safeName}_${System.currentTimeMillis() % 10000}.pdf"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Fasynq")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create download entry")
            context.contentResolver.openOutputStream(uri)?.use { out ->
                cachedFile.inputStream().use { it.copyTo(out) }
            }
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "Fasynq",
            ).apply { mkdirs() }
            cachedFile.copyTo(File(dir, fileName), overwrite = true)
        }
        onFeedback("Saved $fileName to Downloads/Fasynq!", false)
    }.onFailure { err ->
        onFeedback("Download failed: ${err.message ?: "Try again"}", true)
    }
}

/**
 * Downloads a permanently unlocked Downloadable E-book (supports https:// direct URLs & uploaded data: files).
 */
fun downloadUnlockedEbook(
    context: Context,
    item: StoreItem,
    onFeedback: (String, Boolean) -> Unit,
) {
    val raw = item.downloadUrl.trim()
    if (raw.isEmpty()) {
        onFeedback("Download link is not configured for this E-book yet.", true)
        return
    }
    val safeName = item.title.replace(Regex("[^A-Za-z0-9._-]"), "_").take(42).ifBlank { "Fasynq_Ebook" }

    // Case 1: Uploaded data: URI (PDF / EPUB / TXT)
    if (raw.startsWith("data:", ignoreCase = true) && raw.contains(",")) {
        runCatching {
            val header = raw.substringBefore(",")
            val mime = header.substringAfter("data:").substringBefore(";").ifBlank { "application/pdf" }
            val ext = when {
                mime.contains("pdf") -> "pdf"
                mime.contains("epub") -> "epub"
                mime.contains("text") -> "txt"
                else -> "bin"
            }
            val bytes = Base64.decode(raw.substringAfter(","), Base64.DEFAULT)
            val fileName = "${safeName}_${System.currentTimeMillis() % 10000}.$ext"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Fasynq")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create download entry")
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "Fasynq",
                ).apply { mkdirs() }
                FileOutputStream(File(dir, fileName)).use { it.write(bytes) }
            }
            onFeedback("Saved $fileName to Downloads/Fasynq!", false)
        }.onFailure { err ->
            onFeedback("Download failed: ${err.message ?: "Try again"}", true)
        }
        return
    }

    // Case 2: Standard https:// or http:// download URL
    val safeUrl = StoreUrlSanitizer.safeHttpUrl(raw)
    if (safeUrl == null) {
        onFeedback("Invalid download link format.", true)
        return
    }
    runCatching {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (dm != null) {
            val ext = safeUrl.substringBefore("?").substringAfterLast('.', "").lowercase()
                .takeIf { it in setOf("pdf", "epub", "zip", "txt", "docx") } ?: "pdf"
            val req = DownloadManager.Request(Uri.parse(safeUrl))
                .setTitle(item.title)
                .setDescription("Downloading from Fasynq Store")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Fasynq/$safeName.$ext")
            dm.enqueue(req)
            onFeedback("Downloading '${item.title}' to Downloads/Fasynq...", false)
        } else {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
            onFeedback("Opened download link in browser.", false)
        }
    }.onFailure {
        // Fallback to browser open if DownloadManager rejects a redirect URL
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
            onFeedback("Opened download link in browser.", false)
        }.onFailure { err ->
            onFeedback("Could not start download: ${err.message}", true)
        }
    }
}

fun openSafeExternalLink(
    context: Context,
    rawUrl: String,
    onError: (String) -> Unit,
): Boolean {
    val safe = StoreUrlSanitizer.safeHttpUrl(rawUrl)
    if (safe == null) {
        onError("Invalid or unsafe link URL.")
        return false
    }
    return runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe)))
        true
    }.getOrElse { err ->
        onError("Could not open link: ${err.message ?: "No browser found"}")
        false
    }
}
