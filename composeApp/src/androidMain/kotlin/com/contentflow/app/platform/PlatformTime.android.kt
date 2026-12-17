package com.contentflow.app.platform

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

actual object PlatformTime {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    actual fun currentTimeMillis(): Long = System.currentTimeMillis()

    actual fun toDateParts(millis: Long): DateParts {
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), zone)
        return DateParts(
            year = dt.year,
            month = dt.monthValue,
            day = dt.dayOfMonth,
            hour = dt.hour,
            minute = dt.minute
        )
    }

    actual fun toEpochMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        val dt = LocalDateTime.of(year, month, day, hour, minute)
        return dt.atZone(zone).toInstant().toEpochMilli()
    }

    actual fun startOfTodayMillis(): Long {
        return LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    actual fun daysInMonth(year: Int, month: Int): Int {
        return YearMonth.of(year, month).lengthOfMonth()
    }

    actual fun firstDayOfWeekOfMonth(year: Int, month: Int): Int {
        return LocalDate.of(year, month, 1).dayOfWeek.value // 1=Mon .. 7=Sun
    }
}
