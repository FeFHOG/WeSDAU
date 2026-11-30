package com.sdau.campuskit

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Calendar

/** Term start dates and movable holidays loaded from local preferences. */
internal data class SchoolCalendarSnapshot(
    val terms: Map<String, LocalDate> = emptyMap(),
    val holidays: Set<LocalDate> = emptySet()
)

/**
 * Owns the local school calendar cache and user-edited term start dates.
 *
 * Everything that decides "which week is it" reads this process-wide snapshot:
 * the schedule UI, the widget, the reminder alarm and the score worker. No
 * network requests are performed; if no cached or manual date exists for a term,
 * callers fall back to the term-start heuristic in [AcademicTermCalendar].
 */
internal object SchoolCalendarConfig {
    private const val PREFS_NAME = "school_calendar_config"
    private const val KEY_RAW = "raw_text"
    private const val KEY_LOCAL_TERMS = "local_terms"

    @Volatile
    private var snapshot: SchoolCalendarSnapshot? = null

    /** Dates the user fixed by hand; they win over any cached copy for that term. */
    @Volatile
    private var localTerms: Map<String, LocalDate> = emptyMap()

    @Volatile
    private var initialized = false

    /** Loads the cached copy. Called once per process before anything reads a week number. */
    fun initialize(context: Context) {
        if (initialized) return
        val preferences = preferences(context)
        val raw = preferences.getString(KEY_RAW, null).orEmpty()
        snapshot = if (raw.isBlank()) SchoolCalendarSnapshot() else SchoolCalendarParser.parse(raw)
        localTerms = decodeLocalTerms(preferences.getString(KEY_LOCAL_TERMS, null))
        initialized = true
    }

    /** Effective start date: a local correction first, then the cached snapshot value. */
    fun termStart(term: String): LocalDate? {
        val key = term.trim()
        return localTerms[key] ?: snapshot?.terms?.get(key)
    }

    fun cloudTermStart(term: String): LocalDate? = snapshot?.terms?.get(term.trim())

    fun localTermStart(term: String): LocalDate? = localTerms[term.trim()]

    /** Every term this device knows about, from the cache and from manual entries. */
    fun knownTerms(): Set<String> = LinkedHashSet<String>().apply {
        addAll(snapshot?.terms?.keys.orEmpty())
        addAll(localTerms.keys)
    }

    /** Stores (or clears, with a null value) the terms the user edited. */
    fun saveLocalTerms(context: Context, changes: Map<String, LocalDate?>) {
        if (changes.isEmpty()) return
        val updated = LinkedHashMap(localTerms)
        changes.forEach { (rawTerm, date) ->
            val term = rawTerm.trim()
            if (term.isEmpty()) return@forEach
            if (date == null) updated.remove(term) else updated[term] = date
        }
        localTerms = updated
        preferences(context).edit()
            .putString(KEY_LOCAL_TERMS, encodeLocalTerms(updated))
            .apply()
    }

    fun isRemoteHoliday(date: Calendar): Boolean {
        val current = snapshot ?: return false
        if (current.holidays.isEmpty()) return false
        return LocalDate.of(
            date.get(Calendar.YEAR),
            date.get(Calendar.MONTH) + 1,
            date.get(Calendar.DAY_OF_MONTH)
        ) in current.holidays
    }

    private fun preferences(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun encodeLocalTerms(terms: Map<String, LocalDate>): String {
        val json = JSONObject()
        terms.forEach { (term, date) -> json.put(term, date.toString()) }
        return json.toString()
    }

    private fun decodeLocalTerms(raw: String?): Map<String, LocalDate> {
        if (raw.isNullOrBlank()) return emptyMap()
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val terms = LinkedHashMap<String, LocalDate>()
        json.keys().forEach { term ->
            runCatching { LocalDate.parse(json.optString(term, "")) }
                .getOrNull()
                ?.let { terms[term] = it }
        }
        return terms
    }
}

/**
 * Parses the server's calendar document.
 *
 * Both the current line-oriented format and a JSON variant are accepted, so the
 * file can be converted later without shipping a new APK. Holiday names are
 * ignored on purpose: only the dates matter, and the UI never displays them.
 */
internal object SchoolCalendarParser {
    private const val SECTION_TERMS = "terms"
    private const val SECTION_HOLIDAYS = "holidays"
    private const val MAX_RANGE_DAYS = 60L

    private val termPattern = Regex("""\d{4}-\d{4}-[12]""")
    private val datePattern = Regex("""(\d{4})\s*[-/.]\s*(\d{1,2})\s*[-/.]\s*(\d{1,2})""")
    private val rangeMarkers = charArrayOf('~', '～', '—', '–', '至', '到')
    private val fieldSeparators = charArrayOf(',', ':', ';', '，', '：', '、', '|')

