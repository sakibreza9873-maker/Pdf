package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.SafePickerLaunchers
import com.example.engine.FileExportHelper
import com.example.ui.components.VoiceToTextMicButton
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import com.example.viewmodel.AiDocUiState
import com.example.viewmodel.AiDocumentAssistantViewModel
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun AiDocumentAssistantScreen(
    initialDocumentText: String = "",
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AiDocumentAssistantViewModel = viewModel(),
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark = StudioGlass.isDarkThemeSurface()
    val cardBg = if (isDark) Color(0xFF181A1F) else Color(0xFFFFFFFF)
    val borderCol = if (isDark) Color(0xFF2E333E) else Color(0xFFE5E0D8)

    var documentText by remember { mutableStateOf(initialDocumentText) }
    var questionText by remember { mutableStateOf("") }
    var selectedLang by remember { mutableStateOf("Hindi") }
    var isExtracting by remember { mutableStateOf(false) }

    LaunchedEffect(initialDocumentText) {
        if (initialDocumentText.isNotBlank() && documentText.isBlank()) {
            documentText = initialDocumentText
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isExtracting = true
        scope.launch {
            val extracted = extractTextFromPdfViaOcr(context, uri)
            isExtracting = false
            if (extracted.isNotBlank()) {
                documentText = extracted
                Toast.makeText(context, "Extracted ${extracted.length} characters from PDF", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "No readable text detected in PDF", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isExtracting = true
        scope.launch {
            val extracted = extractTextFromImageViaOcr(context, uri)
            isExtracting = false
            if (extracted.isNotBlank()) {
                documentText = extracted
                Toast.makeText(context, "Extracted ${extracted.length} characters from image", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "No readable text detected in image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val imageFallbackPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isExtracting = true
        scope.launch {
            val extracted = extractTextFromImageViaOcr(context, uri)
            isExtracting = false
            if (extracted.isNotBlank()) {
                documentText = extracted
                Toast.makeText(context, "Extracted ${extracted.length} characters from image", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "No readable text detected in image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val languages = listOf("Hindi", "English", "Marathi", "Tamil", "Telugu", "Bengali", "Gujarati", "Spanish")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("ai_doc_assistant_screen"),
    ) {
        Surface(color = cardBg, border = BorderStroke(1.dp, borderCol)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ai_assistant_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Document Assistant", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Text("Summarize, Translate (Hindi/Regional) & Q&A", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(StudioGrid.ScreenHorizontal, StudioGrid.Space12),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "ai_source_card") {
                Surface(shape = RoundedCornerShape(16.dp), color = cardBg, border = BorderStroke(1.dp, borderCol)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("1. Load PDF, Photo (OCR), or Paste Text", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    SafePickerLaunchers.launch(
                                        launcher = pdfPicker,
                                        input = arrayOf("application/pdf"),
                                        context = context,
                                    )
                                },
                                enabled = !isExtracting,
                                modifier = Modifier.weight(1f).testTag("ai_pick_pdf_btn"),
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Load PDF")
                            }
                            OutlinedButton(
                                onClick = {
                                    SafePickerLaunchers.launch(
                                        launcher = imagePicker,
                                        input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        context = context,
                                        onFallback = { imageFallbackPicker.launch(arrayOf("image/*")) },
                                    )
                                },
                                enabled = !isExtracting,
                                modifier = Modifier.weight(1f).testTag("ai_pick_image_btn"),
                            ) {
                                Icon(Icons.Rounded.ImageSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan Image")
                            }
                        }
                        if (isExtracting) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Running on-device OCR extraction...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        OutlinedTextField(
                            value = documentText,
                            onValueChange = { documentText = it },
                            label = { Text("Document Content") },
                            placeholder = { Text("Paste text or load any PDF / photo above...") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth().testTag("ai_doc_text_input"),
                        )
                    }
                }
            }

            item(key = "ai_actions_card") {
                Surface(shape = RoundedCornerShape(16.dp), color = cardBg, border = BorderStroke(1.dp, borderCol)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("2. Quick Summarize & Translate", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.summarizeDocument(documentText) },
                                enabled = documentText.isNotBlank() && uiState !is AiDocUiState.Loading,
                                modifier = Modifier.weight(1f).testTag("ai_summarize_btn"),
                            ) {
                                Icon(Icons.Rounded.Summarize, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Bullet Summary")
                            }
                            Button(
                                onClick = { viewModel.translateDocument(documentText, selectedLang) },
                                enabled = documentText.isNotBlank() && uiState !is AiDocUiState.Loading,
                                modifier = Modifier.weight(1f).testTag("ai_translate_btn"),
                            ) {
                                Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("To $selectedLang")
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            languages.forEach { lang ->
                                FilterChip(
                                    selected = selectedLang == lang,
                                    onClick = { selectedLang = lang },
                                    label = { Text(lang) },
                                )
                            }
                        }

                        Text("3. Ask a Question (Document Q&A)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedTextField(
                                value = questionText,
                                onValueChange = { questionText = it },
                                placeholder = { Text("Ask anything about this document...") },
                                singleLine = true,
                                trailingIcon = {
                                    VoiceToTextMicButton(
                                        onResult = { spoken -> questionText = spoken },
                                        prompt = "Ask a question about this document...",
                                        testTag = "ai_qa_mic_btn",
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("ai_qa_input"),
                            )
                            Button(
                                onClick = { viewModel.askQuestion(documentText, questionText) },
                                enabled = documentText.isNotBlank() && questionText.isNotBlank() && uiState !is AiDocUiState.Loading,
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.testTag("ai_qa_send_btn"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ask AI", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (uiState !is AiDocUiState.Idle) {
                item(key = "ai_response_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (uiState is AiDocUiState.Error) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (uiState is AiDocUiState.Error) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            },
                        ),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("AI Result", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            when (val s = uiState) {
                                AiDocUiState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        Text("Analyzing document...", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                is AiDocUiState.Streaming -> {
                                    Text(s.text, style = MaterialTheme.typography.bodyMedium)
                                }
                                is AiDocUiState.Success -> {
                                    Text(s.text, style = MaterialTheme.typography.bodyMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("Fasynq AI Result", s.text))
                                                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f).testTag("ai_copy_result_btn"),
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Copy")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, s.text)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share AI Result"))
                                            },
                                            modifier = Modifier.weight(1f).testTag("ai_share_result_btn"),
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share")
                                        }
                                    }
                                }
                                is AiDocUiState.Error -> {
                                    Text(
                                        text = s.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                                AiDocUiState.Idle -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun extractTextFromImageViaOcr(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    runCatching {
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return@runCatching ""
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(InputImage.fromBitmap(bmp, 0)).await().text.trim()
    }.getOrDefault("")
}

private suspend fun extractTextFromPdfViaOcr(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    runCatching {
        val tempPdf = File(FileExportHelper.getTempDir(context), "ai_ocr_in_${System.currentTimeMillis()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempPdf).use { output -> input.copyTo(output) }
        } ?: return@runCatching ""
        val pfd = ParcelFileDescriptor.open(tempPdf, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val sb = StringBuilder()
        val maxPages = renderer.pageCount.coerceAtMost(8)
        for (i in 0 until maxPages) {
            val page = renderer.openPage(i)
            val bmp = Bitmap.createBitmap((page.width * 1.4f).toInt().coerceAtLeast(1), (page.height * 1.4f).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            bmp.eraseColor(AndroidColor.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
            page.close()
            val pageText = recognizer.process(InputImage.fromBitmap(bmp, 0)).await().text.trim()
            if (pageText.isNotBlank()) {
                sb.append("--- Page ").append(i + 1).append(" ---\n").append(pageText).append("\n\n")
            }
        }
        renderer.close()
        pfd.close()
        sb.toString().trim()
    }.getOrDefault("")
}
