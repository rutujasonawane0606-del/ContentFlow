package com.contentflow.app.platform

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitWeekday
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970

actual object PlatformTime {
    private val calendar: NSCalendar get() = NSCalendar.currentCalendar

    actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

    actual fun toDateParts(millis: Long): DateParts {
        val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
        val units = NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay or
            NSCalendarUnitHour or NSCalendarUnitMinute
        val comp = calendar.components(units, fromDate = date)
        return DateParts(
            year = comp.year.toInt(),
            month = comp.month.toInt(),
            day = comp.day.toInt(),
            hour = comp.hour.toInt(),
            minute = comp.minute.toInt()
        )
    }

    actual fun toEpochMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        val comp = NSDateComponents().apply {
            this.year = year.toLong()
            this.month = month.toLong()
            this.day = day.toLong()
            this.hour = hour.toLong()
            this.minute = minute.toLong()
        }
        val date = calendar.dateFromComponents(comp) ?: NSDate()
        return (date.timeIntervalSince1970 * 1000.0).toLong()
    }

    actual fun startOfTodayMillis(): Long {
        val nowParts = toDateParts(currentTimeMillis())
        return toEpochMillis(nowParts.year, nowParts.month, nowParts.day, 0, 0)
    }

    actual fun daysInMonth(year: Int, month: Int): Int {
        val comp = NSDateComponents().apply {
            this.year = year.toLong()
            this.month = month.toLong()
            this.day = 1
        }
        val date = calendar.dateFromComponents(comp) ?: NSDate()
        val range = calendar.rangeOfUnit(NSCalendarUnitDay, inUnit = NSCalendarUnitMonth, forDate = date)
        return range.length.toInt()
    }

    actual fun firstDayOfWeekOfMonth(year: Int, month: Int): Int {
        val comp = NSDateComponents().apply {
            this.year = year.toLong()
            this.month = month.toLong()
            this.day = 1
        }
        val date = calendar.dateFromComponents(comp) ?: NSDate()
        val weekday = calendar.component(NSCalendarUnitWeekday, fromDate = date).toInt() // 1=Sun..7=Sat
        return if (weekday == 1) 7 else weekday - 1
    }
}
