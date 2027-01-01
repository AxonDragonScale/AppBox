package com.axondragonscale.respire.ui.onboarding

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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

/**
 * A static picture of the whole system Eye breaks notification: simulated Android shell header,
 * reminder line and quiet non-interactive ghost pills for Done / Snooze / Skip.
 */
@Composable
fun ReminderPreview(
    modifier: Modifier = Modifier,
    secondLine: Boolean = false,
) {
    val colors = MaterialTheme.respire
    val shape = RoundedCornerShape(Dimens.radiusCard)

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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ObjectGlyph(kind = ObjectKind.Window)
                Text(
                    text = "RESPIRE · NOW",
                    style = RespireTextStyles.label,
                    color = colors.inkMuted,
                )
            }
            Text(
                text = "14:20",
                style = RespireTextStyles.data,
                color = colors.inkMuted,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GhostPill(label = "Done", filled = true)
            GhostPill(label = "Snooze")
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Skip",
                    style = RespireTextStyles.metaMedium,
                    color = colors.inkMuted,
                )
            }
        }
    }
}

@Composable
private fun GhostPill(
    modifier: Modifier = Modifier,
    label: String,
    filled: Boolean = false,
) {
    val colors = MaterialTheme.respire

    Box(
        modifier = modifier
            .height(36.dp)
            .clip(PillShape)
            .background(if (filled) colors.breathSoft else colors.surface)
            .then(if (filled) Modifier else Modifier.border(Dimens.rule, colors.rule, PillShape))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = RespireTextStyles.metaMedium,
            color = if (filled) colors.breath else colors.inkMuted,
        )
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ReminderPreviewPreview() {
    RespireTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.respire.ground)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ReminderPreview()
            ReminderPreview(secondLine = true)
        }
    }
}
