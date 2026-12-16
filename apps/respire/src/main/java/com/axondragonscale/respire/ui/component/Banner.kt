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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

private val ACTION_HEIGHT = 40.dp

/** One reason reminders cannot appear, with the one action that fixes it. */
@Composable
fun Banner(
    modifier: Modifier = Modifier,
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val shape = MaterialTheme.shapes.small

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(Dimens.rule, colors.rule, shape)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = RespireTextStyles.bodyStrong, color = colors.ink)
            Text(text = body, style = RespireTextStyles.micro, color = colors.inkMuted)
        }
        Box(
            modifier = Modifier
                .height(ACTION_HEIGHT)
                .clip(PillShape)
                .clickable(onClick = onAction)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = action, style = RespireTextStyles.bodyStrong, color = colors.breath)
        }
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BannerPreview() {
    RespireTheme {
        Banner(
            title = "Reminders can't appear yet",
            body = "Notifications are off.",
            action = "Turn on",
            onAction = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
