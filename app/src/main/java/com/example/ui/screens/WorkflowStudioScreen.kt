package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.SafePickerLaunchers
import com.example.data.model.CustomWorkflow
import com.example.data.model.WorkflowStepKind
import com.example.engine.FileExportHelper
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

@Composable
fun WorkflowStudioScreen(
    workflows: List<CustomWorkflow>,
    onSaveWorkflow: (CustomWorkflow) -> Unit,
    onTogglePinWorkflow: (String) -> Unit,
    onDeleteWorkflow: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = StudioGlass.isDarkThemeSurface()
    val cardBg = if (isDark) Color(0xFF181A1F) else Color(0xFFFFFFFF)
    val borderCol = if (isDark) Color(0xFF2E333E) else Color(0xFFE5E0D8)

    var showCreateDialog by remember { mutableStateOf(false) }
    var activeRunWorkflow by remember { mutableStateOf<CustomWorkflow?>(null) }
    var isRunning by remember { mutableStateOf(false) }
    var runProgress by remember { mutableFloatStateOf(0f) }
    var runStatus by remember { mutableStateOf("") }
    var watermarkLabel by remember { mutableStateOf("Fasynq Verified") }
    var outputFile by remember { mutableStateOf<File?>(null) }
    var outputMime by remember { mutableStateOf("image/jpeg") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12),
    ) { uris ->
        val wf = activeRunWorkflow ?: return@rememberLauncherForActivityResult
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        isRunning = true
        outputFile = null
        scope.launch {
            val result = runWorkflowPipelineOnImages(
                context = context,
                uris = uris,
                workflow = wf,
                watermarkText = watermarkLabel,
                onStepUpdate = { progress, msg ->
                    runProgress = progress
                    runStatus = msg
                },
            )
            isRunning = false
            result.onSuccess { (file, mime) ->
                outputFile = file
                outputMime = mime
                runProgress = 1f
                runStatus = "Completed ${wf.name} (${FileExportHelper.formatFileSize(file.length())})"
            }.onFailure { err ->
                runStatus = "Workflow failed: ${err.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    val imageFallbackPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        val wf = activeRunWorkflow ?: return@rememberLauncherForActivityResult
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        isRunning = true
        outputFile = null
        scope.launch {
            val result = runWorkflowPipelineOnImages(
                context = context,
                uris = uris.take(12),
                workflow = wf,
                watermarkText = watermarkLabel,
                onStepUpdate = { progress, msg ->
                    runProgress = progress
                    runStatus = msg
                },
            )
            isRunning = false
            result.onSuccess { (file, mime) ->
                outputFile = file
                outputMime = mime
                runProgress = 1f
                runStatus = "Completed ${wf.name} (${FileExportHelper.formatFileSize(file.length())})"
            }.onFailure { err ->
                runStatus = "Workflow failed: ${err.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val wf = activeRunWorkflow ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        isRunning = true
        outputFile = null
        scope.launch {
            val result = runWorkflowPipelineOnPdf(
                context = context,
                uri = uri,
                workflow = wf,
                watermarkText = watermarkLabel,
                onStepUpdate = { progress, msg ->
                    runProgress = progress
                    runStatus = msg
                },
            )
            isRunning = false
            result.onSuccess { (file, mime) ->
                outputFile = file
                outputMime = mime
                runProgress = 1f
                runStatus = "Completed ${wf.name} (${FileExportHelper.formatFileSize(file.length())})"
            }.onFailure { err ->
                runStatus = "Workflow failed: ${err.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("workflow_studio_screen"),
    ) {
        // Editorial Top Bar
        Surface(
            color = cardBg,
            border = BorderStroke(1.dp, borderCol),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("workflow_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Workflow Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "1-Tap Reusable Multi-Step Tool Chains",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("create_workflow_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Chain")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(StudioGrid.ScreenHorizontal, StudioGrid.Space12),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "wf_watermark_cfg") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Optional Watermark Text (for chains using Watermark)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        OutlinedTextField(
                            value = watermarkLabel,
                            onValueChange = { watermarkLabel = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("workflow_watermark_input"),
                            placeholder = { Text("e.g. Confidential · Minesaf.in") },
                        )
                    }
                }
            }

            if (isRunning || outputFile != null || runStatus.isNotBlank()) {
                item(key = "wf_execution_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (isRunning) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else if (outputFile != null) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    text = runStatus.ifBlank { "Executing pipeline..." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            if (isRunning) {
                                LinearProgressIndicator(
                                    progress = { runProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            outputFile?.let { file ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val saved = FileExportHelper.saveFileToDevice(context, file, outputMime, file.name)
                                            Toast.makeText(
                                                context,
                                                saved.getOrElse { it.localizedMessage ?: "Save failed" },
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                        modifier = Modifier.weight(1f).testTag("workflow_save_output_btn"),
                                    ) {
                                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save Output")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            FileExportHelper.shareFile(context, file, outputMime, "Share Workflow Result")
                                        },
                                        modifier = Modifier.weight(1f).testTag("workflow_share_output_btn"),
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Share")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(workflows, key = { it.id }) { workflow ->
                val isPdfFirst = workflow.steps.firstOrNull()?.inputType == "PDF"
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.fillMaxWidth().testTag("workflow_card_${workflow.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Rounded.AccountTree,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = workflow.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = workflow.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onTogglePinWorkflow(workflow.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = if (workflow.isPinnedToHome) "Unpin from Home" else "Pin to Home",
                                    tint = if (workflow.isPinnedToHome) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    },
                                )
                            }
                            if (!workflow.isBuiltIn) {
                                IconButton(onClick = { onDeleteWorkflow(workflow.id) }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete workflow",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            workflow.steps.forEachIndexed { idx, step ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${step.shortLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                activeRunWorkflow = workflow
                                if (isPdfFirst) {
                                    SafePickerLaunchers.launch(
                                        launcher = pdfPicker,
                                        input = arrayOf("application/pdf"),
                                        context = context,
                                    )
                                } else {
                                    SafePickerLaunchers.launch(
                                        launcher = imagePicker,
                                        input = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        context = context,
                                        onFallback = { imageFallbackPicker.launch(arrayOf("image/*")) },
                                    )
                                }
                            },
                            enabled = !isRunning,
                            modifier = Modifier.fillMaxWidth().testTag("run_workflow_${workflow.id}"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isPdfFirst) "Select PDF & Run Chain" else "Select Photo(s) & Run Chain")
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateWorkflowDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { wf ->
                onSaveWorkflow(wf)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun CreateWorkflowDialog(
    onDismiss: () -> Unit,
    onSave: (CustomWorkflow) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    val selectedSteps = remember { mutableStateListOf<WorkflowStepKind>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Workflow", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Workflow Name") },
                    placeholder = { Text("e.g. Govt Exam Upload Kit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Tap steps in order (${selectedSteps.size} selected):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                WorkflowStepKind.entries.forEach { step ->
                    val chosenIndex = selectedSteps.indexOf(step)
                    val isChosen = chosenIndex >= 0
                    FilterChip(
                        selected = isChosen,
                        onClick = {
                            if (isChosen) selectedSteps.remove(step) else selectedSteps.add(step)
                        },
                        label = {
                            Text(
                                text = if (isChosen) "${chosenIndex + 1}. ${step.label}" else step.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim().ifBlank { "Custom Chain" }
                    onSave(
                        CustomWorkflow(
                            id = "wf_custom_${System.currentTimeMillis()}",
                            name = cleanName,
                            description = selectedSteps.joinToString(" → ") { it.shortLabel },
                            steps = selectedSteps.toList(),
                            isPinnedToHome = true,
                            isBuiltIn = false,
                        ),
                    )
                },
                enabled = selectedSteps.isNotEmpty(),
            ) {
                Text("Save & Pin")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private suspend fun runWorkflowPipelineOnImages(
    context: Context,
    uris: List<Uri>,
    workflow: CustomWorkflow,
    watermarkText: String,
    onStepUpdate: (Float, String) -> Unit,
): Result<Pair<File, String>> = withContext(Dispatchers.IO) {
    runCatching {
        val loadedBitmaps = uris.mapNotNull { uri ->
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
        require(loadedBitmaps.isNotEmpty()) { "Could not decode selected image(s)." }

        var workingBitmaps = loadedBitmaps.map { it.copy(Bitmap.Config.ARGB_8888, true) }
        var currentPdfFile: File? = null
        var targetMaxKb: Int? = null
        val totalSteps = workflow.steps.size.coerceAtLeast(1)

        workflow.steps.forEachIndexed { index, step ->
            val progress = (index + 0.5f) / totalSteps.toFloat()
            withContext(Dispatchers.Main) {
                onStepUpdate(progress, "Step ${index + 1}/$totalSteps: ${step.label}...")
            }
            when (step) {
                WorkflowStepKind.BG_CLEAN_WHITE -> {
                    workingBitmaps = workingBitmaps.map { bmp -> applySmartStudioWhiteBg(bmp) }
                }
                WorkflowStepKind.EXAM_PHOTO_RESIZE -> {
                    workingBitmaps = workingBitmaps.map { bmp ->
                        Bitmap.createScaledBitmap(bmp, 413, 531, true)
                    }
                }
                WorkflowStepKind.STRIP_EXIF -> {
                    // Re-encoding bitmap strips all EXIF tags cleanly
                    workingBitmaps = workingBitmaps.map { bmp -> bmp.copy(Bitmap.Config.ARGB_8888, true) }
                }
                WorkflowStepKind.IMAGE_WATERMARK -> {
                    val label = watermarkText.trim().ifBlank { "Fasynq" }
                    workingBitmaps = workingBitmaps.map { bmp -> stampBitmapWatermark(bmp, label) }
                }
                WorkflowStepKind.IMAGE_COMPRESS_50KB -> {
                    targetMaxKb = 50
                }
                WorkflowStepKind.IMAGES_TO_PDF -> {
                    currentPdfFile = buildPdfFromBitmaps(
                        context = context,
                        bitmaps = workingBitmaps,
                        fileName = "Fasynq_Workflow_${System.currentTimeMillis()}.pdf",
                        quality = 84,
                        watermark = null,
                    )
                }
                WorkflowStepKind.PDF_COMPRESS -> {
                    val pdfIn = currentPdfFile ?: buildPdfFromBitmaps(
                        context = context,
                        bitmaps = workingBitmaps,
                        fileName = "Fasynq_Workflow_${System.currentTimeMillis()}.pdf",
                        quality = 62,
                        watermark = null,
                    )
                    currentPdfFile = reencodePdf(context, pdfIn, quality = 60, watermark = null)
                }
                WorkflowStepKind.PDF_WATERMARK -> {
                    val pdfIn = currentPdfFile ?: buildPdfFromBitmaps(
                        context = context,
                        bitmaps = workingBitmaps,
                        fileName = "Fasynq_Workflow_${System.currentTimeMillis()}.pdf",
                        quality = 80,
                        watermark = null,
                    )
                    currentPdfFile = reencodePdf(
                        context = context,
                        sourcePdf = pdfIn,
                        quality = 75,
                        watermark = watermarkText.trim().ifBlank { "Fasynq" },
                    )
                }
            }
        }

        val finalPdf = currentPdfFile
        if (finalPdf != null) {
            finalPdf to "application/pdf"
        } else {
            val outBitmap = workingBitmaps.first()
            val outFile = File(FileExportHelper.getTempDir(context), "Fasynq_Workflow_${System.currentTimeMillis()}.jpg")
            if (targetMaxKb != null) {
                val maxBytes = targetMaxKb!! * 1024
                var q = 90
                var bytes: ByteArray
                do {
                    val baos = ByteArrayOutputStream()
                    outBitmap.compress(Bitmap.CompressFormat.JPEG, q, baos)
                    bytes = baos.toByteArray()
                    q -= 8
                } while (bytes.size > maxBytes && q >= 18)
                FileOutputStream(outFile).use { it.write(bytes) }
            } else {
                FileOutputStream(outFile).use { outBitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            }
            outFile to "image/jpeg"
        }
    }
}

private suspend fun runWorkflowPipelineOnPdf(
    context: Context,
    uri: Uri,
    workflow: CustomWorkflow,
    watermarkText: String,
    onStepUpdate: (Float, String) -> Unit,
): Result<Pair<File, String>> = withContext(Dispatchers.IO) {
    runCatching {
        val tempIn = File(FileExportHelper.getTempDir(context), "wf_in_${System.currentTimeMillis()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempIn).use { output -> input.copyTo(output) }
        } ?: error("Cannot read selected PDF.")

        var currentFile = tempIn
        val total = workflow.steps.size.coerceAtLeast(1)
        workflow.steps.forEachIndexed { idx, step ->
            withContext(Dispatchers.Main) {
                onStepUpdate((idx + 0.5f) / total.toFloat(), "Step ${idx + 1}/$total: ${step.label}...")
            }
            when (step) {
                WorkflowStepKind.PDF_COMPRESS -> {
                    currentFile = reencodePdf(context, currentFile, quality = 60, watermark = null)
                }
                WorkflowStepKind.PDF_WATERMARK -> {
                    currentFile = reencodePdf(
                        context = context,
                        sourcePdf = currentFile,
                        quality = 78,
                        watermark = watermarkText.trim().ifBlank { "Fasynq" },
                    )
                }
                else -> Unit
            }
        }
        currentFile to "application/pdf"
    }
}

private fun applySmartStudioWhiteBg(src: Bitmap): Bitmap {
    val w = src.width
    val h = src.height
    val out = src.copy(Bitmap.Config.ARGB_8888, true)
    val pixels = IntArray(w * h)
    out.getPixels(pixels, 0, w, 0, 0, w, h)
    // Sample 4 corners for border backdrop color
    val corners = listOf(pixels[0], pixels[w - 1], pixels[(h - 1) * w], pixels[w * h - 1])
    val avgR = corners.map { AndroidColor.red(it) }.average()
    val avgG = corners.map { AndroidColor.green(it) }.average()
    val avgB = corners.map { AndroidColor.blue(it) }.average()

    val visited = BooleanArray(w * h)
    val queue = IntArray(w * h)
    var head = 0
    var tail = 0

    fun enqueue(idx: Int) {
        if (!visited[idx]) {
            visited[idx] = true
            queue[tail++] = idx
        }
    }
    for (x in 0 until w) {
        enqueue(x)
        enqueue((h - 1) * w + x)
    }
    for (y in 0 until h) {
        enqueue(y * w)
        enqueue(y * w + (w - 1))
    }

    var replaced = 0
    while (head < tail) {
        val idx = queue[head++]
        val p = pixels[idx]
        val dist = abs(AndroidColor.red(p) - avgR) + abs(AndroidColor.green(p) - avgG) + abs(AndroidColor.blue(p) - avgB)
        if (dist < 110.0) {
            pixels[idx] = AndroidColor.WHITE
            replaced++
            val x = idx % w
            val y = idx / w
            if (x > 0) enqueue(idx - 1)
            if (x < w - 1) enqueue(idx + 1)
            if (y > 0) enqueue(idx - w)
            if (y < h - 1) enqueue(idx + w)
        }
    }
    // Safety guard: never erase > 94% of the image
    if (replaced < (w * h * 0.94).toInt()) {
        out.setPixels(pixels, 0, w, 0, 0, w, h)
    }
    return out
}

internal fun stampBitmapWatermark(src: Bitmap, label: String): Bitmap {
    val copy = src.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(copy)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(120, 255, 255, 255)
        textSize = (copy.width * 0.055f).coerceIn(22f, 96f)
        isFakeBoldText = true
        setShadowLayer(4f, 2f, 2f, AndroidColor.argb(120, 0, 0, 0))
    }
    canvas.save()
    canvas.rotate(-28f, copy.width / 2f, copy.height / 2f)
    val textWidth = paint.measureText(label)
    canvas.drawText(label, (copy.width - textWidth) / 2f, copy.height / 2f, paint)
    canvas.restore()
    return copy
}

internal fun buildPdfFromBitmaps(
    context: Context,
    bitmaps: List<Bitmap>,
    fileName: String,
    quality: Int,
    watermark: String?,
): File {
    val pdf = PdfDocument()
    bitmaps.forEachIndexed { idx, rawBmp ->
        val pageW = 1240
        val pageH = 1754
        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(AndroidColor.WHITE)

        val baos = ByteArrayOutputStream()
        rawBmp.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(30, 95), baos)
        val compressed = BitmapFactory.decodeByteArray(baos.toByteArray(), 0, baos.size()) ?: rawBmp
        val margin = 48
        val maxW = pageW - margin * 2
        val maxH = pageH - margin * 2
        val scale = minOf(maxW.toFloat() / compressed.width, maxH.toFloat() / compressed.height)
        val drawW = (compressed.width * scale).toInt()
        val drawH = (compressed.height * scale).toInt()
        val left = (pageW - drawW) / 2
        val top = (pageH - drawH) / 2
        canvas.drawBitmap(compressed, null, Rect(left, top, left + drawW, top + drawH), null)

        if (!watermark.isNullOrBlank()) {
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.argb(65, 217, 56, 41)
                textSize = 64f
                isFakeBoldText = true
            }
            canvas.save()
            canvas.rotate(-32f, pageW / 2f, pageH / 2f)
            val tw = wmPaint.measureText(watermark)
            canvas.drawText(watermark, (pageW - tw) / 2f, pageH / 2f, wmPaint)
            canvas.restore()
        }
        pdf.finishPage(page)
    }
    val outFile = File(FileExportHelper.getTempDir(context), fileName)
    FileOutputStream(outFile).use { pdf.writeTo(it) }
    pdf.close()
    return outFile
}

internal fun reencodePdf(
    context: Context,
    sourcePdf: File,
    quality: Int,
    watermark: String?,
): File {
    val pfd = android.os.ParcelFileDescriptor.open(sourcePdf, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
    val renderer = PdfRenderer(pfd)
    val renderedPages = mutableListOf<Bitmap>()
    for (i in 0 until renderer.pageCount.coerceAtMost(25)) {
        val page = renderer.openPage(i)
        val scale = if (quality < 70) 1.15f else 1.5f
        val bmp = Bitmap.createBitmap(
            (page.width * scale).toInt().coerceAtLeast(1),
            (page.height * scale).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
        bmp.eraseColor(AndroidColor.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
        page.close()
        renderedPages.add(bmp)
    }
    renderer.close()
    pfd.close()
    return buildPdfFromBitmaps(
        context = context,
        bitmaps = renderedPages,
        fileName = "Fasynq_Processed_${System.currentTimeMillis()}.pdf",
        quality = quality,
        watermark = watermark,
    )
}