    fun parse(text: String): SchoolCalendarSnapshot {
        val cleaned = text.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) return SchoolCalendarSnapshot()
        return if (cleaned.startsWith("{")) parseJson(cleaned) else parseSections(cleaned)
    }

    private fun parseSections(text: String): SchoolCalendarSnapshot {
        val terms = LinkedHashMap<String, LocalDate>()
        val holidays = LinkedHashSet<LocalDate>()
        var section = ""
        text.lineSequence().forEach { rawLine ->
            val line = rawLine.trim().trimEnd(';').trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) return@forEach
            if (line.startsWith("[") && line.endsWith("]")) {
                section = sectionOf(line.substring(1, line.length - 1))
                return@forEach
            }
            line.split(';').forEach { chunk ->
                val entry = chunk.trim()
                if (entry.isEmpty()) return@forEach
                when (section) {
                    SECTION_TERMS -> readTerm(entry, terms)
                    SECTION_HOLIDAYS -> readHoliday(entry, holidays)
                }
            }
        }
        return SchoolCalendarSnapshot(terms, holidays)
    }

    private fun sectionOf(name: String): String {
        val normalized = name.trim().lowercase()
        return when {
            normalized.startsWith("term") -> SECTION_TERMS
            // The published file spells this "hoildays"; accept either spelling.
            normalized.contains("hol") || normalized.contains("hoil") -> SECTION_HOLIDAYS
            else -> ""
        }
    }

    private fun readTerm(entry: String, destination: MutableMap<String, LocalDate>) {
        val term = termPattern.find(entry)?.value ?: return
        val afterTerm = entry.substring(entry.indexOf(term) + term.length)
        val start = firstDate(afterTerm) ?: return
        destination[term] = start
    }

    private fun readHoliday(entry: String, destination: MutableSet<LocalDate>) {
        // Keep each parsed date next to its match so a malformed row cannot
        // desynchronise the range detection below.
        val hits = datePattern.findAll(entry)
            .mapNotNull { match -> toDate(match)?.let { it to match } }
            .toList()
        if (hits.isEmpty()) return
        if (hits.size >= 2) {
            val first = hits[0].first
            val second = hits[1].first
            val between = entry.substring(
                hits[0].second.range.last + 1,
                hits[1].second.range.first
            )
            val explicitRange = between.any { it in rangeMarkers }
            // "2026-09-25:2026-09-27" and "2026-09-25,2026-09-26" mean a span,
            // but a year-apart pair must stay two single days.
            val implicitRange = hits.size == 2 &&
                between.none { !it.isWhitespace() && it !in fieldSeparators }
            val span = ChronoUnit.DAYS.between(first, second)
            if ((explicitRange || implicitRange) && span in 1..MAX_RANGE_DAYS) {
                addRange(first, second, destination)
                return
            }
        }
        destination.addAll(hits.map { it.first })
    }

    private fun parseJson(text: String): SchoolCalendarSnapshot {
        val root = runCatching { JSONObject(text) }.getOrNull()
            ?: return SchoolCalendarSnapshot()
        val terms = LinkedHashMap<String, LocalDate>()
        root.optJSONObject("terms")?.let { termJson ->
            termJson.keys().forEach { rawTerm ->
                val term = termPattern.find(rawTerm)?.value ?: return@forEach
                firstDate(termJson.optString(rawTerm, ""))?.let { terms[term] = it }
            }
        }
        val holidays = LinkedHashSet<LocalDate>()
        (root.optJSONArray("holidays") ?: root.optJSONArray("hoildays"))?.let { array ->
            for (index in 0 until array.length()) {
                when (val item = array.opt(index)) {
                    is String -> readHoliday(item, holidays)
                    is JSONObject -> {
                        val from = jsonDate(item, "from", "start", "date")
                        val to = jsonDate(item, "to", "end") ?: from
                        if (from != null && to != null) addRange(from, to, holidays)
                    }
                }
            }
        }
        return SchoolCalendarSnapshot(terms, holidays)
    }

    private fun jsonDate(item: JSONObject, vararg keys: String): LocalDate? {
        for (key in keys) {
            firstDate(item.optString(key, ""))?.let { return it }
        }
        return null
    }

    private fun addRange(from: LocalDate, to: LocalDate, destination: MutableSet<LocalDate>) {
        val start = if (from <= to) from else to
        val end = if (from <= to) to else from
        if (ChronoUnit.DAYS.between(start, end) > MAX_RANGE_DAYS) {
            destination.add(start)
            destination.add(end)
            return
        }
        var day = start
        while (!day.isAfter(end)) {
            destination.add(day)
            day = day.plusDays(1)
        }
    }

    private fun firstDate(text: String): LocalDate? =
        datePattern.find(text)?.let { toDate(it) }

    private fun toDate(match: MatchResult): LocalDate? {
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        if (year !in 2000..2100 || month !in 1..12 || day !in 1..31) return null
        return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }
}
