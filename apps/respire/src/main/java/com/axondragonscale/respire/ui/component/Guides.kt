package com.axondragonscale.respire.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.Spacing
import com.axondragonscale.respire.ui.theme.respire

/** Hairline sill and plain phase line; Night swaps the day glyph for a moon. */
@Composable
fun SillLine(
    modifier: Modifier = Modifier,
    text: String,
    night: Boolean = false,
) {
    val colors = MaterialTheme.respire

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (night) RespireIcons.Moon else RespireIcons.Day,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(16.dp),
            )
            Text(text = text, style = RespireTextStyles.meta, color = colors.inkMuted)
        }
    }
}

/** Three onboarding step markers; the active one is a 20×8 Breath pill. */
@Composable
fun StepDots(
    modifier: Modifier = Modifier,
    count: Int = 3,
    active: Int = 0,
) {
    val colors = MaterialTheme.respire

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            if (index > 0) Spacer(Modifier.width(8.dp))
            if (index == active) {
                Box(
                    modifier = Modifier
                        .size(width = 20.dp, height = 8.dp)
                        .clip(PillShape)
                        .background(colors.breath),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colors.ruleStrong),
                )
            }
        }
    }
}

/** Shared top-left session header: caps eyebrow, Fraunces practice title, muted support line. */
@Composable
fun SessionHeader(
    modifier: Modifier = Modifier,
    eyebrow: String,
    title: String,
    support: String? = null,
) {
    val colors = MaterialTheme.respire

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = eyebrow, style = RespireTextStyles.label, color = colors.inkMuted)
        Text(text = title, style = RespireTextStyles.practiceTitle, color = colors.ink)
        if (support != null) {
            Text(text = support, style = RespireTextStyles.body, color = colors.inkMuted)
        }
    }
}

/** Quiet text action: 48dp touch target, no fill, body-medium label. */
@Composable
fun QuietTextAction(
    modifier: Modifier = Modifier,
    label: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.respire.inkMuted,
) {
    Box(
        modifier = modifier
            .heightIn(min = Dimens.touchTarget)
            .clip(PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = RespireTextStyles.bodyMedium, color = color)
    }
}

/** Shared quiet top-right session exit: cancels without recording; no confirm dialog. */
@Composable
fun SessionExit(
    modifier: Modifier = Modifier,
    label: String,
    onClick: () -> Unit,
) {
    QuietTextAction(modifier = modifier, label = label, onClick = onClick)
}

/** Full-screen sub-page header: 48dp back control at left, Fraunces masthead and quiet support. */
@Composable
fun SubPageHeader(
    modifier: Modifier = Modifier,
    title: String,
    backContentDescription: String,
    onBack: () -> Unit,
    support: String? = null,
) {
    val colors = MaterialTheme.respire

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .padding(start = 8.dp, top = 12.dp, end = 20.dp),
        verticalAlignment = Alignment.Top,
    ) {
        BackButton(
            contentDescription = backContentDescription,
            onClick = onBack,
        )
        Spacer(Modifier.width(4.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 3.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = title, style = RespireTextStyles.masthead, color = colors.ink)
            if (support != null) {
                Text(text = support, style = RespireTextStyles.body, color = colors.inkMuted)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412)
@Preview(showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GuidesPreview() {
    RespireTheme {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SillLine(text = "Day · next 14:20")
            SillLine(text = "Night · until 08:00", night = true)
            StepDots(active = 1)
            SessionHeader(eyebrow = "BREATHING", title = "4-7-8", support = "Inhale 4 · hold 7 · exhale 8")
            SubPageHeader(title = "Schedule", backContentDescription = "Back to Settings", onBack = {})
        }
    }
}
