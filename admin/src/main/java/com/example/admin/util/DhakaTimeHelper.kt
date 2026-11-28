package com.example.admin.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DhakaTimeHelper {

    val DHAKA_TIMEZONE: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

    fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = DHAKA_TIMEZONE
        }
        return sdf.format(Date(nowMs))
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
