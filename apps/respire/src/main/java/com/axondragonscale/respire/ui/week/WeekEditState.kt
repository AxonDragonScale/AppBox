package com.axondragonscale.respire.ui.week

import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.respire.model.DayHours
import com.axondragonscale.respire.model.Schedule
import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.model.WeekdayRhythm
import kotlinx.datetime.LocalTime

/** The two editable times on the default card or a day's timetable entry. */
enum class DayBound(val label: String) {
    Start("Day starts"),
    End("Day ends"),
}

/** Which field a draft time picker was opened from; a null [day] means the Every day default. */
data class TimePickerTarget(
    val day: Weekday?,
    val bound: DayBound,
)

/** One picker title naming its origin, e.g. "Every day · starts", "Monday · ends next day". */
fun TimePickerTarget.title(timetable: Timetable): String {
    val hours = day?.let { timetable[it] } ?: timetable.default
    val dayLabel = day?.fullLabel ?: "Every day"
    val suffix = if (bound == DayBound.End && hours.runsPastMidnight) "\u00A0next\u00A0day" else ""
    return "$dayLabel · ${if (bound == DayBound.Start) "starts" else "ends"}$suffix"
}

fun Timetable.boundTime(target: TimePickerTarget): LocalTime {
    val hours = target.day?.let { this[it] } ?: default
    return when (target.bound) {
        DayBound.Start -> hours.start
        DayBound.End -> hours.end
    }
}

fun Timetable.withBound(target: TimePickerTarget, time: LocalTime): Timetable {
    val day = target.day
    if (day == null) {
        val hours = default
        val next = when (target.bound) {
            DayBound.Start -> hours.withStart(time)
            DayBound.End -> hours.withEnd(time)
        }
        return copy(default = next)
    }
    val current = this[day]
    val next = when (target.bound) {
        DayBound.Start -> current.withStart(time)
        DayBound.End -> current.withEnd(time)
    }
    if (!hasOverride(day) && next == default) return this
    return withOverride(day, next)
}

/** Inline week-row times; wrapped and full days say so in words. */
fun DayHours.rangeLabel(): String =
    "${start.formatHourMinute()}–${end.formatHourMinute()}" +
        if (runsPastMidnight) " · next\u00A0day" else ""

/** The week card's overview night note, stated from Monday's derived rhythm. */
fun overviewNightNote(timetable: Timetable, windDownOverride: LocalTime?): String =
    nightNote(Schedule(timetable, windDownOverride).rhythm(Weekday.MONDAY))

/** The open day editor's night note, with the honest past-midnight, full-day and early-end words. */
fun dayNightNote(weekday: Weekday, timetable: Timetable, windDownOverride: LocalTime?): String =
    nightNote(Schedule(timetable, windDownOverride).rhythm(weekday))

private fun nightNote(rhythm: WeekdayRhythm): String {
    val day = rhythm.hours
    if (day.isFullDay) return "Full 24-hour day · no night hours"
    val night = rhythm.night
    val crossesMidnight = day.runsPastMidnight && day.end != LocalTime(0, 0)
    val base = when {
        night == null && crossesMidnight -> "Runs past midnight · no night hours"
        night == null -> "No night hours"
        crossesMidnight ->
            "Runs past midnight · Night ${night.start.formatHourMinute()}–${night.end.formatHourMinute()}"
        else -> "Night ${night.start.formatHourMinute()}–${night.end.formatHourMinute()}"
    }
    return if (rhythm.windDownFallsBack) {
        "$base · wind-down moves to ${rhythm.windDown.formatHourMinute()}"
    } else {
        base
    }
}

/**
 * Shared draft state for the week list: which day is open and which time field picker is up.
 * Both onboarding Hours and the Schedule editor drive the same transitions.
 */
data class WeekEditorState(
    val timetable: Timetable = Timetable.Default,
    val openDay: Weekday? = null,
    val picker: TimePickerTarget? = null,
) {
    fun toggleDay(day: Weekday): WeekEditorState = if (openDay == day) {
        copy(openDay = null, picker = null)
    } else {
        copy(openDay = day, picker = null)
    }

    fun openDefaultPicker(bound: DayBound): WeekEditorState =
        copy(picker = TimePickerTarget(day = null, bound = bound))

    fun openDayPicker(day: Weekday, bound: DayBound): WeekEditorState =
        if (openDay == day) copy(picker = TimePickerTarget(day = day, bound = bound)) else this

    fun dismissPicker(): WeekEditorState = copy(picker = null)

    fun setPickedTime(time: LocalTime): WeekEditorState {
        val target = picker ?: return this
        return copy(timetable = timetable.withBound(target, time), picker = null)
    }

    /** Returns a custom day to the shared default, clearing its override. */
    fun resetDay(day: Weekday): WeekEditorState =
        copy(timetable = timetable.withoutOverride(day))
}
