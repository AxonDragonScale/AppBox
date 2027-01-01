package com.axondragonscale.respire.ui.session

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.catching
import com.axondragonscale.respire.model.BreathPhase
import com.axondragonscale.respire.model.BreathPhaseSpec
import com.axondragonscale.respire.model.BreathingTechnique
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.PracticeOutcome
import com.axondragonscale.respire.repository.PracticeRepository
import com.axondragonscale.respire.repository.RespirePrefsRepository
import com.axondragonscale.respire.ui.component.LanternPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToLong
import kotlin.time.Clock
import kotlin.time.TimeSource

enum class BreathingStatus { Running, Paused, Complete, Ended }

sealed interface BreathingUiEvent {
    data object Pause : BreathingUiEvent
    data object Resume : BreathingUiEvent
    data object End : BreathingUiEvent
    data object Cancel : BreathingUiEvent
    data object Done : BreathingUiEvent
}

sealed interface BreathingUiEffect {
    data object Exit : BreathingUiEffect
}

data class BreathingUiState(
    val loading: Boolean = false,
    val techniqueLabel: String = "4-7-8",
    val pattern: String = "Inhale 4 · hold 7 · exhale 8",
    val status: BreathingStatus = BreathingStatus.Running,
    val phaseLabel: String = "Inhale",
    val phaseSecondsLabel: String? = "4",
    val phaseRemainingSeconds: Double? = 4.0,
    val phaseProgress: Float = 0f,
    val lanternPhase: LanternPhase = LanternPhase.Inhale,
    val remainingSeconds: Int = 120,
    val folio: String = "Session remaining · cycle 1 of 6",
    val hintVisible: Boolean = true,
)

