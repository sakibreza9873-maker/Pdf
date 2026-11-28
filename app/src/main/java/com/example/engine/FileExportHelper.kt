package com.example.engine

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.local.LocalPreferencesRepository
import com.example.data.model.SaveLocationOption
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.DecimalFormat
import kotlin.math.log10
import kotlin.math.pow

object FileExportHelper {

    fun getTempDir(context: Context): File {
        val dir = File(context.cacheDir, "everytool_temp")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getRecentCutoutsDir(context: Context): File {
        val dir = File(context.filesDir, "pg_recent")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getBuildArtifactsDir(context: Context): File {
        val dir = File(context.filesDir, "build_artifacts")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Stages the live installed APK (or a locally imported artifact copy) into the FileProvider-backed
     * cache directory so Android's system share sheet can safely read and send it.
     */
    fun stageInstalledApkForSharing(
        context: Context,
        targetFileName: String = "Fasynq.apk",
    ): Result<File> {
        return try {
            val importedApk = File(getBuildArtifactsDir(context), targetFileName)
            val sourceFile = if (importedApk.exists() && importedApk.isFile && importedApk.length() > 0L) {
                importedApk
            } else {
                val installedPath = context.applicationInfo?.sourceDir
                    ?: return Result.failure(IllegalStateException("Installed APK path is unavailable."))
                File(installedPath).takeIf { it.exists() && it.isFile }
                    ?: return Result.failure(IllegalStateException("Installed APK file could not be read."))
            }
            val destFile = File(getTempDir(context), targetFileName)
            sourceFile.copyTo(destFile, overwrite = true)
            Result.success(destFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun createTempFile(context: Context, prefix: String, extension: String): File {
        val cleanExt = extension.trimStart('.')
        return File(getTempDir(context), "${prefix}_${System.currentTimeMillis()}.$cleanExt")
    }

    fun cleanupTempFiles(context: Context): Long {
        val dir = getTempDir(context)
        var freed = 0L
        dir.listFiles()?.forEach { file ->
            freed += file.length()
            file.delete()
        }
        return freed
    }

    fun getTempCacheSizeBytes(context: Context): Long {
        val dir = getTempDir(context)
        return dir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun getDisplayName(context: Context, uri: Uri): String {
        var name = "document"
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    name = cursor.getString(idx) ?: name
                }
            }
        } catch (_: Exception) {
            name = uri.lastPathSegment ?: "document"
        }
        return name
    }

    fun getFileSizeBytes(context: Context, uri: Uri): Long {
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && cursor.moveToFirst()) {
                    val size = cursor.getLong(idx)
                    if (size > 0L) return size
                }
            }
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                if (afd.length > 0L) return afd.length
            }
        } catch (_: Exception) {
            // Fallback to stream count below
        }
        return try {
            context.contentResolver.openInputStream(uri)?.use { it.available().toLong() } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return "${DecimalFormat("#,##0.#").format(value)} ${units[digitGroups]}"
    }

    fun saveFileToDevice(
        context: Context,
        sourceFile: File,
        mimeType: String,
        displayName: String = sourceFile.name,
        preferredLocation: SaveLocationOption? = null,
    ): Result<String> {
        return try {
            val isImage = mimeType.startsWith("image/")
            val location = preferredLocation ?: runCatching {
                runBlocking {
                    LocalPreferencesRepository(context.applicationContext).getDefaultSaveLocation()
                }
            }.getOrDefault(SaveLocationOption.AUTO)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val (collection, relativePath) = when (location) {
                    SaveLocationOption.DOWNLOADS ->
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_DOWNLOADS}/Fasynq"

                    SaveLocationOption.DOCUMENTS ->
                        MediaStore.Files.getContentUri("external") to "${Environment.DIRECTORY_DOCUMENTS}/Fasynq"

                    SaveLocationOption.DCIM -> if (isImage) {
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_DCIM}/Fasynq"
                    } else {
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_DOWNLOADS}/Fasynq"
                    }

                    SaveLocationOption.PICTURES -> if (isImage) {
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_PICTURES}/Fasynq"
                    } else {
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_DOWNLOADS}/Fasynq"
                    }

                    SaveLocationOption.AUTO -> if (isImage) {
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_PICTURES}/Fasynq"
                    } else {
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_DOWNLOADS}/Fasynq"
                    }
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val destUri = resolver.insert(collection, values)
                    ?: return Result.failure(IllegalStateException("Could not create MediaStore entry."))
                resolver.openOutputStream(destUri)?.use { out ->
                    FileInputStream(sourceFile).use { input -> input.copyTo(out) }
                } ?: return Result.failure(IllegalStateException("Could not open output stream."))
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(destUri, values, null, null)
                Result.success("Saved to $relativePath/$displayName")
            } else {
                val directoryType = when (location) {
                    SaveLocationOption.DOWNLOADS -> Environment.DIRECTORY_DOWNLOADS
                    SaveLocationOption.DOCUMENTS -> Environment.DIRECTORY_DOCUMENTS
                    SaveLocationOption.DCIM -> if (isImage) Environment.DIRECTORY_DCIM else Environment.DIRECTORY_DOWNLOADS
                    SaveLocationOption.PICTURES -> if (isImage) Environment.DIRECTORY_PICTURES else Environment.DIRECTORY_DOWNLOADS
                    SaveLocationOption.AUTO -> if (isImage) Environment.DIRECTORY_PICTURES else Environment.DIRECTORY_DOWNLOADS
                }
                val baseDir = context.getExternalFilesDir(directoryType) ?: context.filesDir
                val targetDir = File(baseDir, "Fasynq").apply { if (!exists()) mkdirs() }
                val destFile = File(targetDir, displayName)
                sourceFile.copyTo(destFile, overwrite = true)
                Result.success("Saved to $directoryType/Fasynq/${destFile.name}")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String = "Share via Fasynq",
        subject: String? = null,
        extraText: String? = null,
    ): Result<Unit> {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                if (!subject.isNullOrBlank()) {
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                }
                if (!extraText.isNullOrBlank()) {
                    putExtra(Intent.EXTRA_TEXT, extraText)
                }
                clipData = ClipData.newUri(context.contentResolver, file.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String = "EveryTool Document"): Result<Unit> {
        return try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                ?: return Result.failure(IllegalStateException("Print service unavailable on this device."))
            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?,
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder(pdfFile.name)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback,
                ) {
                    try {
                        FileInputStream(pdfFile).use { input ->
                            FileOutputStream(destination.fileDescriptor).use { output ->
                                input.copyTo(output)
                            }
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.localizedMessage)
                    }
                }
            }
            printManager.print(jobName, adapter, null)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
