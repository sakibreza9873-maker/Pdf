package com.example.core

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import com.example.engine.FileExportHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream

/**
 * Runtime performance, memory-tier scaling, streaming I/O, temp-file lifecycle,
 * and input validation guardrails for smooth 2–3s responsiveness and crash safety
 * across low-to-mid-end Android devices.
 */
object RuntimeSafetyGuard {

    private val backgroundCleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private const val STREAM_CHUNK_BYTES = 16 * 1024
    private const val DEFAULT_STALE_AGE_MS = 30L * 60L * 1000L // 30 minutes
    private const val MAX_TEMP_CACHE_BYTES = 48L * 1024L * 1024L // 48 MB safety ceiling

    fun isLowMemoryTier(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        val heapMb = Runtime.getRuntime().maxMemory() / (1024L * 1024L)
        return isLowRam || heapMb <= 256L
    }

    /**
     * Smart preview resolution scaling: keeps previews crisp while preventing OOM
     * and keeping decode + render well within 2–3 seconds on low-to-mid-end phones.
     */
    fun recommendedPreviewMaxDim(context: Context, requestedMaxDim: Int): Int {
        val cap = if (isLowMemoryTier(context)) 1024 else 1600
        return requestedMaxDim.coerceIn(320, cap)
    }

    fun recommendedPdfPreviewWidth(context: Context, requestedWidth: Int): Int {
        val cap = if (isLowMemoryTier(context)) 680 else 920
        return requestedWidth.coerceIn(240, cap)
    }

    /**
     * Validates a content URI before expensive decoding or processing.
     * Throws an IllegalArgumentException with a clean, user-readable message on invalid/empty/huge inputs.
     */
    fun validateUriReadable(
        context: Context,
        uri: Uri,
        maxSizeMb: Int = 80,
    ) {
        val sizeBytes = runCatching { FileExportHelper.getFileSizeBytes(context, uri) }.getOrDefault(-1L)
        if (sizeBytes == 0L) {
            throw IllegalArgumentException("The selected file is empty (0 bytes). Please choose a valid file.")
        }
        val maxBytes = maxSizeMb.toLong() * 1024L * 1024L
        if (sizeBytes > maxBytes) {
            throw IllegalArgumentException(
                "Selected file exceeds the safe on-device limit ($maxSizeMb MB). Please pick a smaller file.",
            )
        }
        val canOpen = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.read() >= 0
            } ?: false
        }.getOrDefault(false)

        if (!canOpen) {
            throw IllegalArgumentException("Could not read this file. It may have been moved, deleted, or restricted.")
        }
    }

    /**
     * Chunked, cancellation-aware stream copy (16 KB chunks) with an optional byte ceiling
     * to prevent stalls or memory spikes on large or malformed files.
     */
    suspend fun copyStreamChunked(
        input: InputStream,
        output: OutputStream,
        maxBytes: Long = 100L * 1024L * 1024L,
    ): Long = withContext(Dispatchers.IO) {
        val buffer = ByteArray(STREAM_CHUNK_BYTES)
        var total = 0L
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException("File stream exceeded safe on-device processing limit.")
            }
            output.write(buffer, 0, read)
        }
        output.flush()
        total
    }

    /**
     * Asynchronously sweeps stale temporary files off the main thread so startup and resume
     * stay snappy and disk storage never bloats.
     */
    fun sweepStaleTempFilesAsync(
        context: Context,
        maxAgeMs: Long = DEFAULT_STALE_AGE_MS,
        keepPaths: Set<String> = emptySet(),
    ) {
        val appContext = context.applicationContext
        backgroundCleanupScope.launch {
            runCatching {
                val dir = FileExportHelper.getTempDir(appContext)
                val files = dir.listFiles()?.toList().orEmpty()
                val now = System.currentTimeMillis()

                // 1. Delete files older than maxAgeMs
                files.forEach { file ->
                    if (file.isFile &&
                        file.absolutePath !in keepPaths &&
                        (now - file.lastModified()) > maxAgeMs
                    ) {
                        file.delete()
                    }
                }

                // 2. Enforce hard temp cache ceiling (oldest first)
                val remaining = dir.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() }.orEmpty()
                var totalBytes = remaining.sumOf { it.length() }
                for (file in remaining) {
                    if (totalBytes <= MAX_TEMP_CACHE_BYTES) break
                    if (file.absolutePath !in keepPaths) {
                        val len = file.length()
                        if (file.delete()) totalBytes -= len
                    }
                }
            }
        }
    }

    data class AppIntegrityReport(
        val packageName: String,
        val hasValidSignature: Boolean,
        val signingSha256Prefix: String,
    )

    @Suppress("DEPRECATION")
    fun inspectRuntimeIntegrity(context: Context): AppIntegrityReport {
        val pkgName = context.packageName
        val sha256Prefix = runCatching {
            val pm = context.packageManager
            val flags = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                android.content.pm.PackageManager.GET_SIGNATURES
            }
            val pkgInfo = pm.getPackageInfo(pkgName, flags)
            val sigBytes = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                pkgInfo.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
            } else {
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            }
            if (sigBytes != null) {
                val digest = java.security.MessageDigest.getInstance("SHA-256").digest(sigBytes)
                digest.take(6).joinToString(":") { "%02X".format(it) }
            } else {
                ""
            }
        }.getOrDefault("")

        return AppIntegrityReport(
            packageName = pkgName,
            hasValidSignature = sha256Prefix.isNotEmpty(),
            signingSha256Prefix = sha256Prefix,
        )
    }
}