class BreathingVM(
    private val prefsRepository: RespirePrefsRepository,
    private val practiceRepository: PracticeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BreathingUiState(loading = true))
    val uiState: StateFlow<BreathingUiState> = _uiState.asStateFlow()

    private val _feedback = MutableSharedFlow<SessionFeedback>(extraBufferCapacity = 16)
    val feedback = _feedback.asSharedFlow()

    private val effectChannel = Channel<BreathingUiEffect>(Channel.BUFFERED)
    val uiEffect = effectChannel.receiveAsFlow()

    private var initialised = false
    private var status = BreathingStatus.Running
    private var techniqueLabel = "4-7-8"
    private var phases: List<BreathPhaseSpec> = emptyList()
    private var cycles = 1
    private var totalMs = 0L
    private var remainingMs = 0L
    private var cycleMs = 1L
    private var phaseIndex = 0
    private var phaseRemainingMs = 0L
    private var hapticsEnabled = true
    private var toneEnabled = false
    private var tone: ToneGenerator? = null
    private var loopJob: Job? = null
    private var pauseJob: Job? = null
    private var recordJob: Job? = null
    private var recorded = false
    private var cancelled = false

    init {
        viewModelScope.launch {
            val settings = prefsRepository.currentSettings()
            if (cancelled) return@launch
            val technique = settings.breathingTechnique
            val customPhases = settings.customTechniquePhases
            val loadedPhases = technique.phases(customPhases).ifEmpty { BreathPhaseSpec(BreathPhase.Inhale, 4.0).let(::listOf) }
            techniqueLabel = technique.label
            phases = loadedPhases
            cycles = technique.cyclesFor(settings.breathingMinutes, customPhases).coerceAtLeast(1)
            cycleMs = (technique.cycleSeconds(customPhases) * 1000.0).roundToLong().coerceAtLeast(1L)
            totalMs = if (technique.singleRound) {
                loadedPhases.sumOf { (it.seconds * 1000.0).roundToLong() }.coerceAtLeast(1L)
            } else {
                settings.breathingMinutes * 60_000L
            }
            remainingMs = totalMs
            phaseIndex = 0
            phaseRemainingMs = breathPhaseDurationMs(phases[0])
            hapticsEnabled = settings.breathingHaptics
            toneEnabled = settings.breathingTone
            if (toneEnabled) {
                tone = this@BreathingVM.catching {
                    ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME)
                }.getSuccessResultOrNull()
            }
            initialised = true
            status = BreathingStatus.Running
            _uiState.value = BreathingUiState(
                techniqueLabel = techniqueLabel,
                pattern = technique.pattern(customPhases),
            )
            publishRunning()
            emitTick()
            startLoop()
        }
    }

    fun onEvent(event: BreathingUiEvent): Any = when (event) {
        BreathingUiEvent.Pause -> pause()
        BreathingUiEvent.Resume -> resume()
        BreathingUiEvent.End -> finishEnded()
        BreathingUiEvent.Cancel -> cancel()
        BreathingUiEvent.Done -> finishAndExit()
    }

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            var last = TimeSource.Monotonic.markNow()
            while (isActive && !cancelled && status == BreathingStatus.Running && remainingMs > 0) {
                delay(TICK_MS)
                val delta = last.elapsedNow().inWholeMilliseconds
                last = TimeSource.Monotonic.markNow()
                if (delta > 0) advance(delta)
            }
        }
    }

    private fun advance(deltaMs: Long) {
        if (cancelled) return
        var delta = deltaMs
        while (delta > 0 && remainingMs > 0 && !cancelled) {
            val step = minOf(delta, phaseRemainingMs.coerceAtLeast(1L), remainingMs)
            remainingMs -= step
            phaseRemainingMs -= step
            delta -= step
            if (remainingMs <= 0) {
                complete()
                return
            }
            if (phaseRemainingMs <= 0) {
                phaseIndex = (phaseIndex + 1) % phases.size
                phaseRemainingMs = breathPhaseDurationMs(phases[phaseIndex])
                emitTick()
            }
        }
        publishRunning()
    }

    private fun publishRunning() {
        if (status != BreathingStatus.Running || !initialised || cancelled) return
        val frame = breathFrame(
            phases = phases,
            phaseIndex = phaseIndex,
            phaseRemainingMs = phaseRemainingMs,
            remainingMs = remainingMs,
            totalMs = totalMs,
            cycleMs = cycleMs,
            cycles = cycles,
            folioPrefix = "Session remaining",
        )
        _uiState.value = _uiState.value.copy(
            status = BreathingStatus.Running,
            phaseLabel = frame.phaseLabel,
            phaseSecondsLabel = frame.phaseSecondsLabel,
            phaseRemainingSeconds = frame.phaseRemainingSeconds,
            phaseProgress = frame.phaseProgress,
            lanternPhase = frame.lanternPhase,
            remainingSeconds = frame.remainingSeconds,
            folio = frame.folio,
            hintVisible = true,
        )
    }

    private fun pause() {
        if (status != BreathingStatus.Running || !initialised || cancelled) return
        loopJob?.cancel()
        status = BreathingStatus.Paused
        _uiState.value = _uiState.value.copy(
            status = BreathingStatus.Paused,
            phaseLabel = "Paused",
            phaseSecondsLabel = null,
            phaseRemainingSeconds = null,
            folio = "Held for 5 minutes.",
            hintVisible = false,
        )
        pauseJob?.cancel()
        pauseJob = viewModelScope.launch {
            delay(PAUSE_TIMEOUT_MS)
            if (status == BreathingStatus.Paused) finishEnded()
        }
    }

    private fun resume() {
        if (status != BreathingStatus.Paused || !initialised || cancelled) return
        pauseJob?.cancel()
        val holdIndex = phases.indexOfFirst { it.phase == BreathPhase.Hold }
        phaseIndex = if (holdIndex >= 0) holdIndex else 0
        phaseRemainingMs = breathPhaseDurationMs(phases[phaseIndex])
        status = BreathingStatus.Running
        publishRunning()
        emitTick()
        startLoop()
    }

    private fun cancel() {
        if (status == BreathingStatus.Complete || status == BreathingStatus.Ended) return
        cancelled = true
        loopJob?.cancel()
        pauseJob?.cancel()
        viewModelScope.launch { effectChannel.send(BreathingUiEffect.Exit) }
    }

    private fun complete() {
        if (cancelled) return
        if (status == BreathingStatus.Complete || status == BreathingStatus.Ended) return
        loopJob?.cancel()
        pauseJob?.cancel()
        status = BreathingStatus.Complete
        val elapsedSeconds = (totalMs / 1000).toInt()
        _uiState.value = _uiState.value.copy(
            status = BreathingStatus.Complete,
            phaseLabel = "Complete",
            phaseSecondsLabel = null,
            phaseRemainingSeconds = null,
            phaseProgress = 0f,
            lanternPhase = LanternPhase.Hold,
            remainingSeconds = 0,
            folio = "${durationLabel(totalMs)} · $cycles ${if (cycles == 1) "cycle" else "cycles"} recorded",
            hintVisible = false,
        )
        _feedback.tryEmit(SessionFeedback.Confirm)
        recordOnce(elapsedSeconds)
    }

    private fun finishEnded() {
        if (cancelled) return
        if (!initialised) return
        if (status == BreathingStatus.Complete || status == BreathingStatus.Ended) return
        loopJob?.cancel()
        pauseJob?.cancel()
        status = BreathingStatus.Ended
        val elapsedSeconds = ((totalMs - remainingMs) / 1000).toInt().coerceAtLeast(0)
        _uiState.value = _uiState.value.copy(
            status = BreathingStatus.Ended,
            phaseLabel = "Ended",
            phaseSecondsLabel = null,
            phaseRemainingSeconds = null,
            phaseProgress = 0f,
            lanternPhase = LanternPhase.Exhale,
            folio = "${formatTimer(elapsedSeconds)} recorded",
            hintVisible = false,
        )
        recordOnce(elapsedSeconds)
    }

    private fun recordOnce(seconds: Int) {
        if (recorded) return
        recorded = true
        recordJob = viewModelScope.launch {
            practiceRepository.record(
                kind = PracticeKind.BREATHING,
                outcome = PracticeOutcome.DONE,
                at = Clock.System.now(),
                seconds = seconds,
                detail = techniqueLabel,
            )
        }
    }

    private fun finishAndExit() = viewModelScope.launch {
        recordJob?.join()
        effectChannel.send(BreathingUiEffect.Exit)
    }

    private fun emitTick() {
        if (hapticsEnabled) _feedback.tryEmit(SessionFeedback.Tick)
        if (toneEnabled && tone != null) {
            this.catching { tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, TONE_MS) }
        }
    }

    override fun onCleared() {
        loopJob?.cancel()
        pauseJob?.cancel()
        this.catching { tone?.release() }
        tone = null
        super.onCleared()
    }

    companion object {
        private const val TICK_MS = 50L
        private const val PAUSE_TIMEOUT_MS = 5 * 60_000L
        private const val TONE_VOLUME = 35
        private const val TONE_MS = 120
    }
}
