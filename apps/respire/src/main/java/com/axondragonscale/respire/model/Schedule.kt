package com.axondragonscale.respire.model

import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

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
 * quiet hours (22:00–08:00) do.
 */
@Serializable
data class DayWindow(
    val start: LocalTime,
    val end: LocalTime,
    val days: Set<Weekday>,
)
