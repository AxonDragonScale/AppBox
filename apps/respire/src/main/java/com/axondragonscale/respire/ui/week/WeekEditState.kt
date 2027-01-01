package com.axondragonscale.respire.ui.week

import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.respire.model.DayTimetable
import com.axondragonscale.respire.model.Schedule
import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.model.Weekday
import kotlinx.datetime.LocalTime

/** The two editable times on a day's timetable entry. */
enum class DayBound(val label: String) {
    Start("Day starts"),
    End("Day ends"),
}

/** Which day and field a draft time picker was opened from. */
data class TimePickerTarget(
    val day: Weekday,
    val bound: DayBound,
)

/** One picker title naming its origin, e.g. "Monday · ends next day". */
fun TimePickerTarget.title(timetable: Timetable): String {
    val dayEntry = timetable[day]
    val suffix = if (bound == DayBound.End && dayEntry.runsPastMidnight) " next day" else ""
    return "${day.fullLabel} · ${if (bound == DayBound.Start) "starts" else "ends"}$suffix"
}

fun Timetable.boundTime(target: TimePickerTarget): LocalTime = when (target.bound) {
    DayBound.Start -> this[target.day].start
    DayBound.End -> this[target.day].end
}

fun Timetable.withBound(target: TimePickerTarget, time: LocalTime): Timetable = when (target.bound) {
    DayBound.Start -> withHours(target.day, time, this[target.day].end)
    DayBound.End -> withHours(target.day, this[target.day].start, time)
}

/** Inline week-row times; wrapped and full days say so in words. */
fun DayTimetable.rangeLabel(): String =
    "${start.formatHourMinute()}–${end.formatHourMinute()}" +
        if (runsPastMidnight) " · next day" else ""

/** Copy-tray title naming the open day and its selected targets. */
fun copyTrayTitle(origin: Weekday, targets: Set<Weekday>): String = when {
    targets.size == 1 -> "Copy ${origin.fullLabel}'s times to ${targets.single().fullLabel}"
    targets.size == Weekday.entries.size - 1 -> "Copy ${origin.fullLabel}'s times to all days"
    targets.isEmpty() -> "Copy ${origin.fullLabel}'s times to other days"
    else -> "Copy ${origin.fullLabel}'s times to ${targets.size} days"
}

/** The week card's overview night note, stated from Monday's derived rhythm. */
fun overviewNightNote(timetable: Timetable, windDownTime: LocalTime): String {
    val rhythm = Schedule(timetable, windDownTime).rhythm(Weekday.MONDAY)
    val day = rhythm.dayTimetable
    if (day.isFullDay) return "Full 24-hour day · no night hours"
    val night = rhythm.night
    val nightText = if (night == null) {
        "no night hours"
    } else {
        "Night ${night.start.formatHourMinute()}–${night.end.formatHourMinute()}"
    }
    return when {
        day.runsPastMidnight -> "Runs past midnight · $nightText"
        rhythm.windDownFallsBack -> "$nightText · wind-down moves to ${rhythm.windDown.formatHourMinute()}"
        else -> nightText
    }
}

/** The open day editor's night note, with the honest past-midnight, full-day and early-end words. */
fun dayNightNote(weekday: Weekday, timetable: Timetable, windDownTime: LocalTime): String {
    val rhythm = Schedule(timetable, windDownTime).rhythm(weekday)
    val day = rhythm.dayTimetable
    if (day.isFullDay) return "Full 24-hour day · no night hours"
    val night = rhythm.night
    val base = when {
        night == null && day.runsPastMidnight -> "Runs past midnight · no night hours"
        night == null -> "No night hours"
        day.runsPastMidnight ->
            "Runs past midnight · Night ${night.start.formatHourMinute()}–${night.end.formatHourMinute()}"
        rhythm.windDownFallsBack ->
            "Night ${night.start.formatHourMinute()}–${night.end.formatHourMinute()} · " +
                "wind-down moves to ${rhythm.windDown.formatHourMinute()}"
        else -> "Night ${night.start.formatHourMinute()}–${night.end.formatHourMinute()}"
    }
    return base
}

/**
 * Shared draft state for the week list: which day is open, its copy tray and its picker. Both
 * onboarding Hours and the Schedule editor drive the same transitions.
 */
data class WeekEditorState(
    val timetable: Timetable = Timetable.Default,
    val openDay: Weekday? = null,
    val copyOpen: Boolean = false,
    val copyTargets: Set<Weekday> = emptySet(),
    val picker: TimePickerTarget? = null,
) {
    fun toggleDay(day: Weekday): WeekEditorState = if (openDay == day) {
        copy(openDay = null, copyOpen = false, copyTargets = emptySet(), picker = null)
    } else {
        copy(openDay = day, copyOpen = false, copyTargets = emptySet(), picker = null)
    }

    fun setReminders(day: Weekday, enabled: Boolean): WeekEditorState =
        copy(timetable = timetable.withReminders(day, enabled))

    fun openPicker(day: Weekday, bound: DayBound): WeekEditorState =
        if (openDay == day) copy(picker = TimePickerTarget(day, bound)) else this

    fun dismissPicker(): WeekEditorState = copy(picker = null)

    fun setPickedTime(time: LocalTime): WeekEditorState {
        val target = picker ?: return this
        return copy(timetable = timetable.withBound(target, time), picker = null)
    }

    fun openCopy(): WeekEditorState {
        val origin = openDay ?: return this
        return copy(
            copyOpen = true,
            copyTargets = setOf(origin.previous),
            picker = null,
        )
    }

    fun toggleCopyTarget(day: Weekday): WeekEditorState {
        val origin = openDay ?: return this
        if (day == origin) return this
        val next = if (day in copyTargets) copyTargets - day else copyTargets + day
        return copy(copyTargets = next)
    }

    fun copyToAll(): WeekEditorState {
        val origin = openDay ?: return this
        return copy(copyTargets = Weekday.entries.filterTo(linkedSetOf()) { it != origin })
    }

    fun cancelCopy(): WeekEditorState = copy(copyOpen = false, copyTargets = emptySet())

    fun confirmCopy(): WeekEditorState {
        val origin = openDay ?: return cancelCopy()
        val source = timetable[origin]
        var next = timetable
        copyTargets.forEach { target ->
            next = next.withHours(target, source.start, source.end)
        }
        return copy(timetable = next, copyOpen = false, copyTargets = emptySet())
    }
}
