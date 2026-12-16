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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.commons.compose.datetime.TimePickerDialog
import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.respire.model.DayHours
import com.axondragonscale.respire.permission.ReminderPermission
import com.axondragonscale.respire.permission.rememberReminderPermissionAsk
import com.axondragonscale.respire.ui.component.BreathGuide
import com.axondragonscale.respire.ui.component.PermissionRow
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.Spacing
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalTime
import org.koin.androidx.compose.koinViewModel

@Composable
fun OnboardingScreen(modifier: Modifier = Modifier) {
    val viewModel: OnboardingVM = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val askPermission = rememberReminderPermissionAsk(
        notificationsAsked = uiState.notificationsAsked,
        onNotificationsAsked = { viewModel.onEvent(OnboardingUiEvent.NotificationsAsked) },
        onResult = { viewModel.onEvent(OnboardingUiEvent.RefreshPermissions) },
    )

    BackHandler(enabled = uiState.step.previous() != null) {
        viewModel.onEvent(OnboardingUiEvent.Back)
    }

    OnboardingScreen(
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
private fun OnboardingScreen(
    modifier: Modifier = Modifier,
    uiState: OnboardingUiState,
    onEvent: (OnboardingUiEvent) -> Unit,
) {
    val colors = MaterialTheme.respire
    var picking by rememberSaveable { mutableStateOf<DayBound?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.ground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = Dimens.screenPadding),
    ) {
        Spacer(Modifier.height(20.dp))
        OnboardingHeader(
            step = uiState.step,
            ready = uiState.ready,
            onExit = { onEvent(OnboardingUiEvent.Exit) },
        )

        // The band: one object floats centred between the heading and the dots.
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            when (uiState.step) {
                OnboardingStep.Welcome -> BreathGuide()
                OnboardingStep.Hours -> HoursCard(
                    day = uiState.day,
                    onEdit = { picking = it },
                )
                OnboardingStep.Permissions -> PermissionsCard(granted = uiState.granted)
            }
        }

        OnboardingDots(active = uiState.step.ordinal)
        Spacer(Modifier.height(35.dp))

        val (label, action) = primaryAction(uiState)
        PrimaryButton(label = label, onClick = { onEvent(action) })
        Spacer(Modifier.height(Spacing.xxl))
    }

    picking?.let { bound ->
        DayTimePicker(
            bound = bound,
            day = uiState.day,
            onPick = { day ->
                onEvent(OnboardingUiEvent.DayChanged(day))
                picking = null
            },
            onDismiss = { picking = null },
        )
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

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = heading,
                style = RespireTextStyles.display,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            if (exit != null) {
                Text(
                    text = exit,
                    style = RespireTextStyles.bodyStrong,
                    color = colors.inkMuted,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .width(80.dp)
                        .clickable(onClick = onExit)
                        .padding(vertical = 9.dp),
                )
            }
        }
        if (step == OnboardingStep.Welcome) {
            Spacer(Modifier.height(Spacing.sm))
            Text(text = "Small things, remembered.", style = RespireTextStyles.title, color = colors.ink)
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = "Nothing is scored. Nothing leaves the phone.",
                style = RespireTextStyles.body,
                color = colors.inkMuted,
            )
        }
    }
}

@Composable
private fun HoursCard(
    modifier: Modifier = Modifier,
    day: DayHours,
    onEdit: (DayBound) -> Unit,
) {
    val colors = MaterialTheme.respire
    val schedule = day.toSchedule()
    val quiet = schedule.quietHours

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusCard))
            .background(colors.surface)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DayTime(
                modifier = Modifier.weight(1f),
                bound = DayBound.Start,
                day = day,
                onClick = { onEdit(DayBound.Start) },
            )
            Box(
                modifier = Modifier
                    .width(Dimens.rule)
                    .height(56.dp)
                    .background(colors.rule),
            )
            DayTime(
                modifier = Modifier.weight(1f),
                bound = DayBound.End,
                day = day,
                onClick = { onEdit(DayBound.End) },
            )
        }
        HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
        Text(
            text = if (quiet.isEmpty) {
                "No quiet hours · wind-down ${schedule.windDown.formatHourMinute()}"
            } else {
                "Quiet from ${quiet.start.formatHourMinute()} to ${quiet.end.formatHourMinute()} · " +
                    "wind-down ${schedule.windDown.formatHourMinute()}"
            },
            style = RespireTextStyles.micro,
            color = colors.inkMuted,
        )
    }
}

