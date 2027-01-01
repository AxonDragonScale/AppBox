package com.axondragonscale.respire.model

import com.axondragonscale.commons.TIMEZONE
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * A pause-all state, stored outside [RespireSettings] so a backup never carries it. Inactive is
 * the default value; [untilEpochMillis] is a finite pause end and [untilResumed] holds forever.
 */
@Serializable
data class PauseState(
    val untilEpochMillis: Long? = null,
    val untilResumed: Boolean = false,
) {
    val isActive: Boolean get() = untilResumed || untilEpochMillis != null
    val until: Instant? get() = untilEpochMillis?.let { Instant.fromEpochMilliseconds(it) }

    fun isActiveAt(now: Instant = Clock.System.now()): Boolean =
        untilResumed || (untilEpochMillis != null && untilEpochMillis > now.toEpochMilliseconds())

    companion object {
        val Inactive = PauseState()
        val UntilResumed = PauseState(untilResumed = true)

        fun until(instant: Instant): PauseState =
            PauseState(untilEpochMillis = instant.toEpochMilliseconds())

        fun forHour(now: Instant = Clock.System.now()): PauseState = until(now + 1.hours)

        /** Tonight ends at the next local 08:00. */
        fun tonight(now: Instant = Clock.System.now()): PauseState {
            val local = now.toLocalDateTime(TIMEZONE)
            val eight = LocalTime(8, 0)
            val date = if (local.time < eight) {
                local.date
            } else {
                local.date.plus(1, DateTimeUnit.DAY)
            }
            return until(LocalDateTime(date, eight).toInstant(TIMEZONE))
        }
    }
}
