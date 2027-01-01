package com.axondragonscale.wallmatic.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axondragonscale.wallmatic.ui.theme.WallmaticTextStyles
import com.axondragonscale.wallmatic.ui.theme.WallmaticTheme
import com.axondragonscale.wallmatic.ui.theme.wallmatic

/**
 * Created by Ronak Harkhani on 11/13/26
 */

/** Square paper confirmation dialog for destructive actions, matching the album dialog. */
@Composable
fun WallmaticConfirmDialog(
    modifier: Modifier = Modifier,
    title: String,
    message: String,
    confirmText: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    WallmaticOverlay(onDismiss = onDismiss) {
        ConfirmDialogContent(
            modifier = modifier.align(Alignment.Center),
            title = title,
            message = message,
            confirmText = confirmText,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun ConfirmDialogContent(
    modifier: Modifier = Modifier,
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = modifier
            .widthIn(max = 280.dp)
            .fillMaxWidth()
            .background(MaterialTheme.wallmatic.paper)
            .border(1.dp, MaterialTheme.wallmatic.ink)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            text = title,
            style = WallmaticTextStyles.dialogTitle,
            color = MaterialTheme.wallmatic.ink,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = message,
            style = WallmaticTextStyles.body.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = MaterialTheme.wallmatic.inkMuted,
        )

        Spacer(modifier = Modifier.height(24.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextAction(
                text = "Cancel",
                onClick = onDismiss,
                color = MaterialTheme.wallmatic.inkMuted,
                emphasized = false,
                compact = true,
            )
            TextAction(
                text = confirmText,
                onClick = onConfirm,
                color = MaterialTheme.wallmatic.error,
                compact = true,
            )
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Preview(name = "Dark Mode", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WallmaticConfirmDialogPreview() {
    WallmaticTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.wallmatic.paper),
            contentAlignment = Alignment.Center,
        ) {
            ConfirmDialogContent(
                title = "Delete album",
                message = "\"Nature\" and its folders and wallpapers will be removed from Wallmatic. Your files stay on your device.",
                confirmText = "Delete",
                onConfirm = {},
                onDismiss = {},
            )
        }
    }
}
