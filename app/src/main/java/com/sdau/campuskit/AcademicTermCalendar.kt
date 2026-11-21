package com.sdau.campuskit

import java.util.Calendar
import java.time.LocalDate

internal object AcademicTermCalendar {
    const val OFFICIAL_TERM = "2026-2027-1"

    fun startDate(term: String): Calendar = Calendar.getInstance().apply {
        // Start dates belong to the server ([SchoolCalendarConfig]). The branch
        // below only runs before the first successful sync, or for a term the
        // server has not announced yet.
        val remote = SchoolCalendarConfig.termStart(term)
        if (remote != null) {
            set(remote.year, remote.monthValue - 1, remote.dayOfMonth, 0, 0, 0)
        } else {
            val parts = term.split("-")
            val startYear = parts.firstOrNull()?.toIntOrNull() ?: get(Calendar.YEAR)
            if (parts.getOrNull(2) == "2") {
                set(startYear + 1, Calendar.FEBRUARY, 1, 0, 0, 0)
            } else {
                set(startYear, Calendar.SEPTEMBER, 1, 0, 0, 0)
            }
            while (get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        set(Calendar.MILLISECOND, 0)
    }

    // Compare calendar dates, not elapsed milliseconds: midnight milliseconds and
    // daylight-saving changes must not move the start of a teaching week.
    fun weekForDate(term: String, now: Calendar = Calendar.getInstance()): Int {
        val days = daysFromStart(term, now)
        return if (days < 0) 0 else (days / 7 + 1).coerceIn(1, 20).toInt()
    }

    fun weekForLocalDate(term: String, date: LocalDate): Int? {
        val start = startDate(term)
        val startLocalDate = LocalDate.of(
            start.get(Calendar.YEAR),
            start.get(Calendar.MONTH) + 1,
            start.get(Calendar.DAY_OF_MONTH)
        )
        val days = date.toEpochDay() - startLocalDate.toEpochDay()
        return if (days < 0) null else (days / 7 + 1).toInt()
    }

    fun daysUntilStart(term: String, now: Calendar = Calendar.getInstance()): Int =
        (-daysFromStart(term, now)).coerceAtLeast(0).toInt()

    private fun daysFromStart(term: String, now: Calendar): Long {
        fun Calendar.epochDay(): Long = LocalDate.of(
            get(Calendar.YEAR), get(Calendar.MONTH) + 1, get(Calendar.DAY_OF_MONTH)
        ).toEpochDay()
        return now.epochDay() - startDate(term).epochDay()
    }

    fun currentTerm(now: Calendar = Calendar.getInstance()): String {
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH) + 1
        val day = now.get(Calendar.DAY_OF_MONTH)
        return when {
            month > 7 || (month == 7 && day >= 20) -> "$year-${year + 1}-1"
            month > 2 || (month == 2 && day >= 16) -> "${year - 1}-$year-2"
            else -> "${year - 1}-$year-1"
        }
    }

    fun nextTerm(term: String): String {
        val parts = term.split("-")
        if (parts.size != 3) return term
        val start = parts[0].toIntOrNull() ?: return term
        return if (parts[2] == "1") {
            "$start-${start + 1}-2"
        } else {
            "${start + 1}-${start + 2}-1"
        }
    }

    fun order(term: String): Int {
        val parts = term.split("-")
        val start = parts.getOrNull(0)?.toIntOrNull() ?: return Int.MIN_VALUE
        val semester = parts.getOrNull(2)?.toIntOrNull() ?: return Int.MIN_VALUE
        return start * 2 + semester - 1
    }

    fun termsForAccount(
        account: String,
        now: Calendar = Calendar.getInstance()
    ): List<String>? {
        val current = currentTerm(now)
        val currentStartYear = current.substringBefore('-').toIntOrNull()
            ?: now.get(Calendar.YEAR)
        val enrollmentYear = account.take(4).toIntOrNull()
            ?.takeIf { it in 2000..currentStartYear }
            ?: return null
        val lastUndergraduateTerm = "${enrollmentYear + 3}-${enrollmentYear + 4}-2"
        val lastAvailableOrder = minOf(order(current), order(lastUndergraduateTerm))
        val result = mutableListOf<String>()
        var term = "$enrollmentYear-${enrollmentYear + 1}-1"
        while (result.size < 8 && order(term) <= lastAvailableOrder) {
            result += term
            val next = nextTerm(term)
            if (next == term) break
            term = next
        }
        return result.takeIf { it.isNotEmpty() }
    }

    /**
     * Terms from the enrolment year through the current academic year, both semesters of each
     * year. Later years have no start date yet, so they are deliberately omitted. A very old
     * stored id is clamped to four academic years, the undergraduate span.
     */
    fun termsUpToCurrentYear(
        account: String,
        now: Calendar = Calendar.getInstance()
    ): List<String>? {
        val currentStartYear = currentTerm(now).substringBefore('-').toIntOrNull()
            ?: now.get(Calendar.YEAR)
        val enrollmentYear = account.trim().take(4).toIntOrNull()
            ?.takeIf { it in 2000..currentStartYear }
            ?: return null
        val firstYear = maxOf(enrollmentYear, currentStartYear - 3)
        val result = mutableListOf<String>()
        for (year in firstYear..currentStartYear) {
            result += "$year-${year + 1}-1"
            result += "$year-${year + 1}-2"
        }
        return result
    }

    fun availableTerms(
        account: String? = null,
        now: Calendar = Calendar.getInstance()
    ): List<String> {
        account?.let { termsForAccount(it, now) }?.let { return it }
        val current = currentTerm(now)
        val result = mutableListOf<String>()
        var term = if (order(current) < order(OFFICIAL_TERM)) current else OFFICIAL_TERM
        while (order(term) <= order(current)) {
            result += term
            val next = nextTerm(term)
            if (next == term) break
            term = next
        }
        return result.takeLast(8)
    }

    fun latestTermForAccount(
        account: String,
        now: Calendar = Calendar.getInstance()
    ): String {
        val current = currentTerm(now)
        val currentStartYear = current.substringBefore('-').toIntOrNull() ?: return current
        val enrollmentYear = account.take(4).toIntOrNull()
            ?.takeIf { it in 2000..currentStartYear }
            ?: return current
        val lastUndergraduateTerm = "${enrollmentYear + 3}-${enrollmentYear + 4}-2"
        return if (order(current) > order(lastUndergraduateTerm)) {
            lastUndergraduateTerm
        } else {
            current
        }
    }
}
