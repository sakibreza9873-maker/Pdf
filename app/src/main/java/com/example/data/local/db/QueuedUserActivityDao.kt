package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QueuedUserActivityDao {

    @Query("SELECT * FROM queued_user_activity ORDER BY queued_at_ms ASC")
    fun observePendingQueue(): Flow<List<QueuedUserActivityEntity>>

    @Query("SELECT COUNT(*) FROM queued_user_activity")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM queued_user_activity ORDER BY queued_at_ms ASC LIMIT :limit")
    suspend fun getOldestPendingBatch(limit: Int = 40): List<QueuedUserActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueEvent(entity: QueuedUserActivityEntity)

    @Query("DELETE FROM queued_user_activity WHERE event_id = :eventId")
    suspend fun deleteById(eventId: String)

    @Query("UPDATE queued_user_activity SET attempt_count = attempt_count + 1, last_error = :error WHERE event_id = :eventId")
    suspend fun recordFailedAttempt(eventId: String, error: String)

    @Query(
        "UPDATE queued_user_activity SET user_id = :userId, fsq_id = CASE WHEN fsq_id = '' THEN :fsqId ELSE fsq_id END, user_email = CASE WHEN user_email = '' THEN :userEmail ELSE user_email END WHERE user_id = '' OR user_id = 'OFFLINE_PENDING'"
    )
    suspend fun bindUnboundEventsToUser(userId: String, fsqId: String, userEmail: String)

    @Query("DELETE FROM queued_user_activity WHERE queued_at_ms NOT IN (SELECT queued_at_ms FROM queued_user_activity ORDER BY queued_at_ms DESC LIMIT :maxRetained)")
    suspend fun trimToLimit(maxRetained: Int = 500)

    @Query("DELETE FROM queued_user_activity")
    suspend fun clearAll()
}
