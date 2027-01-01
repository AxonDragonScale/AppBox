package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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

/**
 * One reason reminders cannot be delivered plus the one action that fixes it. A calm 64dp card;
 * pass no [reason] for the compact single-line state. Never red.
 */
@Composable
fun Banner(
    modifier: Modifier = Modifier,
    title: String,
    reason: String? = null,
    action: String,
    onAction: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(Dimens.radiusInner)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clip(shape)
            .background(colors.surface)
            .border(Dimens.rule, colors.rule, shape)
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = title, style = RespireTextStyles.bodyStrong, color = colors.ink)
            if (reason != null) {
                Text(text = reason, style = RespireTextStyles.meta, color = colors.inkMuted)
            }
        }
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(PillShape)
                .clickable(role = Role.Button, onClick = onAction)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = action,
                style = RespireTextStyles.bodyStrong,
                color = colors.breath,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BannerPreview() {
    RespireTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Banner(
                title = "Reminders can't appear yet",
                reason = "Notifications are off.",
                action = "Turn on",
                onAction = {},
            )
            Banner(
                title = "Paused until 16:00",
                reason = "Every practice still works by hand.",
                action = "Resume",
                onAction = {},
            )
            Banner(
                title = "Paused until you resume",
                action = "Resume",
                onAction = {},
            )
        }
    }
}
