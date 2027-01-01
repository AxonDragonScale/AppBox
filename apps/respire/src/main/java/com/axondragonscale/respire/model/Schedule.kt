package com.axondragonscale.respire.model

import com.axondragonscale.commons.formatHourMinute
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable

internal const val MINUTES_PER_DAY = 24 * 60
internal const val MINUTES_PER_HOUR = 60

/** The days of the week, Monday first. */
@Serializable
enum class Weekday(val shortLabel: String, val fullLabel: String) {
    MONDAY("Mon", "Monday"),
    TUESDAY("Tue", "Tuesday"),
    WEDNESDAY("Wed", "Wednesday"),
    THURSDAY("Thu", "Thursday"),
    FRIDAY("Fri", "Friday"),
    SATURDAY("Sat", "Saturday"),
    SUNDAY("Sun", "Sunday"),
    ;

    /** The day before this one. */
    val previous: Weekday get() = entries[(ordinal + entries.size - 1) % entries.size]

    /** The day after this one, whose start closes this day's night. */
    val next: Weekday get() = entries[(ordinal + 1) % entries.size]

    companion object {
        val WEEKDAYS: Set<Weekday> = linkedSetOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)
        val WEEKEND: Set<Weekday> = linkedSetOf(SATURDAY, SUNDAY)
        val ALL: Set<Weekday> = entries.toSet()

        fun of(date: LocalDate): Weekday = entries[date.dayOfWeek.ordinal]
        fun of(dayOfWeek: DayOfWeek): Weekday = entries[dayOfWeek.ordinal]
    }
}

/** Which phase the clock is in; nothing fires outside Day. */
enum class Mode(val label: String) {
    DAY("Day"),
    NIGHT("Night"),
}

/** A day's start and end on the clock; equal times mean a full 24-hour day. */
@Serializable
data class DayHours(
    val start: LocalTime,
    val end: LocalTime,
) {
    val lengthMinutes: Int get() = start.minutesUntil(end)
    val isFullDay: Boolean get() = start == end

    /** An end at or before the start runs past midnight (a full day included). */
    val runsPastMidnight: Boolean get() = end <= start

    /** Whether the clock time [time] occurs inside this day's span; a full day holds every time. */
    fun contains(time: LocalTime): Boolean {
        val length = lengthMinutes
        if (length >= MINUTES_PER_DAY) return true
        val offset = (time.minutesOfDay() - start.minutesOfDay()).mod(MINUTES_PER_DAY)
        return offset < length
    }

    fun withStart(time: LocalTime): DayHours = copy(start = time)
    fun withEnd(time: LocalTime): DayHours = copy(end = time)

    val line: String
        get() = "${start.formatHourMinute()}–${end.formatHourMinute()}" +
            if (runsPastMidnight) " next\u00A0day" else ""

    companion object {
        val Default: DayHours = DayHours(start = LocalTime(8, 0), end = LocalTime(0, 0))
    }
}

/**
 * The seven-day timetable: one default day-hours pair for every day plus optional per-day custom
 * overrides. Days without an override inherit [default]. Old serialized timetables with a `days`
 * map decode cleanly through [default] and [overrides] defaults (unknown keys ignored).
 */
@Serializable
data class Timetable(
    val default: DayHours = DayHours.Default,
    val overrides: Map<Weekday, DayHours> = emptyMap(),
) {
    /** The effective hours for [weekday]: its override when present, otherwise the default. */
    operator fun get(weekday: Weekday): DayHours = overrides[weekday] ?: default

    fun hasOverride(weekday: Weekday): Boolean = weekday in overrides

    val hasOverrides: Boolean get() = overrides.isNotEmpty()

    fun withDefaultHours(hours: DayHours): Timetable = copy(default = hours)

    fun withDefault(start: LocalTime, end: LocalTime): Timetable =
        copy(default = DayHours(start, end))

    fun withOverride(weekday: Weekday, hours: DayHours): Timetable =
        copy(overrides = overrides + (weekday to hours))

    fun withHours(weekday: Weekday, start: LocalTime, end: LocalTime): Timetable =
        withOverride(weekday, DayHours(start, end))

    fun withoutOverride(weekday: Weekday): Timetable =
        if (weekday in overrides) copy(overrides = overrides - weekday) else this

    val isDefault: Boolean get() = overrides.isEmpty()

    companion object {
        val Default: Timetable = Timetable()
    }
}

