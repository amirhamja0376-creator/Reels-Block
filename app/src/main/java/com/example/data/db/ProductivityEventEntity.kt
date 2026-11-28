package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

object ProductivityEventType {
    const val MOTIVATIONAL_SHOWN = "MOTIVATIONAL_SHOWN"
    const val EDUCATIONAL_ALLOWED = "EDUCATIONAL_ALLOWED"
    const val STUDY_SESSION_MINUTES = "STUDY_SESSION_MINUTES"
}

@Entity(tableName = "productivity_events")
data class ProductivityEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventType: String,
    val appId: String,
    val categoryName: String,
    val durationMinutes: Int = 0,
    val timestampMillis: Long,
    val dateKey: String
)
