package com.axondragonscale.respire.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.AppInfo
import com.axondragonscale.commons.catchingSuspend
import com.axondragonscale.commons.today
import com.axondragonscale.respire.backup.BackupData
import com.axondragonscale.respire.backup.BackupExport
import com.axondragonscale.respire.backup.BackupService
import com.axondragonscale.respire.backup.ImportValidation
import com.axondragonscale.respire.permission.ReminderPermission
import com.axondragonscale.respire.permission.ReminderPermissions
import com.axondragonscale.respire.permission.ReminderPermissionState
import com.axondragonscale.respire.reminder.ReminderScheduler
import com.axondragonscale.respire.repository.PracticeRepository
import com.axondragonscale.respire.repository.RespireDataRepository
import com.axondragonscale.respire.repository.RespirePrefsRepository
import com.axondragonscale.respire.repository.WaterRepository
import com.axondragonscale.respire.model.remindersSummary
import com.axondragonscale.respire.model.timeSummaryLines
import com.axondragonscale.respire.ui.settings.data.BackupFileIo
import com.axondragonscale.respire.ui.settings.data.importCountsUi
import com.axondragonscale.respire.ui.settings.data.importMeta
import com.axondragonscale.respire.ui.settings.data.isImportEmpty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

class SettingsVM(
    private val context: Context,
    private val prefsRepository: RespirePrefsRepository,
    private val waterRepository: WaterRepository,
    private val practiceRepository: PracticeRepository,
    private val dataRepository: RespireDataRepository,
    private val permissions: ReminderPermissions,
    private val backupService: BackupService,
    private val reminderScheduler: ReminderScheduler,
    private val noticeStore: SettingsNoticeStore,
) : ViewModel() {

    // region State

    private data class OverlayState(
        val sheet: SettingsSheet = SettingsSheet.None,
        val scheduleSaved: Boolean = false,
        val dataNotice: DataNotice? = null,
    )

    private data class PendingImport(val data: BackupData, val fileName: String)

    private val overlay = MutableStateFlow(OverlayState())
    private val permissionState = MutableStateFlow(permissions.state())

    private val uiEffectChannel = Channel<SettingsUiEffect>(Channel.BUFFERED)
    val uiEffect = uiEffectChannel.receiveAsFlow().flowOn(Dispatchers.Main.immediate)

    private val hasRecords = combine(
        waterRepository.observeAll(),
        practiceRepository.observeAll(),
    ) { water, practice ->
        water.isNotEmpty() || practice.isNotEmpty()
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        prefsRepository.settings,
        hasRecords,
        permissionState,
        prefsRepository.notificationsAsked,
        overlay,
    ) { settings, records, permissionState, asked, overlayState ->
        SettingsUiState(
            loaded = true,
            scheduleLines = settings.timetable.timeSummaryLines(),
            remindersNote = settings.timetable.remindersSummary(),
            sound = settings.reminderSound,
            vibration = settings.reminderVibration,
            permissionState = permissionState,
            notificationsAsked = asked,
            scheduleSaved = overlayState.scheduleSaved,
            dataNotice = overlayState.dataNotice,
            hasRecords = records,
            version = AppInfo.versionName,
            sheet = overlayState.sheet,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    private var pendingExport: BackupExport? = null
    private var pendingImport: PendingImport? = null
    private var importing = false
    private var scheduleSavedJob: Job? = null
    private var dataNoticeJob: Job? = null

    init {
        viewModelScope.launch {
            noticeStore.pending.collect { notice ->
                if (notice == SettingsNotice.ScheduleSaved) {
                    noticeStore.consume()
                    showScheduleSaved()
                }
            }
        }
    }

    // endregion

    // region Event Handling

    fun onEvent(event: SettingsUiEvent): Any = when (event) {
        is SettingsUiEvent.RefreshPermissions -> refreshPermissions(event.notificationsBlocked)
        SettingsUiEvent.NotificationsAsked -> markNotificationsAsked()
        is SettingsUiEvent.SetSound -> setSound(event.enabled)
        is SettingsUiEvent.SetVibration -> setVibration(event.enabled)
        SettingsUiEvent.OpenSchedule -> Unit // Handled in Compose
        SettingsUiEvent.OpenPermissions -> openSheet(SettingsSheet.Permissions)
        is SettingsUiEvent.AllowPermission -> Unit // The system surface is opened in Compose.
        SettingsUiEvent.DismissSheet -> dismissSheet()
        SettingsUiEvent.OpenClearHistory -> openSheet(SettingsSheet.ClearHistory)
        SettingsUiEvent.ConfirmClearHistory -> clearHistory()
        SettingsUiEvent.OpenExport -> openExport()
        SettingsUiEvent.ChooseExportLocation -> chooseExportLocation()
        is SettingsUiEvent.ExportLocationResult -> handleExportLocation(event.uri)
        SettingsUiEvent.OpenImport -> openSheet(SettingsSheet.ImportOverview)
        SettingsUiEvent.ChooseImportFile -> chooseImportFile()
        is SettingsUiEvent.ImportFileResult -> handleImportFile(event.uri)
        SettingsUiEvent.ConfirmImport, SettingsUiEvent.RetryImport -> confirmImport()
    }

    private fun refreshPermissions(notificationsBlocked: Boolean) {
        val state = permissions.state(notificationsBlocked = notificationsBlocked)
        permissionState.value = if (state.notificationsGranted) {
            state.copy(notificationsBlocked = false)
        } else {
            state
        }
    }

    private fun markNotificationsAsked() = viewModelScope.launch {
        prefsRepository.setNotificationsAsked()
    }

    private fun setSound(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.updateSettings { it.copy(reminderSound = enabled) }
    }

    private fun setVibration(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.updateSettings { it.copy(reminderVibration = enabled) }
    }

    private fun openSheet(sheet: SettingsSheet) {
        overlay.update { it.copy(sheet = sheet) }
    }

    private fun dismissSheet() {
        pendingExport = null
        pendingImport = null
        overlay.update { it.copy(sheet = SettingsSheet.None) }
    }

    private fun clearHistory() = viewModelScope.launch {
        val cleared = "SettingsVM".catchingSuspend(onFinally = {}) {
            dataRepository.clearHistory()
        }.isSuccess()
        overlay.update { it.copy(sheet = SettingsSheet.None) }
        if (cleared) reminderScheduler.cancelAll()
    }

    private fun openExport() {
        pendingExport = null
        overlay.update {
            it.copy(sheet = SettingsSheet.ExportInfo(fileName = currentExportFileName(), empty = !hasCurrentRecords()))
        }
    }

    private fun hasCurrentRecords(): Boolean =
        (uiState.value.loaded && uiState.value.hasRecords)

    private fun chooseExportLocation() = viewModelScope.launch {
        val export = "SettingsVM".catchingSuspend(onFinally = {}) { backupService.exportBackup() }.getSuccessResultOrNull()
        if (export == null) {
            overlay.update { it.copy(sheet = SettingsSheet.ExportFailed(fileName = currentExportFileName())) }
            return@launch
        }
        pendingExport = export
        uiEffectChannel.send(SettingsUiEffect.LaunchSavePicker(export.fileName))
    }

    private fun handleExportLocation(uri: Uri?) {
        val export = pendingExport
        if (uri == null) {
            pendingExport = null
            overlay.update { it.copy(sheet = SettingsSheet.None) }
            return
        }
        if (export == null) {
            overlay.update { it.copy(sheet = SettingsSheet.ExportFailed(fileName = currentExportFileName())) }
            return
        }
        overlay.update { it.copy(sheet = SettingsSheet.Exporting(export.fileName)) }
        viewModelScope.launch {
            val written = BackupFileIo.write(context, uri, export.json)
            pendingExport = null
            if (written) {
                overlay.update { it.copy(sheet = SettingsSheet.None) }
                showDataNotice(DataNotice.ExportSaved)
            } else {
                overlay.update { it.copy(sheet = SettingsSheet.ExportFailed(export.fileName)) }
            }
        }
    }

    private fun chooseImportFile() = viewModelScope.launch {
        uiEffectChannel.send(SettingsUiEffect.LaunchFilePicker)
    }

    private fun handleImportFile(uri: Uri?) {
        if (uri == null) {
            pendingImport = null
            overlay.update { it.copy(sheet = SettingsSheet.None) }
            return
        }
        viewModelScope.launch {
            val fileName = BackupFileIo.displayName(context, uri) ?: "backup.json"
            overlay.update { it.copy(sheet = SettingsSheet.ImportReading(fileName)) }
            val json = BackupFileIo.read(context, uri)
            if (json == null) {
                overlay.update { it.copy(sheet = SettingsSheet.ImportDamaged) }
                return@launch
            }
            val validation = "SettingsVM".catchingSuspend(onFinally = {}) { backupService.validateBackup(json) }
                .getSuccessResultOrNull()
            when (validation) {
                null, ImportValidation.Damaged -> overlay.update { it.copy(sheet = SettingsSheet.ImportDamaged) }
                ImportValidation.WrongFile -> overlay.update { it.copy(sheet = SettingsSheet.ImportWrongFile) }
                is ImportValidation.NewerVersion ->
                    overlay.update { it.copy(sheet = SettingsSheet.ImportNewerVersion) }
                is ImportValidation.Valid -> {
                    pendingImport = PendingImport(data = validation.data, fileName = fileName)
                    val counts = validation.summary.counts
                    overlay.update {
                        it.copy(
                            sheet = SettingsSheet.ImportConfirm(
                                fileName = fileName,
                                meta = importMeta(validation.summary),
                                counts = importCountsUi(counts),
                                empty = isImportEmpty(counts),
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun confirmImport() {
        if (importing) return
        val pending = pendingImport ?: return
        importing = true
        viewModelScope.launch {
            val imported = "SettingsVM".catchingSuspend(onFinally = {}) { backupService.importBackup(pending.data) }
                .getSuccessResultOrNull() ?: false
            importing = false
            if (imported) {
                pendingImport = null
                overlay.update { it.copy(sheet = SettingsSheet.None) }
                showDataNotice(DataNotice.DataImported)
            } else {
                overlay.update { it.copy(sheet = SettingsSheet.ImportSaveFailed) }
            }
        }
    }

    private fun showScheduleSaved() {
        scheduleSavedJob?.cancel()
        scheduleSavedJob = viewModelScope.launch {
            overlay.update { it.copy(scheduleSaved = true) }
            delay(PILL_DURATION_MS)
            overlay.update { it.copy(scheduleSaved = false) }
        }
    }

    private fun showDataNotice(notice: DataNotice) {
        dataNoticeJob?.cancel()
        dataNoticeJob = viewModelScope.launch {
            overlay.update { it.copy(dataNotice = notice) }
            delay(PILL_DURATION_MS)
            overlay.update { it.copy(dataNotice = null) }
        }
    }

    private fun currentExportFileName(): String = "respire-backup-${LocalDate.today()}.json"

    // endregion

    private companion object {
        const val PILL_DURATION_MS = 3_000L
    }
}
