package com.axondragonscale.commons

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.jvm.JvmName
import kotlinx.datetime.format
import kotlinx.datetime.format.DateTimeFormat
import kotlinx.datetime.format.alternativeParsing
import kotlinx.datetime.format.char
import kotlinx.datetime.format.optional
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Created by Ronak Harkhani on 30/06/25
 *
 * DateTime extensions shared across all apps.
 */

val TIMEZONE = TimeZone.currentSystemDefault()

// region Month & DayOfWeek Label Lists

/**
 * Month abbreviations in calendar order (index 0 = January).
 * Matches [Month.abbreviated] for each entry.
 */
val monthAbbreviations: List<String> = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

/**
 * ISO day-of-week abbreviations in order (index 0 = Monday).
 * Matches [DayOfWeek.abbreviated] for each entry.
 */
val dayOfWeekAbbreviations: List<String> = listOf(
    "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun",
)

/**
 * Single-letter day-of-week labels in ISO order (index 0 = Monday).
 * Matches [DayOfWeek.letter] for each entry.
 */
val dayOfWeekLetters: List<String> = listOf(
    "M", "T", "W", "T", "F", "S", "S",
)

// endregion

// region Month Extensions

/** Short 3-letter month abbreviation: "Jan", "Feb", … */
val Month.abbreviated: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }.take(3)

/** Full capitalized month name: "January", "February", … */
val Month.displayName: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }

// endregion

// region DayOfWeek Extensions

/** Short 3-letter day abbreviation: "Mon", "Tue", … */
val DayOfWeek.abbreviated: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }.take(3)

/** Single-letter day label: "M", "T", "W", "T", "F", "S", "S". */
val DayOfWeek.letter: String
    get() = dayOfWeekLetters[ordinal]

// endregion

// region Hour Display

/**
 * Converts a 24-hour [hour] value (0–23) to a 12-hour AM/PM display string.
 * Examples: 0 → "12 AM", 7 → "7 AM", 12 → "12 PM", 15 → "3 PM", 23 → "11 PM"
 */
fun hourLabel(hour: Int): String {
    val h = if (hour % 12 == 0) 12 else hour % 12
    val amPm = if (hour < 12) "AM" else "PM"
    return "$h $amPm"
}

// endregion

// region LocalDate Extensions

fun LocalDate.Companion.today() =
    Clock.System.todayIn(TIMEZONE)

/** The Monday of the week containing this date. */
val LocalDate.startOfWeek: LocalDate
    get() = minus(dayOfWeek.ordinal, DateTimeUnit.DAY)

/** The Sunday of the week containing this date. */
val LocalDate.endOfWeek: LocalDate
    get() = startOfWeek.plus(6, DateTimeUnit.DAY)

/** The instant this local day starts in [tz]: midnight, or the first valid time after a DST gap. */
fun LocalDate.startOfDay(tz: TimeZone = TIMEZONE): Instant = atStartOfDayIn(tz)

/** The instant the next local day starts in [tz]; a day is the half-open range [startOfDay, endOfDay). */
fun LocalDate.endOfDay(tz: TimeZone = TIMEZONE): Instant = plus(1, DateTimeUnit.DAY).startOfDay(tz)

/** The first day of the month containing this date. */
val LocalDate.startOfMonth: LocalDate
    get() = LocalDate(year, month, 1)

/** The last day of the month containing this date. */
val LocalDate.endOfMonth: LocalDate
    get() = startOfMonth.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)

/**
 * Formats a [LocalDate] as "Jan 5, 2025".
 */
fun LocalDate.formatShort(): String =
    "${month.abbreviated} $day, $year"

/**
 * Formats a [LocalDate] as "Jan 2025" (month abbreviation + year, no day).
 * Useful for "tracking since" labels and other month-precision displays.
 */
fun LocalDate.formatMonthYear(): String =
    "${month.abbreviated} $year"

/**
 * Returns the number of days in the given [month] of [year], correctly handling leap years.
 * Delegates entirely to [kotlinx.datetime] — no manual leap-year arithmetic needed.
 */
