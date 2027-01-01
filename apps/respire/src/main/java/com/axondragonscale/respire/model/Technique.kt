package com.axondragonscale.respire.model

import kotlinx.serialization.Serializable
import kotlin.math.floor
import kotlin.math.roundToInt

/** One breath phase word. */
@Serializable
enum class BreathPhase(val label: String) {
    Inhale("Inhale"),
    Hold("Hold"),
    Exhale("Exhale"),
}

/** One timed phase inside a breathing pattern; fractional seconds support Coherent 5.5. */
@Serializable
data class BreathPhaseSpec(val phase: BreathPhase, val seconds: Double) {
    val secondsLabel: String get() = formatBreathSeconds(seconds)
}

/** Custom technique limits and its default three-phase pattern. */
object CustomTechnique {
    const val MAX_PHASES = 4
    const val MIN_SECONDS = 1.0
    const val MAX_SECONDS = 20.0

    val DEFAULT_PHASES: List<BreathPhaseSpec> = listOf(
        BreathPhaseSpec(BreathPhase.Inhale, 4.0),
        BreathPhaseSpec(BreathPhase.Hold, 4.0),
        BreathPhaseSpec(BreathPhase.Exhale, 6.0),
    )

    /** Clamps a custom pattern to one to four phases of one to twenty seconds. */
    fun sanitize(phases: List<BreathPhaseSpec>): List<BreathPhaseSpec> =
        phases.take(MAX_PHASES)
            .map { it.copy(seconds = it.seconds.coerceIn(MIN_SECONDS, MAX_SECONDS)) }
            .ifEmpty { DEFAULT_PHASES }

    /** The phase word a newly added phase gets at [index]: Inhale, Hold, Exhale, Hold. */
    fun phaseAt(index: Int): BreathPhase = when (index) {
        0 -> BreathPhase.Inhale
        2 -> BreathPhase.Exhale
        else -> BreathPhase.Hold
    }
}

/**
 * The six breathing techniques. Built-in patterns are fixed; Custom reads its phases from
 * settings. [cyclesFor] floors the session duration into whole cycles (six 4-7-8 cycles fit in
 * two minutes); the physiological sigh is a single round.
 */
@Serializable
enum class BreathingTechnique(
    val label: String,
    val intendedFor: String,
    val builtInPhases: List<BreathPhaseSpec>?,
) {
    Box(
        label = "Box",
        intendedFor = "Intended for a steady reset between tasks.",
        builtInPhases = listOf(
            BreathPhaseSpec(BreathPhase.Inhale, 4.0),
            BreathPhaseSpec(BreathPhase.Hold, 4.0),
            BreathPhaseSpec(BreathPhase.Exhale, 4.0),
            BreathPhaseSpec(BreathPhase.Hold, 4.0),
        ),
    ),
    FourSevenEight(
        label = "4-7-8",
        intendedFor = "Intended for wind-down.",
        builtInPhases = listOf(
            BreathPhaseSpec(BreathPhase.Inhale, 4.0),
            BreathPhaseSpec(BreathPhase.Hold, 7.0),
            BreathPhaseSpec(BreathPhase.Exhale, 8.0),
        ),
    ),
    Coherent(
        label = "Coherent",
        intendedFor = "Intended for stress, about 5.5 breaths a minute.",
        builtInPhases = listOf(
            BreathPhaseSpec(BreathPhase.Inhale, 5.5),
            BreathPhaseSpec(BreathPhase.Exhale, 5.5),
        ),
    ),
    ExtendedExhale(
        label = "Extended exhale",
        intendedFor = "Intended for a short reset.",
        builtInPhases = listOf(
            BreathPhaseSpec(BreathPhase.Inhale, 4.0),
            BreathPhaseSpec(BreathPhase.Exhale, 8.0),
        ),
    ),
    PhysiologicalSigh(
        label = "Physiological sigh",
        intendedFor = "Intended for the fastest acute reset.",
        builtInPhases = listOf(
            BreathPhaseSpec(BreathPhase.Inhale, 2.0),
            BreathPhaseSpec(BreathPhase.Inhale, 2.0),
            BreathPhaseSpec(BreathPhase.Exhale, 6.0),
        ),
    ),
    Custom(
        label = "Custom",
        intendedFor = "Intended for anything else.",
        builtInPhases = null,
    ),
    ;

    val singleRound: Boolean get() = this == PhysiologicalSigh

    fun phases(customPhases: List<BreathPhaseSpec> = CustomTechnique.DEFAULT_PHASES): List<BreathPhaseSpec> =
        builtInPhases ?: CustomTechnique.sanitize(customPhases)

    /** "Inhale 4 · hold 7 · exhale 8". */
    fun pattern(customPhases: List<BreathPhaseSpec> = CustomTechnique.DEFAULT_PHASES): String =
        formatBreathPattern(phases(customPhases))

    fun cycleSeconds(customPhases: List<BreathPhaseSpec> = CustomTechnique.DEFAULT_PHASES): Double =
        phases(customPhases).sumOf { it.seconds }

    fun cyclesFor(durationMinutes: Int, customPhases: List<BreathPhaseSpec> = CustomTechnique.DEFAULT_PHASES): Int {
        if (singleRound) return 1
        val cycle = cycleSeconds(customPhases)
        if (cycle <= 0.0) return 0
        return floor(durationMinutes * 60.0 / cycle).toInt().coerceAtLeast(1)
    }
}

/** Session durations offered in the Breathing sheet, in minutes. */
val BreathingDurations: List<Int> = listOf(1, 2, 3, 5)

/** Formats one phase value with no trailing ".0" and one decimal when needed. */
fun formatBreathSeconds(seconds: Double): String {
    val whole = seconds.toInt()
    val tenths = ((seconds - whole) * 10).roundToInt()
    return if (tenths == 0) whole.toString() else "$whole.$tenths"
}

/** Formats a phase list as "Inhale 4 · hold 7 · exhale 8". */
fun formatBreathPattern(phases: List<BreathPhaseSpec>): String =
    phases.mapIndexed { index, spec ->
        val word = if (index == 0) spec.phase.label else spec.phase.label.lowercase()
        "$word ${formatBreathSeconds(spec.seconds)}"
    }.joinToString(" · ")
