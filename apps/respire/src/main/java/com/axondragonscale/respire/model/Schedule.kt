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
internal const val SEAM_MINUTES = 18 * 60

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

    /** The day before this one, so a night window knows whose morning it covers. */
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

/** Which phase the clock is in; nothing fires outside all three. */
enum class Mode(val label: String) {
    DAY("Day"),
    EVENING("Evening"),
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
    val runsPastMidnight: Boolean get() = end <= start

    companion object {
        val Default: DayHours = DayHours(start = LocalTime(9, 0), end = LocalTime(22, 0))
    }
}

/** One weekday's timetable entry: its hours and whether it carries Reminders. */
@Serializable
data class DayTimetable(
    val start: LocalTime = LocalTime(9, 0),
    val end: LocalTime = LocalTime(22, 0),
    val reminders: Boolean = true,
) {
    val hours: DayHours get() = DayHours(start, end)
    val lengthMinutes: Int get() = start.minutesUntil(end)
    val isFullDay: Boolean get() = start == end
    val runsPastMidnight: Boolean get() = end <= start

    /** Whether the clock time [time] occurs inside this day's span; a full day holds every time. */
    fun contains(time: LocalTime): Boolean {
        val length = lengthMinutes
        if (length >= MINUTES_PER_DAY) return true
        val offset = (time.minutesOfDay() - start.minutesOfDay()).mod(MINUTES_PER_DAY)
        return offset < length
    }
}

