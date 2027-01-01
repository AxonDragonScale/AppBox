package com.axondragonscale.respire.ui.onboarding

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.respire.model.DayTimetable
import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.permission.ReminderPermissionState
import com.axondragonscale.respire.permission.isNotificationRequestBlocked
import com.axondragonscale.respire.permission.rememberReminderPermissionAsk
import com.axondragonscale.respire.ui.component.Lantern
import com.axondragonscale.respire.ui.component.LanternPhase
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.component.StepDots
import com.axondragonscale.respire.ui.component.sheet.PermissionsCard
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import com.axondragonscale.respire.ui.week.RhythmSummary
import com.axondragonscale.respire.ui.week.WeekEditorState
import com.axondragonscale.respire.ui.week.WeekTimetableCard
import com.axondragonscale.respire.ui.week.WeekTimePicker
import kotlinx.datetime.LocalTime
import org.koin.androidx.compose.koinViewModel

private val OnboardingWindDownTime = LocalTime(21, 30)
private const val OnboardingPermissionsFooter =
    "Without both, every practice still works by hand. Allow either later from Now or Settings."
private const val ReadyPermissionsFooter = "You can change either later in Settings."

@Composable
fun OnboardingScreen(modifier: Modifier = Modifier) {
    val viewModel: OnboardingVM = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val askPermission = rememberReminderPermissionAsk(
        notificationsAsked = uiState.notificationsAsked,
        onNotificationsAsked = { viewModel.onEvent(OnboardingUiEvent.NotificationsAsked) },
        onResult = {
            viewModel.onEvent(
                OnboardingUiEvent.RefreshPermissions(
                    context.isNotificationRequestBlocked(uiState.notificationsAsked),
                ),
            )
        },
    )

    LaunchedEffect(uiState.notificationsAsked) {
        viewModel.onEvent(
            OnboardingUiEvent.RefreshPermissions(
                context.isNotificationRequestBlocked(uiState.notificationsAsked),
            ),
        )
    }

    BackHandler(enabled = uiState.week.picker == null && uiState.step.previous() != null) {
        viewModel.onEvent(OnboardingUiEvent.Back)
    }

    OnboardingContent(
        modifier = modifier,
        uiState = uiState,
        onEvent = { event ->
            when (event) {
                is OnboardingUiEvent.Allow -> askPermission(event.permission)
                else -> viewModel.onEvent(event)
            }
        },
    )
}

@Composable
private fun OnboardingContent(
    modifier: Modifier = Modifier,
    uiState: OnboardingUiState,
    onEvent: (OnboardingUiEvent) -> Unit,
) {
    val colors = MaterialTheme.respire

    Box(modifier = modifier.fillMaxSize().background(colors.ground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Spacer(Modifier.height(20.dp))
            OnboardingHeader(
                step = uiState.step,
                ready = uiState.ready,
                onExit = { onEvent(OnboardingUiEvent.Exit) },
            )
            when (uiState.step) {
                OnboardingStep.Welcome -> WelcomeStep(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    onContinue = { onEvent(OnboardingUiEvent.Continue) },
                )
                OnboardingStep.Hours -> HoursStep(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    week = uiState.week,
                    onEvent = onEvent,
                )
                OnboardingStep.Permissions -> PermissionsStep(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    uiState = uiState,
                    onEvent = onEvent,
                )
            }
        }

        uiState.week.picker?.let { target ->
            WeekTimePicker(
                target = target,
                timetable = uiState.week.timetable,
                onDismiss = { onEvent(OnboardingUiEvent.DismissPicker) },
                onConfirm = { onEvent(OnboardingUiEvent.SetPickedTime(it)) },
            )
        }
    }
}

