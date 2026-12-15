package com.axondragonscale.respire.model

import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

/**
 * Every user setting, stored as one serialized value: a new setting is a field with a default, and
 * the defaults below are the ones the spec opens with.
 */
@Serializable
data class RespireSettings(

    // region Schedule

    val work: DayWindow = DayWindow(LocalTime(9, 0), LocalTime(18, 0), Weekday.WEEKDAYS),
    val evening: DayWindow = DayWindow(LocalTime(18, 0), LocalTime(22, 0), Weekday.ALL),
    val quietHours: DayWindow = DayWindow(LocalTime(22, 0), LocalTime(8, 0), Weekday.ALL),
    val windDown: LocalTime = LocalTime(21, 30),

    // endregion

    // region Hydration

    val waterGoalMl: Int = 2000,
    val quickAddMl: List<Int> = listOf(250, 500, 750),

    // endregion

    // region Eye breaks

    val eyeBreakIntervalMinutes: Int = 20,
    val eyeBreakSecondLine: Boolean = true,

    // endregion

    // region Breathing

    val breathingHaptics: Boolean = true,
    val breathingTone: Boolean = false,
    val breathingMinutes: Int = 2,
    val breathingSlot: LocalTime? = null,

    // endregion

    // region Desk body

    val deskIntervalMinutes: Int = 60,

    // endregion

    // region Reminders

    val reminderSound: Boolean = true,
    val reminderVibration: Boolean = true,

    // endregion
)
