package com.axondragonscale.limitless.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Current and best streak lengths for a set of active dates.
 */
data class StreakCounts(
    val current: Int,
    val best: Int,
)

/**
 * Computes current and best streaks from active dates. Shared by habit stats and widgets
 * so both use the same "today must be active" current-streak rule.
 */
fun computeStreakCounts(activeDates: Collection<LocalDate>, today: LocalDate): StreakCounts {
    if (activeDates.isEmpty()) return StreakCounts(current = 0, best = 0)

    val activeDatesSet = activeDates.toSet()

    var currentStreak = 0
    var date = today
    while (date in activeDatesSet) {
        currentStreak++
        date = date.minus(1, DateTimeUnit.DAY)
    }

    var bestStreak = 0
    var runningStreak = 0
    var previousDate: LocalDate? = null
    for (d in activeDatesSet.sorted()) {
        runningStreak = if (previousDate != null && d == previousDate.plus(1, DateTimeUnit.DAY)) {
            runningStreak + 1
        } else {
            1
        }
        if (runningStreak > bestStreak) bestStreak = runningStreak
        previousDate = d
    }

    return StreakCounts(current = currentStreak, best = bestStreak)
}
