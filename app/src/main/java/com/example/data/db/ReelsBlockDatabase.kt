package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [BlockEventEntity::class, ProductivityEventEntity::class],
    version = 2,
    exportSchema = false
)
abstract class ReelsBlockDatabase : RoomDatabase() {
    abstract fun blockEventDao(): BlockEventDao
    abstract fun productivityEventDao(): ProductivityEventDao

    companion object {
        @Volatile
        private var INSTANCE: ReelsBlockDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `productivity_events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `eventType` TEXT NOT NULL,
                        `appId` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `dateKey` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ReelsBlockDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReelsBlockDatabase::class.java,
                    "reels_block_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
