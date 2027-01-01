package com.axondragonscale.limitless.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.Result
import com.axondragonscale.commons.collect
import com.axondragonscale.limitless.backup.BackupManager
import com.axondragonscale.limitless.repository.AppPrefsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Created by Ronak Harkhani on 01/11/24
 */
class SettingsVM(
    private val appPrefsRepository: AppPrefsRepository,
    private val backupManager: BackupManager,
): ViewModel() {

    val uiState = MutableStateFlow(SettingsUiState())

    init {
        viewModelScope.launch(Dispatchers.Default) {
            combine(
                appPrefsRepository.uiMode.flow,
                appPrefsRepository.dynamicTheme.flow,
                appPrefsRepository.highlightCurrentDay.flow,
            ) { uiMode, dynamicTheme, highlightCurrentDay ->
                uiState.update {
                    it.copy(
                        uiMode = uiMode,
                        dynamicTheme = dynamicTheme,
                        highlightCurrentDay = highlightCurrentDay,
                    )
                }
            }.collect()
        }
    }

    fun onEvent(event: SettingsUiEvent): Any = when (event) {
        is SettingsUiEvent.UIModeUpdated -> onUiModeUpdated(event)
        is SettingsUiEvent.DynamicThemeToggled -> onDynamicThemeToggled(event)
        is SettingsUiEvent.HighlightCurrentDayToggled -> onHighlightCurrentDayToggled(event)
        is SettingsUiEvent.ExportData -> exportData(event)
        is SettingsUiEvent.ImportData -> importData(event)
        SettingsUiEvent.DismissBackupMessage -> dismissBackupMessage()

        // Handled in compose
        SettingsUiEvent.NavigateBack -> Unit
        SettingsUiEvent.NavigateToDevTools -> Unit
    }

    private fun onUiModeUpdated(
        event: SettingsUiEvent.UIModeUpdated
    ) = viewModelScope.launch(Dispatchers.Default) {
        appPrefsRepository.uiMode.set(event.uiMode)
    }

    private fun onDynamicThemeToggled(
        event: SettingsUiEvent.DynamicThemeToggled
    ) = viewModelScope.launch(Dispatchers.Default) {
        appPrefsRepository.dynamicTheme.set(event.dynamicTheme)
    }

    private fun onHighlightCurrentDayToggled(
        event: SettingsUiEvent.HighlightCurrentDayToggled
    ) = viewModelScope.launch(Dispatchers.Default) {
        appPrefsRepository.highlightCurrentDay.set(event.highlightCurrentDay)
    }

    private fun exportData(event: SettingsUiEvent.ExportData) = viewModelScope.launch {
        uiState.update { it.copy(isBackupInProgress = true, backupMessage = null) }
        val message = when (val result = backupManager.exportTo(event.uri)) {
            is Result.Success -> "Data exported"
            is Result.Failure -> result.data
        }
        uiState.update { it.copy(isBackupInProgress = false, backupMessage = message) }
    }

    private fun importData(event: SettingsUiEvent.ImportData) = viewModelScope.launch {
        uiState.update { it.copy(isBackupInProgress = true, backupMessage = null) }
        val message = when (val result = backupManager.importFrom(event.uri)) {
            is Result.Success -> "Data imported"
            is Result.Failure -> result.data
        }
        uiState.update { it.copy(isBackupInProgress = false, backupMessage = message) }
    }

    private fun dismissBackupMessage() {
        uiState.update { it.copy(backupMessage = null) }
    }

}
