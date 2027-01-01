package com.axondragonscale.respire.ui.today

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.commons.TIMEZONE
import com.axondragonscale.commons.now
import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.commons.openDoNotDisturbSettings
import com.axondragonscale.respire.database.entity.PracticeLog
import com.axondragonscale.respire.database.entity.WaterLog
import com.axondragonscale.respire.model.DayPlan
import com.axondragonscale.respire.model.DeskRoutine
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.PracticeOutcome
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.permission.ReminderPermission
import com.axondragonscale.respire.permission.ReminderPermissionState
import com.axondragonscale.respire.permission.isNotificationRequestBlocked
import com.axondragonscale.respire.permission.rememberReminderPermissionAsk
import com.axondragonscale.respire.ui.component.Banner
import com.axondragonscale.respire.ui.component.SillLine
import com.axondragonscale.respire.ui.component.Snackbar
import com.axondragonscale.respire.ui.component.sheet.PermissionsSheet
import com.axondragonscale.respire.ui.component.sheet.TimePickerMode
import com.axondragonscale.respire.ui.component.sheet.TimePickerSheet
import com.axondragonscale.respire.ui.component.sheet.WaterAmountKind
import com.axondragonscale.respire.ui.component.sheet.WaterAmountSheet
import com.axondragonscale.respire.ui.practice.BodySettingsSheet
import com.axondragonscale.respire.ui.practice.BreathingSettingsSheet
import com.axondragonscale.respire.ui.practice.CustomTechniqueSheet
import com.axondragonscale.respire.ui.practice.EyeSettingsSheet
import com.axondragonscale.respire.ui.practice.HydrationSettingsSheet
import com.axondragonscale.respire.ui.practice.TechniquePickerSheet
import com.axondragonscale.respire.ui.practice.TechniqueTarget
import com.axondragonscale.respire.ui.practice.WaterLogSheet
import com.axondragonscale.respire.ui.practice.WindSettingsSheet
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.Spacing
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import org.koin.androidx.compose.koinViewModel

@Composable
fun TodayScreen(
    modifier: Modifier = Modifier,
    onStartEyeBreak: () -> Unit = {},
    onStartBreathing: () -> Unit = {},
    onStartBodyReset: (DeskRoutine) -> Unit = {},
    onStartWindDown: () -> Unit = {},
) {
    val viewModel: TodayVM = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val asked by rememberUpdatedState(uiState.notificationsAsked)
    val refreshPermissions: () -> Unit = {
        viewModel.onEvent(
            TodayUiEvent.RefreshPermissions(context.isNotificationRequestBlocked(asked)),
        )
    }
    val askPermission = rememberReminderPermissionAsk(
        notificationsAsked = uiState.notificationsAsked,
        onNotificationsAsked = { viewModel.onEvent(TodayUiEvent.NotificationsAsked) },
        onResult = refreshPermissions,
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refreshPermissions() }
    LaunchedEffect(uiState.notificationsAsked) { refreshPermissions() }

    val notice = uiState.notice
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(4_500)
            viewModel.onEvent(TodayUiEvent.DismissNotice)
        }
    }

    TodayScreen(
        modifier = modifier,
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onOpenDndSettings = { context.openDoNotDisturbSettings() },
        onAllowPermission = askPermission,
        onStartEyeBreak = onStartEyeBreak,
        onStartBreathing = onStartBreathing,
        onStartBodyReset = onStartBodyReset,
        onStartWindDown = onStartWindDown,
    )
}

