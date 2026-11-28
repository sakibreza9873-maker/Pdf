package com.example.data.local.db

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Repository abstracting Room DAO access for strictly local-only recently processed PG Remover images.
 * Filters out missing files and cleans up stale snapshots beyond [MAX_HISTORY_ENTRIES].
 */
class RecentProcessedImageRepository(
    private val dao: RecentProcessedImageDao,
) {
    fun observeRecentImages(
        toolId: String = PG_REMOVER_TOOL_ID,
        limit: Int = MAX_HISTORY_ENTRIES,
    ): Flow<List<RecentProcessedImageEntity>> {
        return dao.observeRecentByTool(toolId = toolId, limit = limit)
            .map { entries ->
                entries.filter { entry ->
                    val f = File(entry.filePath)
                    f.exists() && f.isFile && f.length() > 0L
                }
            }
            .flowOn(Dispatchers.IO)
    }

    fun observeRecentCount(toolId: String = PG_REMOVER_TOOL_ID): Flow<Int> {
        return dao.observeCount(toolId)
    }

    suspend fun getEntryById(id: Long): RecentProcessedImageEntity? = withContext(Dispatchers.IO) {
        dao.getById(id)
    }

    suspend fun recordProcessedImage(
        file: File,
        format: String,
        widthPx: Int,
        heightPx: Int,
        displayName: String? = null,
        sourceFilePath: String? = null,
        backgroundStyle: String = "Transparent",
        processingDurationMs: Long = 0L,
        toolId: String = PG_REMOVER_TOOL_ID,
    ) = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() <= 0L) return@withContext
        val normalizedFormat = format.uppercase()
        val mimeType = when (normalizedFormat) {
            "JPG", "JPEG" -> "image/jpeg"
            "WEBP" -> "image/webp"
            else -> "image/png"
        }
        val cleanDisplayName = displayName?.takeIf { it.isNotBlank() } ?: file.name
        val entity = RecentProcessedImageEntity(
            filePath = file.absolutePath,
            sourceFilePath = sourceFilePath,
            displayName = cleanDisplayName,
            format = normalizedFormat,
            mimeType = mimeType,
            fileSizeBytes = file.length(),
            widthPx = widthPx,
            heightPx = heightPx,
            backgroundStyle = backgroundStyle,
            toolId = toolId,
            processingDurationMs = processingDurationMs,
            processedAt = System.currentTimeMillis(),
        )
        dao.insert(entity)
        dao.trimToLatest(MAX_HISTORY_ENTRIES)

        // Delete any orphaned files beyond our kept Room records inside recent_cutouts dir
        val activePaths = dao.getAllSnapshot().map { it.filePath }.toSet()
        file.parentFile?.listFiles()?.forEach { candidate ->
            if (candidate.isFile && candidate.absolutePath !in activePaths) {
                runCatching { candidate.delete() }
            }
        }
    }

    suspend fun deleteEntry(entity: RecentProcessedImageEntity) = withContext(Dispatchers.IO) {
        dao.deleteById(entity.id)
        runCatching {
            val file = File(entity.filePath)
            if (file.exists()) file.delete()
        }
    }

    suspend fun clearAll(toolId: String = PG_REMOVER_TOOL_ID) = withContext(Dispatchers.IO) {
        val all = dao.getAllSnapshot().filter { it.toolId == toolId }
        dao.clearByTool(toolId)
        all.forEach { entry ->
            runCatching {
                val file = File(entry.filePath)
                if (file.exists()) file.delete()
            }
        }
    }

    companion object {
        const val MAX_HISTORY_ENTRIES = 12
        const val PG_REMOVER_TOOL_ID = "pg_remover"

        fun create(context: Context): RecentProcessedImageRepository {
            val db = EveryToolLocalDatabase.getInstance(context)
            return RecentProcessedImageRepository(db.recentProcessedImageDao())
        }
    }
}
