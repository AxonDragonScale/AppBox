package com.axondragonscale.respire.ui.practice

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.commons.now
import com.axondragonscale.respire.model.BreathingTechnique
import com.axondragonscale.respire.model.DayPlan
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.component.TimeRow
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalDateTime

@Composable
fun WindSettingsSheet(
    modifier: Modifier = Modifier,
    settings: RespireSettings,
    onSettingsChange: ((RespireSettings) -> RespireSettings) -> Unit,
    onSelectTechnique: (BreathingTechnique) -> Unit,
    onOpenTimePicker: () -> Unit,
    onDismiss: () -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        WindSettingsSheetContent(
            modifier = modifier,
            settings = settings,
            onSettingsChange = onSettingsChange,
            onSelectTechnique = onSelectTechnique,
            onOpenTimePicker = onOpenTimePicker,
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun WindSettingsSheetContent(
    modifier: Modifier = Modifier,
    settings: RespireSettings,
    onSettingsChange: ((RespireSettings) -> RespireSettings) -> Unit = {},
    onSelectTechnique: (BreathingTechnique) -> Unit = {},
    onOpenTimePicker: () -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    val colors = MaterialTheme.respire
    val technique = settings.windDownTechnique
    val customPhases = settings.customTechniquePhases
    val effectiveTime = DayPlan(settings).windDownAt(LocalDateTime.now()).time.formatHourMinute()

    Sheet(
        modifier = modifier,
        title = "Wind-down",
        support = null,
        bodySpacing = 0.dp,
        actions = { QuietButton(label = "Done", onClick = onDismiss) },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TimeRow(
                    label = "Time",
                    time = effectiveTime,
                    onClick = onOpenTimePicker,
                )
                Text(
                    text = if (settings.windDownOverride == null) {
                        "30 min before each day's end."
                    } else {
                        "On shorter days, 30 min before day end."
                    },
                    style = RespireTextStyles.micro,
                    color = colors.inkMuted,
                )
                if (settings.windDownOverride != null) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) {
                                onSettingsChange { it.copy(windDownOverride = null) }
                            }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = "Use day-end default",
                            style = RespireTextStyles.meta.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = "BREATHING TECHNIQUE", style = RespireTextStyles.label, color = colors.inkMuted)
                TechniqueGrid(
                    selected = technique,
                    customPhases = customPhases,
                    onSelect = onSelectTechnique,
                    rowGap = 6.dp,
                )
                TechniquePatternBlock(technique = technique, customPhases = customPhases)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 840)
@Preview(showBackground = true, widthDp = 412, heightDp = 840, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WindSettingsSheetPreview() {
    RespireTheme {
        PracticeSheetScrim {
            WindSettingsSheetContent(settings = RespireSettings())
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 840)
@Composable
private fun WindSettingsSheetCustomPreview() {
    RespireTheme {
        PracticeSheetScrim {
            WindSettingsSheetContent(
                settings = RespireSettings(windDownTechnique = BreathingTechnique.Custom),
            )
        }
    }
}
