package com.axondragonscale.respire.ui.week

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.model.DayTimetable
import com.axondragonscale.respire.model.Schedule
import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalTime

private const val DAY_MINUTES = 24 * 60

/**
 * Calm 24-hour phase ribbon: Rule track, day window in Ink, Evening stretch in RuleStrong, Night
 * left as the Rule track. Midnight sits at the left edge and the next midnight at the right; a day
 * that wraps past midnight is split honestly across the seam.
 */
@Composable
fun WeekPhaseBand(
    modifier: Modifier = Modifier,
    day: DayTimetable,
) {
    val colors = MaterialTheme.respire
    val rhythm = remember(day) {
        // The ribbon shows the day's time shape; Reminders off is stated by Rest, not by a missing window.
        val shape = day.copy(reminders = true)
        Schedule(Timetable.Default.withDay(Weekday.MONDAY, shape)).rhythm(Weekday.MONDAY)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp),
    ) {
        val height = size.height
        val radius = CornerRadius(height / 2f, height / 2f)
        val track = Path().apply {
            addRoundRect(RoundRect(0f, 0f, size.width, height, radius))
        }
        clipPath(track) {
            drawRect(color = colors.rule, size = size)
            drawSpan(rhythm.day?.startOffsetMinutes ?: 0, rhythm.day?.lengthMinutes ?: 0, colors.ink)
            drawSpan(rhythm.evening?.startOffsetMinutes ?: 0, rhythm.evening?.lengthMinutes ?: 0, colors.ruleStrong)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSpan(
    startMinutes: Int,
    lengthMinutes: Int,
    color: Color,
) {
    if (lengthMinutes <= 0) return
    val height = size.height
    val radius = CornerRadius(height / 2f, height / 2f)
    var cursor = startMinutes.mod(DAY_MINUTES)
    var remaining = lengthMinutes
    while (remaining > 0) {
        val part = minOf(remaining, DAY_MINUTES - cursor)
        drawRoundRect(
            color = color,
            topLeft = Offset(cursor / DAY_MINUTES.toFloat() * size.width, 0f),
            size = Size(part / DAY_MINUTES.toFloat() * size.width, height),
            cornerRadius = radius,
        )
        remaining -= part
        cursor = 0
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WeekPhaseBandPreview() {
    RespireTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WeekPhaseBand(day = DayTimetable(LocalTime(9, 0), LocalTime(22, 0)))
            WeekPhaseBand(day = DayTimetable(LocalTime(10, 0), LocalTime(23, 0), reminders = false))
            WeekPhaseBand(day = DayTimetable(LocalTime(9, 0), LocalTime(21, 0)))
            WeekPhaseBand(day = DayTimetable(LocalTime(9, 0), LocalTime(1, 0)))
            WeekPhaseBand(day = DayTimetable(LocalTime(9, 0), LocalTime(9, 0)))
        }
    }
}
