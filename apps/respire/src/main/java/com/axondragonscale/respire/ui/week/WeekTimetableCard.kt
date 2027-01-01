package com.axondragonscale.respire.ui.week

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.model.DayTimetable
import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalTime

/**
 * Shared weekly rhythm card: seven day rows with their phase ribbons; one day opens in place as
 * a Wash tile with a Breath border holding its inline editor or copy tray. Only one day is open.
 */
@Composable
fun WeekTimetableCard(
    modifier: Modifier = Modifier,
    timetable: Timetable,
    windDownTime: LocalTime,
    openDay: Weekday?,
    copyOpen: Boolean,
    copyTargets: Set<Weekday>,
    windDownPointer: String,
    onDayToggle: (Weekday) -> Unit,
    onRemindersChange: (Weekday, Boolean) -> Unit,
    onOpenStart: (Weekday) -> Unit,
    onOpenEnd: (Weekday) -> Unit,
    onOpenCopy: () -> Unit,
    onToggleCopyTarget: (Weekday) -> Unit,
    onCopyAll: () -> Unit,
    onCopyCancel: () -> Unit,
    onCopyConfirm: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val cardShape = RoundedCornerShape(Dimens.radiusCard)
    val tileShape = RoundedCornerShape(Dimens.radiusInner)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.surface)
            .border(Dimens.rule, colors.rule, cardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Week",
            style = RespireTextStyles.bodyStrong,
            color = colors.ink,
        )
        Weekday.entries.forEach { day ->
            val entry = timetable[day]
            val open = openDay == day
            if (open) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(tileShape)
                        .background(colors.wash)
                        .border(Dimens.rule, colors.breath, tileShape),
                ) {
                    WeekDayRow(
                        weekday = day,
                        entry = entry,
                        open = true,
                        inPlace = true,
                        onClick = { onDayToggle(day) },
                    )
                    WeekDayEditor(
                        weekday = day,
                        timetable = timetable,
                        windDownTime = windDownTime,
                        windDownPointer = windDownPointer,
                        copyOpen = copyOpen,
                        copyTargets = copyTargets,
                        onStartClick = { onOpenStart(day) },
                        onEndClick = { onOpenEnd(day) },
                        onRemindersChange = { onRemindersChange(day, it) },
                        onOpenCopy = onOpenCopy,
                        onToggleCopyTarget = onToggleCopyTarget,
                        onCopyAll = onCopyAll,
                        onCopyCancel = onCopyCancel,
                        onCopyConfirm = onCopyConfirm,
                    )
                }
            } else {
                WeekDayRow(
                    weekday = day,
                    entry = entry,
                    open = false,
                    onClick = { onDayToggle(day) },
                )
            }
        }
        if (openDay == null) {
            HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = overviewNightNote(timetable, windDownTime),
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

@Preview(showBackground = true, widthDp = 412, heightDp = 760)
@Preview(showBackground = true, widthDp = 412, heightDp = 760, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WeekTimetableCardPreview() {
    RespireTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.respire.ground)
                .padding(20.dp),
        ) {
            WeekTimetableCard(
                timetable = Timetable.Default,
                windDownTime = LocalTime(21, 30),
                openDay = null,
                copyOpen = false,
                copyTargets = emptySet(),
                windDownPointer = "Wind-down 21:30 · change on Now.",
                onDayToggle = {},
                onRemindersChange = { _, _ -> },
                onOpenStart = {},
                onOpenEnd = {},
                onOpenCopy = {},
                onToggleCopyTarget = {},
                onCopyAll = {},
                onCopyCancel = {},
                onCopyConfirm = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 820)
@Preview(showBackground = true, widthDp = 412, heightDp = 820, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WeekTimetableCardOpenPreview() {
    RespireTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.respire.ground)
                .padding(20.dp),
        ) {
            WeekTimetableCard(
                timetable = Timetable.Default,
                windDownTime = LocalTime(21, 30),
                openDay = Weekday.MONDAY,
                copyOpen = false,
                copyTargets = emptySet(),
                windDownPointer = "Wind-down 21:30 · change on Now.",
                onDayToggle = {},
                onRemindersChange = { _, _ -> },
                onOpenStart = {},
                onOpenEnd = {},
                onOpenCopy = {},
                onToggleCopyTarget = {},
                onCopyAll = {},
                onCopyCancel = {},
                onCopyConfirm = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 820)
@Preview(showBackground = true, widthDp = 412, heightDp = 820, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WeekTimetableCardEdgePreview() {
    val edge = Weekday.entries.associateWith {
        DayTimetable(LocalTime(9, 0), LocalTime(1, 0), reminders = it in Weekday.WEEKDAYS)
    }
    RespireTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.respire.ground)
                .padding(20.dp),
        ) {
            WeekTimetableCard(
                timetable = remember { Timetable(edge) },
                windDownTime = LocalTime(21, 30),
                openDay = Weekday.MONDAY,
                copyOpen = true,
                copyTargets = setOf(Weekday.SUNDAY),
                windDownPointer = "Wind-down is set on Now.",
                onDayToggle = {},
                onRemindersChange = { _, _ -> },
                onOpenStart = {},
                onOpenEnd = {},
                onOpenCopy = {},
                onToggleCopyTarget = {},
                onCopyAll = {},
                onCopyCancel = {},
                onCopyConfirm = {},
            )
        }
    }
}
