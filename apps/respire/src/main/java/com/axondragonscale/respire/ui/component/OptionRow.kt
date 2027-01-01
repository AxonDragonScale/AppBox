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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** Sheet control row: label and optional hint left, trailing control right, hairline under. */
@Composable
fun OptionRow(
    modifier: Modifier = Modifier,
    label: String,
    hint: String? = null,
    showRule: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    val colors = MaterialTheme.respire

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(text = label, style = RespireTextStyles.body, color = colors.ink)
                if (hint != null) {
                    Text(text = hint, style = RespireTextStyles.micro, color = colors.inkMuted)
                }
            }
            trailing()
        }
        if (showRule) HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
    }
}

/** Switch row; [locked] keeps the on switch at 38% and cannot be turned off. */
@Composable
fun OptionRowSwitch(
    modifier: Modifier = Modifier,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    hint: String? = null,
    showRule: Boolean = true,
    locked: Boolean = false,
) {
    OptionRow(
        modifier = modifier,
        label = label,
        hint = hint,
        showRule = showRule,
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = !locked,
            )
        },
    )
}

/** Value row: label left, DM Mono value and chevron right. */
@Composable
fun OptionRowValue(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    onClick: () -> Unit,
    hint: String? = null,
    showRule: Boolean = true,
) {
    val colors = MaterialTheme.respire
    val largeFont = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f
    if (largeFont) {
        Column(modifier = modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onClick)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(text = label, style = RespireTextStyles.body, color = colors.ink)
                if (hint != null) {
                    Text(text = hint, style = RespireTextStyles.micro, color = colors.inkMuted)
                }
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
                    Icon(
                        imageVector = RespireIcons.ChevronRight,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            if (showRule) HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
        }
    } else {
        OptionRow(
            modifier = modifier,
            label = label,
            hint = hint,
            showRule = showRule,
            onClick = onClick,
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = value,
                        style = RespireTextStyles.data,
                        color = colors.inkMuted,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Icon(
                        imageVector = RespireIcons.ChevronRight,
                        contentDescription = null,
                        tint = colors.inkMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
        )
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OptionRowPreview() {
    RespireTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            OptionRowSwitch(
                label = "Second line",
                hint = "Then sit back to arm's length from the screen.",
                checked = true,
                onCheckedChange = {},
            )
            OptionRowValue(label = "Technique", value = "Box", onClick = {}, showRule = false)
        }
    }
}
