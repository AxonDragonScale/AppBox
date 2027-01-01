package com.axondragonscale.limitless.ui

import android.content.Context
import android.content.Intent
import com.axondragonscale.limitless.LimitlessActivity
import kotlinx.datetime.LocalDate

/**
 * Destinations the app can be launched into from outside Compose (widgets, reminders).
 */
sealed interface AppNavigation {
    data object Home : AppNavigation
    data object Stats : AppNavigation
    data class Habit(val habitId: Long) : AppNavigation
    data class HabitDay(val habitId: Long, val date: String) : AppNavigation
    data class RecordHabit(val habitId: Long) : AppNavigation
}

object AppIntents {

    private const val EXTRA_DESTINATION = "com.axondragonscale.limitless.extra.DESTINATION"
    private const val EXTRA_HABIT_ID = "com.axondragonscale.limitless.extra.HABIT_ID"
    private const val EXTRA_DATE = "com.axondragonscale.limitless.extra.DATE"

    // Legacy extra written by reminder notifications before widget deep links existed.
    private const val LEGACY_EXTRA_HABIT_ID = "extra_habit_id"

    private const val DESTINATION_HOME = "home"
    private const val DESTINATION_STATS = "stats"
    private const val DESTINATION_HABIT = "habit"
    private const val DESTINATION_HABIT_DAY = "habit_day"
    private const val DESTINATION_RECORD_HABIT = "record_habit"

    fun home(context: Context): Intent =
        baseIntent(context).putExtra(EXTRA_DESTINATION, DESTINATION_HOME)

    fun stats(context: Context): Intent =
        baseIntent(context).putExtra(EXTRA_DESTINATION, DESTINATION_STATS)

    fun habit(context: Context, habitId: Long): Intent =
        baseIntent(context)
            .putExtra(EXTRA_DESTINATION, DESTINATION_HABIT)
            .putExtra(EXTRA_HABIT_ID, habitId)

    fun habitDay(context: Context, habitId: Long, date: LocalDate): Intent =
        baseIntent(context)
            .putExtra(EXTRA_DESTINATION, DESTINATION_HABIT_DAY)
            .putExtra(EXTRA_HABIT_ID, habitId)
            .putExtra(EXTRA_DATE, date.toString())

    fun recordHabit(context: Context, habitId: Long): Intent =
        baseIntent(context)
            .putExtra(EXTRA_DESTINATION, DESTINATION_RECORD_HABIT)
            .putExtra(EXTRA_HABIT_ID, habitId)

    fun consume(intent: Intent?): AppNavigation? {
        if (intent == null) return null
        val navigation = parse(intent)
        clear(intent)
        return navigation
    }

    private fun parse(intent: Intent): AppNavigation? {
        val destination = intent.getStringExtra(EXTRA_DESTINATION)
        if (destination == null) {
            val legacyHabitId = intent.getLongExtra(LEGACY_EXTRA_HABIT_ID, -1L)
            return if (legacyHabitId > 0L) AppNavigation.Habit(legacyHabitId) else null
        }

        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        return when (destination) {
            DESTINATION_HOME -> AppNavigation.Home
            DESTINATION_STATS -> AppNavigation.Stats
            DESTINATION_HABIT -> habitId.takeIf { it > 0L }?.let(AppNavigation::Habit)
            DESTINATION_RECORD_HABIT -> habitId.takeIf { it > 0L }?.let(AppNavigation::RecordHabit)
            DESTINATION_HABIT_DAY -> {
                val date = intent.getStringExtra(EXTRA_DATE)
                if (habitId <= 0L || date == null) return null
                // Route.HabitDay stores an ISO yyyy-MM-dd string and HabitDayVM parses it with LocalDate.parse.
                val parsed = runCatching { LocalDate.parse(date) }.getOrNull() ?: return null
                AppNavigation.HabitDay(habitId = habitId, date = parsed.toString())
            }
            else -> null
        }
    }

    private fun clear(intent: Intent) {
        intent.removeExtra(EXTRA_DESTINATION)
        intent.removeExtra(EXTRA_HABIT_ID)
        intent.removeExtra(EXTRA_DATE)
        intent.removeExtra(LEGACY_EXTRA_HABIT_ID)
    }

    private fun baseIntent(context: Context): Intent =
        Intent(context, LimitlessActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
}
