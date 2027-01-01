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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axondragonscale.respire.model.DayHours
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.ui.component.RespireIcons
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalTime

/**
 * One day in the week list: short day name, times in DM Mono (muted Default vs Ink Custom), a
 * calm Default/Custom status word, a turned chevron when open and the 24-hour phase ribbon
 * underneath. The in-place open form drops its own fill, border and radius so it shares the
 * expanded Wash tile.
 */
@Composable
fun WeekDayRow(
    modifier: Modifier = Modifier,
    weekday: Weekday,
    hours: DayHours,
    custom: Boolean,
    open: Boolean,
    inPlace: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val shape = RoundedCornerShape(Dimens.radiusInner)
    val stacked = LocalDensity.current.fontScale > 1.1f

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
        if (stacked) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DayName(weekday = weekday, open = open)
                Spacer(Modifier.weight(1f))
                StatusWord(custom = custom)
                Chevron(open = open)
            }
            FittedWeekText(
                text = hours.rangeLabel(),
                style = RespireTextStyles.dataMedium,
                color = if (custom) colors.ink else colors.inkMuted,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DayName(weekday = weekday, open = open)
                FittedWeekText(
                    text = hours.rangeLabel(),
                    style = RespireTextStyles.dataMedium,
                    color = if (custom) colors.ink else colors.inkMuted,
                    modifier = Modifier.weight(1f),
                )
                StatusWord(custom = custom)
                Chevron(open = open)
            }
        }
        WeekPhaseBand(day = hours)
    }
}


@Composable
private fun DayName(
    modifier: Modifier = Modifier,
    weekday: Weekday,
    open: Boolean,
) {
    val colors = MaterialTheme.respire
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
}

@Composable
private fun StatusWord(
    modifier: Modifier = Modifier,
    custom: Boolean,
) {
    val colors = MaterialTheme.respire
    Text(
        text = if (custom) "Custom" else "Default",
        style = RespireTextStyles.metaMedium.copy(
            fontWeight = if (custom) FontWeight.SemiBold else FontWeight.Medium,
        ),
        color = if (custom) colors.ink else colors.inkMuted,
        modifier = modifier,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun Chevron(
    modifier: Modifier = Modifier,
    open: Boolean,
) {
    val colors = MaterialTheme.respire
    Icon(
        imageVector = RespireIcons.ChevronRight,
        contentDescription = null,
        tint = colors.inkMuted,
        modifier = modifier
            .size(20.dp)
            .rotate(if (open) 90f else 0f),
    )
}

@Composable
private fun FittedWeekText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        autoSize = TextAutoSize.StepBased(
            minFontSize = 10.sp,
            maxFontSize = style.fontSize,
            stepSize = 0.25.sp,
        ),
    )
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
                hours = DayHours(LocalTime(8, 0), LocalTime(0, 0)),
                custom = false,
                open = false,
                onClick = {},
            )
            WeekDayRow(
                weekday = Weekday.SATURDAY,
                hours = DayHours(LocalTime(10, 0), LocalTime(2, 0)),
                custom = true,
                open = false,
                onClick = {},
            )
            WeekDayRow(
                weekday = Weekday.MONDAY,
                hours = DayHours(LocalTime(8, 0), LocalTime(1, 0)),
                custom = false,
                open = true,
                inPlace = true,
                onClick = {},
            )
        }
    }
}