/**
 * A derived phase span anchored to a weekday's calendar midnight. [startOffsetMinutes] may exceed
 * a day for windows that fall on the next day; [lengthMinutes] is always positive for a span.
 */
data class PhaseSpan(
    val startOffsetMinutes: Int,
    val lengthMinutes: Int,
) {
    val isEmpty: Boolean get() = lengthMinutes <= 0
    val startsNextDay: Boolean get() = startOffsetMinutes >= MINUTES_PER_DAY
    val extendsNextDay: Boolean get() = startOffsetMinutes + lengthMinutes >= MINUTES_PER_DAY

    val start: LocalTime get() = clockOf(startOffsetMinutes)
    val end: LocalTime get() = clockOf(startOffsetMinutes + lengthMinutes)

    fun startAt(anchorDate: LocalDate): LocalDateTime =
        LocalDateTime(anchorDate, LocalTime(0, 0)).plusMinutesLocal(startOffsetMinutes)

    fun endAt(anchorDate: LocalDate): LocalDateTime =
        LocalDateTime(anchorDate, LocalTime(0, 0)).plusMinutesLocal(startOffsetMinutes + lengthMinutes)

    fun contains(anchorDate: LocalDate, at: LocalDateTime): Boolean =
        lengthMinutes > 0 && at >= startAt(anchorDate) && at < endAt(anchorDate)
}

/** Everything derived for one weekday: its phase spans and effective wind-down time. */
data class WeekdayRhythm(
    val weekday: Weekday,
    val hours: DayHours,
    val day: PhaseSpan,
    val night: PhaseSpan?,
    val windDown: LocalTime,
    val windDownOffsetMinutes: Int,
    val windDownFallsBack: Boolean,
) {
    fun windDownAt(anchorDate: LocalDate): LocalDateTime =
        LocalDateTime(anchorDate, LocalTime(0, 0)).plusMinutesLocal(windDownOffsetMinutes)
}

/** A group of weekdays sharing the same effective start and end, for summary bars and rows. */
data class DayGroup(
    val label: String,
    val weekdays: List<Weekday>,
    val start: LocalTime,
    val end: LocalTime,
) {
    val hours: DayHours get() = DayHours(start, end)
    val wrapsPastMidnight: Boolean get() = end <= start
    val line: String
        get() = "$label ${start.formatHourMinute()}–${end.formatHourMinute()}" +
            if (wrapsPastMidnight) " next\u00A0day" else ""
}

/** One derived row of "What this sets": its label, value lines and optional note. */
data class PhaseRow(
    val label: String,
    val lines: List<String>,
    val note: String? = null,
)

/** Derived weekly shape for the summary card. */
data class WeekSummary(
    val groups: List<DayGroup>,
    val rows: List<PhaseRow>,
)

/**
 * The derived schedule for a [Timetable] and optional wind-down clock override. Day runs from the
 * weekday's start to its end (wrapping past midnight, equal = 24 h); Night runs from that day's
 * end until one hour before the next day's start. Night wins when spans meet.
 */
