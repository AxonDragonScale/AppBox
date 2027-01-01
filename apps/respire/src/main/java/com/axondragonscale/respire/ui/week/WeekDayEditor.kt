package com.axondragonscale.respire.ui.week

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.respire.model.DayTimetable
import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.Switch
import com.axondragonscale.respire.ui.component.TimeField
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalTime

/**
 * Inline editor content on the expanded day tile: one quiet Copy action, stacked time fields,
 * Reminders switch (state carried by thumb, track and the row's Rest tag, never On/Off words; the
 * switch keeps Role.Switch so screen readers announce "Reminders, switch, on/off") and the day's
 * note. Copy swaps the fields for a self-contained tray in the same spot.
 */
@Composable
internal fun WeekDayEditor(
    modifier: Modifier = Modifier,
    weekday: Weekday,
    timetable: Timetable,
    windDownTime: LocalTime,
    windDownPointer: String,
    copyOpen: Boolean,
    copyTargets: Set<Weekday>,
    onStartClick: () -> Unit,
    onEndClick: () -> Unit,
    onRemindersChange: (Boolean) -> Unit,
    onOpenCopy: () -> Unit,
    onToggleCopyTarget: (Weekday) -> Unit,
    onCopyAll: () -> Unit,
    onCopyCancel: () -> Unit,
    onCopyConfirm: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val entry = timetable[weekday]

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (copyOpen) {
            CopyTray(
                origin = weekday,
                targets = copyTargets,
                onToggleTarget = onToggleCopyTarget,
                onCopyAll = onCopyAll,
                onCancel = onCopyCancel,
                onConfirm = onCopyConfirm,
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clickable(role = Role.Button, onClick = onOpenCopy)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Copy to other days",
                        style = RespireTextStyles.meta.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.ink,
                    )
                }
            }
            TimeField(
                modifier = Modifier.fillMaxWidth(),
                label = DayBound.Start.label,
                time = entry.start.formatHourMinute(),
                onClick = onStartClick,
            )
            TimeField(
                modifier = Modifier.fillMaxWidth(),
                label = DayBound.End.label,
                time = entry.end.formatHourMinute(),
                nextDay = entry.runsPastMidnight,
                onClick = onEndClick,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Reminders",
                    style = RespireTextStyles.body,
                    color = colors.ink,
                )
                Switch(
                    checked = entry.reminders,
                    onCheckedChange = onRemindersChange,
                    modifier = Modifier.semantics { contentDescription = "Reminders" },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = dayNightNote(weekday, timetable, windDownTime),
                    style = RespireTextStyles.micro,
                    color = colors.inkMuted,
                )
                Text(
                    text = windDownPointer,
                    style = RespireTextStyles.micro,
                    color = colors.inkMuted,
                )
            }
        }
    }
}

@Composable
private fun CopyTray(
    modifier: Modifier = Modifier,
    origin: Weekday,
    targets: Set<Weekday>,
    onToggleTarget: (Weekday) -> Unit,
    onCopyAll: () -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = copyTrayTitle(origin, targets),
                style = RespireTextStyles.bodyStrong,
                color = colors.ink,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clickable(role = Role.Button, onClick = onCopyAll)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "All days",
                    style = RespireTextStyles.meta.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.ink,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Weekday.entries.filter { it != origin }.forEach { target ->
                DayToggle(
                    label = target.shortLabel,
                    selected = target in targets,
                    onClick = { onToggleTarget(target) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QuietButton(
                modifier = Modifier.weight(1f),
                label = "Cancel",
                onClick = onCancel,
            )
            PrimaryButton(
                modifier = Modifier.weight(1f),
                label = "Copy",
                onClick = onConfirm,
                enabled = targets.isNotEmpty(),
            )
        }
        Text(
            text = "Times only · reminders aren't copied",
            style = RespireTextStyles.micro,
            color = colors.inkMuted,
        )
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WeekDayEditorPreview() {
    RespireTheme {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WeekDayEditor(
                weekday = Weekday.MONDAY,
                timetable = Timetable.Default,
                windDownTime = LocalTime(21, 30),
                windDownPointer = "Wind-down 21:30 · change on Now.",
                copyOpen = false,
                copyTargets = emptySet(),
                onStartClick = {},
                onEndClick = {},
                onRemindersChange = {},
                onOpenCopy = {},
                onToggleCopyTarget = {},
                onCopyAll = {},
                onCopyCancel = {},
                onCopyConfirm = {},
            )
        }
    }
}
