package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** One Fraunces line and one muted explanation, with an optional quiet action. */
@Composable
fun EmptyState(
    modifier: Modifier = Modifier,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = title, style = RespireTextStyles.title, color = colors.ink)
        Text(text = body, style = RespireTextStyles.body, color = colors.inkMuted)
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(text = actionLabel, style = RespireTextStyles.bodyStrong, color = colors.breath)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EmptyStatePreview() {
    RespireTheme {
        EmptyState(
            title = "Nothing recorded yet.",
            body = "Your days will appear here once you log water or finish a session.",
            actionLabel = "Go to Now",
            onAction = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