class Schedule(
    val timetable: Timetable,
    val windDownOverride: LocalTime? = null,
) {
    private val rhythmsByWeekday: Map<Weekday, WeekdayRhythm> =
        Weekday.entries.associateWith { deriveRhythm(it, timetable, windDownOverride) }

    val rhythms: Map<Weekday, WeekdayRhythm> get() = rhythmsByWeekday

    fun rhythm(weekday: Weekday): WeekdayRhythm = rhythmsByWeekday.getValue(weekday)

    fun rhythm(date: LocalDate): WeekdayRhythm = rhythm(Weekday.of(date))

    /** The phase at [at]; Night wins over Day. Null in the hour before a day starts. */
    fun modeAt(at: LocalDateTime): Mode? {
        val anchors = listOf(at.date.minus(1, DateTimeUnit.DAY), at.date)
        if (anchors.any { anchor -> rhythm(anchor).night?.contains(anchor, at) == true }) return Mode.NIGHT
        if (anchors.any { anchor -> rhythm(anchor).day.contains(anchor, at) }) return Mode.DAY
        return null
    }

    fun modeAt(date: LocalDate, time: LocalTime): Mode? = modeAt(LocalDateTime(date, time))

    /** Derived summary; Wind-down is omitted for the Schedule editor. */
    fun summary(includeWindDown: Boolean = true): WeekSummary {
        val groups = timetable.timeGroups()
        val rows = buildList {
            add(dayRow())
            add(nightRow())
            if (includeWindDown) add(windDownRow())
        }
        return WeekSummary(groups = groups, rows = rows)
    }

    private fun dayRow(): PhaseRow {
        val entries = Weekday.entries.map { weekday ->
            weekday to windowText(rhythm(weekday).day)
        }
        val lines = groupKeys(entries).map { (days, key) -> "${weekdayGroupLabel(days)} $key" }
        return PhaseRow("Day", lines)
    }

    private fun nightRow(): PhaseRow {
        val entries = Weekday.entries.map { weekday ->
            val night = rhythm(weekday).night
            weekday to night?.let { "${it.start.formatHourMinute()}–${it.end.formatHourMinute()}" }
        }
        if (entries.all { it.second == null }) {
            val allFullDay = Weekday.entries.all { rhythm(it).hours.isFullDay }
            return PhaseRow("Night", listOf(if (allFullDay) "None · 24-hour day" else "None"))
        }
        val lines = groupRuns(entries.map { (weekday, value) -> weekday to (value ?: "None") })
            .map { (days, value) -> "${weekdayGroupLabel(days)} $value" }
        return PhaseRow("Night", lines)
    }

    private fun windDownRow(): PhaseRow {
        val entries = Weekday.entries.map { weekday ->
            weekday to rhythm(weekday).windDown.formatHourMinute()
        }
        val lines = groupKeys(entries).map { (days, time) -> "${weekdayGroupLabel(days)} $time" }
        val note = if (windDownOverride == null) {
            "30\u00A0min before each day's end."
        } else {
            "On shorter days, 30\u00A0min before day end."
        }
        return PhaseRow("Wind-down", lines, note)
    }

    private fun windowText(span: PhaseSpan): String =
        "${span.start.formatHourMinute()}–${span.end.formatHourMinute()}" +
            if (span.extendsNextDay) " next\u00A0day" else ""
}

/** Groups weekdays by identical effective start and end, in Monday-first order. */
fun Timetable.timeGroups(): List<DayGroup> {
    val map = LinkedHashMap<Pair<LocalTime, LocalTime>, MutableList<Weekday>>()
    Weekday.entries.forEach { weekday ->
        val hours = this[weekday]
        map.getOrPut(hours.start to hours.end) { mutableListOf() }.add(weekday)
    }
    return map.map { (hours, days) ->
        DayGroup(
            label = weekdayGroupLabel(days),
            weekdays = days,
            start = hours.first,
            end = hours.second,
        )
    }
}

/**
 * Schedule row lines: the default hours line plus one line per custom-override group, e.g.
 * "Every day 08:00–00:00 next day", then "Sat 10:00–02:00 next day".
 */
fun Timetable.timeSummaryLines(): List<String> = buildList {
    add("Every\u00A0day ${default.line}")
    val byHours = LinkedHashMap<DayHours, MutableList<Weekday>>()
    Weekday.entries.forEach { weekday ->
        val hours = overrides[weekday] ?: return@forEach
        byHours.getOrPut(hours) { mutableListOf() }.add(weekday)
    }
    byHours.forEach { (hours, days) ->
        add("${weekdayGroupLabel(days)} ${hours.line}")
    }
}

