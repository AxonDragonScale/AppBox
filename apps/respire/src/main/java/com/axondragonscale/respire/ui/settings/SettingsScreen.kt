package com.axondragonscale.respire.ui.settings

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.commons.collectWithLifecycle
import com.axondragonscale.respire.BuildConfig
import com.axondragonscale.respire.Link
import com.axondragonscale.respire.permission.ReminderPermissionState
import com.axondragonscale.respire.permission.isNotificationRequestBlocked
import com.axondragonscale.respire.permission.rememberReminderPermissionAsk
import com.axondragonscale.respire.ui.component.SettingsRow
import com.axondragonscale.respire.ui.component.SettingsSummaryRow
import com.axondragonscale.respire.ui.component.SettingsSwitchRow
import com.axondragonscale.respire.ui.component.SettingsValueRow
import com.axondragonscale.respire.ui.component.sheet.ConfirmSheet
import com.axondragonscale.respire.ui.component.sheet.PermissionsSheet
import com.axondragonscale.respire.ui.settings.data.ExportFailedSheet
import com.axondragonscale.respire.ui.settings.data.ExportInfoSheet
import com.axondragonscale.respire.ui.settings.data.ExportingSheet
import com.axondragonscale.respire.ui.settings.data.ImportConfirmSheet
import com.axondragonscale.respire.ui.settings.data.ImportErrorSheet
import com.axondragonscale.respire.ui.settings.data.ImportOverviewSheet
import com.axondragonscale.respire.ui.settings.data.ImportReadingSheet
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onOpenSchedule: () -> Unit = {},
    onOpenDevTools: () -> Unit = {},
) {
    val viewModel: SettingsVM = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val askPermission = rememberReminderPermissionAsk(
        notificationsAsked = uiState.notificationsAsked,
        onNotificationsAsked = { viewModel.onEvent(SettingsUiEvent.NotificationsAsked) },
        onResult = {
            viewModel.onEvent(
                SettingsUiEvent.RefreshPermissions(
                    context.isNotificationRequestBlocked(uiState.notificationsAsked),
                ),
            )
        },
    )

    LaunchedEffect(uiState.notificationsAsked) {
        viewModel.onEvent(
            SettingsUiEvent.RefreshPermissions(
                context.isNotificationRequestBlocked(uiState.notificationsAsked),
            ),
        )
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        viewModel.onEvent(SettingsUiEvent.ExportLocationResult(uri))
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        viewModel.onEvent(SettingsUiEvent.ImportFileResult(uri))
    }

    viewModel.uiEffect.collectWithLifecycle { effect ->
        when (effect) {
            is SettingsUiEffect.LaunchSavePicker -> exportLauncher.launch(effect.fileName)
            SettingsUiEffect.LaunchFilePicker -> importLauncher.launch(arrayOf("application/json"))
        }
    }

    SettingsScreen(
        modifier = modifier,
        uiState = uiState,
        onEvent = { event ->
            when (event) {
                SettingsUiEvent.OpenSchedule -> onOpenSchedule()
                is SettingsUiEvent.AllowPermission -> askPermission(event.permission)
                else -> viewModel.onEvent(event)
            }
        },
        onOpenDevTools = onOpenDevTools,
    )
}

