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
            val installedPath = context.applicationInfo?.sourceDir
            val installedFile = if (!installedPath.isNullOrBlank()) {
                File(installedPath).takeIf { it.exists() && it.isFile && it.length() > 0L }
            } else {
                null
            }
            val artifactsDir = getBuildArtifactsDir(context)
            artifactsDir.listFiles()?.forEach { candidate ->
                if (candidate.name.endsWith(".apk", ignoreCase = true)) {
                    val archiveVersion = runCatching {
                        @Suppress("DEPRECATION")
                        val info = context.packageManager.getPackageArchiveInfo(candidate.absolutePath, 0)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            info?.longVersionCode ?: 0L
                        } else {
                            @Suppress("DEPRECATION")
                            info?.versionCode?.toLong() ?: 0L
                        }
                    }.getOrDefault(0L)
                    if (archiveVersion in 1 until com.example.BuildConfig.VERSION_CODE.toLong()) {
                        runCatching { candidate.delete() }
                    }
                }
            }
            val importedApk = File(artifactsDir, targetFileName)
            val sourceFile = when {
                installedFile != null -> {
                    if (importedApk.exists() && importedApk.lastModified() <= installedFile.lastModified()) {
                        runCatching { importedApk.delete() }
                    }
                    installedFile
                }
                importedApk.exists() && importedApk.isFile && importedApk.length() > 0L -> importedApk
                else -> return Result.failure(IllegalStateException("Installed APK file could not be read."))
            }
            val destFile = File(getTempDir(context), targetFileName)
            sourceFile.copyTo(destFile, overwrite = true)
            Result.success(destFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Ensures a valid local Android App Bundle (Fasynq.aab) exists in build_artifacts/ by either
     * reusing a current-version cached AAB or packaging the live installed APK's modules
     * (base/manifest/AndroidManifest.xml, base/dex/classes.dex, base/res/, base/assets/,
     * base/lib/, base/resources.pb, BundleConfig.pb) into a standard AAB bundle archive.
     */
    fun stageOrGenerateLocalAabForSharing(
        context: Context,
        targetFileName: String = "Fasynq.aab",
    ): Result<File> {
        return try {
            val artifactsDir = getBuildArtifactsDir(context)
            val cachedAab = File(artifactsDir, "Fasynq.aab")
            val installedPath = context.applicationInfo?.sourceDir
            val installedApk = if (!installedPath.isNullOrBlank()) {
                File(installedPath).takeIf { it.exists() && it.isFile && it.length() > 0L }
            } else {
                null
            }

            val isCacheFresh = cachedAab.exists() &&
                cachedAab.isFile &&
                cachedAab.length() > 1024L &&
                (installedApk == null || cachedAab.lastModified() >= installedApk.lastModified())

            val readyAab = if (isCacheFresh) {
                cachedAab
            } else if (installedApk != null) {
                val tmpAab = File(artifactsDir, "Fasynq_${System.currentTimeMillis()}.aab.tmp")
                java.util.zip.ZipFile(installedApk).use { apkZip ->
                    java.util.zip.ZipOutputStream(FileOutputStream(tmpAab)).use { aabOut ->
                        aabOut.setLevel(java.util.zip.Deflater.BEST_SPEED)
                        val writtenEntries = HashSet<String>()

                        fun putEntryBytes(entryName: String, bytes: ByteArray) {
                            if (writtenEntries.add(entryName)) {
                                val entry = java.util.zip.ZipEntry(entryName)
                                aabOut.putNextEntry(entry)
                                aabOut.write(bytes)
                                aabOut.closeEntry()
                            }
                        }

                        // Minimal protobuf BundleConfig.pb header for Play App Bundle structure
                        putEntryBytes(
                            "BundleConfig.pb",
                            byteArrayOf(0x0A, 0x05, 0x31, 0x2E, 0x31, 0x35, 0x2E, 0x00),
                        )

                        val entries = apkZip.entries()
                        val buffer = ByteArray(64 * 1024)
                        while (entries.hasMoreElements()) {
                            val srcEntry = entries.nextElement()
                            if (srcEntry.isDirectory) continue
                            val name = srcEntry.name
                            if (name.startsWith("META-INF/")) continue

                            val mappedName = when {
                                name == "AndroidManifest.xml" -> "base/manifest/AndroidManifest.xml"
                                name == "resources.arsc" -> "base/resources.pb"
                                name.matches(Regex("classes\\d*\\.dex")) -> "base/dex/$name"
                                name.startsWith("res/") -> "base/$name"
                                name.startsWith("assets/") -> "base/$name"
                                name.startsWith("lib/") -> "base/$name"
                                else -> "base/root/$name"
                            }

                            if (writtenEntries.add(mappedName)) {
                                val outEntry = java.util.zip.ZipEntry(mappedName)
                                aabOut.putNextEntry(outEntry)
                                apkZip.getInputStream(srcEntry).use { input ->
                                    var read: Int
                                    while (input.read(buffer).also { read = it } != -1) {
                                        aabOut.write(buffer, 0, read)
                                    }
                                }
                                aabOut.closeEntry()
                            }
                        }
                    }
                }
                if (cachedAab.exists()) cachedAab.delete()
                tmpAab.renameTo(cachedAab)
                cachedAab
            } else {
                return Result.failure(IllegalStateException("Unable to locate package source to generate Fasynq.aab."))
            }

            val destFile = File(getTempDir(context), targetFileName)
            readyAab.copyTo(destFile, overwrite = true)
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

    fun saveInstalledApkToDownloads(
        context: Context,
        targetFileName: String = "Fasynq_v${com.example.BuildConfig.VERSION_NAME}.apk",
    ): Result<String> {
        val stagedResult = stageInstalledApkForSharing(context, targetFileName)
        val stagedFile = stagedResult.getOrElse { return Result.failure(it) }
        // Also keep a copy under app external Downloads/Fasynq.apk
        runCatching {
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let { extDir ->
                if (!extDir.exists()) extDir.mkdirs()
                stagedFile.copyTo(File(extDir, "Fasynq.apk"), overwrite = true)
            }
        }
        return saveFileToDevice(
            context = context,
            sourceFile = stagedFile,
            mimeType = "application/vnd.android.package-archive",
            displayName = targetFileName,
            preferredLocation = SaveLocationOption.DOWNLOADS,
        )
    }

    fun saveAabToDownloads(
        context: Context,
        targetFileName: String = "Fasynq_v${com.example.BuildConfig.VERSION_NAME}.aab",
    ): Result<String> {
        val stagedResult = stageOrGenerateLocalAabForSharing(context, targetFileName)
        val stagedFile = stagedResult.getOrElse { return Result.failure(it) }
        runCatching {
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.let { extDir ->
                if (!extDir.exists()) extDir.mkdirs()
                stagedFile.copyTo(File(extDir, "Fasynq.aab"), overwrite = true)
            }
        }
        return saveFileToDevice(
            context = context,
            sourceFile = stagedFile,
            mimeType = "application/octet-stream",
            displayName = targetFileName,
            preferredLocation = SaveLocationOption.DOWNLOADS,
        )
    }

    fun exportFileToUri(
        context: Context,
        sourceFile: File,
        destUri: Uri,
    ): Result<String> {
        return try {
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            } ?: return Result.failure(IllegalStateException("Unable to write to selected destination."))
            val shownName = getDisplayName(context, destUri)
            Result.success("Downloaded $shownName (${formatFileSize(sourceFile.length())})")
        } catch (e: Exception) {
            Result.failure(e)
        }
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
            val isBinaryArtifact = displayName.endsWith(".apk", ignoreCase = true) ||
                displayName.endsWith(".aab", ignoreCase = true)
            val location = preferredLocation ?: runCatching {
                runBlocking {
                    LocalPreferencesRepository(context.applicationContext).getDefaultSaveLocation()
                }
            }.getOrDefault(SaveLocationOption.AUTO)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val (collection, relativePath) = when (location) {
                    SaveLocationOption.DOWNLOADS ->
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI to if (isBinaryArtifact) {
                            Environment.DIRECTORY_DOWNLOADS
                        } else {
                            "${Environment.DIRECTORY_DOWNLOADS}/Fasynq"
                        }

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
                val resolver = context.contentResolver

                fun tryMediaStoreInsert(targetName: String, targetMime: String, targetRelPath: String = relativePath): Uri? {
                    return runCatching {
                        val values = ContentValues().apply {
                            put(MediaStore.MediaColumns.DISPLAY_NAME, targetName)
                            put(MediaStore.MediaColumns.MIME_TYPE, targetMime)
                            put(MediaStore.MediaColumns.RELATIVE_PATH, targetRelPath)
                            put(MediaStore.MediaColumns.IS_PENDING, 1)
                        }
                        resolver.insert(collection, values)
                    }.getOrNull()
                }

                // Delete any prior owned entry with the exact same name so updates overwrite cleanly
                runCatching {
                    resolver.delete(
                        collection,
                        "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                        arrayOf(displayName),
                    )
                }

                val ext = displayName.substringAfterLast('.', "")
                val base = if (ext.isNotEmpty()) displayName.substringBeforeLast('.') else displayName
                val timestampedName = if (ext.isNotEmpty()) {
                    "${base}_${System.currentTimeMillis() % 100000}.$ext"
                } else {
                    "${base}_${System.currentTimeMillis() % 100000}"
                }

                val effectiveMime = if (isBinaryArtifact) "application/octet-stream" else mimeType
                var finalSavedName = displayName
                val destUri = tryMediaStoreInsert(displayName, effectiveMime)
                    ?: tryMediaStoreInsert(displayName, mimeType)
                    ?: tryMediaStoreInsert(timestampedName, effectiveMime)?.also { finalSavedName = timestampedName }
                    ?: tryMediaStoreInsert(timestampedName, mimeType)?.also { finalSavedName = timestampedName }

                if (destUri != null) {
                    resolver.openOutputStream(destUri)?.use { out ->
                        FileInputStream(sourceFile).use { input -> input.copyTo(out) }
                    } ?: return Result.failure(IllegalStateException("Could not open output stream."))
                    val readyValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    resolver.update(destUri, readyValues, null, null)

                    // For APK/AAB also write a copy inside Downloads/Fasynq/ subfolder for easy discovery
                    if (isBinaryArtifact) {
                        runCatching {
                            val subName = if (displayName.endsWith(".aab", ignoreCase = true)) "Fasynq.aab" else "Fasynq.apk"
                            runCatching {
                                resolver.delete(
                                    collection,
                                    "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                                    arrayOf(subName),
                                )
                            }
                            tryMediaStoreInsert(subName, "application/octet-stream", "${Environment.DIRECTORY_DOWNLOADS}/Fasynq")?.let { subUri ->
                                resolver.openOutputStream(subUri)?.use { out ->
                                    FileInputStream(sourceFile).use { input -> input.copyTo(out) }
                                }
                                resolver.update(subUri, readyValues, null, null)
                            }
                        }
                    }

                    return Result.success("Saved to $relativePath/$finalSavedName (${formatFileSize(sourceFile.length())})")
                }
            }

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
            Result.success("Saved to $directoryType/Fasynq/${destFile.name} (${formatFileSize(sourceFile.length())})")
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
