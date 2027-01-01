package com.axondragonscale.respire.ui.component.sheet

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.permission.ReminderPermission
import com.axondragonscale.respire.permission.ReminderPermissionState
import com.axondragonscale.respire.ui.component.PermissionRow
import com.axondragonscale.respire.ui.component.ShelfCard
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/**
 * The two-card permissions block: Notifications card and Alarms and reminders card, each with its
 * state-aware row, plus the special-access note inside the alarms card when not granted and one
 * shared footer below both. Shared by onboarding and the permissions sheet.
 */
@Composable
fun PermissionsCard(
    modifier: Modifier = Modifier,
    state: ReminderPermissionState,
    footer: String = state.footerNote,
) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ShelfCard {
            PermissionRow(
                permission = ReminderPermission.Notifications,
                granted = state.notificationsGranted,
                blocked = state.notificationsBlocked,
            )
        }
        ShelfCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PermissionRow(
                    permission = ReminderPermission.ExactAlarms,
                    granted = state.alarmsGranted,
                )
                if (!state.alarmsGranted) {
                    ReminderPermission.ExactAlarms.specialAccessNote?.let { note ->
                        Text(text = note, style = RespireTextStyles.micro, color = colors.inkMuted)
                    }
                }
            }
        }
        Text(text = footer, style = RespireTextStyles.micro, color = colors.inkMuted)
    }
}

@Preview(showBackground = true, widthDp = 412)
@Preview(showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PermissionsCardOffPreview() {
    RespireTheme {
        PermissionsCard(
            state = ReminderPermissionState(),
            modifier = Modifier
                .background(MaterialTheme.respire.ground)
                .padding(20.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 412)
@Preview(showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PermissionsCardBlockedPreview() {
    RespireTheme {
        PermissionsCard(
            state = ReminderPermissionState(notificationsBlocked = true),
            modifier = Modifier
                .background(MaterialTheme.respire.ground)
                .padding(20.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 412)
@Preview(showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PermissionsCardNotificationsOnPreview() {
    RespireTheme {
        PermissionsCard(
            state = ReminderPermissionState(notificationsGranted = true),
            modifier = Modifier
                .background(MaterialTheme.respire.ground)
                .padding(20.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 412)
@Preview(showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PermissionsCardReadyPreview() {
    RespireTheme {
        PermissionsCard(
            state = ReminderPermissionState(notificationsGranted = true, alarmsGranted = true),
            modifier = Modifier
                .background(MaterialTheme.respire.ground)
                .padding(20.dp),
        )
    }
}