@Composable
private fun SettingsScreen(
    modifier: Modifier = Modifier,
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
    onOpenDevTools: () -> Unit = {},
) {
    val colors = MaterialTheme.respire
    val uriHandler = LocalUriHandler.current

    Box(modifier = modifier.fillMaxSize().background(colors.ground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = Dimens.screenPadding, top = 20.dp, end = Dimens.screenPadding, bottom = 24.dp),
        ) {
            Text(text = "Settings", style = RespireTextStyles.masthead, color = colors.ink)
            Spacer(Modifier.height(20.dp))

            Text(text = "SCHEDULE", style = RespireTextStyles.label, color = colors.inkMuted)
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsSummaryRow(
                    label = "Schedule",
                    lines = uiState.scheduleLines,
                    onClick = { onEvent(SettingsUiEvent.OpenSchedule) },
                    showRule = false,
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(text = "REMINDERS", style = RespireTextStyles.label, color = colors.inkMuted)
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsSwitchRow(
                    label = "Sound",
                    checked = uiState.sound,
                    onCheckedChange = { onEvent(SettingsUiEvent.SetSound(it)) },
                    showRule = true,
                )
                SettingsSwitchRow(
                    label = "Vibration",
                    checked = uiState.vibration,
                    onCheckedChange = { onEvent(SettingsUiEvent.SetVibration(it)) },
                    showRule = true,
                )
                SettingsValueRow(
                    label = "Notifications",
                    value = uiState.notificationsStatus,
                    onClick = { onEvent(SettingsUiEvent.OpenPermissions) },
                    showChevron = true,
                    showRule = true,
                )
                SettingsValueRow(
                    label = "Alarms and reminders",
                    value = uiState.alarmsStatus,
                    onClick = { onEvent(SettingsUiEvent.OpenPermissions) },
                    showChevron = true,
                    showRule = false,
                )
                if (!uiState.permissionState.alarmsGranted) {
                    Text(
                        text = "Reminders may arrive a few minutes late.",
                        style = RespireTextStyles.micro,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SettingsSectionHeader(
                label = "DATA",
                pill = uiState.dataNotice?.label,
            )
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsRow(
                    label = "Export data",
                    showChevron = true,
                    onClick = { onEvent(SettingsUiEvent.OpenExport) },
                    showRule = true,
                )
                SettingsRow(
                    label = "Import data",
                    showChevron = true,
                    onClick = { onEvent(SettingsUiEvent.OpenImport) },
                    showRule = true,
                )
                SettingsRow(
                    label = "Clear history",
                    showChevron = true,
                    onClick = { onEvent(SettingsUiEvent.OpenClearHistory) },
                    showRule = false,
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(text = "ABOUT", style = RespireTextStyles.label, color = colors.inkMuted)
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsValueRow(
                    label = "Version",
                    value = uiState.version,
                    showRule = true,
                )
                SettingsValueRow(
                    label = "Developer",
                    value = "Ronak Harkhani",
                    showRule = true,
                )
                SettingsValueRow(
                    label = "GitHub",
                    value = "AxonDragonScale",
                    showChevron = true,
                    onClick = { uriHandler.openUri(Link.AXON_DRAGON_SCALE) },
                    showRule = false,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Nothing leaves the phone. No account, no telemetry and no medical claims.",
                style = RespireTextStyles.micro,
                color = colors.inkMuted,
            )
            if (BuildConfig.DEV_TOOLS) {
                Spacer(Modifier.height(16.dp))
                Text(text = "DEV TOOLS", style = RespireTextStyles.label, color = colors.inkMuted)
                Spacer(Modifier.height(8.dp))
                SettingsCard {
                    SettingsRow(
                        label = "Dev Tools",
                        showChevron = true,
                        onClick = onOpenDevTools,
                        showRule = false,
                    )
                }
            }
        }
    }

    SettingsOverlay(uiState = uiState, onEvent = onEvent)
}

@Composable
private fun SettingsSectionHeader(
    modifier: Modifier = Modifier,
    label: String,
    pill: String?,
) {
    val colors = MaterialTheme.respire

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 24.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = RespireTextStyles.label, color = colors.inkMuted)
        if (pill != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 24.dp)
                    .clip(PillShape)
                    .background(colors.surface)
                    .border(Dimens.rule, colors.rule, PillShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = pill, style = RespireTextStyles.label, color = colors.ink)
            }
        }
    }
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.respire
    val shape = RoundedCornerShape(Dimens.radiusCard)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(Dimens.rule, colors.rule, shape)
            .padding(horizontal = 16.dp),
    ) {
        content()
    }
}

