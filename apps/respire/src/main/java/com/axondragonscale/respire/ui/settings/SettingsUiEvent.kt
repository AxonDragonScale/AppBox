package com.axondragonscale.respire.ui.settings

import android.net.Uri
import com.axondragonscale.respire.permission.ReminderPermission

sealed interface SettingsUiEvent {
    data class RefreshPermissions(val notificationsBlocked: Boolean) : SettingsUiEvent
    data object NotificationsAsked : SettingsUiEvent
    data class SetSound(val enabled: Boolean) : SettingsUiEvent
    data class SetVibration(val enabled: Boolean) : SettingsUiEvent
    data object OpenSchedule : SettingsUiEvent
    data object OpenPermissions : SettingsUiEvent
    data class AllowPermission(val permission: ReminderPermission) : SettingsUiEvent
    data object DismissSheet : SettingsUiEvent
    data object OpenClearHistory : SettingsUiEvent
    data object ConfirmClearHistory : SettingsUiEvent
    data object OpenExport : SettingsUiEvent
    data object ChooseExportLocation : SettingsUiEvent
    data class ExportLocationResult(val uri: Uri?) : SettingsUiEvent
    data object OpenImport : SettingsUiEvent
    data object ChooseImportFile : SettingsUiEvent
    data class ImportFileResult(val uri: Uri?) : SettingsUiEvent
    data object ConfirmImport : SettingsUiEvent
    data object RetryImport : SettingsUiEvent
}

sealed interface SettingsUiEffect {
    data class LaunchSavePicker(val fileName: String) : SettingsUiEffect
    data object LaunchFilePicker : SettingsUiEffect
}
