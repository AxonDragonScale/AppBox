package com.axondragonscale.respire.ui.week

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.model.DayTimetable
import com.axondragonscale.respire.model.Schedule
import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalTime

/**
 * The flat "What this sets" summary: one 24-hour phase bar per matching day group, then the
 * derived Day, Evening, Night and optional Wind-down rows straight from [Schedule.summary].
 */
@Composable
fun RhythmSummary(
    modifier: Modifier = Modifier,
    timetable: Timetable,
    windDownTime: LocalTime = LocalTime(21, 30),
    includeWindDown: Boolean = true,
) {
    val colors = MaterialTheme.respire
    val cardShape = RoundedCornerShape(Dimens.radiusCard)
    val summary = remember(timetable, windDownTime, includeWindDown) {
        Schedule(timetable, windDownTime).summary(includeWindDown)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.surface)
            .border(Dimens.rule, colors.rule, cardShape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "What this sets",
            style = RespireTextStyles.bodyStrong,
            color = colors.ink,
        )
        Column(
            modifier = Modifier.padding(top = 2.dp, bottom = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            summary.groups.forEach { group ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = group.label,
                        style = RespireTextStyles.metaMedium,
                        color = colors.inkMuted,
                    )
                    WeekPhaseBand(
                        modifier = Modifier.weight(1f),
                        day = DayTimetable(group.start, group.end, reminders = true),
                    )
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 2.dp),
            color = colors.rule,
            thickness = Dimens.rule,
        )
        summary.rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = row.label,
                    style = RespireTextStyles.meta,
                    color = colors.inkMuted,
                    modifier = Modifier.width(92.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    row.lines.forEach { line ->
                        Text(
                            text = line,
                            style = RespireTextStyles.data,
                            color = colors.ink,
                        )
                    }
                    row.note?.let { note ->
                        Text(
                            text = note,
                            style = RespireTextStyles.micro,
                            color = colors.inkMuted,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412)
@Preview(showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RhythmSummaryPreview() {
    RespireTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.respire.ground)
                .padding(20.dp),
        ) {
            RhythmSummary(timetable = Timetable.Default, windDownTime = LocalTime(21, 30))
        }
    }
}

@Preview(showBackground = true, widthDp = 412)
@Preview(showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RhythmSummaryWeekendPreview() {
    val weekend = Timetable(
        Weekday.entries.associateWith { day ->
            if (day in Weekday.WEEKEND) {
                DayTimetable(LocalTime(10, 0), LocalTime(23, 0), reminders = false)
            } else {
                DayTimetable(LocalTime(9, 0), LocalTime(22, 0), reminders = true)
            }
        },
    )
    RespireTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.respire.ground)
                .padding(20.dp),
        ) {
            RhythmSummary(timetable = weekend, windDownTime = LocalTime(21, 30), includeWindDown = false)
        }
    }
}

@Preview(showBackground = true, widthDp = 412)
@Preview(showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RhythmSummaryEarlyEndPreview() {
    val early = Timetable(
        Weekday.entries.associateWith { day ->
            DayTimetable(LocalTime(9, 0), LocalTime(21, 0), reminders = day in Weekday.WEEKDAYS)
        },
    )
    RespireTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.respire.ground)
                .padding(20.dp),
        ) {
            RhythmSummary(timetable = early, windDownTime = LocalTime(21, 30))
        }
    }
}

@Preview(showBackground = true, widthDp = 412)
@Preview(showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RhythmSummaryFullDayPreview() {
    val full = Timetable(
        Weekday.entries.associateWith { day ->
            DayTimetable(LocalTime(9, 0), LocalTime(9, 0), reminders = day in Weekday.WEEKDAYS)
        },
    )
    RespireTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.respire.ground)
                .padding(20.dp),
        ) {
            RhythmSummary(timetable = full, windDownTime = LocalTime(21, 30))
        }
    }
}