@Composable
private fun DayTime(
    modifier: Modifier = Modifier,
    bound: DayBound,
    day: DayHours,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier.clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(text = bound.label, style = RespireTextStyles.micro, color = colors.inkMuted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = bound.of(day).formatHourMinute(),
                style = RespireTextStyles.display,
                color = colors.ink,
            )
            Spacer(Modifier.width(Spacing.xs))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun DayTimePicker(
    modifier: Modifier = Modifier,
    bound: DayBound,
    day: DayHours,
    onPick: (DayHours) -> Unit,
    onDismiss: () -> Unit,
) {
    TimePickerDialog(
        modifier = modifier,
        initialHour = bound.of(day).hour,
        initialMinute = bound.of(day).minute,
        is24Hour = true,
        title = bound.label,
        onConfirm = { hour, minute -> onPick(bound.set(day, LocalTime(hour, minute))) },
        onDismiss = onDismiss,
    )
}

private enum class DayBound(val label: String) {
    Start("Day starts"),
    End("Day ends");

    fun of(day: DayHours): LocalTime = when (this) {
        Start -> day.start
        End -> day.end
    }

    fun set(day: DayHours, time: LocalTime): DayHours = when (this) {
        Start -> day.copy(start = time)
        End -> day.copy(end = time)
    }
}

@Composable
private fun PermissionsCard(
    modifier: Modifier = Modifier,
    granted: Set<ReminderPermission>,
) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.radiusCard))
            .background(colors.surface)
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        ReminderPermission.entries.forEachIndexed { index, permission ->
            if (index > 0) HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
            val on = permission in granted
            PermissionRow(
                label = permission.label,
                status = if (on) permission.onStatus else permission.offStatus,
                reason = permission.reason,
                on = on,
            )
        }
    }
}

@Composable
private fun OnboardingDots(
    modifier: Modifier = Modifier,
    active: Int,
) {
    val colors = MaterialTheme.respire

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(OnboardingStep.entries.size) { index ->
            if (index > 0) Spacer(Modifier.width(Spacing.sm))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (index == active) colors.breath else colors.rule),
            )
        }
    }
}

private fun primaryAction(state: OnboardingUiState): Pair<String, OnboardingUiEvent> = when (state.step) {
    OnboardingStep.Welcome, OnboardingStep.Hours -> "Continue" to OnboardingUiEvent.Continue
    OnboardingStep.Permissions -> {
        val missing = state.missing
        if (missing == null) "Start" to OnboardingUiEvent.Start
        else missing.askLabel to OnboardingUiEvent.Allow(missing)
    }
}

// region Previews

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingWelcomePreview() {
    RespireTheme {
        OnboardingScreen(uiState = OnboardingUiState(), onEvent = {})
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingHoursPreview() {
    RespireTheme {
        OnboardingScreen(
            uiState = OnboardingUiState(step = OnboardingStep.Hours),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingPermissionsPreview() {
    RespireTheme {
        OnboardingScreen(
            uiState = OnboardingUiState(step = OnboardingStep.Permissions),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OnboardingNotificationsOnPreview() {
    RespireTheme {
        OnboardingScreen(
            uiState = OnboardingUiState(
                step = OnboardingStep.Permissions,
                granted = setOf(ReminderPermission.Notifications),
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
        OnboardingScreen(
            uiState = OnboardingUiState(
                step = OnboardingStep.Permissions,
                granted = ReminderPermission.entries.toSet(),
            ),
            onEvent = {},
        )
    }
}

// endregion
