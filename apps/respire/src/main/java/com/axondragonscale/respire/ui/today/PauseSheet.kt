package com.axondragonscale.respire.ui.today

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

enum class PauseChoice { Hour, Tonight, UntilResumed }

@Composable
fun PauseSheet(
    modifier: Modifier = Modifier,
    hourEnd: String,
    tonightEnd: String,
    onPause: (PauseChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        PauseSheetContent(
            modifier = modifier,
            hourEnd = hourEnd,
            tonightEnd = tonightEnd,
            onPause = onPause,
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun PauseSheetContent(
    modifier: Modifier = Modifier,
    hourEnd: String = "16:00",
    tonightEnd: String = "08:00",
    onPause: (PauseChoice) -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    var selected by remember { mutableStateOf(PauseChoice.Hour) }
    val primaryLabel = when (selected) {
        PauseChoice.Hour -> "Pause until $hourEnd"
        PauseChoice.Tonight -> "Pause for tonight"
        PauseChoice.UntilResumed -> "Pause until I resume"
    }

    Sheet(
        modifier = modifier,
        title = "Pause reminders",
        support = null,
        bodySpacing = 0.dp,
        actions = {
            PrimaryButton(label = primaryLabel, onClick = { onPause(selected) })
            QuietButton(label = "Cancel", onClick = onDismiss)
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            PauseRow(
                label = "1 hour",
                meta = "until $hourEnd",
                selected = selected == PauseChoice.Hour,
                onSelect = { selected = PauseChoice.Hour },
            )
            HorizontalDivider(color = MaterialTheme.respire.rule, thickness = Dimens.rule)
            PauseRow(
                label = "Tonight",
                meta = "until $tonightEnd",
                selected = selected == PauseChoice.Tonight,
                onSelect = { selected = PauseChoice.Tonight },
            )
            HorizontalDivider(color = MaterialTheme.respire.rule, thickness = Dimens.rule)
            PauseRow(
                label = "Until I resume",
                meta = null,
                selected = selected == PauseChoice.UntilResumed,
                onSelect = { selected = PauseChoice.UntilResumed },
            )
        }
    }
}

@Composable
private fun PauseRow(
    label: String,
    meta: String?,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = MaterialTheme.respire
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.5.dp,
                        color = if (selected) colors.breath else colors.ruleStrong,
                        shape = CircleShape,
                    ),
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors.breath),
                )
            }
        }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = if (selected) {
                    RespireTextStyles.body.copy(fontWeight = FontWeight.SemiBold)
                } else {
                    RespireTextStyles.body
                },
                color = colors.ink,
            )
            if (meta != null) {
                Text(text = meta, style = RespireTextStyles.data, color = colors.inkMuted)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 560)
@Preview(showBackground = true, widthDp = 412, heightDp = 560, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PauseSheetPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            PauseSheetContent()
        }
    }
}
