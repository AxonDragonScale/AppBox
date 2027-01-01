package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** 24-hour time control inside a practice sheet: Ground pill, RuleStrong outline, DM Mono 20. */
@Composable
fun TimeRow(
    modifier: Modifier = Modifier,
    label: String = "Time",
    time: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.respire

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(PillShape)
            .background(colors.ground)
            .border(Dimens.rule, colors.ruleStrong, PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = RespireTextStyles.body,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = RespireIcons.Clock,
            contentDescription = null,
            tint = colors.inkMuted,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = time,
            style = RespireTextStyles.titleMono,
            color = colors.ink,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 12.sp,
                maxFontSize = RespireTextStyles.titleMono.fontSize,
                stepSize = 0.5.sp,
            ),
            modifier = Modifier.widthIn(max = 132.dp),
        )
        Icon(
            imageVector = RespireIcons.ChevronRight,
            contentDescription = null,
            tint = colors.inkMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Day-editor time field: Surface, RuleStrong outline, label left and DM Mono 32 Light time right. */
@Composable
fun TimeField(
    modifier: Modifier = Modifier,
    label: String,
    time: String,
    onClick: () -> Unit,
    nextDay: Boolean = false,
) {
    val colors = MaterialTheme.respire
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(Dimens.radiusInner)
    val largeFont = LocalDensity.current.fontScale >= 2.0f
    val containerModifier = modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .clip(shape)
        .background(colors.surface)
        .border(Dimens.rule, colors.ruleStrong, shape)
        .clickable(role = Role.Button, onClick = onClick)

    if (largeFont) {
        Column(
            modifier = containerModifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column {
                Text(text = label, style = RespireTextStyles.body, color = colors.ink)
                if (nextDay) {
                    Text(text = "next day", style = RespireTextStyles.micro, color = colors.inkMuted)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ClockTime(text = time, modifier = Modifier.widthIn(max = 200.dp))
                Icon(
                    imageVector = RespireIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    } else {
        Row(
            modifier = containerModifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = RespireTextStyles.body, color = colors.ink)
                if (nextDay) {
                    Text(text = "next day", style = RespireTextStyles.micro, color = colors.inkMuted)
                }
            }
            ClockTime(text = time, modifier = Modifier.widthIn(max = 132.dp))
            Icon(
                imageVector = RespireIcons.ChevronRight,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ClockTime(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = RespireTextStyles.clock,
        color = MaterialTheme.respire.ink,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(
            minFontSize = 20.sp,
            maxFontSize = RespireTextStyles.clock.fontSize,
            stepSize = 1.sp,
        ),
        modifier = modifier,
    )
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TimeRowPreview() {
    RespireTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TimeRow(time = "21:30", onClick = {})
            TimeField(label = "Day starts", time = "09:00", onClick = {})
            TimeField(label = "Day ends", time = "01:00", nextDay = true, onClick = {})
        }
    }
}
