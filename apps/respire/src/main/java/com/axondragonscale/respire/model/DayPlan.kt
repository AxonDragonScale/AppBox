package com.axondragonscale.respire.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** One reminder on the clock: the practice it is for and when it fires. */
data class ReminderSlot(val kind: PracticeKind, val at: LocalDateTime)

/** A local date-time range, half-open [start, end). */
data class LocalSpan(val start: LocalDateTime, val end: LocalDateTime) {
    val isPositive: Boolean get() = end > start
    fun contains(at: LocalDateTime): Boolean = at >= start && at < end
}

/**
 * The settings read through the clock: the phase running now, the slots a day holds and the next
 * reminder after any moment. Pure and local-time based.
 */
class DayPlan(val settings: RespireSettings) {

    val schedule: Schedule = Schedule(settings.timetable, settings.windDownOverride)

    fun rhythm(date: LocalDate): WeekdayRhythm = schedule.rhythm(date)

    /** The phase at [at], or null in the hour before Day starts. */
    fun modeAt(at: LocalDateTime): Mode? = schedule.modeAt(at)

    fun daySpan(date: LocalDate): PhaseSpan = schedule.rhythm(date).day

    fun nightSpan(date: LocalDate): PhaseSpan? = schedule.rhythm(date).night

    /** The effective wind-down moment for [date]'s own sequence. */
    fun windDownAt(date: LocalDate): LocalDateTime = schedule.rhythm(date).windDownAt(date)

    /**
     * The effective wind-down moment for the day window containing (or next starting at) [at]:
     * a day that wraps past midnight keeps its own wind-down after midnight.
     */
    fun windDownAt(at: LocalDateTime): LocalDateTime {
        val anchors = listOf(at.date.minus(1, DateTimeUnit.DAY), at.date)
        val active = anchors.firstOrNull { date -> rhythm(date).day.contains(date, at) }
        return if (active != null) rhythm(active).windDownAt(active) else windDownAt(at.date)
    }

    /** The day's own hours (start to end); hydration pacing runs in it. */
    fun pacingWindow(date: LocalDate): LocalSpan {
        val day = settings.timetable[Weekday.of(date)]
        val start = LocalDateTime(date, day.start)
        return LocalSpan(start, start.plusMinutesLocal(day.lengthMinutes))
    }

    /** The goal amount that would be on pace at [at], or null when [at] is outside the window. */
    fun pacingTargetMl(date: LocalDate, goalMl: Int, at: LocalDateTime): Int? {
        val window = pacingWindow(date)
        if (!window.contains(at)) return null
        val total = minutesBetween(window.start, window.end)
        if (total <= 0) return goalMl
        val elapsed = minutesBetween(window.start, at)
        return (goalMl.toLong() * elapsed / total).toInt()
    }

    /** [date]'s slots for one practice, in order, with Night gating applied. */
    fun slotsOn(date: LocalDate, kind: PracticeKind): List<LocalDateTime> = when (kind) {
        PracticeKind.EYE_BREAK -> intervalSlots(date, settings.eyeBreakIntervalMinutes)
        PracticeKind.DESK_BODY -> intervalSlots(date, settings.bodyResetIntervalMinutes)
        PracticeKind.BREATHING -> if (!settings.breathingSlotEnabled) {
            emptyList()
        } else {
            listOf(LocalDateTime(date, settings.breathingSlotTime))
                .filter { modeAt(it) == Mode.DAY }
        }
        PracticeKind.WIND_DOWN -> listOf(windDownAt(date)).filter { modeAt(it) == Mode.DAY }
        PracticeKind.HYDRATION -> emptyList()
    }

    /** Every slot [date] holds, in time order. */
    fun slotsOn(date: LocalDate): List<ReminderSlot> =
        PracticeKind.entries
            .flatMap { kind -> slotsOn(date, kind).map { ReminderSlot(kind, it) } }
            .sortedBy { it.at }

    /** The next reminder strictly after [at]; a week ahead reaches any weekday window. */
    fun nextAfter(at: LocalDateTime): ReminderSlot? {
        val from = at.date.minus(1, DateTimeUnit.DAY)
        var best: ReminderSlot? = null
        for (offset in 0..(DAYS_AHEAD + 1)) {
            val date = from.plus(offset, DateTimeUnit.DAY)
            slotsOn(date).forEach { slot ->
                val current = best
                if (slot.at > at && (current == null || slot.at < current.at)) best = slot
            }
        }
        return best
    }

    /** The routine a body-reset slot rotates to, skipping disabled routines. */
    fun deskRoutine(slotIndex: Int): DeskRoutine {
        val rotation = DeskRoutine.rotation(settings.enabledRoutines)
        return rotation[slotIndex.mod(rotation.size)]
    }

    /** The routine a specific body-reset slot on [date] lands on, or null if it is not a slot. */
    fun deskRoutineFor(date: LocalDate, slot: LocalDateTime): DeskRoutine? {
        val index = slotsOn(date, PracticeKind.DESK_BODY).indexOf(slot)
        return if (index >= 0) deskRoutine(index) else null
    }

    private fun intervalSlots(date: LocalDate, intervalMinutes: Int): List<LocalDateTime> {
        val span = daySpan(date)
        if (span.isEmpty || intervalMinutes <= 0) return emptyList()
        val base = LocalDateTime(date, LocalTime(0, 0)).plusMinutesLocal(span.startOffsetMinutes)
        return (intervalMinutes until span.lengthMinutes step intervalMinutes)
            .map { base.plusMinutesLocal(it) }
            .filter { modeAt(it) == Mode.DAY }
    }

    companion object {
        private const val DAYS_AHEAD = 7
    }
}

private fun minutesBetween(from: LocalDateTime, to: LocalDateTime): Int {
    val days = (to.date.toEpochDays() - from.date.toEpochDays()).toInt()
    val startMin = from.time.minutesOfDay()
    val endMin = to.time.minutesOfDay()
    return days * MINUTES_PER_DAY + (endMin - startMin)
}
