package com.axondragonscale.respire.ui.settings

import com.axondragonscale.respire.permission.ReminderPermission
import com.axondragonscale.respire.permission.ReminderPermissionState

data class ImportCountsUi(
    val recordedDays: String,
    val waterEntries: String,
    val practiceEntries: String,
    val settings: String,
)

enum class DataNotice(val label: String) {
    ExportSaved("Export saved"),
    DataImported("Data imported"),
}

sealed interface SettingsSheet {
    data object None : SettingsSheet
    data object Permissions : SettingsSheet
    data object ClearHistory : SettingsSheet
    data class ExportInfo(val fileName: String, val empty: Boolean) : SettingsSheet
    data class Exporting(val fileName: String) : SettingsSheet
    data class ExportFailed(val fileName: String) : SettingsSheet
    data object ImportOverview : SettingsSheet
    data class ImportReading(val fileName: String) : SettingsSheet
    data class ImportConfirm(
        val fileName: String,
        val meta: String,
        val counts: ImportCountsUi,
        val empty: Boolean,
    ) : SettingsSheet
    data object ImportWrongFile : SettingsSheet
    data object ImportDamaged : SettingsSheet
    data object ImportNewerVersion : SettingsSheet
    data object ImportSaveFailed : SettingsSheet
}

data class SettingsUiState(
    val loaded: Boolean = false,
    val scheduleLines: List<String> = emptyList(),
    val remindersNote: String = "",
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val permissionState: ReminderPermissionState = ReminderPermissionState(),
    val notificationsAsked: Boolean = false,
    val scheduleSaved: Boolean = false,
    val dataNotice: DataNotice? = null,
    val hasRecords: Boolean = false,
    val version: String = "",
    val sheet: SettingsSheet = SettingsSheet.None,
) {
    val notificationsStatus: String
        get() = ReminderPermission.Notifications.status(permissionState.notificationsGranted)
    val alarmsStatus: String
        get() = ReminderPermission.ExactAlarms.status(permissionState.alarmsGranted)
}
