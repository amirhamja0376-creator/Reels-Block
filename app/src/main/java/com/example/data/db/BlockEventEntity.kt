package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "block_events")
data class BlockEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val appId: String,
    val packageName: String,
    val appName: String,
    val contentType: String,
    val timestampMillis: Long,
    val dateKey: String
)

data class DailyBlockSummary(
    val dateKey: String,
    val count: Int
)
