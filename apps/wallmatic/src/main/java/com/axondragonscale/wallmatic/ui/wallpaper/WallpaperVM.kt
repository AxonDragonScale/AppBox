package com.axondragonscale.wallmatic.ui.wallpaper

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.catchingSuspend
import com.axondragonscale.wallmatic.background.UpdateCoordinator
import com.axondragonscale.wallmatic.core.MAX_CROP_ZOOM
import com.axondragonscale.wallmatic.core.MIN_CROP_ZOOM
import com.axondragonscale.wallmatic.model.WallpaperCrop
import com.axondragonscale.wallmatic.model.WallpaperUpdateResult
import com.axondragonscale.wallmatic.repository.WallmaticRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Created by Ronak Harkhani on 11/07/24
 */
class WallpaperVM(
    private val wallpaperId: Int,
    edit: Boolean,
    private val repository: WallmaticRepository,
    private val updateCoordinator: UpdateCoordinator,
) : ViewModel() {

    private val initialMode = if (edit) WallpaperMode.Edit else WallpaperMode.View

    val uiState = MutableStateFlow(WallpaperUiState(mode = initialMode))

    private val uiEffectChannel = Channel<WallpaperUiEffect>(Channel.BUFFERED)
    val uiEffect = uiEffectChannel.receiveAsFlow().flowOn(Dispatchers.Main.immediate)

    private var loadJob: Job? = null

    init {
        loadWallpaper()
    }

    fun onEvent(event: WallpaperUiEvent): Any = when (event) {
        WallpaperUiEvent.EnterEdit -> uiState.update { it.resetDraft(WallpaperMode.Edit) }

        WallpaperUiEvent.Back -> uiState.update {
            it.resetDraft(WallpaperMode.View)
        }

        is WallpaperUiEvent.ZoomChanged -> uiState.update {
            it.copy(
                draftCrop = it.draftCrop.copy(
                    zoom = event.zoom.coerceIn(MIN_CROP_ZOOM, MAX_CROP_ZOOM),
                ),
            )
        }

        is WallpaperUiEvent.FocusChanged -> uiState.update {
            it.copy(
                draftCrop = it.draftCrop.copy(
                    focalX = event.focalX.coerceIn(0f, 1f),
                    focalY = event.focalY.coerceIn(0f, 1f),
                ),
            )
        }

        WallpaperUiEvent.Center -> uiState.update {
            it.copy(draftCrop = it.draftCrop.copy(focalX = 0.5f, focalY = 0.5f))
        }

        WallpaperUiEvent.Reset -> uiState.update {
            it.copy(draftCrop = WallpaperCrop.Default)
        }

        WallpaperUiEvent.Save -> save()
        WallpaperUiEvent.RetryLoad -> loadWallpaper()

        is WallpaperUiEvent.Restore -> uiState.update { state ->
            if (state.wallpaper == null) state else state.copy(
                mode = event.mode,
                draftCrop = event.crop,
            )
        }
    }

    private fun loadWallpaper() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch(Dispatchers.IO) {
            uiState.update { it.copy(isLoading = true, error = null) }
            val result = "WallpaperVM".catchingSuspend(onFinally = {}) {
                repository.getWallpaper(wallpaperId)
            }
            if (result.isFailure()) {
                uiState.update {
                    it.copy(
                        isLoading = false,
                        wallpaper = null,
                        error = "Couldn't load this wallpaper.",
                    )
                }
                return@launch
            }
            uiState.update {
                it.copy(
                    isLoading = false,
                    wallpaper = result.getSuccessResultOrNull(),
                    error = null,
                ).resetDraft(initialMode)
            }
        }
    }

    private fun save() = viewModelScope.launch(Dispatchers.IO) {
        if (uiState.value.isSaving) return@launch
        val state = uiState.value
        val wallpaper = state.wallpaper ?: return@launch

        uiState.update { it.copy(isSaving = true) }
        try {
            val write = "WallpaperVM".catchingSuspend(onFinally = {}) {
                repository.updateWallpaperCrop(wallpaper.id, state.draftCrop)
            }
            if (write.isFailure()) {
                sendMessage("Couldn't save the crop.")
                return@launch
            }

            // id lives outside the constructor, so copy() would drop it and reapply would not match.
            val saved = wallpaper.copy(crop = state.draftCrop).apply { id = wallpaper.id }
            val reapply = "WallpaperVM".catchingSuspend(onFinally = {}) {
                updateCoordinator.reapply(saved)
            }
            uiState.update {
                it.copy(wallpaper = saved).resetDraft(WallpaperMode.View)
            }

            if (reapply.isFailure()) {
                sendMessage("Crop saved, but the wallpaper couldn't be re-applied.")
                return@launch
            }
            when (val outcome = reapply.getSuccessResultOrNull()) {
                is WallpaperUpdateResult.Failed ->
                    sendMessage("Crop saved, but the wallpaper couldn't be re-applied.")
                is WallpaperUpdateResult.Skipped ->
                    sendMessage("Crop saved, but no wallpaper was re-applied.")
                WallpaperUpdateResult.Updated,
                WallpaperUpdateResult.NotDue,
                null -> Unit
            }
        } finally {
            uiState.update { it.copy(isSaving = false) }
        }
    }

    private suspend fun sendMessage(message: String) {
        uiEffectChannel.send(WallpaperUiEffect.ShowMessage(message))
    }
}

private fun WallpaperUiState.resetDraft(mode: WallpaperMode) = copy(
    mode = mode,
    draftCrop = wallpaper?.crop ?: WallpaperCrop.Default,
)
