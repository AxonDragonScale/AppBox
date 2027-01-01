package com.axondragonscale.respire.ui.component.sheet

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** Generic quiet confirm sheet: one title, optional body, primary action and quiet way out. */
@Composable
fun ConfirmSheet(
    modifier: Modifier = Modifier,
    title: String,
    body: String? = null,
    primaryLabel: String,
    onPrimary: () -> Unit,
    quietLabel: String,
    onQuiet: () -> Unit,
    onDismiss: () -> Unit = onQuiet,
) {
    val colors = MaterialTheme.respire

    SheetOverlay(onDismiss = onDismiss) {
        Sheet(
            modifier = modifier,
            title = title,
            support = null,
            showBody = body != null,
            actions = {
                PrimaryButton(label = primaryLabel, onClick = onPrimary)
                QuietButton(label = quietLabel, onClick = onQuiet)
            },
        ) {
            if (body != null) {
                Text(text = body, style = RespireTextStyles.body, color = colors.inkMuted)
            }
        }
    }
}

/** Discard changes? sheet for the Schedule editor: Keep editing primary, Discard changes quiet. */
@Composable
fun DiscardChangesSheet(
    modifier: Modifier = Modifier,
    onKeepEditing: () -> Unit,
    onDiscard: () -> Unit,
) = ConfirmSheet(
    modifier = modifier,
    title = "Discard changes?",
    body = "Your edits to this week aren't saved.",
    primaryLabel = "Keep editing",
    onPrimary = onKeepEditing,
    quietLabel = "Discard changes",
    onQuiet = onDiscard,
    onDismiss = onKeepEditing,
)

@Preview(showBackground = true, widthDp = 412, heightDp = 600)
@Preview(showBackground = true, widthDp = 412, heightDp = 600, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ConfirmSheetPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Sheet(
                title = "Discard changes?",
                support = null,
                actions = {
                    PrimaryButton(label = "Keep editing", onClick = {})
                    QuietButton(label = "Discard changes", onClick = {})
                },
            ) {
                Text(
                    text = "Your edits to this week aren't saved.",
                    style = RespireTextStyles.body,
                    color = MaterialTheme.respire.inkMuted,
                )
            }
        }
    }
}
