package com.axondragonscale.wallmatic.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.catchingSuspend
import com.axondragonscale.commons.log
import com.axondragonscale.wallmatic.background.UpdateCoordinator
import com.axondragonscale.wallmatic.model.TargetScreen
import com.axondragonscale.wallmatic.repository.ConfigRepository
import com.axondragonscale.wallmatic.repository.PreferencesRepository
import com.axondragonscale.wallmatic.ui.util.errorMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Created by Ronak Harkhani on 09/06/24
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class SettingsVM(
    private val preferencesRepository: PreferencesRepository,
    private val configRepository: ConfigRepository,
    private val updateCoordinator: UpdateCoordinator,
) : ViewModel() {

    val uiState = MutableStateFlow(SettingsUiState())

    private val uiEffectChannel = Channel<SettingsUiEffect>(Channel.BUFFERED)
    val uiEffect = uiEffectChannel.receiveAsFlow().flowOn(Dispatchers.Main.immediate)

    private val reloadTrigger = MutableStateFlow(0)

    init {
        val mirrorHomeForLockFlow = configRepository.configFlow
            .map { it.mirrorHomeForLock }
            .distinctUntilChanged()

        viewModelScope.launch(Dispatchers.IO) {
            reloadTrigger.flatMapLatest {
                combine(
                    preferencesRepository.uiMode.flow,
                    preferencesRepository.dynamicTheme.flow,
                    preferencesRepository.gridSize.flow,
                    mirrorHomeForLockFlow,
                ) { uiMode, dynamicTheme, gridSize, mirrorHomeForLock ->
                    SettingsUiState(
                        uiMode = uiMode,
                        dynamicTheme = dynamicTheme,
                        gridSize = gridSize,
                        mirrorHomeForLock = mirrorHomeForLock,
                    )
                }.catch { e ->
                    "SettingsVM".log { e }
                    emit(SettingsUiState(error = "Couldn't load your settings."))
                }
            }.collect { uiState.value = it }
        }
    }

    fun onEvent(event: SettingsUiEvent): Any = when (event) {
        is SettingsUiEvent.UIModeUpdated -> updatePreference { preferencesRepository.uiMode.set(event.uiMode) }
        is SettingsUiEvent.DynamicThemeToggled ->
            updatePreference { preferencesRepository.dynamicTheme.set(event.dynamicTheme) }
        is SettingsUiEvent.GridSizedUpdated ->
            updatePreference { preferencesRepository.gridSize.set(event.gridSize) }
        is SettingsUiEvent.MirrorHomeForLockToggled -> onMirrorHomeForLockToggled(event.enabled)
        SettingsUiEvent.RetryLoad -> retryLoad()

        // Navigation events are handled in the composable
        SettingsUiEvent.NavigateToDevTools -> Unit
    }

    private fun retryLoad() {
        uiState.update { it.copy(error = null) }
        reloadTrigger.update { it + 1 }
    }

    private fun updatePreference(write: suspend () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val result = "SettingsVM".catchingSuspend(onFinally = {}) { write() }
        if (result.isFailure()) sendMessage("Couldn't save the setting.")
    }

    private fun onMirrorHomeForLockToggled(enabled: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        if (uiState.value.isApplying) return@launch
        uiState.update { it.copy(isApplying = true) }
        try {
            val configResult = "SettingsVM".catchingSuspend(onFinally = {}) {
                configRepository.configFlow.firstOrNull()
            }
            val config = configResult.getSuccessResultOrNull()
            if (configResult.isFailure() || config == null) {
                sendMessage("Couldn't update mirroring.")
                return@launch
            }
            if (enabled && config.home.albumId == null) {
                sendMessage("Select a Home album before mirroring.")
                return@launch
            }

            val update = "SettingsVM".catchingSuspend(onFinally = {}) {
                configRepository.update { it.copy(mirrorHomeForLock = enabled) }
            }
            if (update.isFailure()) {
                sendMessage("Couldn't update mirroring.")
                return@launch
            }
            if (enabled || config.lock.albumId != null) {
                val outcome = "SettingsVM".catchingSuspend(onFinally = {}) {
                    updateCoordinator.applyNow(if (enabled) TargetScreen.Home else TargetScreen.Lock)
                }
                outcome.getFailureResultOrNull()?.let {
                    sendMessage("Couldn't apply the wallpaper.")
                    return@launch
                }
                outcome.getSuccessResultOrNull()?.errorMessage()?.let { sendMessage(it) }
            }
        } finally {
            uiState.update { it.copy(isApplying = false) }
        }
    }

    private suspend fun sendMessage(message: String) {
        uiEffectChannel.send(SettingsUiEffect.ShowMessage(message))
    }
}
