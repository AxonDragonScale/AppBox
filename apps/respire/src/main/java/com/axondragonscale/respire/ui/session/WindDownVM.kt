package com.axondragonscale.respire.ui.session

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.TIMEZONE
import com.axondragonscale.commons.catching
import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.commons.now
import com.axondragonscale.respire.model.BreathPhase
import com.axondragonscale.respire.model.BreathPhaseSpec
import com.axondragonscale.respire.model.DayPlan
import com.axondragonscale.respire.model.DeskRoutine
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
import kotlinx.datetime.LocalDateTime
import kotlin.math.roundToLong
import kotlin.time.Clock
import kotlin.time.TimeSource

enum class WindStep { Breathe, Neck, Lights }

enum class WindClosing { Complete, Partial }

sealed interface WindDownUiEvent {
    data object Skip : WindDownUiEvent
    data object Primary : WindDownUiEvent
    data class SetLightsTicked(val ticked: Boolean) : WindDownUiEvent
    data object Cancel : WindDownUiEvent
    data object Done : WindDownUiEvent
}

sealed interface WindDownUiEffect {
    data object Exit : WindDownUiEffect
}

data class WindDownUiState(
    val loading: Boolean = false,
    val timeLabel: String = "21:30",
    val techniqueLabel: String = "4-7-8",
    val techniquePattern: String = "Inhale 4 · hold 7 · exhale 8",
    val breatheDurationLabel: String = "2 min",
    val step: WindStep = WindStep.Breathe,
    val closing: WindClosing? = null,
    val breatheDone: Boolean = false,
    val breatheSkipped: Boolean = false,
    val neckDone: Boolean = false,
    val neckSkipped: Boolean = false,
    val lightsDone: Boolean = false,
    val lightsSkipped: Boolean = false,
    val lightsTicked: Boolean = false,
    val breathePhaseLabel: String = "Inhale",
    val breathePhaseSecondsLabel: String? = "4",
    val breathePhaseRemainingSeconds: Double? = 4.0,
    val breathePhaseProgress: Float = 0f,
    val breatheLanternPhase: LanternPhase = LanternPhase.Inhale,
    val breatheRemainingSeconds: Int = 120,
    val breatheFolio: String = "Breathe remaining · cycle 1 of 6",
    val neckSubStep: Int = 0,
    val neckSecondsRemaining: Int = 15,
)

