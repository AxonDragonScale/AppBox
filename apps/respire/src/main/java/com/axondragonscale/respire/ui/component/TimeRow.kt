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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
            .padding(horizontal = 16.dp),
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
        Text(text = time, style = RespireTextStyles.titleMono, color = colors.ink)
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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(colors.surface)
            .border(Dimens.rule, colors.ruleStrong, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = RespireTextStyles.body, color = colors.ink)
            if (nextDay) {
                Text(text = "next day", style = RespireTextStyles.micro, color = colors.inkMuted)
            }
        }
        Text(text = time, style = RespireTextStyles.clock, color = colors.ink)
        Icon(
            imageVector = RespireIcons.ChevronRight,
            contentDescription = null,
            tint = colors.inkMuted,
            modifier = Modifier.size(20.dp),
        )
    }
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
