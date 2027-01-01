package com.axondragonscale.respire.ui.session

import com.axondragonscale.respire.model.BreathPhase
import com.axondragonscale.respire.model.BreathPhaseSpec
import com.axondragonscale.respire.model.formatBreathSeconds
import com.axondragonscale.respire.ui.component.LanternPhase
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.roundToLong

internal data class BreathFrame(
    val phaseLabel: String,
    val phaseSecondsLabel: String,
    val phaseRemainingSeconds: Double,
    val lanternPhase: LanternPhase,
    val phaseProgress: Float,
    val remainingSeconds: Int,
    val cycle: Int,
    val cycles: Int,
    val folio: String,
)

internal fun breathPhaseDurationMs(spec: BreathPhaseSpec): Long =
    (spec.seconds * 1000.0).roundToLong().coerceAtLeast(1L)

/** "2 min" or "10 s" for a session total. */
internal fun durationLabel(totalMs: Long): String {
    val totalSeconds = (totalMs / 1000).toInt()
    return if (totalSeconds >= 60) "${totalSeconds / 60} min" else "$totalSeconds s"
}

/** One timer snapshot shared by the Breathing session and Wind-down's Breathe step. */
internal fun breathFrame(
    phases: List<BreathPhaseSpec>,
    phaseIndex: Int,
    phaseRemainingMs: Long,
    remainingMs: Long,
    totalMs: Long,
    cycleMs: Long,
    cycles: Int,
    folioPrefix: String,
): BreathFrame {
    val safePhases = phases.ifEmpty { listOf(BreathPhaseSpec(BreathPhase.Inhale, 4.0)) }
    val index = phaseIndex.coerceIn(0, safePhases.lastIndex)
    val phase = safePhases[index]
    val clampedRemainingMs = remainingMs.coerceAtLeast(0L)
    val remainingSeconds = ((clampedRemainingMs + 999) / 1000).toInt().coerceAtLeast(0)
    val elapsedMs = (totalMs - clampedRemainingMs).coerceAtLeast(0L)
    val safeCycleMs = cycleMs.coerceAtLeast(1L)
    val safeCycles = cycles.coerceAtLeast(1)
    val cycle = ((elapsedMs / safeCycleMs).toInt() + 1).coerceIn(1, safeCycles)

    val rawRemaining = phaseRemainingMs.coerceAtLeast(0L) / 1000.0
    val fractional = (phase.seconds * 10).roundToInt() % 10 != 0
    val displayedRemaining = if (fractional) {
        ceil(rawRemaining * 10.0 - 1e-9) / 10.0
    } else {
        ceil(rawRemaining - 1e-9).coerceAtLeast(0.0)
    }
    val lanternPhase = when (phase.phase) {
        BreathPhase.Inhale -> LanternPhase.Inhale
        BreathPhase.Hold -> LanternPhase.Hold
        BreathPhase.Exhale -> LanternPhase.Exhale
    }
    return BreathFrame(
        phaseLabel = phase.phase.label,
        phaseSecondsLabel = formatBreathSeconds(displayedRemaining),
        phaseRemainingSeconds = displayedRemaining,
        lanternPhase = lanternPhase,
        phaseProgress = phaseRunProgress(safePhases, index, phaseRemainingMs, elapsedMs, safeCycleMs),
        remainingSeconds = remainingSeconds,
        cycle = cycle,
        cycles = safeCycles,
        folio = "$folioPrefix · cycle $cycle of $safeCycles",
    )
}

/**
 * Progress over a contiguous run of same-phase specs (Physiological sigh's double inhale) so the
 * lantern never jumps back to minimum between two identical phases.
 */
private fun phaseRunProgress(
    phases: List<BreathPhaseSpec>,
    phaseIndex: Int,
    phaseRemainingMs: Long,
    elapsedMs: Long,
    cycleMs: Long,
): Float {
    val current = phases[phaseIndex]
    if (phases.all { it.phase == current.phase }) {
        val cycleElapsed = (elapsedMs % cycleMs).toDouble() / cycleMs.toDouble()
        return cycleElapsed.coerceIn(0.0, 1.0).toFloat()
    }
    var runDuration = breathPhaseDurationMs(current)
    var runElapsed = (runDuration - phaseRemainingMs).coerceIn(0L, runDuration)
    var index = phaseIndex
    var steps = 0
    while (steps < phases.size - 1) {
        val previous = (index - 1 + phases.size) % phases.size
        if (phases[previous].phase != current.phase) break
        val duration = breathPhaseDurationMs(phases[previous])
        runDuration += duration
        runElapsed += duration
        index = previous
        steps++
    }
    return (runElapsed.toDouble() / runDuration.toDouble()).coerceIn(0.0, 1.0).toFloat()
}

/** Maps phase + phase progress to the lantern size (0 = Exhale minimum, 1 = Inhale/Hold maximum). */
internal fun lanternSizeFraction(
    phase: LanternPhase,
    phaseProgress: Float,
    reducedMotion: Boolean,
): Float {
    if (reducedMotion) return if (phase == LanternPhase.Exhale) 0f else 1f
    val progress = phaseProgress.coerceIn(0f, 1f)
    return when (phase) {
        LanternPhase.Inhale -> progress
        LanternPhase.Hold -> 1f
        LanternPhase.Exhale -> 1f - progress
    }
}