@Composable
private fun TodayScreen(
    modifier: Modifier = Modifier,
    uiState: TodayUiState,
    onEvent: (TodayUiEvent) -> Unit,
    onOpenDndSettings: () -> Unit,
    onAllowPermission: (ReminderPermission) -> Unit,
    onStartEyeBreak: () -> Unit,
    onStartBreathing: () -> Unit,
    onStartBodyReset: (DeskRoutine) -> Unit,
    onStartWindDown: () -> Unit,
) {
    val colors = MaterialTheme.respire

    Box(modifier = modifier.fillMaxSize().background(colors.ground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.screenPadding),
        ) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SingleLineFittedText(
                    text = "Respire",
                    style = RespireTextStyles.masthead,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                    minFontSize = 16.sp,
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button) {
                            if (uiState.header.actionLabel == "Resume") {
                                onEvent(TodayUiEvent.ResumeNow)
                            } else {
                                onEvent(TodayUiEvent.OpenOverlay(NowOverlay.Pause))
                            }
                        }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = uiState.header.actionLabel,
                        style = RespireTextStyles.bodyMedium,
                        color = colors.inkMuted,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            SillLine(text = uiState.header.sillText, night = uiState.header.nightGlyph)
            val hasBanners = uiState.banners.isNotEmpty()
            Spacer(Modifier.height(if (hasBanners) 6.dp else 12.dp))
            if (hasBanners) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.banners.forEach { banner ->
                        Banner(
                            title = banner.title,
                            reason = banner.reason,
                            action = banner.actionLabel,
                            onAction = {
                                when (banner.action) {
                                    NowBannerAction.OpenPermissions ->
                                        onEvent(TodayUiEvent.OpenOverlay(NowOverlay.Permissions))
                                    NowBannerAction.Resume -> onEvent(TodayUiEvent.ResumeNow)
                                    NowBannerAction.OpenDndSettings -> onOpenDndSettings()
                                }
                            },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                uiState.widgetOrder.forEach { widget ->
                    when (widget) {
                        NowWidgetId.Hydration -> HydrationShelf(
                            state = uiState.hydration,
                            onOpenWaterLog = { onEvent(TodayUiEvent.OpenOverlay(NowOverlay.WaterLog)) },
                            onQuickAdd = { onEvent(TodayUiEvent.QuickAdd(it)) },
                            onCustom = { onEvent(TodayUiEvent.OpenOverlay(NowOverlay.LogAmount)) },
                            onAdjust = { onEvent(TodayUiEvent.OpenOverlay(NowOverlay.HydrationSettings)) },
                        )
                        NowWidgetId.EyeBreaks -> EyeBreaksBand(
                            state = uiState.eyeBreaks,
                            onOpen = onStartEyeBreak,
                            onAdjust = { onEvent(TodayUiEvent.OpenOverlay(NowOverlay.EyeSettings)) },
                        )
                        NowWidgetId.BodyReset -> BodyResetCard(
                            state = uiState.bodyReset,
                            onStartRoutine = onStartBodyReset,
                            onAdjust = { onEvent(TodayUiEvent.OpenOverlay(NowOverlay.BodySettings)) },
                        )
                        NowWidgetId.Breathing -> BreathingBandCard(
                            state = uiState.breathing,
                            onOpen = onStartBreathing,
                            onAdjust = { onEvent(TodayUiEvent.OpenOverlay(NowOverlay.BreathingSettings)) },
                        )
                        NowWidgetId.WindDown -> WindDownCard(
                            state = uiState.windDown,
                            onOpen = onStartWindDown,
                            onAdjust = { onEvent(TodayUiEvent.OpenOverlay(NowOverlay.WindSettings)) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (uiState.notice != null) {
            Snackbar(
                message = uiState.notice.message,
                actionLabel = "Undo",
                onAction = { onEvent(TodayUiEvent.UndoNotice) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = Dimens.screenPadding)
                    .padding(bottom = 12.dp),
            )
        }
    }

    NowOverlayHost(
        uiState = uiState,
        onEvent = onEvent,
        onAllowPermission = onAllowPermission,
    )
}

@Composable
private fun NowOverlayHost(
    uiState: TodayUiState,
    onEvent: (TodayUiEvent) -> Unit,
    onAllowPermission: (ReminderPermission) -> Unit,
) {
    val settings = uiState.settings
    val onSettingsChange: ((RespireSettings) -> RespireSettings) -> Unit = { transform ->
        onEvent(TodayUiEvent.UpdateSettings(transform))
    }
    when (val overlay = uiState.overlay) {
        NowOverlay.None -> Unit
        NowOverlay.Pause -> PauseSheet(
            hourEnd = uiState.pauseHourEnd,
            tonightEnd = "08:00",
            onPause = { onEvent(TodayUiEvent.Pause(it)) },
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
        )
        NowOverlay.Permissions -> PermissionsSheet(
            state = uiState.permissions,
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
            onAllow = onAllowPermission,
        )
        NowOverlay.WaterLog -> WaterLogSheet(
            logs = uiState.waterLogs,
            totalMl = uiState.hydration.totalMl,
            goalMl = uiState.hydration.goalMl,
            onEdit = { log ->
                onEvent(TodayUiEvent.OpenOverlay(NowOverlay.EditLog(log.id, log.amountMl)))
            },
            onDelete = { log -> onEvent(TodayUiEvent.DeleteLog(log)) },
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
        )
        NowOverlay.LogAmount -> WaterAmountSheet(
            kind = WaterAmountKind.Log,
            initialAmountMl = 300,
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
            onConfirm = { onEvent(TodayUiEvent.ConfirmLogAmount(it)) },
        )
        is NowOverlay.EditLog -> WaterAmountSheet(
            kind = WaterAmountKind.EditLog,
            initialAmountMl = overlay.amountMl,
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
            onConfirm = { onEvent(TodayUiEvent.ConfirmEditLog(overlay.id, it)) },
        )
        NowOverlay.HydrationSettings -> HydrationSettingsSheet(
            settings = settings,
            onSettingsChange = onSettingsChange,
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
        )
        NowOverlay.EyeSettings -> EyeSettingsSheet(
            settings = settings,
            onSettingsChange = onSettingsChange,
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
        )
        NowOverlay.BodySettings -> BodySettingsSheet(
            settings = settings,
            onSettingsChange = onSettingsChange,
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
        )
        NowOverlay.BreathingSettings -> BreathingSettingsSheet(
            settings = settings,
            onSettingsChange = onSettingsChange,
            onSelectTechnique = { onEvent(TodayUiEvent.SelectTechnique(TechniqueTarget.Breathing, it)) },
            onOpenTimePicker = { onEvent(TodayUiEvent.OpenOverlay(NowOverlay.BreathingTimePicker)) },
            onOpenTechniquePicker = { onEvent(TodayUiEvent.OpenOverlay(NowOverlay.TechniquePicker)) },
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
        )
        NowOverlay.WindSettings -> WindSettingsSheet(
            settings = settings,
            onSettingsChange = onSettingsChange,
            onSelectTechnique = { onEvent(TodayUiEvent.SelectTechnique(TechniqueTarget.WindDown, it)) },
            onOpenTimePicker = { onEvent(TodayUiEvent.OpenOverlay(NowOverlay.WindTimePicker)) },
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
        )
        NowOverlay.BreathingTimePicker -> TimePickerSheet(
            title = "Scheduled time",
            initialTime = settings.breathingSlotTime,
            mode = TimePickerMode.ApplyOnTap,
            support = "When the daily breathing reminder arrives.",
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
            onConfirm = { time ->
                onEvent(TodayUiEvent.UpdateSettings { it.copy(breathingSlotTime = time) })
            },
        )
        NowOverlay.WindTimePicker -> TimePickerSheet(
            title = "Wind-down time",
            initialTime = DayPlan(settings).windDownAt(LocalDateTime.now()).time,
            mode = TimePickerMode.ApplyOnTap,
            support = "When the wind-down sequence starts.",
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
            onConfirm = { time ->
                onEvent(TodayUiEvent.UpdateSettings { it.copy(windDownOverride = time) })
            },
        )
        NowOverlay.TechniquePicker -> TechniquePickerSheet(
            selected = settings.breathingSlotTechnique,
            customPhases = settings.customTechniquePhases,
            slotTimeText = settings.breathingSlotTime.formatHourMinute(),
            onSelect = { onEvent(TodayUiEvent.SelectTechnique(TechniqueTarget.ScheduledSlot, it)) },
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
        )
        is NowOverlay.CustomTechnique -> CustomTechniqueSheet(
            phases = settings.customTechniquePhases,
            onPhasesChange = { onEvent(TodayUiEvent.UpdateCustomPhases(it)) },
            onDismiss = { onEvent(TodayUiEvent.CloseOverlay) },
        )
    }
}

// region Previews

private val PreviewDate = LocalDate(2027, 1, 1)

private fun previewWater(vararg entries: Pair<LocalTime, Int>): List<WaterLog> =
    entries.mapIndexed { index, (time, amount) ->
        WaterLog(
            id = index + 1L,
            at = LocalDateTime(PreviewDate, time).toInstant(TIMEZONE),
            amountMl = amount,
        )
    }

private fun previewPractices(
    eyeDone: Int = 3,
    bodyDone: Int = 0,
    breathingDone: Boolean = false,
    windDownDone: Boolean = false,
    breathingSeconds: Int = 120,
): List<PracticeLog> = buildList {
    var id = 1L
    repeat(eyeDone) { index ->
        add(
            PracticeLog(
                id = id++,
                kind = PracticeKind.EYE_BREAK,
                outcome = PracticeOutcome.DONE,
                at = LocalDateTime(PreviewDate, LocalTime(9, 0).plusMinutes(index * 20)).toInstant(TIMEZONE),
                seconds = 20,
            ),
        )
    }
    repeat(bodyDone) { index ->
        add(
            PracticeLog(
                id = id++,
                kind = PracticeKind.DESK_BODY,
                outcome = PracticeOutcome.DONE,
                at = LocalDateTime(PreviewDate, LocalTime(9, 0).plusMinutes(index * 60)).toInstant(TIMEZONE),
                seconds = 60,
                detail = "Stand and move",
            ),
        )
    }
    if (breathingDone) {
        add(
            PracticeLog(
                id = id++,
                kind = PracticeKind.BREATHING,
                outcome = PracticeOutcome.DONE,
                at = LocalDateTime(PreviewDate, LocalTime(12, 0)).toInstant(TIMEZONE),
                seconds = breathingSeconds,
                detail = "4-7-8",
            ),
        )
    }
    if (windDownDone) {
        add(
            PracticeLog(
                id = id++,
                kind = PracticeKind.WIND_DOWN,
                outcome = PracticeOutcome.DONE,
                at = LocalDateTime(PreviewDate, LocalTime(21, 45)).toInstant(TIMEZONE),
                seconds = 180,
                detail = "Breathe, Neck and shoulders, Dim the lights",
            ),
        )
    }
}

private fun previewState(
    now: LocalDateTime,
    water: List<WaterLog> = emptyList(),
    practices: List<PracticeLog> = emptyList(),
    settings: RespireSettings = RespireSettings(),
    pause: com.axondragonscale.respire.model.PauseState? = null,
    permissions: ReminderPermissionState = ReminderPermissionState(true, true),
    onDnd: Boolean = false,
    overlay: NowOverlay = NowOverlay.None,
    notice: WaterNotice? = null,
): TodayUiState = buildTodayUiState(
    now = now,
    settings = settings,
    logs = DayLogs(water = water, practices = practices),
    pause = pause,
    permissionState = permissions,
    onDnd = onDnd,
    overlay = overlay,
    notice = notice,
    notificationsAsked = true,
)

private fun LocalTime.plusMinutes(minutes: Int): LocalTime {
    val total = (hour * 60 + minute + minutes) % (24 * 60)
    return LocalTime(total / 60, total % 60)
}

@Composable
private fun PreviewScreen(
    state: TodayUiState,
    modifier: Modifier = Modifier,
) {
    RespireTheme {
        TodayScreen(
            modifier = modifier,
            uiState = state,
            onEvent = {},
            onOpenDndSettings = {},
            onAllowPermission = {},
            onStartEyeBreak = {},
            onStartBreathing = {},
            onStartBodyReset = {},
            onStartWindDown = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TodayScreenPreview() {
    PreviewScreen(
        state = previewState(
            now = LocalDateTime(PreviewDate, LocalTime(14, 0)),
            water = previewWater(
                LocalTime(9, 15) to 250,
                LocalTime(11, 40) to 500,
                LocalTime(13, 5) to 400,
                LocalTime(14, 20) to 250,
            ),
            practices = previewPractices(eyeDone = 3),
        ),
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TodayScreenAllBannersPreview() {
    PreviewScreen(
        state = previewState(
            now = LocalDateTime(PreviewDate, LocalTime(14, 0)),
            water = previewWater(LocalTime(9, 15) to 250, LocalTime(11, 40) to 500),
            practices = previewPractices(eyeDone = 3),
            pause = com.axondragonscale.respire.model.PauseState.forHour(
                LocalDateTime(PreviewDate, LocalTime(15, 0)).toInstant(TIMEZONE),
            ),
            permissions = ReminderPermissionState(false, false),
            onDnd = true,
        ),
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TodayScreenNightPreview() {
    val settings = RespireSettings()
    val water = previewWater(
        LocalTime(9, 15) to 250,
        LocalTime(11, 40) to 500,
        LocalTime(13, 5) to 400,
        LocalTime(14, 20) to 250,
    )
    PreviewScreen(
        state = previewState(
            now = LocalDateTime(PreviewDate, LocalTime(23, 0)),
            water = water,
            practices = previewPractices(eyeDone = 12, windDownDone = true),
            settings = settings,
        ),
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun TodayScreenCompletePreview() {
    PreviewScreen(
        state = previewState(
            now = LocalDateTime(PreviewDate, LocalTime(21, 45)),
            water = previewWater(
                LocalTime(9, 15) to 250,
                LocalTime(11, 40) to 500,
                LocalTime(13, 5) to 500,
                LocalTime(14, 20) to 750,
            ),
            practices = previewPractices(
                eyeDone = 27,
                bodyDone = 9,
                breathingDone = true,
                windDownDone = true,
            ),
        ),
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun TodayScreenOverGoalPreview() {
    PreviewScreen(
        state = previewState(
            now = LocalDateTime(PreviewDate, LocalTime(21, 45)),
            water = previewWater(
                LocalTime(9, 15) to 250,
                LocalTime(11, 40) to 500,
                LocalTime(13, 5) to 500,
                LocalTime(14, 20) to 1050,
            ),
            practices = previewPractices(
                eyeDone = 27,
                bodyDone = 9,
                breathingDone = true,
                windDownDone = true,
            ),
        ),
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun TodayScreenNoticePreview() {
    PreviewScreen(
        state = previewState(
            now = LocalDateTime(PreviewDate, LocalTime(14, 0)),
            water = previewWater(LocalTime(9, 15) to 250, LocalTime(11, 40) to 500),
            practices = previewPractices(eyeDone = 3),
            notice = WaterNotice.Deleted(400, LocalDateTime(PreviewDate, LocalTime(13, 5)).toInstant(TIMEZONE)),
        ),
    )
}

// endregion
