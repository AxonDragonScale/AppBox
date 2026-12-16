package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.permission.ReminderPermission
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** The state word, a hair heavier than the reason under it. */
private val StatusStyle = RespireTextStyles.micro.copy(fontWeight = FontWeight.Medium)

/** One permission as a need, shared by onboarding and the permissions sheet. */
@Composable
fun PermissionRow(
    modifier: Modifier = Modifier,
    label: String,
    status: String,
    reason: String,
    on: Boolean,
) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = RespireTextStyles.body,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = status,
                style = StatusStyle,
                color = if (on) colors.breath else colors.inkMuted,
            )
        }
        Text(text = reason, style = RespireTextStyles.micro, color = colors.inkMuted)
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PermissionRowOffPreview() {
    RespireTheme {
        val permission = ReminderPermission.Notifications
        PermissionRow(
            label = permission.label,
            status = permission.offStatus,
            reason = permission.reason,
            on = false,
            modifier = Modifier
                .background(MaterialTheme.respire.surface)
                .padding(16.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PermissionRowOnPreview() {
    RespireTheme {
        val permission = ReminderPermission.ExactAlarms
        PermissionRow(
            label = permission.label,
            status = permission.onStatus,
            reason = permission.reason,
            on = true,
            modifier = Modifier
                .background(MaterialTheme.respire.surface)
                .padding(16.dp),
        )
    }
}
