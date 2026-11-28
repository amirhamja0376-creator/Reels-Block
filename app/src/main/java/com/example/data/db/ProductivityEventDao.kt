package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductivityEventDao {

    @Query("SELECT COUNT(*) FROM productivity_events WHERE eventType = '${ProductivityEventType.MOTIVATIONAL_SHOWN}'")
    fun observeTotalMotivationalMessages(): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM productivity_events " +
            "WHERE eventType = '${ProductivityEventType.MOTIVATIONAL_SHOWN}' AND dateKey = :dateKey"
    )
    fun observeTodayMotivationalMessages(dateKey: String): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM productivity_events " +
            "WHERE eventType = '${ProductivityEventType.EDUCATIONAL_ALLOWED}' AND dateKey = :dateKey"
    )
    fun observeTodayEducationalAllowedCount(dateKey: String): Flow<Int>

    @Query(
        "SELECT COALESCE(SUM(durationMinutes), 0) FROM productivity_events " +
            "WHERE eventType = '${ProductivityEventType.STUDY_SESSION_MINUTES}' AND dateKey = :dateKey"
    )
    fun observeTodayStudyMinutes(dateKey: String): Flow<Int>

    @Query(
        "SELECT dateKey, COALESCE(SUM(durationMinutes), 0) AS count FROM productivity_events " +
            "WHERE eventType = '${ProductivityEventType.STUDY_SESSION_MINUTES}' AND dateKey >= :startDateKey " +
            "GROUP BY dateKey ORDER BY dateKey ASC"
    )
    fun observeDailyStudyMinutesSince(startDateKey: String): Flow<List<DailyBlockSummary>>

    @Query(
        "SELECT dateKey, COUNT(*) AS count FROM productivity_events " +
            "WHERE eventType = '${ProductivityEventType.EDUCATIONAL_ALLOWED}' AND dateKey >= :startDateKey " +
            "GROUP BY dateKey ORDER BY dateKey ASC"
    )
    fun observeDailyEducationalAllowedSince(startDateKey: String): Flow<List<DailyBlockSummary>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: ProductivityEventEntity)

    @Query("DELETE FROM productivity_events")
    suspend fun clearAll()
}