fun daysInMonth(year: Int, month: Int): Int =
    LocalDate(year, month, 1)
        .plus(1, DateTimeUnit.MONTH)
        .minus(1, DateTimeUnit.DAY)
        .day

fun LocalDate.daysInMonth(): Int =
    LocalDate(year, month.number, 1)
        .plus(1, DateTimeUnit.MONTH)
        .minus(1, DateTimeUnit.DAY)
        .day

/**
 * Returns the number of days between [start] (inclusive) and [end] (exclusive).
 * A negative result means [end] is before [start].
 */
fun daysBetween(start: LocalDate, end: LocalDate): Int =
    (end.toEpochDays() - start.toEpochDays()).toInt()

// endregion

// region LocalTime Extensions

/**
 * Formats a [LocalTime] as "9:30 AM" or "12:05 PM".
 */
fun LocalTime.formatAmPm(): String {
    val h = if (hour % 12 == 0) 12 else hour % 12
    val m = minute.toString().padStart(2, '0')
    val amPm = if (hour < 12) "AM" else "PM"
    return "$h:$m $amPm"
}

/**
 * Formats a [LocalTime] as 24-hour "09:00" or "22:00".
 */
fun LocalTime.formatHourMinute(): String {
    val h = hour.toString().padStart(2, '0')
    val m = minute.toString().padStart(2, '0')
    return "$h:$m"
}

// endregion

// region LocalDateTime Extensions

fun LocalDateTime.Companion.now() =
    Clock.System.now().toLocalDateTime(TIMEZONE)

fun LocalDateTime.toEpochMillis() =
    toInstant(TIMEZONE).toEpochMilliseconds()

// endregion

// region Instant Extensions

// The three overloads erase to one JVM signature; the names below keep them distinct.
@JvmName("formatWithLocalDateTime")
fun Instant.format(format: DateTimeFormat<LocalDateTime>, tz: TimeZone = TIMEZONE): String =
    toLocalDateTime(tz).format(format)

@JvmName("formatWithLocalDate")
fun Instant.format(format: DateTimeFormat<LocalDate>, tz: TimeZone = TIMEZONE): String =
    toLocalDateTime(tz).date.format(format)

@JvmName("formatWithLocalTime")
fun Instant.format(format: DateTimeFormat<LocalTime>, tz: TimeZone = TIMEZONE): String =
    toLocalDateTime(tz).time.format(format)

/**
 * Formats an [Instant] as "Jan 5, 2025 at 9:30 AM" in the given [tz].
 */
fun Instant.formatDateTime(tz: TimeZone = TIMEZONE): String {
    val dt = toLocalDateTime(tz)
    return "${dt.date.formatShort()} at ${dt.time.formatAmPm()}"
}

/**
 * Formats an [Instant] as "9:30 AM" in the given [tz].
 */
fun Instant.formatTime(tz: TimeZone = TIMEZONE): String =
    toLocalDateTime(tz).time.formatAmPm()

// endregion

// region Epoch Milliseconds

/** The wall clock for these epoch [milliseconds] in the given [tz]. */
fun Long.toLocalDateTime(tz: TimeZone = TIMEZONE): LocalDateTime =
    Instant.fromEpochMilliseconds(this).toLocalDateTime(tz)

// endregion

// region Formats

// The time format is declared first: the date-time one embeds it, and static init runs in order.
private val ISO_TIME_WITH_MILLIS = LocalTime.Format {
    hour()
    char(':')
    minute()
    char(':')
    second()
    char('.')
    secondFraction(1, 9)
}

private val ISO_DATE_TIME_WITH_MILLIS = LocalDateTime.Format {
    date(LocalDate.Formats.ISO)
    char(' ')
    time(ISO_TIME_WITH_MILLIS)
}

val LocalTime.Formats.ISO_WITH_MILLIS get() = ISO_TIME_WITH_MILLIS

val LocalDateTime.Formats.ISO_WITH_MILLIS get() = ISO_DATE_TIME_WITH_MILLIS

// endregion
