package com.axondragonscale.wallmatic.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.catchingSuspend
import com.axondragonscale.commons.log
import com.axondragonscale.wallmatic.background.UpdateCoordinator
import com.axondragonscale.wallmatic.model.Interval
import com.axondragonscale.wallmatic.model.TargetScreen
import com.axondragonscale.wallmatic.repository.ConfigRepository
import com.axondragonscale.wallmatic.repository.WallmaticRepository
import com.axondragonscale.wallmatic.ui.util.errorMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration

/**
 * Created by Ronak Harkhani on 22/06/24
 */
class HomeVM(
    private val repository: WallmaticRepository,
    private val configRepository: ConfigRepository,
    private val updateCoordinator: UpdateCoordinator,
) : ViewModel() {

    val uiState = MutableStateFlow(HomeUiState())

    private val uiEffectChannel = Channel<HomeUiEffect>(Channel.BUFFERED)
    val uiEffect = uiEffectChannel.receiveAsFlow().flowOn(Dispatchers.Main.immediate)

    private val reloadTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            reloadTrigger.flatMapLatest {
                combine(
                    configRepository.configFlow,
                    repository.observeFullAlbums(),
                ) { config, albums ->
                    val homeWallpaper = config.currentWallpaperIdFor(TargetScreen.Home)
                        ?.let { repository.getWallpaper(it) }
                    val lockWallpaper = config.currentWallpaperIdFor(TargetScreen.Lock)
                        ?.let { repository.getWallpaper(it) }

                    HomeUiState(
                        isLoading = false,
                        albums = albums,
                        config = config,
                        homeWallpaper = homeWallpaper,
                        lockWallpaper = lockWallpaper,
                    )
                }.catch { e ->
                    "HomeVM".log { e }
                    emit(HomeUiState(isLoading = false, error = "Couldn't load your albums."))
                }
            }.collect { uiState.value = it }
        }
    }

    fun onEvent(event: HomeUiEvent): Any = when (event) {
        is HomeUiEvent.AlbumSelected -> onAlbumSelected(event)
        is HomeUiEvent.IntervalUpdated -> onIntervalUpdated(event.interval)
        is HomeUiEvent.RetryUpdate -> onApplyNow(event.target)
        is HomeUiEvent.ChangeNow -> onApplyNow(event.target)
        HomeUiEvent.RetryLoad -> retryLoad()

        // Handled in Compose
        is HomeUiEvent.CreateAlbumClick,
        is HomeUiEvent.CustomIntervalClick,
        HomeUiEvent.SelectAlbumClick,
        is HomeUiEvent.NavigateToWallpaper -> Unit
    }

    private fun retryLoad() {
        uiState.update { it.copy(isLoading = true, error = null) }
        reloadTrigger.update { it + 1 }
    }

    private fun onAlbumSelected(event: HomeUiEvent.AlbumSelected) = viewModelScope.launch(Dispatchers.IO) {
        if (!beginApply()) return@launch
        try {
            val update = "HomeVM".catchingSuspend(onFinally = {}) {
                configRepository.update { config ->
                    if (!config.isInitialised) {
                        config.firstRun(event.albumId)
                    } else {
                        config.activate(event.albumId, event.target)
                    }
                }
            }
            if (update.isFailure()) {
                sendMessage("Couldn't change the album.")
                return@launch
            }
            applyNow(event.target)
        } finally {
            uiState.update { it.copy(isApplying = false) }
        }
    }

    private fun onApplyNow(target: TargetScreen) = viewModelScope.launch(Dispatchers.IO) {
        if (!beginApply()) return@launch
        try {
            applyNow(target)
        } finally {
            uiState.update { it.copy(isApplying = false) }
        }
    }

    private fun onIntervalUpdated(interval: Duration) = viewModelScope.launch(Dispatchers.IO) {
        val result = "HomeVM".catchingSuspend(onFinally = {}) {
            configRepository.setInterval(Interval.coerce(interval))
            updateCoordinator.reschedule()
        }
        if (result.isFailure()) sendMessage("Couldn't update the interval.")
    }

    private suspend fun applyNow(target: TargetScreen) {
        val outcome = "HomeVM".catchingSuspend(onFinally = {}) {
            updateCoordinator.applyNow(target)
        }
        outcome.getFailureResultOrNull()?.let {
            sendMessage("Couldn't apply the wallpaper.")
            return
        }
        outcome.getSuccessResultOrNull()?.errorMessage()?.let { sendMessage(it) }
    }

    private fun beginApply(): Boolean {
        val current = uiState.value
        if (current.isApplying) return false
        uiState.update { it.copy(isApplying = true) }
        return true
    }

    private suspend fun sendMessage(message: String) {
        uiEffectChannel.send(HomeUiEffect.ShowMessage(message))
    }
}
