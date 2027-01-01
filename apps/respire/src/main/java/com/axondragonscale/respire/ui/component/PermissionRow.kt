package com.axondragonscale.respire.ui.component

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axondragonscale.respire.permission.ReminderPermission
import com.axondragonscale.respire.permission.ReminderPermissionState
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** One permission as a need: name, state tag, state-aware reason and optional hint. */
@Composable
fun PermissionRow(
    modifier: Modifier = Modifier,
    label: String,
    status: String,
    reason: String,
    granted: Boolean,
    hint: String? = null,
    hintStrong: Boolean = false,
) {
    val colors = MaterialTheme.respire
    val tagShape = PillShape

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = RespireTextStyles.body,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .height(24.dp)
                    .clip(tagShape)
                    .background(if (granted) colors.breathSoft else colors.ground)
                    .border(1.dp, if (granted) colors.breath else colors.rule, tagShape)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = status,
                    style = RespireTextStyles.label.copy(letterSpacing = 0.sp),
                    color = if (granted) colors.breath else colors.inkMuted,
                )
            }
        }
        Text(text = reason, style = RespireTextStyles.micro, color = colors.inkMuted)
        if (hint != null) {
            Text(
                text = hint,
                style = RespireTextStyles.meta.copy(fontWeight = if (hintStrong) FontWeight.Medium else FontWeight.Normal),
                color = if (hintStrong) colors.ink else colors.inkMuted,
            )
        }
    }
}

/** State-aware overload for a [ReminderPermission] and its real grant state. */
@Composable
fun PermissionRow(
    modifier: Modifier = Modifier,
    permission: ReminderPermission,
    granted: Boolean,
    blocked: Boolean = false,
) {
    PermissionRow(
        modifier = modifier,
        label = permission.label,
        status = permission.status(granted),
        reason = permission.reason(granted),
        granted = granted,
        hint = if (!granted && blocked) permission.blockedHint else null,
        hintStrong = blocked,
    )
}

/** Legacy positional shape kept so v1 screens compile until they migrate. */
@Composable
fun PermissionRow(
    modifier: Modifier = Modifier,
    label: String,
    status: String,
    reason: String,
    on: Boolean,
) {
    PermissionRow(
        modifier = modifier,
        label = label,
        status = status,
        reason = reason,
        granted = on,
    )
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PermissionRowPreview() {
    RespireTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PermissionRow(permission = ReminderPermission.Notifications, granted = false)
            PermissionRow(permission = ReminderPermission.Notifications, granted = false, blocked = true)
            PermissionRow(permission = ReminderPermission.Notifications, granted = true)
            PermissionRow(permission = ReminderPermission.ExactAlarms, granted = true)
        }
    }
}
