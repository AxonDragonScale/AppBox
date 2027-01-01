package com.axondragonscale.respire.ui.week

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.ui.component.TimeField
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalTime

/**
 * Inline editor content on the expanded day tile: `Using default` or SemiBold `Custom time`,
 * the quiet `Use every day` reset on custom days, stacked time fields, and the day's night and
 * wind-down notes. No Reminders switch, no Rest tag and no copy tray.
 */
@Composable
internal fun WeekDayEditor(
    modifier: Modifier = Modifier,
    weekday: Weekday,
    timetable: Timetable,
    windDownOverride: LocalTime?,
    windDownPointer: String,
    onStartClick: () -> Unit,
    onEndClick: () -> Unit,
    onUseEveryDay: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val hours = timetable[weekday]
    val custom = timetable.hasOverride(weekday)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (custom) "Custom time" else "Using default",
                style = if (custom) {
                    RespireTextStyles.meta.copy(fontWeight = FontWeight.SemiBold)
                } else {
                    RespireTextStyles.metaMedium
                },
                color = if (custom) colors.ink else colors.inkMuted,
                modifier = Modifier.weight(1f),
            )
            if (custom) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = onUseEveryDay)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Use every day",
                        style = RespireTextStyles.meta.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.ink,
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 10.sp,
                            maxFontSize = RespireTextStyles.meta.fontSize,
                            stepSize = 0.25.sp,
                        ),
                    )
                }
            }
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
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = dayNightNote(weekday, timetable, windDownOverride),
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
                windDownOverride = null,
                windDownPointer = "Wind-down 23:30 · change on Now.",
                onStartClick = {},
                onEndClick = {},
                onUseEveryDay = {},
            )
        }
    }
}
