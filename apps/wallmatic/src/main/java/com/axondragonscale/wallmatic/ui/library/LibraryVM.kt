package com.axondragonscale.wallmatic.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.catchingSuspend
import com.axondragonscale.commons.log
import com.axondragonscale.wallmatic.background.UpdateCoordinator
import com.axondragonscale.wallmatic.core.AlbumEditResult
import com.axondragonscale.wallmatic.core.AlbumEditor
import com.axondragonscale.wallmatic.repository.ConfigRepository
import com.axondragonscale.wallmatic.repository.PreferencesRepository
import com.axondragonscale.wallmatic.repository.WallmaticRepository
import com.axondragonscale.wallmatic.ui.util.errorMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Created by Ronak Harkhani on 23/06/24
 */
class LibraryVM(
    private val repository: WallmaticRepository,
    private val configRepository: ConfigRepository,
    private val preferencesRepository: PreferencesRepository,
    private val albumEditor: AlbumEditor,
    private val updateCoordinator: UpdateCoordinator,
): ViewModel() {

    val uiState = MutableStateFlow(LibraryUiState())

    private val uiEffectChannel = Channel<LibraryUiEffect>(Channel.BUFFERED)
    val uiEffect = uiEffectChannel.receiveAsFlow().flowOn(Dispatchers.Main.immediate)

    private val reloadTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            reloadTrigger.flatMapLatest {
                combine(
                    repository.observeFullAlbums(),
                    configRepository.configFlow,
                    preferencesRepository.gridSize.flow,
                ) { albums, config, gridSize ->
                    LibraryUiState(
                        isLoading = false,
                        albums = albums,
                        config = config,
                        gridSize = gridSize,
                    )
                }
                    .distinctUntilChanged()
                    .catch { e ->
                        "LibraryVM".log { e }
                        emit(LibraryUiState(isLoading = false, error = "Couldn't load your albums."))
                    }
            }.collect { uiState.value = it }
        }
    }

    fun onEvent(event: LibraryUiEvent): Any = when (event) {
        is LibraryUiEvent.CreateAlbum -> createAlbum(event)
        is LibraryUiEvent.RenameAlbum -> renameAlbum(event)
        is LibraryUiEvent.DeleteAlbum -> deleteAlbum(event)
        is LibraryUiEvent.SetActive -> setActive(event)
        LibraryUiEvent.RetryLoad -> retryLoad()

        // Handled in the view
        is LibraryUiEvent.ShowAlbumActionsDialog -> Unit
        is LibraryUiEvent.ShowCreateAlbumDialog -> Unit
        is LibraryUiEvent.NavigateToAlbum -> Unit
    }

    private fun retryLoad() {
        uiState.update { it.copy(isLoading = true, error = null) }
        reloadTrigger.update { it + 1 }
    }

    private fun createAlbum(event: LibraryUiEvent.CreateAlbum) = viewModelScope.launch(Dispatchers.IO) {
        val result = "LibraryVM".catchingSuspend(onFinally = {}) {
            repository.saveAlbum(event.albumName)
        }
        val albumId = result.getSuccessResultOrNull()
        if (albumId == null || albumId <= 0) {
            sendMessage("Couldn't create the album.")
            return@launch
        }
        uiEffectChannel.send(LibraryUiEffect.NavigateToAlbum(albumId))
    }

    private fun renameAlbum(event: LibraryUiEvent.RenameAlbum) = viewModelScope.launch(Dispatchers.IO) {
        val result = "LibraryVM".catchingSuspend(onFinally = {}) {
            repository.renameAlbum(event.albumId, event.albumName)
        }
        if (result.isFailure()) sendMessage("Couldn't rename the album.")
    }

    private fun deleteAlbum(event: LibraryUiEvent.DeleteAlbum) = viewModelScope.launch(Dispatchers.IO) {
        val result = "LibraryVM".catchingSuspend(onFinally = {}) {
            albumEditor.removeAlbum(event.albumId)
        }
        val outcome = result.getSuccessResultOrNull()
        if (outcome == null || outcome is AlbumEditResult.Failed || result.isFailure()) {
            sendMessage("Couldn't delete the album.")
            return@launch
        }
        val reconcile = "LibraryVM".catchingSuspend(onFinally = {}) {
            updateCoordinator.albumsChanged()
        }
        if (reconcile.isFailure()) sendMessage("Album deleted, but the schedule couldn't be updated.")
    }

    private fun setActive(event: LibraryUiEvent.SetActive) = viewModelScope.launch(Dispatchers.IO) {
        if (!beginApply()) return@launch
        try {
            val update = "LibraryVM".catchingSuspend(onFinally = {}) {
                configRepository.update { it.activate(event.albumId, event.target) }
            }
            if (update.isFailure()) {
                sendMessage("Couldn't set the album active.")
                return@launch
            }
            applyNow(event)
        } finally {
            uiState.update { it.copy(isApplying = false) }
        }
    }

    private suspend fun applyNow(event: LibraryUiEvent.SetActive) {
        val outcome = "LibraryVM".catchingSuspend(onFinally = {}) {
            updateCoordinator.applyNow(event.target)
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
        uiEffectChannel.send(LibraryUiEffect.ShowMessage(message))
    }
}
