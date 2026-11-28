package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO providing reactive Flow queries and suspend CRUD operations for
 * locally processed PG Remover image metadata and file paths.
 */
@Dao
interface RecentProcessedImageDao {

    @Query("SELECT * FROM recent_processed_images ORDER BY processedAt DESC LIMIT :limit")
    fun observeRecentImages(limit: Int = 12): Flow<List<RecentProcessedImageEntity>>

    @Query(
        "SELECT * FROM recent_processed_images " +
            "WHERE toolId = :toolId ORDER BY processedAt DESC LIMIT :limit",
    )
    fun observeRecentByTool(
        toolId: String = "pg_remover",
        limit: Int = 12,
    ): Flow<List<RecentProcessedImageEntity>>

    @Query("SELECT COUNT(*) FROM recent_processed_images WHERE toolId = :toolId")
    fun observeCount(toolId: String = "pg_remover"): Flow<Int>

    @Query("SELECT * FROM recent_processed_images WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RecentProcessedImageEntity?

    @Query("SELECT * FROM recent_processed_images ORDER BY processedAt DESC")
    suspend fun getAllSnapshot(): List<RecentProcessedImageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RecentProcessedImageEntity): Long

    @Query(
        "UPDATE recent_processed_images " +
            "SET displayName = :displayName, backgroundStyle = :backgroundStyle, fileSizeBytes = :fileSizeBytes " +
            "WHERE id = :id",
    )
    suspend fun updateMetadata(
        id: Long,
        displayName: String,
        backgroundStyle: String,
        fileSizeBytes: Long,
    )

    @Query("DELETE FROM recent_processed_images WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM recent_processed_images WHERE filePath = :filePath")
    suspend fun deleteByFilePath(filePath: String)

    @Query("DELETE FROM recent_processed_images WHERE toolId = :toolId")
    suspend fun clearByTool(toolId: String = "pg_remover")

    @Query("DELETE FROM recent_processed_images")
    suspend fun clearAll()

    @Query(
        "DELETE FROM recent_processed_images WHERE id NOT IN " +
            "(SELECT id FROM recent_processed_images ORDER BY processedAt DESC LIMIT :keepCount)",
    )
    suspend fun trimToLatest(keepCount: Int = 12)
}
