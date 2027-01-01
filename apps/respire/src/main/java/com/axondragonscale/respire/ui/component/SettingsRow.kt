package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/**
 * One settings row: label left and one trailing state (value, chevron, switch or custom), with a
 * hairline under. 56dp minimum; the whole row is the target when [onClick] is set.
 */
@Composable
fun SettingsRow(
    modifier: Modifier = Modifier,
    label: String,
    value: String? = null,
    showChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    showRule: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.respire
    val largeFont = LocalDensity.current.fontScale >= 1.4f
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Column(modifier = modifier.fillMaxWidth()) {
        if (largeFont && value != null && trailing == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 55.dp)
                    .then(clickModifier)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = label,
                    style = RespireTextStyles.body,
                    color = colors.ink,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = value,
                        style = RespireTextStyles.data,
                        color = colors.inkMuted,
                        modifier = Modifier.weight(1f),
                    )
                    if (showChevron) {
                        Icon(
                            imageVector = RespireIcons.ChevronRight,
                            contentDescription = null,
                            tint = colors.inkMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 55.dp)
                    .then(clickModifier),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = RespireTextStyles.body,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                if (trailing != null) {
                    trailing()
                } else if (value != null) {
                    Text(
                        text = value,
                        style = RespireTextStyles.data,
                        color = colors.inkMuted,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                if (showChevron) {
                    Icon(
                        imageVector = RespireIcons.ChevronRight,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        if (showRule) HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
    }
}

/** Value row: label left, DM Mono value right. */
@Composable
fun SettingsValueRow(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = false,
    showRule: Boolean = true,
) = SettingsRow(
    modifier = modifier,
    label = label,
    value = value,
    showChevron = showChevron,
    onClick = onClick,
    showRule = showRule,
)

/** Switch row: label left, Switch right. */
@Composable
fun SettingsSwitchRow(
    modifier: Modifier = Modifier,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showRule: Boolean = true,
) = SettingsRow(
    modifier = modifier,
    label = label,
    showRule = showRule,
    trailing = { Switch(checked = checked, onCheckedChange = onCheckedChange) },
)

/** Summary entry row for Schedule: day-group lines in DM Mono, a note, chevron right. */
@Composable
fun SettingsSummaryRow(
    modifier: Modifier = Modifier,
    label: String,
    lines: List<String>,
    note: String? = null,
    onClick: () -> Unit,
    showRule: Boolean = true,
) {
    val colors = MaterialTheme.respire

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(onClick = onClick)
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(text = label, style = RespireTextStyles.body, color = colors.ink)
                lines.forEach { line ->
                    Text(text = line, style = RespireTextStyles.data, color = colors.inkMuted)
                }
                if (note != null) {
                    Text(text = note, style = RespireTextStyles.micro, color = colors.inkMuted)
                }
            }
            Icon(
                imageVector = RespireIcons.ChevronRight,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(20.dp),
            )
        }
        if (showRule) HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsRowPreview() {
    RespireTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            SettingsSummaryRow(
                label = "Schedule",
                lines = listOf("Every day 08:00–00:00 next day"),
                onClick = {},
            )
            SettingsSwitchRow(label = "Sound", checked = true, onCheckedChange = {})
            SettingsValueRow(label = "Version", value = "1.0.0", showRule = false)
        }
    }
}