class WindDownVM(
    private val prefsRepository: RespirePrefsRepository,
    private val practiceRepository: PracticeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WindDownUiState(loading = true))
    val uiState: StateFlow<WindDownUiState> = _uiState.asStateFlow()

    private val _feedback = MutableSharedFlow<SessionFeedback>(extraBufferCapacity = 16)
    val feedback = _feedback.asSharedFlow()

    private val effectChannel = Channel<WindDownUiEffect>(Channel.BUFFERED)
    val uiEffect = effectChannel.receiveAsFlow()

    private var initialised = false
    private var phases: List<BreathPhaseSpec> = emptyList()
    private var cycles = 1
    private var totalMs = 0L
    private var remainingMs = 0L
    private var cycleMs = 1L
    private var phaseIndex = 0
    private var phaseRemainingMs = 0L
    private var step = WindStep.Breathe
    private var neckSteps = DeskRoutine.NeckAndShoulders.steps
    private var neckSubStep = 0
    private var neckRemainingMs = 0L
    private var breatheDone = false
    private var breatheSkipped = false
    private var neckDone = false
    private var neckSkipped = false
    private var lightsDone = false
    private var lightsSkipped = false
    private var lightsTicked = false
    private var closing: WindClosing? = null
    private var hapticsEnabled = true
    private var toneEnabled = false
    private var tone: ToneGenerator? = null
    private var timerJob: Job? = null
    private var recordJob: Job? = null
    private var recorded = false
    private var cancelled = false
    private val startedAt = TimeSource.Monotonic.markNow()

    init {
        viewModelScope.launch {
            val settings = prefsRepository.currentSettings()
            if (cancelled) return@launch
            val technique = settings.windDownTechnique
            val customPhases = settings.customTechniquePhases
            val loadedPhases = technique.phases(customPhases).ifEmpty { listOf(BreathPhaseSpec(BreathPhase.Inhale, 4.0)) }
            phases = loadedPhases
            cycles = technique.cyclesFor(2, customPhases).coerceAtLeast(1)
            cycleMs = (technique.cycleSeconds(customPhases) * 1000.0).roundToLong().coerceAtLeast(1L)
            totalMs = if (technique.singleRound) {
                loadedPhases.sumOf { (it.seconds * 1000.0).roundToLong() }.coerceAtLeast(1L)
            } else {
                2 * 60_000L
            }
            remainingMs = totalMs
            phaseIndex = 0
            phaseRemainingMs = breathPhaseDurationMs(phases[0])
            hapticsEnabled = settings.breathingHaptics
            toneEnabled = settings.breathingTone
            if (toneEnabled) {
                tone = this@WindDownVM.catching { ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME) }
                    .getSuccessResultOrNull()
            }
            val now = LocalDateTime.now()
            val timeLabel = DayPlan(settings).windDownAt(now).time.formatHourMinute()
            initialised = true
            step = WindStep.Breathe
            neckSteps = DeskRoutine.NeckAndShoulders.steps
            _uiState.value = WindDownUiState(
                timeLabel = timeLabel,
                techniqueLabel = technique.label,
                techniquePattern = technique.pattern(customPhases),
                breatheDurationLabel = durationLabel(totalMs),
            )
            publishBreathe()
            emitTick()
            startLoop()
        }
    }

    fun onEvent(event: WindDownUiEvent): Any = when (event) {
        WindDownUiEvent.Skip -> skipStep()
        WindDownUiEvent.Primary -> primaryAction()
        is WindDownUiEvent.SetLightsTicked -> setLightsTicked(event.ticked)
        WindDownUiEvent.Cancel -> cancel()
        WindDownUiEvent.Done -> finishAndExit()
    }

    private fun startLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var last = TimeSource.Monotonic.markNow()
            while (isActive && !cancelled && closing == null && step != WindStep.Lights) {
                delay(TICK_MS)
                val delta = last.elapsedNow().inWholeMilliseconds
                last = TimeSource.Monotonic.markNow()
                if (delta <= 0) continue
                when (step) {
                    WindStep.Breathe -> advanceBreathe(delta)
                    WindStep.Neck -> advanceNeck(delta)
                    WindStep.Lights -> Unit
                }
            }
        }
    }

    private fun advanceBreathe(deltaMs: Long) {
        var delta = deltaMs
        while (delta > 0 && remainingMs > 0 && step == WindStep.Breathe) {
            val stepMs = minOf(delta, phaseRemainingMs.coerceAtLeast(1L), remainingMs)
            remainingMs -= stepMs
            phaseRemainingMs -= stepMs
            delta -= stepMs
            if (remainingMs <= 0) {
                breatheDone = true
                breatheSkipped = false
                enterNeck()
                return
            }
            if (phaseRemainingMs <= 0) {
                phaseIndex = (phaseIndex + 1) % phases.size
                phaseRemainingMs = breathPhaseDurationMs(phases[phaseIndex])
                emitTick()
            }
        }
        publishBreathe()
    }

    private fun advanceNeck(deltaMs: Long) {
        neckRemainingMs -= deltaMs
        if (neckRemainingMs <= 0) {
            if (neckSubStep < neckSteps.lastIndex) {
                neckSubStep++
                neckRemainingMs = neckSteps[neckSubStep].seconds * 1000L
                emitTick()
                publishNeck()
            } else {
                neckDone = true
                neckSkipped = false
                enterLights()
            }
        } else {
            publishNeck()
        }
    }

    private fun enterNeck() {
        step = WindStep.Neck
        neckSubStep = 0
        neckRemainingMs = neckSteps[0].seconds * 1000L
        emitTick()
        publishNeck()
    }

    private fun enterLights() {
        step = WindStep.Lights
        emitTick()
        publishLights()
    }

    private fun publishBreathe() {
        if (!initialised) return
        val frame = breathFrame(
            phases = phases,
            phaseIndex = phaseIndex,
            phaseRemainingMs = phaseRemainingMs,
            remainingMs = remainingMs,
            totalMs = totalMs,
            cycleMs = cycleMs,
            cycles = cycles,
            folioPrefix = "Breathe remaining",
        )
        _uiState.value = _uiState.value.copy(
            step = WindStep.Breathe,
            breathePhaseLabel = frame.phaseLabel,
            breathePhaseSecondsLabel = frame.phaseSecondsLabel,
            breathePhaseRemainingSeconds = frame.phaseRemainingSeconds,
            breathePhaseProgress = frame.phaseProgress,
            breatheLanternPhase = frame.lanternPhase,
            breatheRemainingSeconds = frame.remainingSeconds,
            breatheFolio = frame.folio,
            breatheDone = breatheDone,
            breatheSkipped = breatheSkipped,
            neckDone = neckDone,
            neckSkipped = neckSkipped,
            lightsDone = lightsDone,
            lightsSkipped = lightsSkipped,
            lightsTicked = lightsTicked,
            closing = closing,
        )
    }

    private fun publishNeck() {
        if (!initialised) return
        val seconds = ((neckRemainingMs + 999) / 1000).toInt().coerceAtLeast(0)
        _uiState.value = _uiState.value.copy(
            step = WindStep.Neck,
            breatheDone = breatheDone,
            breatheSkipped = breatheSkipped,
            neckDone = neckDone,
            neckSkipped = neckSkipped,
            lightsDone = lightsDone,
            lightsSkipped = lightsSkipped,
            lightsTicked = lightsTicked,
            neckSubStep = neckSubStep,
            neckSecondsRemaining = seconds,
            closing = closing,
        )
    }

    private fun publishLights() {
        if (!initialised) return
        _uiState.value = _uiState.value.copy(
            step = WindStep.Lights,
            breatheDone = breatheDone,
            breatheSkipped = breatheSkipped,
            neckDone = neckDone,
            neckSkipped = neckSkipped,
            lightsDone = lightsDone,
            lightsSkipped = lightsSkipped,
            lightsTicked = lightsTicked,
            closing = closing,
        )
    }

    private fun skipStep() {
        if (closing != null || !initialised) return
        when (step) {
            WindStep.Breathe -> {
                timerJob?.cancel()
                breatheSkipped = true
                breatheDone = false
                enterNeck()
                startLoop()
            }
            WindStep.Neck -> {
                timerJob?.cancel()
                neckSkipped = true
                neckDone = false
                enterLights()
            }
            WindStep.Lights -> {
                lightsSkipped = true
                lightsDone = false
                lightsTicked = false
                closeAndRecord()
            }
        }
    }

    private fun primaryAction() {
        if (closing != null || !initialised) return
        when (step) {
            WindStep.Breathe -> {
                timerJob?.cancel()
                breatheDone = true
                breatheSkipped = false
                enterNeck()
                startLoop()
            }
            WindStep.Neck -> {
                timerJob?.cancel()
                neckDone = true
                neckSkipped = false
                enterLights()
            }
            WindStep.Lights -> {
                timerJob?.cancel()
                if (lightsTicked) {
                    lightsDone = true
                    lightsSkipped = false
                } else {
                    lightsDone = false
                    lightsSkipped = true
                }
                closeAndRecord()
            }
        }
    }

    private fun setLightsTicked(ticked: Boolean) {
        if (closing != null || step != WindStep.Lights) return
        lightsTicked = ticked
        publishLights()
    }

    private fun closeAndRecord() {
        timerJob?.cancel()
        val complete = breatheDone && neckDone && lightsDone
        closing = if (complete) WindClosing.Complete else WindClosing.Partial
        lightsTicked = lightsDone
        publishLights()
        if (complete) _feedback.tryEmit(SessionFeedback.Confirm)
        if (!recorded) {
            recorded = true
            val elapsedSeconds = startedAt.elapsedNow().inWholeSeconds.toInt().coerceAtLeast(0)
            val completedLabels = buildList {
                if (breatheDone) add("Breathe")
                if (neckDone) add("Neck and shoulders")
                if (lightsDone) add("Dim the lights")
            }
            val detail = completedLabels.joinToString(", ").ifEmpty { "Skipped" }
            recordJob = viewModelScope.launch {
                practiceRepository.record(
                    kind = PracticeKind.WIND_DOWN,
                    outcome = PracticeOutcome.DONE,
                    at = Clock.System.now(),
                    seconds = elapsedSeconds,
                    detail = detail,
                )
            }
        }
    }

    private fun cancel() {
        if (closing != null || cancelled) return
        cancelled = true
        timerJob?.cancel()
        viewModelScope.launch { effectChannel.send(WindDownUiEffect.Exit) }
    }

    private fun finishAndExit() = viewModelScope.launch {
        recordJob?.join()
        effectChannel.send(WindDownUiEffect.Exit)
    }

    private fun emitTick() {
        if (hapticsEnabled) _feedback.tryEmit(SessionFeedback.Tick)
        if (toneEnabled && tone != null) {
            this.catching { tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, TONE_MS) }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        this.catching { tone?.release() }
        tone = null
        super.onCleared()
    }

    companion object {
        private const val TICK_MS = 50L
        private const val TONE_VOLUME = 35
        private const val TONE_MS = 120
    }
}
