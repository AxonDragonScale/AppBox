package com.axondragonscale.respire.ui

import androidx.navigation3.runtime.NavKey
import com.axondragonscale.respire.model.DeskRoutine
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

object Route {

    // Top-level tabs
    @Serializable
    data object Now : NavKey

    @Serializable
    data object History : NavKey

    @Serializable
    data object Settings : NavKey

    // Sub-pages outside the nav
    @Serializable
    data class HistoryDay(val date: LocalDate) : NavKey

    @Serializable
    data object ScheduleEditor : NavKey

    @Serializable
    data object DevTools : NavKey

    // Full-screen sessions
    @Serializable
    data object EyeBreak : NavKey

    @Serializable
    data object Breathing : NavKey

    @Serializable
    data class BodyReset(val routine: DeskRoutine? = null) : NavKey

    @Serializable
    data object WindDown : NavKey
}

/** A notification tap waiting to be turned into a route once the shell is on screen. */
sealed interface ReminderTarget {
    data object Now : ReminderTarget
    data object EyeBreak : ReminderTarget
    data object Breathing : ReminderTarget
    data class BodyReset(val routine: DeskRoutine?) : ReminderTarget
    data object WindDown : ReminderTarget
}
