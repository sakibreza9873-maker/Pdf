package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RecentProcessedImageEntity::class,
        QueuedUserActivityEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class EveryToolLocalDatabase : RoomDatabase() {

    abstract fun recentProcessedImageDao(): RecentProcessedImageDao

    abstract fun queuedUserActivityDao(): QueuedUserActivityDao

    companion object {
        @Volatile
        private var INSTANCE: EveryToolLocalDatabase? = null

        fun getInstance(context: Context): EveryToolLocalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EveryToolLocalDatabase::class.java,
                    "everytool_local.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
