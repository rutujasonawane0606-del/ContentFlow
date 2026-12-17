package com.contentflow.app.platform

data class DateParts(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..31
    val hour: Int,  // 0..23
    val minute: Int // 0..59
) {
    val monthKey: Int get() = year * 100 + month
    val dayKey: Int get() = year * 10000 + month * 100 + day
}

expect object PlatformTime {
    fun currentTimeMillis(): Long
    fun toDateParts(millis: Long): DateParts
    fun toEpochMillis(year: Int, month: Int, day: Int, hour: Int = 9, minute: Int = 0): Long
    fun startOfTodayMillis(): Long
    fun daysInMonth(year: Int, month: Int): Int
    /**
     * Returns 1 for Monday .. 7 for Sunday
     */
    fun firstDayOfWeekOfMonth(year: Int, month: Int): Int
}

object DateFormatter {
    private val monthNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    private val fullMonthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun formatDate(millis: Long): String {
        val parts = PlatformTime.toDateParts(millis)
        val monthLabel = monthNames.getOrElse(parts.month - 1) { "Jan" }
        return "${parts.day.toString().padStart(2, '0')} $monthLabel ${parts.year}"
    }

    fun formatDateTime(millis: Long): String {
        val parts = PlatformTime.toDateParts(millis)
        val monthLabel = monthNames.getOrElse(parts.month - 1) { "Jan" }
        val hh = parts.hour.toString().padStart(2, '0')
        val mm = parts.minute.toString().padStart(2, '0')
        return "${parts.day.toString().padStart(2, '0')} $monthLabel, $hh:$mm"
    }

    fun formatTime(millis: Long): String {
        val parts = PlatformTime.toDateParts(millis)
        val hh = parts.hour.toString().padStart(2, '0')
        val mm = parts.minute.toString().padStart(2, '0')
        return "$hh:$mm"
    }

    fun formatTime12Hour(millis: Long): String {
        val parts = PlatformTime.toDateParts(millis)
        val amPm = if (parts.hour < 12) "AM" else "PM"
        val hour12 = when {
            parts.hour == 0 -> 12
            parts.hour > 12 -> parts.hour - 12
            else -> parts.hour
        }
        val hh = hour12.toString().padStart(2, '0')
        val mm = parts.minute.toString().padStart(2, '0')
        return "$hh:$mm $amPm"
    }

    fun formatMonthYear(year: Int, month: Int): String {
        val monthLabel = fullMonthNames.getOrElse(month - 1) { "January" }
        return "$monthLabel $year"
    }
}