@Composable
private fun OnboardingHeader(
    modifier: Modifier = Modifier,
    step: OnboardingStep,
    ready: Boolean,
    onExit: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val heading = when {
        step == OnboardingStep.Welcome -> "Respire"
        step == OnboardingStep.Hours -> "Hours"
        ready -> "Ready"
        else -> "Permissions"
    }
    val exit = when {
        step == OnboardingStep.Welcome || step == OnboardingStep.Hours -> "Skip"
        ready -> null
        else -> "Not now"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = heading,
            style = RespireTextStyles.masthead,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        if (exit != null) {
            Box(
                modifier = Modifier
                    .offset(y = (-4).dp)
                    .size(80.dp, 48.dp)
                    .clickable(role = Role.Button, onClick = onExit),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    text = exit,
                    style = RespireTextStyles.bodyMedium,
                    color = colors.inkMuted,
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(
    modifier: Modifier = Modifier,
    onContinue: () -> Unit,
) {
    val colors = MaterialTheme.respire

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.screenPadding),
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Small things, remembered.",
                style = RespireTextStyles.practiceTitle,
                color = colors.ink,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Nothing is scored. Nothing leaves the phone.",
                style = RespireTextStyles.body,
                color = colors.inkMuted,
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Box(modifier = Modifier.size(240.dp, 252.dp)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 214.dp)
                        .width(240.dp)
                        .height(8.dp)
                        .clip(PillShape)
                        .background(colors.wash),
                )
                Lantern(
                    modifier = Modifier.align(Alignment.TopCenter),
                    phase = LanternPhase.Hold,
                )
            }
        }
        OnboardingFooter(
            showRule = false,
            activeDots = 0,
            actionLabel = "Continue",
            onAction = onContinue,
        )
    }
}

@Composable
private fun HoursStep(
    modifier: Modifier = Modifier,
    week: WeekEditorState,
    onEvent: (OnboardingUiEvent) -> Unit,
) {
    val pointer = "Wind-down ${OnboardingWindDownTime.formatHourMinute()} · change on Now."

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.screenPadding)
                .padding(top = 2.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WeekTimetableCard(
                timetable = week.timetable,
                windDownTime = OnboardingWindDownTime,
                openDay = week.openDay,
                copyOpen = week.copyOpen,
                copyTargets = week.copyTargets,
                windDownPointer = pointer,
                onDayToggle = { onEvent(OnboardingUiEvent.ToggleDay(it)) },
                onRemindersChange = { day, enabled -> onEvent(OnboardingUiEvent.RemindersChange(day, enabled)) },
                onOpenStart = { onEvent(OnboardingUiEvent.OpenStart(it)) },
                onOpenEnd = { onEvent(OnboardingUiEvent.OpenEnd(it)) },
                onOpenCopy = { onEvent(OnboardingUiEvent.OpenCopy) },
                onToggleCopyTarget = { onEvent(OnboardingUiEvent.ToggleCopyTarget(it)) },
                onCopyAll = { onEvent(OnboardingUiEvent.CopyAll) },
                onCopyCancel = { onEvent(OnboardingUiEvent.CopyCancel) },
                onCopyConfirm = { onEvent(OnboardingUiEvent.CopyConfirm) },
            )
            RhythmSummary(
                timetable = week.timetable,
                windDownTime = OnboardingWindDownTime,
            )
        }
        OnboardingFooter(
            showRule = true,
            activeDots = 1,
            actionLabel = if (week.copyOpen) null else "Continue",
            onAction = { onEvent(OnboardingUiEvent.Continue) },
        )
    }
}

@Composable
private fun PermissionsStep(
    modifier: Modifier = Modifier,
    uiState: OnboardingUiState,
    onEvent: (OnboardingUiEvent) -> Unit,
) {
    val colors = MaterialTheme.respire
    val intro = if (uiState.ready) {
        "Reminders and alarms are on."
    } else {
        "Each is optional. Together they decide whether reminders appear and arrive on time."
    }
    val actionLabel = if (uiState.ready) {
        "Start"
    } else {
        uiState.permissions.primaryAskLabel ?: "Start"
    }

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.screenPadding)
                .padding(top = 2.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = intro,
                style = RespireTextStyles.body,
                color = colors.inkMuted,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "A reminder looks like this.",
                    style = RespireTextStyles.meta,
                    color = colors.inkMuted,
                )
                ReminderPreview()
            }
            PermissionsCard(
                state = uiState.permissions,
                footer = if (uiState.ready) ReadyPermissionsFooter else OnboardingPermissionsFooter,
            )
            Text(
                text = "No internet permission. Nothing leaves the phone.",
                style = RespireTextStyles.meta,
                color = colors.inkMuted,
            )
        }
        OnboardingFooter(
            showRule = false,
            activeDots = 2,
            actionLabel = actionLabel,
            onAction = {
                if (uiState.ready) {
                    onEvent(OnboardingUiEvent.Start)
                } else {
                    uiState.missing?.let { onEvent(OnboardingUiEvent.Allow(it)) }
                }
            },
        )
    }
}

