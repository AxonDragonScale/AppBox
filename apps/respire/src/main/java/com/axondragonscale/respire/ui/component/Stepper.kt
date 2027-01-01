package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/**
 * Value stepper: 48dp outlined − and + targets flanking a centred DM Mono value column. Unavailable
 * targets stay in place faded to 38%.
 */
@Composable
fun Stepper(
    modifier: Modifier = Modifier,
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canDecrement: Boolean = true,
    canIncrement: Boolean = true,
    valueWidth: Dp? = 96.dp,
    valueStyle: TextStyle = RespireTextStyles.dataMedium,
    decrementContentDescription: String? = null,
    incrementContentDescription: String? = null,
) {
    val colors = MaterialTheme.respire

    Row(
        modifier = if (valueWidth == null) modifier.fillMaxWidth() else modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepperTarget(
            icon = RespireIcons.Minus,
            enabled = canDecrement,
            description = decrementContentDescription ?: "Decrease",
            onClick = onDecrement,
        )
        Box(
            modifier = if (valueWidth != null) Modifier.widthIn(min = valueWidth) else Modifier.weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = value,
                style = valueStyle,
                color = colors.ink,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 12.sp,
                    maxFontSize = valueStyle.fontSize,
                    stepSize = 0.5.sp,
                ),
            )
        }
        StepperTarget(
            icon = RespireIcons.Plus,
            enabled = canIncrement,
            description = incrementContentDescription ?: "Increase",
            onClick = onIncrement,
        )
    }
}

@Composable
private fun StepperTarget(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.respire

    Box(
        modifier = Modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.ground)
                .border(Dimens.rule, colors.ruleStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.ink,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Labelled stepper row: label left, stepper right, hairline under. */
@Composable
fun StepperRow(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canDecrement: Boolean = true,
    canIncrement: Boolean = true,
    valueWidth: Dp? = 96.dp,
    valueStyle: TextStyle = RespireTextStyles.dataMedium,
    showRule: Boolean = true,
) {
    val colors = MaterialTheme.respire
    val largeFont = LocalDensity.current.fontScale >= 1.3f

    Column(modifier = modifier.fillMaxWidth()) {
        if (largeFont) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = label,
                    style = RespireTextStyles.body,
                    color = colors.ink,
                    modifier = Modifier.fillMaxWidth(),
                )
                Stepper(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    value = value,
                    onDecrement = onDecrement,
                    onIncrement = onIncrement,
                    canDecrement = canDecrement,
                    canIncrement = canIncrement,
                    valueWidth = valueWidth,
                    valueStyle = valueStyle,
                    decrementContentDescription = "Decrease $label",
                    incrementContentDescription = "Increase $label",
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = RespireTextStyles.body,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                Stepper(
                    value = value,
                    onDecrement = onDecrement,
                    onIncrement = onIncrement,
                    canDecrement = canDecrement,
                    canIncrement = canIncrement,
                    valueWidth = valueWidth,
                    valueStyle = valueStyle,
                    decrementContentDescription = "Decrease $label",
                    incrementContentDescription = "Increase $label",
                )
            }
        }
        if (showRule) HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StepperRowPreview() {
    RespireTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            StepperRow(
                label = "Reminder interval",
                value = "20 min",
                onDecrement = {},
                onIncrement = {},
                canDecrement = false,
            )
            StepperRow(
                label = "Daily goal",
                value = "2,000 ml",
                onDecrement = {},
                onIncrement = {},
                canIncrement = false,
            )
        }
    }
}
