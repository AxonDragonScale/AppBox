package com.axondragonscale.respire.ui.practice

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.component.ObjectGlyph
import com.axondragonscale.respire.ui.component.ObjectKind
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** Static sample of the system-rendered eye-breaks reminder; never interactive. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReminderPreview(
    modifier: Modifier = Modifier,
    secondLine: Boolean,
) {
    val colors = MaterialTheme.respire
    val shape = MaterialTheme.shapes.medium

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(Dimens.rule, colors.rule, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ObjectGlyph(kind = ObjectKind.Window)
                Text(text = "RESPIRE · NOW", style = RespireTextStyles.label, color = colors.inkMuted)
            }
            Text(
                text = "14:20",
                style = RespireTextStyles.data,
                color = colors.inkMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
        Text(
            text = "Look at something 20 feet away for 20 seconds.",
            style = RespireTextStyles.body,
            color = colors.ink,
        )
        if (secondLine) {
            Text(
                text = "Then sit back to arm's length from the screen.",
                style = RespireTextStyles.body,
                color = colors.ink,
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PreviewGhostPill(label = "Done", filled = true)
            PreviewGhostPill(label = "Snooze", filled = false)
            PreviewGhostPill(label = "Skip", filled = false, quietSidePadding = true)
        }
    }
}

@Composable
private fun PreviewGhostPill(
    label: String,
    filled: Boolean,
    quietSidePadding: Boolean = false,
) {
    val colors = MaterialTheme.respire
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(PillShape)
            .background(if (filled) colors.breathSoft else colors.surface)
            .then(if (filled) Modifier else Modifier.border(Dimens.rule, colors.rule, PillShape))
            .padding(horizontal = if (quietSidePadding) 8.dp else 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = RespireTextStyles.metaMedium,
            color = if (filled) colors.breath else colors.inkMuted,
        )
    }
}

@Preview(showBackground = true, widthDp = 372)
@Preview(showBackground = true, widthDp = 372, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ReminderPreviewPreview() {
    RespireTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ReminderPreview(secondLine = true)
            ReminderPreview(secondLine = false)
        }
    }
}