@Composable
private fun SettingsOverlay(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit,
) {
    when (val sheet = uiState.sheet) {
        SettingsSheet.None -> Unit

        SettingsSheet.Permissions -> PermissionsSheet(
            state = uiState.permissionState,
            onDismiss = { onEvent(SettingsUiEvent.DismissSheet) },
            onAllow = { onEvent(SettingsUiEvent.AllowPermission(it)) },
        )

        SettingsSheet.ClearHistory -> ConfirmSheet(
            title = "Clear all history?",
            body = "This deletes every recorded day, including water, breaks, breathing and wind-down. " +
                "Scheduled reminders are cleared too. This can't be undone.",
            primaryLabel = "Clear history",
            onPrimary = { onEvent(SettingsUiEvent.ConfirmClearHistory) },
            quietLabel = "Keep it",
            onQuiet = { onEvent(SettingsUiEvent.DismissSheet) },
        )

        is SettingsSheet.ExportInfo -> ExportInfoSheet(
            fileName = sheet.fileName,
            empty = sheet.empty,
            onChoose = { onEvent(SettingsUiEvent.ChooseExportLocation) },
            onDismiss = { onEvent(SettingsUiEvent.DismissSheet) },
        )

        is SettingsSheet.Exporting -> ExportingSheet(fileName = sheet.fileName)

        is SettingsSheet.ExportFailed -> ExportFailedSheet(
            onRetry = { onEvent(SettingsUiEvent.ChooseExportLocation) },
            onDismiss = { onEvent(SettingsUiEvent.DismissSheet) },
        )

        SettingsSheet.ImportOverview -> ImportOverviewSheet(
            onChoose = { onEvent(SettingsUiEvent.ChooseImportFile) },
            onDismiss = { onEvent(SettingsUiEvent.DismissSheet) },
        )

        is SettingsSheet.ImportReading -> ImportReadingSheet(fileName = sheet.fileName)

        is SettingsSheet.ImportConfirm -> ImportConfirmSheet(
            sheet = sheet,
            onConfirm = { onEvent(SettingsUiEvent.ConfirmImport) },
            onDismiss = { onEvent(SettingsUiEvent.DismissSheet) },
        )

        SettingsSheet.ImportWrongFile -> ImportErrorSheet(
            title = "Not a Respire backup",
            support = "This file wasn't exported from Respire.",
            detail = "Choose a backup file saved with Export data. Other files can't be imported.",
            primaryLabel = "Choose another file",
            onPrimary = { onEvent(SettingsUiEvent.ChooseImportFile) },
            onDismiss = { onEvent(SettingsUiEvent.DismissSheet) },
        )

        SettingsSheet.ImportDamaged -> ImportErrorSheet(
            title = "Backup couldn't be read",
            support = "This backup file is incomplete or damaged.",
            detail = "It can't be opened safely, so none of it was imported.",
            primaryLabel = "Choose another file",
            onPrimary = { onEvent(SettingsUiEvent.ChooseImportFile) },
            onDismiss = { onEvent(SettingsUiEvent.DismissSheet) },
        )

        SettingsSheet.ImportNewerVersion -> ImportErrorSheet(
            title = "Backup needs a newer Respire",
            support = "This backup was made by a newer version of Respire.",
            detail = "Update Respire, then try importing this file again.",
            primaryLabel = "Choose another file",
            onPrimary = { onEvent(SettingsUiEvent.ChooseImportFile) },
            onDismiss = { onEvent(SettingsUiEvent.DismissSheet) },
        )

        SettingsSheet.ImportSaveFailed -> ImportErrorSheet(
            title = "Couldn't import data",
            support = "Android didn't finish saving the backup's data.",
            detail = "Try again, or choose another file.",
            primaryLabel = "Try again",
            onPrimary = { onEvent(SettingsUiEvent.RetryImport) },
            onDismiss = { onEvent(SettingsUiEvent.DismissSheet) },
        )
    }
}

private val PreviewReady = SettingsUiState(
    loaded = true,
    scheduleLines = listOf("Every day 08:00–00:00 next day"),
    permissionState = ReminderPermissionState(notificationsGranted = true, alarmsGranted = true),
    version = "1.0.0",
)

private val PreviewCustomWeek = PreviewReady.copy(
    scheduleLines = listOf("Every day 08:00–00:00 next day", "Sat 10:00–02:00 next day"),
)

private val PreviewAlarmsOff = PreviewReady.copy(
    permissionState = ReminderPermissionState(notificationsGranted = true, alarmsGranted = false),
    dataNotice = DataNotice.ExportSaved,
)

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsScreenPreview() {
    RespireTheme {
        SettingsScreen(uiState = PreviewReady, onEvent = {})
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsCustomWeekPreview() {
    RespireTheme {
        SettingsScreen(uiState = PreviewCustomWeek, onEvent = {})
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsAlarmsOffPreview() {
    RespireTheme {
        SettingsScreen(uiState = PreviewAlarmsOff, onEvent = {})
    }
}