/** "Every day", "Mon–Fri", "Sat–Sun", "Sun", or "Mon, Wed, Fri". */
fun weekdayGroupLabel(days: List<Weekday>): String {
    val ordered = Weekday.entries.filter { it in days }
    if (ordered.isEmpty()) return ""
    if (ordered.size == Weekday.entries.size) return "Every\u00A0day"
    val runs = mutableListOf<MutableList<Weekday>>()
    ordered.forEach { weekday ->
        val last = runs.lastOrNull()?.lastOrNull()
        if (last != null && last.ordinal + 1 == weekday.ordinal) {
            runs.last().add(weekday)
        } else {
            runs.add(mutableListOf(weekday))
        }
    }
    return runs.joinToString(", ") { run ->
        when (run.size) {
            1 -> run.first().shortLabel
            else -> "${run.first().shortLabel}–${run.last().shortLabel}"
        }
    }
}

private fun deriveRhythm(
    weekday: Weekday,
    timetable: Timetable,
    windDownOverride: LocalTime?,
): WeekdayRhythm {
    val hours = timetable[weekday]
    val startMin = hours.start.minutesOfDay()
    val length = hours.lengthMinutes
    val dayEndOffset = startMin + length
    val daySpan = PhaseSpan(startMin, length)

    // Night after this weekday: from this day's end until one hour before the next day's start.
    val nightEndOffset = MINUTES_PER_DAY + timetable[weekday.next].start.minutesOfDay() - MINUTES_PER_HOUR
    val nightLength = nightEndOffset - dayEndOffset
    val nightSpan = if (nightLength > 0) PhaseSpan(dayEndOffset, nightLength) else null

    // A chosen clock time applies only when this day's Day window contains it; else 30 min before end.
    val chosen = windDownOverride
    val includesChosen = chosen != null && hours.contains(chosen)
    val windDownOffset = if (chosen != null && includesChosen) {
        val chosenOffset = (chosen.minutesOfDay() - startMin).mod(MINUTES_PER_DAY)
        startMin + chosenOffset
    } else {
        dayEndOffset - 30
    }

    return WeekdayRhythm(
        weekday = weekday,
        hours = hours,
        day = daySpan,
        night = nightSpan,
        windDown = clockOf(windDownOffset),
        windDownOffsetMinutes = windDownOffset,
        windDownFallsBack = windDownOverride != null && !includesChosen,
    )
}

private fun groupKeys(entries: List<Pair<Weekday, String>>): List<Pair<List<Weekday>, String>> {
    val map = LinkedHashMap<String, MutableList<Weekday>>()
    entries.forEach { (weekday, key) ->
        map.getOrPut(key) { mutableListOf() }.add(weekday)
    }
    return map.map { (key, days) -> days to key }
}

/** Groups only adjacent weekdays with the same key, keeping honest week runs (Night rows). */
private fun groupRuns(entries: List<Pair<Weekday, String>>): List<Pair<List<Weekday>, String>> {
    val result = mutableListOf<Pair<MutableList<Weekday>, String>>()
    entries.forEach { (weekday, key) ->
        val last = result.lastOrNull()
        if (last != null && last.second == key) {
            last.first.add(weekday)
        } else {
            result.add(mutableListOf(weekday) to key)
        }
    }
    return result.map { (days, key) -> days to key }
}

internal fun clockOf(minutes: Int): LocalTime {
    val total = minutes.mod(MINUTES_PER_DAY)
    return LocalTime(total / 60, total % 60)
}

internal fun LocalDateTime.plusMinutesLocal(minutes: Int): LocalDateTime {
    val total = time.minutesOfDay() + minutes
    val days = Math.floorDiv(total, MINUTES_PER_DAY)
    val rem = Math.floorMod(total, MINUTES_PER_DAY)
    return LocalDateTime(date.plus(days, DateTimeUnit.DAY), LocalTime(rem / 60, rem % 60))
}

internal fun LocalTime.minutesOfDay(): Int = hour * 60 + minute

/** Minutes from this time to [end], counting a full day when they are the same time. */
internal fun LocalTime.minutesUntil(end: LocalTime): Int =
    (end.minutesOfDay() - minutesOfDay()).mod(MINUTES_PER_DAY).let { if (it == 0) MINUTES_PER_DAY else it }

internal fun LocalTime.shiftMinutes(minutes: Int): LocalTime = clockOf(minutesOfDay() + minutes)
