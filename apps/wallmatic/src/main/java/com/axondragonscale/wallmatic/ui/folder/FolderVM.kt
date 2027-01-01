package com.axondragonscale.wallmatic.ui.folder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.catchingSuspend
import com.axondragonscale.commons.log
import com.axondragonscale.wallmatic.background.UpdateCoordinator
import com.axondragonscale.wallmatic.repository.PreferencesRepository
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

/**
 * Created by Ronak Harkhani on 17/09/24
 */
class FolderVM(
    private val folderId: Int,
    private val repository: WallmaticRepository,
    private val preferencesRepository: PreferencesRepository,
    private val updateCoordinator: UpdateCoordinator,
) : ViewModel() {

    val uiState = MutableStateFlow(FolderUiState())

    private val uiEffectChannel = Channel<FolderUiEffect>(Channel.BUFFERED)
    val uiEffect = uiEffectChannel.receiveAsFlow().flowOn(Dispatchers.Main.immediate)

    private val reloadTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            reloadTrigger.flatMapLatest {
                combine(
                    preferencesRepository.gridSize.flow,
                    repository.observeFullFolders(),
                ) { gridSize, folders ->
                    FolderUiState(
                        isLoading = false,
                        gridSize = gridSize,
                        folder = folders.firstOrNull { it.id == folderId },
                    )
                }.catch { e ->
                    "FolderVM".log { e }
                    emit(FolderUiState(isLoading = false, error = "Couldn't load this folder."))
                }
            }.collect { uiState.value = it }
        }
    }

    fun onEvent(event: FolderUiEvent): Any = when (event) {
        is FolderUiEvent.BlacklistWallpaper -> onBlacklistWallpaper(event)
        is FolderUiEvent.WhitelistWallpaper -> onWhitelistWallpaper(event)
        is FolderUiEvent.SetWallpaper -> onSetWallpaper(event)
        FolderUiEvent.RetryLoad -> retryLoad()

        // Handled by view
        is FolderUiEvent.NavigateToWallpaper -> Unit
        is FolderUiEvent.ShowWallpaperActions -> Unit
    }

    private fun retryLoad() {
        uiState.update { it.copy(isLoading = true, error = null) }
        reloadTrigger.update { it + 1 }
    }

    private fun onBlacklistWallpaper(event: FolderUiEvent.BlacklistWallpaper) =
        viewModelScope.launch(Dispatchers.IO) {
            val result = "FolderVM".catchingSuspend(onFinally = {}) {
                repository.setBlacklisted(event.wallpaper.id, true)
            }
            if (result.isFailure()) sendMessage("Couldn't update the wallpaper.")
        }

    private fun onWhitelistWallpaper(event: FolderUiEvent.WhitelistWallpaper) =
        viewModelScope.launch(Dispatchers.IO) {
            val result = "FolderVM".catchingSuspend(onFinally = {}) {
                repository.setBlacklisted(event.wallpaper.id, false)
            }
            if (result.isFailure()) sendMessage("Couldn't update the wallpaper.")
        }

    private fun onSetWallpaper(event: FolderUiEvent.SetWallpaper) = viewModelScope.launch(Dispatchers.IO) {
        if (!beginApply()) return@launch
        try {
            val outcome = "FolderVM".catchingSuspend(onFinally = {}) {
                updateCoordinator.applyWallpaper(event.wallpaper, event.target)
            }
            outcome.getFailureResultOrNull()?.let {
                sendMessage("Couldn't apply the wallpaper.")
                return@launch
            }
            outcome.getSuccessResultOrNull()?.errorMessage()?.let { sendMessage(it) }
        } finally {
            uiState.update { it.copy(isApplying = false) }
        }
    }

    private fun beginApply(): Boolean {
        val current = uiState.value
        if (current.isApplying) return false
        uiState.update { it.copy(isApplying = true) }
        return true
    }

    private suspend fun sendMessage(message: String) {
        uiEffectChannel.send(FolderUiEffect.ShowMessage(message))
    }
}
