package com.sdau.campuskit

import java.util.Calendar

/**
 * Dates that hide scheduled classes without changing teaching-week numbers.
 *
 * May 1-5 and Oct 1-7 keep the same calendar dates every year, so they stay
 * here. Every other holiday (New Year, Mid-Autumn, campus-specific breaks) is
 * published by the server and read from [SchoolCalendarConfig], which means a
 * moved holiday no longer needs an app update.
 */
internal object CampusHolidayCalendar {
    fun isHoliday(date: Calendar): Boolean {
        val month = date.get(Calendar.MONTH) + 1
        val day = date.get(Calendar.DAY_OF_MONTH)
        if (month == 5 && day in 1..5) return true
        if (month == 10 && day in 1..7) return true
        return SchoolCalendarConfig.isRemoteHoliday(date)
    }
}
