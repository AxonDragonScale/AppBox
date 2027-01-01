package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** One logged glass: time then amount in DM Mono, with 48dp Edit and quiet Delete actions. */
@Composable
fun WaterLogRow(
    modifier: Modifier = Modifier,
    time: String,
    amount: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val actionStyle = RespireTextStyles.meta.copy(fontWeight = FontWeight.SemiBold)
    val largeFont = LocalDensity.current.fontScale >= 1.3f

    if (largeFont) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .padding(vertical = 4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = time,
                    style = RespireTextStyles.data,
                    color = colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = amount,
                    style = RespireTextStyles.titleMono,
                    color = colors.ink,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 12.sp,
                        maxFontSize = RespireTextStyles.titleMono.fontSize,
                        stepSize = 0.5.sp,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WaterRowAction(label = "Edit", color = colors.ink, style = actionStyle, onClick = onEdit)
                WaterRowAction(label = "Delete", color = colors.inkMuted, style = actionStyle, onClick = onDelete)
            }
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = time,
                    style = RespireTextStyles.data,
                    color = colors.inkMuted,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = amount,
                    style = RespireTextStyles.titleMono,
                    color = colors.ink,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 12.sp,
                        maxFontSize = RespireTextStyles.titleMono.fontSize,
                        stepSize = 0.5.sp,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WaterRowAction(label = "Edit", color = colors.ink, style = actionStyle, onClick = onEdit)
                WaterRowAction(label = "Delete", color = colors.inkMuted, style = actionStyle, onClick = onDelete)
            }
        }
    }
}

@Composable
private fun WaterRowAction(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    style: androidx.compose.ui.text.TextStyle,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = style, color = color, maxLines = 1, softWrap = false)
    }
}

@Preview(showBackground = true, widthDp = 372)
@Preview(showBackground = true, widthDp = 372, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WaterLogRowPreview() {
    RespireTheme {
        WaterLogRow(
            time = "09:20",
            amount = "500 ml",
            onEdit = {},
            onDelete = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
