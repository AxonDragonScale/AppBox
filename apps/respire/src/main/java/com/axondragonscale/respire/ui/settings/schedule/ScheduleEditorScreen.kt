package com.axondragonscale.respire.ui.settings.schedule

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axondragonscale.commons.collectWithLifecycle
import com.axondragonscale.respire.model.DayTimetable
import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.component.SubPageHeader
import com.axondragonscale.respire.ui.component.sheet.DiscardChangesSheet
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import com.axondragonscale.respire.ui.week.RhythmSummary
import com.axondragonscale.respire.ui.week.WeekEditorState
import com.axondragonscale.respire.ui.week.WeekTimetableCard
import com.axondragonscale.respire.ui.week.WeekTimePicker
import kotlinx.datetime.LocalTime
import org.koin.androidx.compose.koinViewModel

/**
 * Full-screen Schedule editor outside the nav: edits the weekly day timetable and Reminders only.
 * Save writes the timetable, notifies the reminder scheduler, records the `Schedule saved` notice
 * on `SettingsNoticeStore` and leaves via [onSaved]; Back on a clean draft leaves via [onBack],
 * and a dirty draft asks once.
 */
@Composable
fun ScheduleEditorScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onSaved: () -> Unit = onBack,
) {
    val viewModel: ScheduleEditorVM = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    viewModel.uiEffect.collectWithLifecycle { effect ->
        when (effect) {
            ScheduleEditorUiEffect.Saved -> onSaved()
        }
    }

    BackHandler(enabled = uiState.week.picker == null && !uiState.showDiscard) {
        when {
            uiState.dirty -> viewModel.onEvent(ScheduleEditorUiEvent.ShowDiscard)
            else -> onBack()
        }
    }

    ScheduleEditorContent(
        modifier = modifier,
        uiState = uiState,
        onEvent = { event ->
            when (event) {
                ScheduleEditorUiEvent.RequestBack ->
                    if (uiState.dirty) {
                        viewModel.onEvent(ScheduleEditorUiEvent.ShowDiscard)
                    } else {
                        onBack()
                    }
                ScheduleEditorUiEvent.Discard -> onBack()
                ScheduleEditorUiEvent.Save ->
                    if (uiState.dirty) {
                        viewModel.onEvent(ScheduleEditorUiEvent.Save)
                    } else {
                        onBack()
                    }
                else -> viewModel.onEvent(event)
            }
        },
    )
}

@Composable
private fun ScheduleEditorContent(
    modifier: Modifier = Modifier,
    uiState: ScheduleEditorUiState,
    onEvent: (ScheduleEditorUiEvent) -> Unit,
) {
    val colors = MaterialTheme.respire

    Box(modifier = modifier.fillMaxSize().background(colors.ground)) {
        if (uiState.loaded) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                SubPageHeader(
                    title = "Schedule",
                    backContentDescription = "Back to Settings",
                    onBack = { onEvent(ScheduleEditorUiEvent.RequestBack) },
                    support = null,
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Dimens.screenPadding)
                        .padding(top = 2.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    WeekTimetableCard(
                        timetable = uiState.week.timetable,
                        windDownTime = uiState.windDownTime,
                        openDay = uiState.week.openDay,
                        copyOpen = uiState.week.copyOpen,
                        copyTargets = uiState.week.copyTargets,
                        windDownPointer = "Wind-down is set on Now.",
                        onDayToggle = { onEvent(ScheduleEditorUiEvent.ToggleDay(it)) },
                        onRemindersChange = { day, enabled ->
                            onEvent(ScheduleEditorUiEvent.RemindersChange(day, enabled))
                        },
                        onOpenStart = { onEvent(ScheduleEditorUiEvent.OpenStart(it)) },
                        onOpenEnd = { onEvent(ScheduleEditorUiEvent.OpenEnd(it)) },
                        onOpenCopy = { onEvent(ScheduleEditorUiEvent.OpenCopy) },
                        onToggleCopyTarget = { onEvent(ScheduleEditorUiEvent.ToggleCopyTarget(it)) },
                        onCopyAll = { onEvent(ScheduleEditorUiEvent.CopyAll) },
                        onCopyCancel = { onEvent(ScheduleEditorUiEvent.CopyCancel) },
                        onCopyConfirm = { onEvent(ScheduleEditorUiEvent.CopyConfirm) },
                    )
                    RhythmSummary(
                        timetable = uiState.week.timetable,
                        windDownTime = uiState.windDownTime,
                        includeWindDown = false,
                    )
                }
                if (!uiState.week.copyOpen) {
                    SaveBar(
                        dirty = uiState.dirty,
                        onSave = { onEvent(ScheduleEditorUiEvent.Save) },
                    )
                }
            }

            uiState.week.picker?.let { target ->
                WeekTimePicker(
                    target = target,
                    timetable = uiState.week.timetable,
                    onDismiss = { onEvent(ScheduleEditorUiEvent.DismissPicker) },
                    onConfirm = { onEvent(ScheduleEditorUiEvent.SetPickedTime(it)) },
                )
            }

            if (uiState.showDiscard) {
                DiscardChangesSheet(
                    onKeepEditing = { onEvent(ScheduleEditorUiEvent.KeepEditing) },
                    onDiscard = { onEvent(ScheduleEditorUiEvent.Discard) },
                )
            }
        }
    }
}

