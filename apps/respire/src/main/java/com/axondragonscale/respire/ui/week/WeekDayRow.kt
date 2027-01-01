package com.axondragonscale.respire.ui.week

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.model.DayTimetable
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.ui.component.RespireIcons
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalTime

/**
 * One day in the week list: short day name, inline DM Mono times, an explicit Rest word on
 * reminder-off days, a turned chevron when open and the 24-hour phase ribbon underneath. The
 * in-place open form drops its own fill, border and radius so it shares the expanded Wash tile.
 */
@Composable
fun WeekDayRow(
    modifier: Modifier = Modifier,
    weekday: Weekday,
    entry: DayTimetable,
    open: Boolean,
    inPlace: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val shape = RoundedCornerShape(Dimens.radiusInner)

    val base = modifier.fillMaxWidth()
    val container = if (inPlace) {
        base
    } else {
        base
            .clip(shape)
            .background(if (open) colors.wash else colors.ground)
            .border(Dimens.rule, if (open) colors.breath else colors.ruleStrong, shape)
    }

    Column(
        modifier = container
            .semantics {
                stateDescription = if (open) "Expanded" else "Collapsed"
            }
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = weekday.shortLabel,
                    style = if (open) RespireTextStyles.bodyStrong else RespireTextStyles.bodyMedium,
                    color = if (open) colors.breath else colors.ink,
                )
                if (open) {
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.breath),
                    )
                }
            }
            Text(
                text = entry.rangeLabel(),
                style = RespireTextStyles.dataMedium,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            if (!entry.reminders) {
                Text(
                    text = "Rest",
                    style = RespireTextStyles.metaMedium,
                    color = colors.inkMuted,
                )
            }
            Icon(
                imageVector = RespireIcons.ChevronRight,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(if (open) 90f else 0f),
            )
        }
        WeekPhaseBand(day = entry)
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WeekDayRowPreview() {
    RespireTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WeekDayRow(
                weekday = Weekday.MONDAY,
                entry = DayTimetable(LocalTime(9, 0), LocalTime(22, 0)),
                open = false,
                onClick = {},
            )
            WeekDayRow(
                weekday = Weekday.SATURDAY,
                entry = DayTimetable(LocalTime(10, 0), LocalTime(23, 0), reminders = false),
                open = false,
                onClick = {},
            )
            WeekDayRow(
                weekday = Weekday.MONDAY,
                entry = DayTimetable(LocalTime(9, 0), LocalTime(1, 0)),
                open = true,
                inPlace = true,
                onClick = {},
            )
        }
    }
}
