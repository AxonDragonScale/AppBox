package com.axondragonscale.respire.model

import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

internal const val MINUTES_PER_DAY = 24 * 60
private const val SEAM_MINUTES = 18 * 60

/** The days a window can select, Monday first. */
@Serializable
enum class Weekday {
    MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY;

    /** The day before this one, so a window past midnight knows whose morning it covers. */
    val previous: Weekday get() = entries[(ordinal + entries.size - 1) % entries.size]

    companion object {
        val WEEKDAYS: Set<Weekday> = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)
        val ALL: Set<Weekday> = entries.toSet()
    }
}

/** Which window the clock is in. Nothing runs outside all three, which reads as off. */
enum class Mode(val label: String) {
    Work("Work"),
    Evening("Evening"),
    Quiet("Quiet hours"),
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

    /** How long the window runs for; a window past midnight is longer than its two times suggest. */
    val lengthMinutes: Int get() = start.minutesUntil(end)

    /**
     * Whether the window is running at [time] on [weekday]. A window past midnight also covers the
     * morning after each of its days, never the morning of its own day.
     */
    fun contains(weekday: Weekday, time: LocalTime): Boolean {
        if (isEmpty) return false
        val at = time.minutesOfDay()
        val from = start.minutesOfDay()
        val to = end.minutesOfDay()
        return if (from < to) {
            weekday in days && at >= from && at < to
        } else {
            (weekday in days && at >= from) || (weekday.previous in days && at < to)
        }
    }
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
        val length = start.minutesUntil(end)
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
) {

    /** The mode at this local weekday and time; quiet hours win over the other two. */
    fun modeAt(weekday: Weekday, time: LocalTime): Mode? = when {
        quietHours.contains(weekday, time) -> Mode.Quiet
        work.contains(weekday, time) -> Mode.Work
        evening.contains(weekday, time) -> Mode.Evening
        else -> null
    }
}

internal fun LocalTime.minutesOfDay(): Int = hour * 60 + minute

/** Minutes from this time to [end], counting a full day when they are the same time. */
internal fun LocalTime.minutesUntil(end: LocalTime): Int =
    (end.minutesOfDay() - minutesOfDay()).mod(MINUTES_PER_DAY).let { if (it == 0) MINUTES_PER_DAY else it }

internal fun LocalTime.shiftMinutes(minutes: Int): LocalTime {
    val total = (minutesOfDay() + minutes).mod(MINUTES_PER_DAY)
    return LocalTime(total / 60, total % 60)
}
