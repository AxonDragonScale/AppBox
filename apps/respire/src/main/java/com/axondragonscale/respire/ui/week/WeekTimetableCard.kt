package com.axondragonscale.respire.ui.week

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.respire.model.DayHours
import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.ui.component.TimeField
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalTime

/**
 * Shared weekly rhythm card: a prominent Every day default card with its two time fields, then
 * seven day rows that inherit it (Default) or carry a custom override (Custom). One day opens in
 * place as a Wash tile with a Breath border holding its inline editor; the default card steps
 * aside while a day is open. There is no Reminders switch, Rest day or copy tray.
 */
@Composable
fun WeekTimetableCard(
    modifier: Modifier = Modifier,
    timetable: Timetable,
    windDownOverride: LocalTime?,
    openDay: Weekday?,
    windDownPointer: (Weekday) -> String,
    onDayToggle: (Weekday) -> Unit,
    onOpenDefaultStart: () -> Unit,
    onOpenDefaultEnd: () -> Unit,
    onOpenDayStart: (Weekday) -> Unit,
    onOpenDayEnd: (Weekday) -> Unit,
    onUseEveryDay: (Weekday) -> Unit,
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
        if (openDay == null) {
            DefaultHoursCard(
                shape = tileShape,
                hours = timetable.default,
                onStartClick = onOpenDefaultStart,
                onEndClick = onOpenDefaultEnd,
            )
        }
        Weekday.entries.forEach { day ->
            val hours = timetable[day]
            val custom = timetable.hasOverride(day)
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
                        hours = hours,
                        custom = custom,
                        open = true,
                        inPlace = true,
                        onClick = { onDayToggle(day) },
                    )
                    WeekDayEditor(
                        weekday = day,
                        timetable = timetable,
                        windDownOverride = windDownOverride,
                        windDownPointer = windDownPointer(day),
                        onStartClick = { onOpenDayStart(day) },
                        onEndClick = { onOpenDayEnd(day) },
                        onUseEveryDay = { onUseEveryDay(day) },
                    )
                }
            } else {
                WeekDayRow(
                    weekday = day,
                    hours = hours,
                    custom = custom,
                    open = false,
                    onClick = { onDayToggle(day) },
                )
            }
        }
        if (openDay == null && !timetable.hasOverrides) {
            HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = overviewNightNote(timetable, windDownOverride),
                    style = RespireTextStyles.micro,
                    color = colors.inkMuted,
                )
                Text(
                    text = windDownPointer(Weekday.MONDAY),
                    style = RespireTextStyles.micro,
                    color = colors.inkMuted,
                )
            }
        }
    }
}

@Composable
private fun DefaultHoursCard(
    shape: RoundedCornerShape,
    hours: DayHours,
    onStartClick: () -> Unit,
    onEndClick: () -> Unit,
) {
    val colors = MaterialTheme.respire
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.wash)
            .border(Dimens.rule, colors.rule, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Every day", style = RespireTextStyles.bodyStrong, color = colors.ink)
            Text(text = "Default", style = RespireTextStyles.metaMedium, color = colors.inkMuted)
        }
        TimeField(
            modifier = Modifier.fillMaxWidth(),
            label = DayBound.Start.label,
            time = hours.start.formatHourMinute(),
            onClick = onStartClick,
        )
        TimeField(
            modifier = Modifier.fillMaxWidth(),
            label = DayBound.End.label,
            time = hours.end.formatHourMinute(),
            nextDay = hours.runsPastMidnight,
            onClick = onEndClick,
        )
        Text(
            text = "Applies to every day without a custom time.",
            style = RespireTextStyles.micro,
            color = colors.inkMuted,
        )
    }
}

private val PreviewCustomWeek = Timetable(
    overrides = mapOf(Weekday.SATURDAY to DayHours(LocalTime(10, 0), LocalTime(2, 0))),
)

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
                windDownOverride = null,
                openDay = null,
                windDownPointer = { "Wind-down 23:30 · change on Now." },
                onDayToggle = {},
                onOpenDefaultStart = {},
                onOpenDefaultEnd = {},
                onOpenDayStart = {},
                onOpenDayEnd = {},
                onUseEveryDay = {},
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
                timetable = PreviewCustomWeek,
                windDownOverride = null,
                openDay = Weekday.SATURDAY,
                windDownPointer = { "Wind-down 23:30 · change on Now." },
                onDayToggle = {},
                onOpenDefaultStart = {},
                onOpenDefaultEnd = {},
                onOpenDayStart = {},
                onOpenDayEnd = {},
                onUseEveryDay = {},
            )
        }
    }
}
