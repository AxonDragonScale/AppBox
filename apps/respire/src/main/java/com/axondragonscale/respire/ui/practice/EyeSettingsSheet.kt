package com.axondragonscale.respire.ui.practice

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.ui.component.OptionRowSwitch
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.component.StepperRow
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

private const val EYE_MIN = 15
private const val EYE_MAX = 40
private const val EYE_STEP = 5

@Composable
fun EyeSettingsSheet(
    modifier: Modifier = Modifier,
    settings: RespireSettings,
    onSettingsChange: ((RespireSettings) -> RespireSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        EyeSettingsSheetContent(
            modifier = modifier,
            settings = settings,
            onSettingsChange = onSettingsChange,
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun EyeSettingsSheetContent(
    modifier: Modifier = Modifier,
    settings: RespireSettings,
    onSettingsChange: ((RespireSettings) -> RespireSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val interval = settings.eyeBreakIntervalMinutes

    Sheet(
        modifier = modifier,
        title = "Eye breaks",
        support = "While Day is on.",
        bodySpacing = 0.dp,
        actions = { QuietButton(label = "Done", onClick = onDismiss) },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            StepperRow(
                label = "Reminder interval",
                value = "$interval min",
                onDecrement = {
                    onSettingsChange { it.copy(eyeBreakIntervalMinutes = (interval - EYE_STEP).coerceAtLeast(EYE_MIN)) }
                },
                onIncrement = {
                    onSettingsChange { it.copy(eyeBreakIntervalMinutes = (interval + EYE_STEP).coerceAtMost(EYE_MAX)) }
                },
                canDecrement = interval > EYE_MIN,
                canIncrement = interval < EYE_MAX,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OptionRowSwitch(
                    label = "Second line",
                    hint = "Then sit back to arm's length from the screen.",
                    checked = settings.eyeBreakSecondLine,
                    onCheckedChange = { on ->
                        onSettingsChange { it.copy(eyeBreakSecondLine = on) }
                    },
                    showRule = false,
                )
                Text(
                    text = "REMINDER PREVIEW",
                    style = RespireTextStyles.label,
                    color = colors.inkMuted,
                )
                ReminderPreview(secondLine = settings.eyeBreakSecondLine)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 760)
@Preview(showBackground = true, widthDp = 412, heightDp = 760, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun EyeSettingsSheetPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            EyeSettingsSheetContent(
                settings = RespireSettings(),
                onSettingsChange = {},
                onDismiss = {},
            )
        }
    }
}
