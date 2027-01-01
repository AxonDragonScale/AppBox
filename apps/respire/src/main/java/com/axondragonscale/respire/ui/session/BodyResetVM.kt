package com.axondragonscale.respire.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.now
import com.axondragonscale.respire.model.DayPlan
import com.axondragonscale.respire.model.DeskRoutine
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.PracticeOutcome
import com.axondragonscale.respire.repository.PracticeRepository
import com.axondragonscale.respire.repository.RespirePrefsRepository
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
import kotlin.time.Clock
import kotlin.time.TimeSource

enum class BodyResetStatus { Loading, Running, Complete }

sealed interface BodyResetUiEvent {
    data class Start(val routine: DeskRoutine?) : BodyResetUiEvent
    data object Back : BodyResetUiEvent
    data object Next : BodyResetUiEvent
    data object Done : BodyResetUiEvent
}

sealed interface BodyResetUiEffect {
    data object Exit : BodyResetUiEffect
}

data class BodyResetUiState(
    val routine: DeskRoutine? = null,
    val stepIndex: Int = 0,
    val secondsRemaining: Int = 0,
    val status: BodyResetStatus = BodyResetStatus.Loading,
)

class BodyResetVM(
    private val prefsRepository: RespirePrefsRepository,
    private val practiceRepository: PracticeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BodyResetUiState())
    val uiState: StateFlow<BodyResetUiState> = _uiState.asStateFlow()

    private val _feedback = MutableSharedFlow<SessionFeedback>(extraBufferCapacity = 16)
    val feedback = _feedback.asSharedFlow()

    private val effectChannel = Channel<BodyResetUiEffect>(Channel.BUFFERED)
    val uiEffect = effectChannel.receiveAsFlow()

    private var started = false
    private var hapticsEnabled = true
    private var stepRemainingMs = 0L
    private var timerJob: Job? = null
    private var recordJob: Job? = null
    private var recorded = false

    fun onEvent(event: BodyResetUiEvent): Any = when (event) {
        is BodyResetUiEvent.Start -> start(event.routine)
        BodyResetUiEvent.Back -> previousStep()
        BodyResetUiEvent.Next -> nextStep()
        BodyResetUiEvent.Done -> finishAndExit()
    }

    private fun start(argument: DeskRoutine?) {
        if (started) return
        started = true
        viewModelScope.launch {
            val settings = prefsRepository.currentSettings()
            val routine = argument ?: resolveRoutine(settings)
            hapticsEnabled = settings.breathingHaptics
            _uiState.value = BodyResetUiState(
                routine = routine,
                stepIndex = 0,
                secondsRemaining = routine.steps.first().seconds,
                status = BodyResetStatus.Running,
            )
            stepRemainingMs = routine.steps.first().seconds * 1000L
            emitTick()
            startTimer()
        }
    }

    private fun resolveRoutine(settings: com.axondragonscale.respire.model.RespireSettings): DeskRoutine {
        val plan = DayPlan(settings)
        val now = LocalDateTime.now()
        val slots = plan.slotsOn(now.date, PracticeKind.DESK_BODY)
        val slot = slots.lastOrNull { it <= now } ?: slots.firstOrNull()
        val fromSlot = slot?.let { plan.deskRoutineFor(now.date, it) }
        return fromSlot ?: DeskRoutine.rotation(settings.enabledRoutines).first()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var last = TimeSource.Monotonic.markNow()
            while (isActive && _uiState.value.status == BodyResetStatus.Running) {
                delay(TICK_MS)
                val delta = last.elapsedNow().inWholeMilliseconds
                last = TimeSource.Monotonic.markNow()
                if (delta <= 0) continue
                stepRemainingMs -= delta
                if (stepRemainingMs <= 0) {
                    if (_uiState.value.stepIndex >= lastStepIndex()) {
                        complete()
                        break
                    }
                    advanceToNextStep(tick = true)
                    last = TimeSource.Monotonic.markNow()
                } else {
                    publishRunning()
                }
            }
        }
    }

    private fun publishRunning() {
        val state = _uiState.value
        if (state.status != BodyResetStatus.Running) return
        val seconds = ((stepRemainingMs + 999) / 1000).toInt().coerceAtLeast(0)
        if (seconds != state.secondsRemaining) {
            _uiState.value = state.copy(secondsRemaining = seconds)
        }
    }

    private fun previousStep() {
        val state = _uiState.value
        val routine = state.routine ?: return
        if (state.status != BodyResetStatus.Running || state.stepIndex <= 0) return
        timerJob?.cancel()
        val index = state.stepIndex - 1
        stepRemainingMs = routine.steps[index].seconds * 1000L
        _uiState.value = state.copy(stepIndex = index, secondsRemaining = routine.steps[index].seconds)
        emitTick()
        startTimer()
    }

    private fun nextStep() {
        val state = _uiState.value
        val routine = state.routine ?: return
        if (state.status != BodyResetStatus.Running) return
        if (state.stepIndex >= routine.steps.lastIndex) {
            complete()
            return
        }
        timerJob?.cancel()
        advanceToNextStep(tick = true)
        startTimer()
    }

    private fun advanceToNextStep(tick: Boolean) {
        val state = _uiState.value
        val routine = state.routine ?: return
        val index = (state.stepIndex + 1).coerceAtMost(routine.steps.lastIndex)
        stepRemainingMs = routine.steps[index].seconds * 1000L
        _uiState.value = state.copy(stepIndex = index, secondsRemaining = routine.steps[index].seconds)
        if (tick) emitTick()
    }

    private fun complete() {
        val state = _uiState.value
        val routine = state.routine ?: return
        if (state.status == BodyResetStatus.Complete) return
        timerJob?.cancel()
        _uiState.value = state.copy(
            stepIndex = routine.steps.lastIndex,
            secondsRemaining = 0,
            status = BodyResetStatus.Complete,
        )
        _feedback.tryEmit(SessionFeedback.Confirm)
        if (!recorded) {
            recorded = true
            recordJob = viewModelScope.launch {
                practiceRepository.record(
                    kind = PracticeKind.DESK_BODY,
                    outcome = PracticeOutcome.DONE,
                    at = Clock.System.now(),
                    seconds = routine.seconds,
                    detail = "${routine.label}: ${routine.steps.joinToString(" / ") { it.instruction }}",
                )
            }
        }
    }

    private fun finishAndExit() = viewModelScope.launch {
        recordJob?.join()
        effectChannel.send(BodyResetUiEffect.Exit)
    }

    private fun lastStepIndex(): Int = (_uiState.value.routine?.steps?.lastIndex) ?: 0

    private fun emitTick() {
        if (hapticsEnabled) _feedback.tryEmit(SessionFeedback.Tick)
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val TICK_MS = 50L
    }
}
