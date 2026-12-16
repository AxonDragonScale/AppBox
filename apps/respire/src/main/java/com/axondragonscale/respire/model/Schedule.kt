package com.axondragonscale.respire.model

import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

private const val MINUTES_PER_DAY = 24 * 60
private const val SEAM_MINUTES = 18 * 60

/** The days a window can select, Monday first. */
@Serializable
enum class Weekday {
    MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY;

    companion object {
        val WEEKDAYS: Set<Weekday> = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)
        val ALL: Set<Weekday> = entries.toSet()
    }
}

/**
 * A local-time window on the selected days. An [end] at or before [start] runs past midnight, as
 * quiet hours (22:00–08:00) do; a window with no days does not run at all.
 */
@Serializable
data class DayWindow(
    val start: LocalTime,
    val end: LocalTime,
    val days: Set<Weekday>,
) {
    val isEmpty: Boolean get() = days.isEmpty()
}

/**
 * The day the user picks: when it starts and ends. Everything the schedule knows follows from these
 * two times.
 */
data class DayHours(
    val start: LocalTime,
    val end: LocalTime,
) {

    companion object {
        /** The day the app opens with, before onboarding has asked. */
        val Default: DayHours = DayHours(start = LocalTime(9, 0), end = LocalTime(22, 0))
    }

    /**
     * Work runs on weekdays from the day's start to the fixed 18:00 seam, evening every day from
     * the seam to the day's end, quiet hours from the day's end until an hour before it starts, and
     * wind-down sits 30 minutes before the end. A day whose end is at or before its start runs past
     * midnight; equal times make a full day. A window left with no time in it is empty, which is
     * what empties quiet hours on a day of 23 hours or more.
     */
    fun toSchedule(): Schedule {
        val startMinute = start.minutesOfDay()
        val length = (end.minutesOfDay() - startMinute).mod(MINUTES_PER_DAY)
            .let { if (it == 0) MINUTES_PER_DAY else it }
        val seam = (SEAM_MINUTES - startMinute).mod(MINUTES_PER_DAY)
        val workEnd = start.shiftMinutes(minOf(seam, length))

        return Schedule(
            work = DayWindow(start, workEnd, if (seam == 0) emptySet() else Weekday.WEEKDAYS),
            evening = DayWindow(workEnd, end, if (seam < length) Weekday.ALL else emptySet()),
            quietHours = if (length + 60 < MINUTES_PER_DAY) {
                DayWindow(end, start.shiftMinutes(-60), Weekday.ALL)
            } else {
                DayWindow(end, end, emptySet())
            },
            windDown = end.shiftMinutes(-30),
        )
    }
}

/** The three windows and the wind-down time a [DayHours] produces. */
@Serializable
data class Schedule(
    val work: DayWindow,
    val evening: DayWindow,
    val quietHours: DayWindow,
    val windDown: LocalTime,
)

private fun LocalTime.minutesOfDay(): Int = hour * 60 + minute

private fun LocalTime.shiftMinutes(minutes: Int): LocalTime {
    val total = (minutesOfDay() + minutes).mod(MINUTES_PER_DAY)
    return LocalTime(total / 60, total % 60)
}
