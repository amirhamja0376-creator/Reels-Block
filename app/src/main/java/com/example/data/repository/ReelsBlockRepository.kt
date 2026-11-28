package com.example.data.repository

import com.example.data.db.BlockEventDao
import com.example.data.db.BlockEventEntity
import com.example.data.db.DailyBlockSummary
import com.example.data.db.ProductivityEventDao
import com.example.data.db.ProductivityEventEntity
import com.example.data.db.ProductivityEventType
import com.example.data.model.SupportedApp
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ReelsBlockRepository(
    private val dao: BlockEventDao,
    private val productivityDao: ProductivityEventDao? = null
) {

    fun observeTotalBlockedCount(): Flow<Int> = dao.observeTotalBlockedCount()

    fun observeTodayBlockedCount(): Flow<Int> =
        dao.observeBlockedCountForDate(todayDateKey())

    fun observeRecentEvents(limit: Int = 15): Flow<List<BlockEventEntity>> =
        dao.observeRecentEvents(limit)

    fun observeLastSevenDays(): Flow<List<DailyBlockSummary>> =
        dao.observeDailyCountsSince(dateKeyDaysAgo(6))

    fun observeTotalMotivationalMessages(): Flow<Int>? =
        productivityDao?.observeTotalMotivationalMessages()

    fun observeTodayMotivationalMessages(): Flow<Int>? =
        productivityDao?.observeTodayMotivationalMessages(todayDateKey())

    fun observeTodayEducationalAllowedCount(): Flow<Int>? =
        productivityDao?.observeTodayEducationalAllowedCount(todayDateKey())

    fun observeTodayStudyMinutes(): Flow<Int>? =
        productivityDao?.observeTodayStudyMinutes(todayDateKey())

    fun observeLastSevenDaysStudyMinutes(): Flow<List<DailyBlockSummary>>? =
        productivityDao?.observeDailyStudyMinutesSince(dateKeyDaysAgo(6))

    fun observeLastSevenDaysEducationalAllowed(): Flow<List<DailyBlockSummary>>? =
        productivityDao?.observeDailyEducationalAllowedSince(dateKeyDaysAgo(6))

    suspend fun recordBlockEvent(app: SupportedApp, matchedPackageName: String) {
        val now = System.currentTimeMillis()
        dao.insertEvent(
            BlockEventEntity(
                appId = app.id,
                packageName = matchedPackageName,
                appName = app.displayName,
                contentType = app.targetContentName,
                timestampMillis = now,
                dateKey = formatDateKey(now)
            )
        )
    }

    suspend fun recordMotivationalMessageShown(appId: String, categoryReason: String) {
        val now = System.currentTimeMillis()
        productivityDao?.insertEvent(
            ProductivityEventEntity(
                eventType = ProductivityEventType.MOTIVATIONAL_SHOWN,
                appId = appId,
                categoryName = categoryReason,
                durationMinutes = 0,
                timestampMillis = now,
                dateKey = formatDateKey(now)
            )
        )
    }

    suspend fun recordEducationalContentAllowed(appId: String, categoryTitle: String) {
        val now = System.currentTimeMillis()
        productivityDao?.insertEvent(
            ProductivityEventEntity(
                eventType = ProductivityEventType.EDUCATIONAL_ALLOWED,
                appId = appId,
                categoryName = categoryTitle,
                durationMinutes = 1,
                timestampMillis = now,
                dateKey = formatDateKey(now)
            )
        )
    }

    suspend fun recordStudySessionMinutes(minutes: Int, topic: String = "Study Focus") {
        if (minutes <= 0) return
        val now = System.currentTimeMillis()
        productivityDao?.insertEvent(
            ProductivityEventEntity(
                eventType = ProductivityEventType.STUDY_SESSION_MINUTES,
                appId = "study_focus",
                categoryName = topic,
                durationMinutes = minutes,
                timestampMillis = now,
                dateKey = formatDateKey(now)
            )
        )
    }

    suspend fun clearHistory() {
        dao.clearAllHistory()
        productivityDao?.clearAll()
    }

    companion object {
        fun todayDateKey(): String = formatDateKey(System.currentTimeMillis())

        fun dateKeyDaysAgo(daysAgo: Int): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            return formatDateKey(cal.timeInMillis)
        }

        fun lastSevenDateKeys(): List<String> {
            return (6 downTo 0).map { dateKeyDaysAgo(it) }
        }

        fun shortDayLabel(dateKey: String): String {
            return runCatching {
                val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val date = parser.parse(dateKey) ?: return dateKey
                SimpleDateFormat("EEE", Locale.getDefault()).format(date)
            }.getOrDefault(dateKey)
        }

        private fun formatDateKey(millis: Long): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
        }
    }
}
