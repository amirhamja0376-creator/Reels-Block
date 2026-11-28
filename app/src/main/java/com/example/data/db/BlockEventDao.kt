package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockEventDao {
    @Query("SELECT COUNT(*) FROM block_events")
    fun observeTotalBlockedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM block_events WHERE dateKey = :dateKey")
    fun observeBlockedCountForDate(dateKey: String): Flow<Int>

    @Query("SELECT * FROM block_events ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecentEvents(limit: Int = 15): Flow<List<BlockEventEntity>>

    @Query(
        "SELECT dateKey, COUNT(*) AS count FROM block_events " +
            "WHERE dateKey >= :startDateKey GROUP BY dateKey ORDER BY dateKey ASC"
    )
    fun observeDailyCountsSince(startDateKey: String): Flow<List<DailyBlockSummary>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: BlockEventEntity)

    @Query("DELETE FROM block_events")
    suspend fun clearAllHistory()
}