/** The seven-day timetable. Missing weekdays fall back to that weekday's default. */
@Serializable
data class Timetable(
    val days: Map<Weekday, DayTimetable> = defaultDays(),
) {
    operator fun get(weekday: Weekday): DayTimetable = days[weekday] ?: defaultDay(weekday)

    fun withDay(weekday: Weekday, day: DayTimetable): Timetable = copy(days = days + (weekday to day))

    fun withHours(weekday: Weekday, start: LocalTime, end: LocalTime): Timetable =
        withDay(weekday, this[weekday].copy(start = start, end = end))

    fun withReminders(weekday: Weekday, enabled: Boolean): Timetable =
        withDay(weekday, this[weekday].copy(reminders = enabled))

    val reminderDays: Set<Weekday>
        get() = Weekday.entries.filterTo(linkedSetOf()) { this[it].reminders }

    val isDefault: Boolean
        get() = Weekday.entries.all { this[it] == defaultDay(it) }

    companion object {
        fun defaultDay(weekday: Weekday): DayTimetable = DayTimetable(
            start = LocalTime(9, 0),
            end = LocalTime(22, 0),
            reminders = weekday in Weekday.WEEKDAYS,
        )

        fun defaultDays(): Map<Weekday, DayTimetable> =
            Weekday.entries.associateWith { defaultDay(it) }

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
    val extendsNextDay: Boolean get() = startOffsetMinutes + lengthMinutes > MINUTES_PER_DAY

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
    val dayTimetable: DayTimetable,
    val day: PhaseSpan?,
    val evening: PhaseSpan?,
    val night: PhaseSpan?,
    val windDown: LocalTime,
    val windDownOffsetMinutes: Int,
    val windDownFallsBack: Boolean,
) {
    fun windDownAt(anchorDate: LocalDate): LocalDateTime =
        LocalDateTime(anchorDate, LocalTime(0, 0)).plusMinutesLocal(windDownOffsetMinutes)
}

/** A group of weekdays sharing the same start and end, for the Schedule row and summary bars. */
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
            if (wrapsPastMidnight) " next day" else ""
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
 * The derived schedule for a [Timetable] and chosen wind-down time. The 18:00 seam is fixed; Night
 * always wins when spans meet.
 */
class Schedule(
    val timetable: Timetable,
    val windDownTime: LocalTime = LocalTime(21, 30),
) {
    private val rhythmsByWeekday: Map<Weekday, WeekdayRhythm> =
        Weekday.entries.associateWith { deriveRhythm(it, timetable, windDownTime) }

    val rhythms: Map<Weekday, WeekdayRhythm> get() = rhythmsByWeekday

    fun rhythm(weekday: Weekday): WeekdayRhythm = rhythmsByWeekday.getValue(weekday)

    fun rhythm(date: LocalDate): WeekdayRhythm = rhythm(Weekday.of(date))

    /** The phase at [at]; Night wins over Day and Evening. */
    fun modeAt(at: LocalDateTime): Mode? {
        val anchors = listOf(at.date.minus(1, DateTimeUnit.DAY), at.date)
        if (anchors.any { anchor -> rhythm(anchor).night?.contains(anchor, at) == true }) return Mode.NIGHT
        if (anchors.any { anchor -> rhythm(anchor).day?.contains(anchor, at) == true }) return Mode.DAY
        if (anchors.any { anchor -> rhythm(anchor).evening?.contains(anchor, at) == true }) return Mode.EVENING
        return null
    }

    fun modeAt(date: LocalDate, time: LocalTime): Mode? = modeAt(LocalDateTime(date, time))

    /** Derived summary; Wind-down is omitted for the Schedule editor. */
    fun summary(includeWindDown: Boolean = true): WeekSummary {
        val groups = timetable.timeGroups()
        val rows = buildList {
            add(dayRow())
            add(eveningRow())
            add(nightRow())
            if (includeWindDown) add(windDownRow())
        }
        return WeekSummary(groups = groups, rows = rows)
    }

    private fun dayRow(): PhaseRow {
        val entries = Weekday.entries.map { weekday ->
            val rhythm = rhythm(weekday)
            val key = when {
                !rhythm.dayTimetable.reminders -> "no reminders"
                rhythm.day == null -> "no Day"
                else -> windowText(rhythm.day)
            }
            weekday to key
        }
        val lines = groupKeys(entries).map { (days, key) -> "${weekdayGroupLabel(days)} $key" }
        return PhaseRow("Day", lines)
    }

    private fun eveningRow(): PhaseRow {
        val entries = Weekday.entries.map { weekday ->
            weekday to (rhythm(weekday).evening?.let(::windowText) ?: "None")
        }
        val lines = if (entries.all { it.second == "None" }) {
            listOf("None")
        } else {
            groupKeys(entries).map { (days, value) -> "${weekdayGroupLabel(days)} $value" }
        }
        return PhaseRow("Evening", lines)
    }

    private fun nightRow(): PhaseRow {
        val entries = Weekday.entries.map { weekday ->
            val night = rhythm(weekday).night
            weekday to night?.let { "${it.start.formatHourMinute()}–${it.end.formatHourMinute()}" }
        }
        if (entries.all { it.second == null }) {
            val allFullDay = Weekday.entries.all { rhythm(it).dayTimetable.isFullDay }
            return PhaseRow("Night", listOf(if (allFullDay) "None · 24-hour day" else "None"))
        }
        val lines = groupKeys(entries.map { (weekday, value) -> weekday to (value ?: "None") })
            .map { (days, value) -> "${weekdayGroupLabel(days)} $value" }
        return PhaseRow("Night", lines)
    }

    private fun windDownRow(): PhaseRow {
        val entries = Weekday.entries.map { weekday ->
            weekday to rhythm(weekday).windDown.formatHourMinute()
        }
        val lines = groupKeys(entries).map { (days, time) -> "${weekdayGroupLabel(days)} $time" }
        val fallback = Weekday.entries.map { rhythm(it) }.firstOrNull { it.windDownFallsBack }
        val note = fallback?.let {
            "Moves to ${it.windDown.formatHourMinute()} on days that end before ${windDownTime.formatHourMinute()}"
        }
        return PhaseRow("Wind-down", lines, note)
    }

    private fun windowText(span: PhaseSpan): String =
        "${span.start.formatHourMinute()}–${span.end.formatHourMinute()}" +
            if (span.extendsNextDay) " next day" else ""
}

/** Groups weekdays by identical start and end, in Monday-first order. */
fun Timetable.timeGroups(): List<DayGroup> {
    val map = LinkedHashMap<Pair<LocalTime, LocalTime>, MutableList<Weekday>>()
    Weekday.entries.forEach { weekday ->
        val day = this[weekday]
        map.getOrPut(day.start to day.end) { mutableListOf() }.add(weekday)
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

/** Schedule row lines: "Every day 09:00–22:00" or a line per matching day group. */
fun Timetable.timeSummaryLines(): List<String> = timeGroups().map { it.line }

/** "Reminders Mon–Fri", "Reminders Every day", or "No reminders". */
fun Timetable.remindersSummary(): String {
    val days = reminderDays
    return when {
        days.isEmpty() -> "No reminders"
        days.size == Weekday.entries.size -> "Reminders Every day"
        else -> "Reminders ${weekdayGroupLabel(Weekday.entries.filter { it in days })}"
    }
}

/** "Every day", "Mon–Fri", "Sat–Sun", "Sun", or "Mon, Wed, Fri". */
fun weekdayGroupLabel(days: List<Weekday>): String {
    val ordered = Weekday.entries.filter { it in days }
    if (ordered.isEmpty()) return ""
    if (ordered.size == Weekday.entries.size) return "Every day"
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
            2 -> "${run.first().shortLabel}–${run.last().shortLabel}"
            else -> "${run.first().shortLabel}–${run.last().shortLabel}"
        }
    }
}

private fun deriveRhythm(weekday: Weekday, timetable: Timetable, windDownTime: LocalTime): WeekdayRhythm {
    val day = timetable[weekday]
    val startMin = day.start.minutesOfDay()
    val length = day.lengthMinutes
    val seamOffset = (SEAM_MINUTES - startMin).mod(MINUTES_PER_DAY)

    val daySpan: PhaseSpan?
    val eveningSpan: PhaseSpan?
    if (seamOffset == 0) {
        // Starting exactly at 18:00: no Day window; Evening is the whole day, even on a rest day.
        daySpan = null
        eveningSpan = PhaseSpan(SEAM_MINUTES, length)
    } else {
        val dayLength = if (day.reminders) minOf(length, seamOffset) else 0
        daySpan = if (dayLength > 0) PhaseSpan(startMin, dayLength) else null
        val eveningLength = length - minOf(length, seamOffset)
        val eveningStart = startMin + seamOffset
        eveningSpan = if (eveningLength > 0) PhaseSpan(eveningStart, eveningLength) else null
    }

    // Night after this weekday: from this day's end until one hour before the next day's start.
    val dayEndOffset = startMin + length
    val nightEndOffset = MINUTES_PER_DAY + timetable[weekday.next].start.minutesOfDay() - MINUTES_PER_HOUR
    val nightLength = nightEndOffset - dayEndOffset
    val nightSpan = if (nightLength > 0) PhaseSpan(dayEndOffset, nightLength) else null

    // Wind-down runs at the chosen clock time when the day's hours include it; else 30 min before end.
    val chosenOffset = (windDownTime.minutesOfDay() - startMin).mod(MINUTES_PER_DAY)
    val includesChosen = length >= MINUTES_PER_DAY || chosenOffset < length
    val windDownOffset = if (includesChosen) startMin + chosenOffset else startMin + length - 30

    return WeekdayRhythm(
        weekday = weekday,
        dayTimetable = day,
        day = daySpan,
        evening = eveningSpan,
        night = nightSpan,
        windDown = clockOf(windDownOffset),
        windDownOffsetMinutes = windDownOffset,
        windDownFallsBack = !includesChosen,
    )
}

private fun groupKeys(entries: List<Pair<Weekday, String>>): List<Pair<List<Weekday>, String>> {
    val map = LinkedHashMap<String, MutableList<Weekday>>()
    entries.forEach { (weekday, key) ->
        map.getOrPut(key) { mutableListOf() }.add(weekday)
    }
    return map.map { (key, days) -> days to key }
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
