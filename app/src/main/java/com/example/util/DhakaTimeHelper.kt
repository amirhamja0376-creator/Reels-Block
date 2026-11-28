package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Date, time-window, and calendar utilities strictly locked to Asia/Dhaka (UTC+06:00).
 * Ensures date-wise limits and daily counters stay consistent across devices and never reset
 * prematurely or twice when dates roll over.
 */
object DhakaTimeHelper {

    val DHAKA_TIMEZONE: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

    fun nowMillis(): Long = System.currentTimeMillis()

    fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = DHAKA_TIMEZONE
        }
        return sdf.format(Date(nowMs))
    }

    fun yesterdayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(DHAKA_TIMEZONE).apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return todayDateKey(cal.timeInMillis)
    }

    fun todayStartMillis(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance(DHAKA_TIMEZONE).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun dayOfWeekKey(dateKey: String = todayDateKey()): String {
        val cal = Calendar.getInstance(DHAKA_TIMEZONE)
        parseDateKey(dateKey)?.let { cal.time = it }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "weekly_monday"
            Calendar.TUESDAY -> "weekly_tuesday"
            Calendar.WEDNESDAY -> "weekly_wednesday"
            Calendar.THURSDAY -> "weekly_thursday"
            Calendar.FRIDAY -> "weekly_friday"
            Calendar.SATURDAY -> "weekly_saturday"
            else -> "weekly_sunday"
        }
    }

    fun currentMinutesOfDay(nowMs: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance(DHAKA_TIMEZONE).apply {
            timeInMillis = nowMs
        }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun parseTimeMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    /**
     * Checks whether current Asia/Dhaka clock falls inside [startTime, endTime].
     * Returns true if either bound is blank/invalid (meaning all-day).
     */
    fun isWithinTimeWindow(
        startTime: String,
        endTime: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (startTime.isBlank() || endTime.isBlank()) return true
        val start = parseTimeMinutes(startTime) ?: return true
        val end = parseTimeMinutes(endTime) ?: return true
        val current = currentMinutesOfDay(nowMs)
        return if (start <= end) {
            current in start..end
        } else {
            current >= start || current <= end
        }
    }

    fun formatDateTimeDhaka(millis: Long): String {
        if (millis <= 0L) return "Recently"
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).apply {
            timeZone = DHAKA_TIMEZONE
        }
        return "${sdf.format(Date(millis))} (Dhaka)"
    }

    fun formatReadableDate(dateKey: String): String {
        val parsed = parseDateKey(dateKey) ?: return dateKey
        val sdf = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).apply {
            timeZone = DHAKA_TIMEZONE
        }
        return sdf.format(parsed)
    }

    fun parseDateKey(dateKey: String): Date? {
        return runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = DHAKA_TIMEZONE
                isLenient = false
            }.parse(dateKey)
        }.getOrNull()
    }

    fun dateKeyFor(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
        val cal = Calendar.getInstance(DHAKA_TIMEZONE).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
        }
        return todayDateKey(cal.timeInMillis)
    }

    fun upcomingDateKeys(days: Int = 7): List<String> {
        val cal = Calendar.getInstance(DHAKA_TIMEZONE)
        return (0 until days).map { offset ->
            val copy = cal.clone() as Calendar
            copy.add(Calendar.DAY_OF_YEAR, offset)
            todayDateKey(copy.timeInMillis)
        }
    }

    fun monthDaysGrid(year: Int, monthZeroBased: Int): List<String?> {
        val cal = Calendar.getInstance(DHAKA_TIMEZONE).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val result = MutableList<String?>(firstDayOffset) { null }
        for (day in 1..daysInMonth) {
            result.add(dateKeyFor(year, monthZeroBased, day))
        }
        return result
    }

    fun currentYearMonthDhaka(): Pair<Int, Int> {
        val cal = Calendar.getInstance(DHAKA_TIMEZONE)
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun monthTitle(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance(DHAKA_TIMEZONE).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.US).apply {
            timeZone = DHAKA_TIMEZONE
        }
        return sdf.format(cal.time)
    }
}
