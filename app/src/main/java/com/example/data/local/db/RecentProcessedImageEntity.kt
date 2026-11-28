package com.example.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Device-local Room entity storing rich metadata and local file paths of images
 * processed by the PG Remover tool.
 * Strictly on-device — never synced or uploaded to external servers or Firebase.
 */
@Entity(
    tableName = "recent_processed_images",
    indices = [
        Index(value = ["filePath"], unique = true),
        Index(value = ["toolId", "processedAt"]),
    ],
)
data class RecentProcessedImageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val filePath: String,
    val sourceFilePath: String? = null,
    val displayName: String,
    val format: String = "PNG",
    val mimeType: String = "image/png",
    val fileSizeBytes: Long = 0L,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val backgroundStyle: String = "Transparent",
    val toolId: String = "pg_remover",
    val processingDurationMs: Long = 0L,
    val processedAt: Long = System.currentTimeMillis(),
)
