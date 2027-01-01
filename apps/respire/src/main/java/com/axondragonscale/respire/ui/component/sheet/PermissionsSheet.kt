package com.axondragonscale.respire.ui.component.sheet

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.permission.ReminderPermission
import com.axondragonscale.respire.permission.ReminderPermissionState
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/**
 * Permissions sheet over Now or Settings: the same two separate cards as onboarding, one primary
 * action for whichever grant is missing ([onAllow] receives that permission; blocked notifications
 * route through the open-settings ask), and quiet Done.
 */
@Composable
fun PermissionsSheet(
    modifier: Modifier = Modifier,
    state: ReminderPermissionState,
    onDismiss: () -> Unit,
    onAllow: (ReminderPermission) -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        PermissionsSheetContent(
            modifier = modifier,
            state = state,
            onDismiss = onDismiss,
            onAllow = onAllow,
        )
    }
}

@Composable
private fun PermissionsSheetContent(
    modifier: Modifier = Modifier,
    state: ReminderPermissionState,
    onDismiss: () -> Unit,
    onAllow: (ReminderPermission) -> Unit,
) {
    val missing = state.missing
    val primaryLabel = state.primaryAskLabel

    Sheet(
        modifier = modifier,
        title = "Permissions",
        support = null,
        actions = {
            if (missing != null && primaryLabel != null) {
                PrimaryButton(label = primaryLabel, onClick = { onAllow(missing) })
            }
            QuietButton(label = "Done", onClick = onDismiss)
        },
    ) {
        PermissionsCard(state = state)
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 820)
@Preview(showBackground = true, widthDp = 412, heightDp = 820, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PermissionsSheetOffPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            PermissionsSheetContent(
                state = ReminderPermissionState(),
                onDismiss = {},
                onAllow = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 820)
@Preview(showBackground = true, widthDp = 412, heightDp = 820, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PermissionsSheetReadyPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            PermissionsSheetContent(
                state = ReminderPermissionState(notificationsGranted = true, alarmsGranted = true),
                onDismiss = {},
                onAllow = {},
            )
        }
    }
}
