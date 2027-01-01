package com.axondragonscale.wallmatic.ui.album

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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Created by Ronak Harkhani on 23/06/24
 */
internal class AlbumVM(
    private val albumId: Int,
    private val repository: WallmaticRepository,
    private val configRepository: ConfigRepository,
    private val preferencesRepository: PreferencesRepository,
    private val albumEditor: AlbumEditor,
    private val updateCoordinator: UpdateCoordinator,
) : ViewModel() {

    val uiState = MutableStateFlow(AlbumUiState())

    private val uiEffectChannel = Channel<AlbumUiEffect>(Channel.BUFFERED)
    val uiEffect = uiEffectChannel.receiveAsFlow().flowOn(Dispatchers.Main.immediate)

    private val reloadTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            reloadTrigger.flatMapLatest {
                combine(
                    configRepository.configFlow,
                    preferencesRepository.gridSize.flow,
                    repository.observeFullAlbums(),
                ) { config, gridSize, albums ->
                    AlbumUiState(
                        loading = false,
                        gridSize = gridSize,
                        album = albums.firstOrNull { it.id == albumId },
                        targetLabel = config.activeLabelFor(albumId),
                        isActive = config.activeTargetsFor(albumId).isNotEmpty(),
                        activatableTargets = config.activatableTargetsFor(albumId),
                    )
                }.catch { e ->
                    "AlbumVM".log { e }
                    emit(AlbumUiState(loading = false, error = "Couldn't load this album."))
                }
            }.collect { uiState.value = it }
        }
    }

    fun onEvent(event: AlbumUiEvent): Any = when (event) {
        is AlbumUiEvent.FolderSelected -> onFolderSelected(event)
        is AlbumUiEvent.ImagesSelected -> onImagesSelected(event)
        is AlbumUiEvent.DeleteFolder -> onDeleteFolder(event)
        is AlbumUiEvent.SetWallpaper -> onSetWallpaper(event)
        is AlbumUiEvent.BlacklistWallpaper -> onBlacklistWallpaper(event)
        is AlbumUiEvent.WhitelistWallpaper -> onWhitelistWallpaper(event)
        is AlbumUiEvent.SetActive -> onSetActive(event)
        AlbumUiEvent.RetryLoad -> retryLoad()

        // Handled by View
        is AlbumUiEvent.NavigateToWallpaper -> Unit
        is AlbumUiEvent.NavigateToFolder -> Unit
        is AlbumUiEvent.ShowFolderActions -> Unit
        is AlbumUiEvent.ShowWallpaperActions -> Unit
    }

    private fun retryLoad() {
        uiState.update { it.copy(loading = true, error = null) }
        reloadTrigger.update { it + 1 }
    }

    private fun onFolderSelected(event: AlbumUiEvent.FolderSelected) = viewModelScope.launch(Dispatchers.IO) {
        val result = "AlbumVM".catchingSuspend(onFinally = {}) {
            albumEditor.addFolder(albumId, event.uri)
        }
        val outcome = result.getSuccessResultOrNull()
        sendMessage(
            when (outcome) {
                is AlbumEditResult.Added -> "Folder added."
                is AlbumEditResult.Rejected -> when (outcome.reason) {
                    AlbumEditResult.Rejection.Duplicate -> "That folder is already in this album."
                    AlbumEditResult.Rejection.Empty -> "That folder has no wallpapers."
                    AlbumEditResult.Rejection.Invalid -> "That folder isn't available."
                    AlbumEditResult.Rejection.PermissionDenied -> "Couldn't keep access to that folder."
                }
                else -> "Couldn't add the folder."
            },
        )
    }

    private fun onImagesSelected(event: AlbumUiEvent.ImagesSelected) = viewModelScope.launch(Dispatchers.IO) {
        val result = "AlbumVM".catchingSuspend(onFinally = {}) {
            albumEditor.addWallpapers(albumId, event.uris)
        }
        val outcome = result.getSuccessResultOrNull()
        sendMessage(
            when (outcome) {
                is AlbumEditResult.Added -> {
                    val added = "${outcome.count} ${wallpaperNoun(outcome.count)} added."
                    if (outcome.skipped > 0) "$added ${outcome.skipped} skipped." else added
                }
                is AlbumEditResult.Rejected -> when (outcome.reason) {
                    AlbumEditResult.Rejection.Duplicate -> "Those wallpapers are already in this album."
                    AlbumEditResult.Rejection.Empty -> "Nothing selected."
                    AlbumEditResult.Rejection.Invalid -> "Those files can't be added."
                    AlbumEditResult.Rejection.PermissionDenied -> "Couldn't keep access to the selected wallpapers."
                }
                else -> "Couldn't add the wallpapers."
            },
        )
    }

    private fun onDeleteFolder(event: AlbumUiEvent.DeleteFolder) = viewModelScope.launch(Dispatchers.IO) {
        val result = "AlbumVM".catchingSuspend(onFinally = {}) {
            albumEditor.removeFolder(event.folderId)
        }
        val outcome = result.getSuccessResultOrNull()
        if (outcome !is AlbumEditResult.Removed) {
            sendMessage("Couldn't delete the folder.")
            return@launch
        }
        val reconcile = "AlbumVM".catchingSuspend(onFinally = {}) {
            updateCoordinator.albumsChanged()
        }
        if (reconcile.isFailure()) sendMessage("Folder deleted, but the schedule couldn't be updated.")
    }

    private fun onSetWallpaper(event: AlbumUiEvent.SetWallpaper) = viewModelScope.launch(Dispatchers.IO) {
        if (!beginApply()) return@launch
        try {
            val outcome = "AlbumVM".catchingSuspend(onFinally = {}) {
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

    private fun onBlacklistWallpaper(event: AlbumUiEvent.BlacklistWallpaper) =
        viewModelScope.launch(Dispatchers.IO) {
            val result = "AlbumVM".catchingSuspend(onFinally = {}) {
                repository.setBlacklisted(event.wallpaper.id, true)
            }
            if (result.isFailure()) sendMessage("Couldn't update the wallpaper.")
        }

    private fun onWhitelistWallpaper(event: AlbumUiEvent.WhitelistWallpaper) =
        viewModelScope.launch(Dispatchers.IO) {
            val result = "AlbumVM".catchingSuspend(onFinally = {}) {
                repository.setBlacklisted(event.wallpaper.id, false)
            }
            if (result.isFailure()) sendMessage("Couldn't update the wallpaper.")
        }

    private fun onSetActive(event: AlbumUiEvent.SetActive) = viewModelScope.launch(Dispatchers.IO) {
        if (!beginApply()) return@launch
        try {
            val update = "AlbumVM".catchingSuspend(onFinally = {}) {
                configRepository.update { it.activate(albumId, event.target) }
            }
            if (update.isFailure()) {
                sendMessage("Couldn't set the album active.")
                return@launch
            }
            val outcome = "AlbumVM".catchingSuspend(onFinally = {}) {
                updateCoordinator.applyNow(event.target)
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
        uiEffectChannel.send(AlbumUiEffect.ShowMessage(message))
    }

    private fun wallpaperNoun(count: Int) = if (count == 1) "wallpaper" else "wallpapers"
}
