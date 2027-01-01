package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** Filled primary action pill: 48dp high, Breath fill, Ground label. */
@Composable
fun PrimaryButton(
    modifier: Modifier = Modifier,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.respire

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.touchTarget)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(PillShape)
            .background(colors.breath)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = RespireTextStyles.bodyStrong, color = colors.ground, textAlign = TextAlign.Center)
    }
}

/** Quiet outlined pill: Surface fill, RuleStrong outline, Ink label. */
@Composable
fun QuietButton(
    modifier: Modifier = Modifier,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.respire

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.touchTarget)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(PillShape)
            .background(colors.surface)
            .border(Dimens.rule, colors.ruleStrong, PillShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = RespireTextStyles.bodyStrong, color = colors.ink, textAlign = TextAlign.Center)
    }
}

/** 48dp back target holding a 20px Ink chevron pointing left. */
@Composable
fun BackButton(
    modifier: Modifier = Modifier,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.respire

    Box(
        modifier = modifier
            .size(Dimens.touchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = RespireIcons.ChevronLeft,
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Quiet 44dp adjust target around a 36px Ground circle with the neutral sliders glyph. */
@Composable
fun AdjustButton(
    modifier: Modifier = Modifier,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.respire

    Box(
        modifier = modifier
            .size(Dimens.adjustTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.ground)
                .border(Dimens.rule, colors.ruleStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = RespireIcons.Adjust,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Pebble chip: 48dp-minimum pill with Ground fill and RuleStrong outline. */
@Composable
fun PebbleButton(
    modifier: Modifier = Modifier,
    label: String,
    onClick: () -> Unit,
    muted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    singleLine: Boolean = false,
) {
    val colors = MaterialTheme.respire
    val labelStyle = RespireTextStyles.data.copy(fontWeight = FontWeight.Medium)
    var wrapped by remember(label, singleLine) { mutableStateOf(false) }
    val oneLine = singleLine && !wrapped

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(PillShape)
            .background(colors.ground)
            .border(Dimens.rule, colors.ruleStrong, PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = labelStyle,
            color = if (muted) colors.inkMuted else colors.ink,
            textAlign = TextAlign.Center,
            maxLines = if (oneLine) 1 else Int.MAX_VALUE,
            softWrap = !oneLine,
            autoSize = if (oneLine) {
                TextAutoSize.StepBased(
                    minFontSize = 12.sp,
                    maxFontSize = labelStyle.fontSize,
                    stepSize = 0.5.sp,
                )
            } else {
                null
            },
            onTextLayout = { result ->
                if (oneLine && result.hasVisualOverflow) wrapped = true
            },
        )
    }
}

/** Four water quick-adds in one wrapping row; Custom is the muted pebble. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddRow(
    modifier: Modifier = Modifier,
    amounts: List<Int>,
    onAdd: (Int) -> Unit,
    onCustom: () -> Unit,
) {
    val labels = amounts.map { "$it ml" } + "Custom"
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        amounts.forEach { amount ->
            PebbleButton(label = "$amount ml", onClick = { onAdd(amount) })
        }
        PebbleButton(label = "Custom", muted = true, onClick = onCustom)
    }
}

@Preview(showBackground = true, widthDp = 380)
@Preview(showBackground = true, widthDp = 380, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ButtonsPreview() {
    RespireTheme {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PrimaryButton(label = "Continue", onClick = {})
            QuietButton(label = "Done", onClick = {})
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BackButton(contentDescription = "Back", onClick = {})
                AdjustButton(contentDescription = "Adjust hydration", onClick = {})
                PebbleButton(label = "250 ml", onClick = {})
            }
            QuickAddRow(amounts = listOf(250, 500, 750), onAdd = {}, onCustom = {})
        }
    }
}
