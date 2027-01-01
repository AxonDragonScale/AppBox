package com.axondragonscale.respire.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.PracticeOutcome
import com.axondragonscale.respire.repository.PracticeRepository
import com.axondragonscale.respire.repository.RespirePrefsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.TimeSource

sealed interface EyeBreakUiEvent {
    data object Finish : EyeBreakUiEvent
    data object Cancel : EyeBreakUiEvent
}

sealed interface EyeBreakUiEffect {
    data object Exit : EyeBreakUiEffect
}

data class EyeBreakUiState(
    val secondLineEnabled: Boolean = true,
    val remainingSeconds: Int = 20,
)

class EyeBreakVM(
    private val prefsRepository: RespirePrefsRepository,
    private val practiceRepository: PracticeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EyeBreakUiState())
    val uiState: StateFlow<EyeBreakUiState> = _uiState.asStateFlow()

    private val effectChannel = Channel<EyeBreakUiEffect>(Channel.BUFFERED)
    val uiEffect = effectChannel.receiveAsFlow()

    private val started = TimeSource.Monotonic.markNow()
    private var loopJob: Job? = null
    private var terminal = false

    init {
        viewModelScope.launch {
            prefsRepository.settings
                .map { it.eyeBreakSecondLine }
                .distinctUntilChanged()
                .collect { enabled -> _uiState.value = _uiState.value.copy(secondLineEnabled = enabled) }
        }
        loopJob = viewModelScope.launch {
            while (isActive && !terminal) {
                val elapsedMs = started.elapsedNow().inWholeMilliseconds
                val elapsedSeconds = (elapsedMs / 1000).toInt().coerceIn(0, TOTAL_SECONDS)
                val remaining = TOTAL_SECONDS - elapsedSeconds
                if (_uiState.value.remainingSeconds != remaining) {
                    _uiState.value = _uiState.value.copy(remainingSeconds = remaining)
                }
                if (elapsedMs >= TOTAL_SECONDS * 1000L) {
                    finish(seconds = TOTAL_SECONDS)
                    break
                }
                delay(50)
            }
        }
    }

    fun onEvent(event: EyeBreakUiEvent): Any = when (event) {
        EyeBreakUiEvent.Finish -> finish(seconds = elapsedSeconds())
        EyeBreakUiEvent.Cancel -> cancel()
    }

    private fun elapsedSeconds(): Int {
        val elapsedMs = started.elapsedNow().inWholeMilliseconds
        return (elapsedMs / 1000).toInt().coerceIn(0, TOTAL_SECONDS)
    }

    private fun finish(seconds: Int) {
        if (terminal) return
        terminal = true
        loopJob?.cancel()
        viewModelScope.launch {
            practiceRepository.record(
                kind = PracticeKind.EYE_BREAK,
                outcome = PracticeOutcome.DONE,
                at = Clock.System.now(),
                seconds = seconds,
            )
            effectChannel.send(EyeBreakUiEffect.Exit)
        }
    }

    private fun cancel() {
        if (terminal) return
        terminal = true
        loopJob?.cancel()
        viewModelScope.launch { effectChannel.send(EyeBreakUiEffect.Exit) }
    }

    companion object {
        const val TOTAL_SECONDS = 20
    }
}
