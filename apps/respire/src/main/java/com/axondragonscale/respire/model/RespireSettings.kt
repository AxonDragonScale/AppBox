package com.axondragonscale.respire.model

import kotlinx.datetime.LocalTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Every user setting, stored as one serialized value. A new setting is a field with a default and
 * old JSON decodes through those defaults (unknown fields ignored by CommonJson).
 */
@Serializable
data class RespireSettings(

    // region Schedule

    val timetable: Timetable = Timetable.Default,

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

    val breathingTechnique: BreathingTechnique = BreathingTechnique.FourSevenEight,
    val breathingMinutes: Int = 2,
    val breathingHaptics: Boolean = true,
    val breathingTone: Boolean = false,
    val breathingSlotEnabled: Boolean = false,
    val breathingSlotTime: LocalTime = LocalTime(15, 0),
    val breathingSlotTechnique: BreathingTechnique = BreathingTechnique.Box,
    val customTechniquePhases: List<BreathPhaseSpec> = CustomTechnique.DEFAULT_PHASES,

    // endregion

    // region Body reset

    val bodyResetIntervalMinutes: Int = 60,
    val enabledRoutines: Set<DeskRoutine> = DeskRoutine.entries.toSet(),

    // endregion

    // region Wind-down

    /**
     * Optional explicit clock-time override for wind-down; null derives 30 minutes before each
     * day's own end. The serialized key stays `windDownTime` so older settings still decode.
     */
    @SerialName("windDownTime")
    val windDownOverride: LocalTime? = null,
    val windDownTechnique: BreathingTechnique = BreathingTechnique.FourSevenEight,

    // endregion

    // region Reminders

    val reminderSound: Boolean = true,
    val reminderVibration: Boolean = true,

    // endregion
) {

    /** Phases a session of [technique] runs with: built-in pattern or the stored custom phases. */
    fun phasesFor(technique: BreathingTechnique): List<BreathPhaseSpec> =
        technique.phases(customTechniquePhases)

    /** The last body-reset routine cannot be switched off. */
    fun canDisableRoutine(routine: DeskRoutine): Boolean = enabledRoutines.size > 1 || routine !in enabledRoutines

    fun updateRoutine(routine: DeskRoutine, enabled: Boolean): RespireSettings {
        if (!enabled && !canDisableRoutine(routine)) return this
        val next = if (enabled) enabledRoutines + routine else enabledRoutines - routine
        return if (next.isEmpty()) this else copy(enabledRoutines = next)
    }
}