@Composable
private fun SaveBar(
    modifier: Modifier = Modifier,
    dirty: Boolean,
    onSave: () -> Unit,
) {
    val colors = MaterialTheme.respire

    Column(modifier = modifier.fillMaxWidth().background(colors.ground)) {
        HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.screenPadding)
                .padding(top = 10.dp, bottom = 20.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (dirty) {
                    Text(
                        text = "Unsaved changes",
                        style = RespireTextStyles.micro,
                        color = colors.inkMuted,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            PrimaryButton(label = "Save", onClick = onSave)
        }
    }
}

// region Previews

private val PreviewSplitWeek = Timetable(
    Weekday.entries.associateWith { day ->
        if (day in Weekday.WEEKEND) {
            DayTimetable(LocalTime(10, 0), LocalTime(23, 0), reminders = false)
        } else {
            DayTimetable(LocalTime(9, 0), LocalTime(22, 0), reminders = true)
        }
    },
)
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
private val PreviewEarlyEndWeek = Timetable(
    Weekday.entries.associateWith { day ->
        DayTimetable(LocalTime(9, 0), LocalTime(21, 0), reminders = day in Weekday.WEEKDAYS)
    },
)

private fun previewState(
    timetable: Timetable = Timetable.Default,
    savedTimetable: Timetable = Timetable.Default,
    openDay: Weekday? = null,
    copyOpen: Boolean = false,
    copyTargets: Set<Weekday> = emptySet(),
    showDiscard: Boolean = false,
) = ScheduleEditorUiState(
    loaded = true,
    savedTimetable = savedTimetable,
    windDownTime = LocalTime(21, 30),
    week = WeekEditorState(
        timetable = timetable,
        openDay = openDay,
        copyOpen = copyOpen,
        copyTargets = copyTargets,
    ),
    showDiscard = showDiscard,
)

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScheduleEditorOverviewPreview() {
    RespireTheme {
        ScheduleEditorContent(uiState = previewState(), onEvent = {})
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScheduleEditorDayEditPreview() {
    RespireTheme {
        ScheduleEditorContent(
            uiState = previewState(openDay = Weekday.MONDAY),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScheduleEditorSplitWeekPreview() {
    RespireTheme {
        ScheduleEditorContent(
            uiState = previewState(
                timetable = PreviewSplitWeek,
                openDay = Weekday.MONDAY,
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScheduleEditorCopyPreview() {
    RespireTheme {
        ScheduleEditorContent(
            uiState = previewState(
                timetable = PreviewSplitWeek,
                savedTimetable = PreviewSplitWeek,
                openDay = Weekday.MONDAY,
                copyOpen = true,
                copyTargets = setOf(Weekday.SUNDAY),
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScheduleEditorWeekendPreview() {
    RespireTheme {
        ScheduleEditorContent(
            uiState = previewState(
                timetable = PreviewSplitWeek,
                openDay = Weekday.SATURDAY,
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScheduleEditorEarlyEndPreview() {
    RespireTheme {
        ScheduleEditorContent(
            uiState = previewState(timetable = PreviewEarlyEndWeek),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScheduleEditorPastMidnightPreview() {
    RespireTheme {
        ScheduleEditorContent(
            uiState = previewState(
                timetable = PreviewPastMidnightWeek,
                openDay = Weekday.MONDAY,
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScheduleEditorFullDayPreview() {
    RespireTheme {
        ScheduleEditorContent(
            uiState = previewState(
                timetable = PreviewFullDayWeek,
                openDay = Weekday.MONDAY,
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 915)
@Preview(showBackground = true, widthDp = 412, heightDp = 915, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScheduleEditorDiscardPreview() {
    RespireTheme {
        ScheduleEditorContent(
            uiState = previewState(
                timetable = PreviewSplitWeek,
                openDay = Weekday.MONDAY,
                showDiscard = true,
            ),
            onEvent = {},
        )
    }
}

// endregion
