package com.axondragonscale.respire.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus

/** One reminder on the clock: the practice it is for and when it fires. */
data class ReminderSlot(val kind: PracticeKind, val at: LocalDateTime)

/**
 * The settings read through the clock: the mode running now, the slots a day holds and the next
 * reminder after any moment. Quiet hours suppress every slot inside them; a window with no days or
 * no time fires nothing.
 */
class DayPlan(private val settings: RespireSettings) {

    private val schedule: Schedule = settings.schedule

    /** The mode at this local moment, or null when no window covers it. */
    fun modeAt(at: LocalDateTime): Mode? = schedule.modeAt(at.dayOfWeek.toWeekday(), at.time)

    /** [date]'s slots for one practice, in order, quiet hours excluded. */
    fun slotsOn(date: LocalDate, kind: PracticeKind): List<LocalDateTime> =
        slotTimes(date, kind).filterNot { isQuiet(it) }

    /** Every slot [date] holds, in time order. */
    fun slotsOn(date: LocalDate): List<ReminderSlot> =
        PracticeKind.entries
            .flatMap { kind -> slotsOn(date, kind).map { ReminderSlot(kind, it) } }
            .sortedBy { it.at }

    /** The next reminder strictly after [at]; a week ahead is enough to reach any weekday window. */
    fun nextAfter(at: LocalDateTime): ReminderSlot? =
        (0..DAYS_AHEAD).asSequence()
            .flatMap { slotsOn(at.date.plus(it, DateTimeUnit.DAY)).asSequence() }
            .firstOrNull { it.at > at }

    /** The routine a desk slot rotates to: consecutive slots never land on the same one. */
    fun deskRoutine(slotIndex: Int): DeskRoutine =
        DeskRoutine.entries[slotIndex.mod(DeskRoutine.entries.size)]

    private fun slotTimes(date: LocalDate, kind: PracticeKind): List<LocalDateTime> = when (kind) {
        PracticeKind.EYE_BREAK -> schedule.work.everyOn(date, settings.eyeBreakIntervalMinutes)
        PracticeKind.DESK_BODY -> schedule.work.everyOn(date, settings.deskIntervalMinutes)
        PracticeKind.BREATHING -> listOfNotNull(settings.breathingSlot).map { date.atTime(it) }
        PracticeKind.WIND_DOWN -> listOf(schedule.windDown)
            .filter { schedule.evening.contains(date.dayOfWeek.toWeekday(), it) }
            .map { date.atTime(it) }
    }

    private fun isQuiet(at: LocalDateTime): Boolean =
        schedule.quietHours.contains(at.dayOfWeek.toWeekday(), at.time)

    companion object {
        private const val DAYS_AHEAD = 7
    }
}

/**
 * The times [date]'s window fires on, every [intervalMinutes] from its start and never at its end;
 * a window past midnight runs into the next morning, so its later slots carry that date.
 */
private fun DayWindow.everyOn(date: LocalDate, intervalMinutes: Int): List<LocalDateTime> {
    if (isEmpty || date.dayOfWeek.toWeekday() !in days || intervalMinutes <= 0) return emptyList()
    val from = start.minutesOfDay()
    return (0 until lengthMinutes step intervalMinutes).map { offset ->
        val total = from + offset
        LocalDateTime(
            date.plus(total / MINUTES_PER_DAY, DateTimeUnit.DAY),
            LocalTime((total % MINUTES_PER_DAY) / 60, total % 60),
        )
    }
}

/** `kotlinx.datetime`'s week runs Monday first, the order [Weekday] declares. */
private fun DayOfWeek.toWeekday(): Weekday = Weekday.entries[ordinal]
