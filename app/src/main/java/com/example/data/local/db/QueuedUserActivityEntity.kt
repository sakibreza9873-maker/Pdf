package com.example.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local SQLite queue entry for user activity analytics events captured while offline or in-flight.
 * Synchronizes deterministically with Firestore `/user_activity/{eventId}` once network connectivity
 * and authenticated session are available.
 */
@Entity(tableName = "queued_user_activity")
data class QueuedUserActivityEntity(
    @PrimaryKey
    @ColumnInfo(name = "event_id")
    val eventId: String,

    @ColumnInfo(name = "user_id")
    val userId: String,

    @ColumnInfo(name = "fsq_id")
    val fsqId: String,

    @ColumnInfo(name = "user_email")
    val userEmail: String,

    @ColumnInfo(name = "action_type")
    val actionType: String,

    @ColumnInfo(name = "details")
    val details: String,

    @ColumnInfo(name = "queued_at_ms")
    val queuedAtMs: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "attempt_count")
    val attemptCount: Int = 0,

    @ColumnInfo(name = "last_error")
    val lastError: String = "",
)