@Composable
private fun OnboardingFooter(
    modifier: Modifier = Modifier,
    showRule: Boolean,
    activeDots: Int,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    val colors = MaterialTheme.respire

    Column(modifier = modifier.fillMaxWidth()) {
        if (showRule) {
            HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.screenPadding)
                .padding(top = if (showRule) 12.dp else 0.dp, bottom = 16.dp),
        ) {
            StepDots(active = activeDots)
            Spacer(Modifier.height(51.dp))
            if (actionLabel != null) {
                PrimaryButton(label = actionLabel, onClick = onAction)
            } else {
                Spacer(Modifier.height(48.dp))
            }
        }
    }
}

// region Previews

private val PreviewBlockedState = ReminderPermissionState(notificationsBlocked = true)
private val PreviewNotificationsOnState = ReminderPermissionState(notificationsGranted = true)
private val PreviewReadyState = ReminderPermissionState(notificationsGranted = true, alarmsGranted = true)
private val PreviewPastMidnightWeek = Timetable(
    Weekday.entries.associateWith { day ->
        DayTimetable(LocalTime(9, 0), LocalTime(1, 0), reminders = day in Weekday.WEEKDAYS)
    },
)
private val PreviewFullDayWeek = Timetable(
    Weekday.entries.associateWith { day ->
        DayTimetable(LocalTime(9, 0), LocalTime(9, 0), reminders = day in Weekday.WEEKDAYS)
    },
)
private val PreviewSplitWeek = Timetable(
    Weekday.entries.associateWith { day ->
        if (day in Weekday.WEEKEND) {
            DayTimetable(LocalTime(10, 0), LocalTime(23, 0), reminders = false)
        } else {
            DayTimetable(LocalTime(9, 0), LocalTime(22, 0), reminders = true)
        }
    },
)

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingWelcomePreview() {
    RespireTheme {
        OnboardingContent(uiState = OnboardingUiState(), onEvent = {})
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingHoursPreview() {
    RespireTheme {
        OnboardingContent(
            uiState = OnboardingUiState(step = OnboardingStep.Hours),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingHoursOpenPreview() {
    RespireTheme {
        OnboardingContent(
            uiState = OnboardingUiState(
                step = OnboardingStep.Hours,
                week = WeekEditorState(openDay = Weekday.MONDAY),
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingHoursCopyPreview() {
    RespireTheme {
        OnboardingContent(
            uiState = OnboardingUiState(
                step = OnboardingStep.Hours,
                week = WeekEditorState(
                    timetable = PreviewSplitWeek,
                    openDay = Weekday.MONDAY,
                    copyOpen = true,
                    copyTargets = setOf(Weekday.SUNDAY),
                ),
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingHoursWeekendPreview() {
    RespireTheme {
        OnboardingContent(
            uiState = OnboardingUiState(
                step = OnboardingStep.Hours,
                week = WeekEditorState(
                    timetable = PreviewSplitWeek,
                    openDay = Weekday.SATURDAY,
                ),
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingHoursPastMidnightPreview() {
    RespireTheme {
        OnboardingContent(
            uiState = OnboardingUiState(
                step = OnboardingStep.Hours,
                week = WeekEditorState(
                    timetable = PreviewPastMidnightWeek,
                    openDay = Weekday.MONDAY,
                ),
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingHoursFullDayPreview() {
    RespireTheme {
        OnboardingContent(
            uiState = OnboardingUiState(
                step = OnboardingStep.Hours,
                week = WeekEditorState(
                    timetable = PreviewFullDayWeek,
                    openDay = Weekday.MONDAY,
                ),
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingPermissionsPreview() {
    RespireTheme {
        OnboardingContent(
            uiState = OnboardingUiState(step = OnboardingStep.Permissions),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingPermissionsOnPreview() {
    RespireTheme {
        OnboardingContent(
            uiState = OnboardingUiState(
                step = OnboardingStep.Permissions,
                permissions = PreviewNotificationsOnState,
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingPermissionsBlockedPreview() {
    RespireTheme {
        OnboardingContent(
            uiState = OnboardingUiState(
                step = OnboardingStep.Permissions,
                permissions = PreviewBlockedState,
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingReadyPreview() {
    RespireTheme {
        OnboardingContent(
            uiState = OnboardingUiState(
                step = OnboardingStep.Permissions,
                permissions = PreviewReadyState,
            ),
            onEvent = {},
        )
    }
}

// endregion
