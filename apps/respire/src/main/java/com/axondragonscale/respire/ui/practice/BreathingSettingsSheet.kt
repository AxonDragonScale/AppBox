package com.axondragonscale.respire.ui.practice

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.model.BreathingDurations
import com.axondragonscale.respire.model.BreathingTechnique
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.ui.component.ChoiceChip
import com.axondragonscale.respire.ui.component.OptionRowSwitch
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.RespireIcons
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.theme.PillShape
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import com.axondragonscale.commons.formatHourMinute

@Composable
fun BreathingSettingsSheet(
    modifier: Modifier = Modifier,
    settings: RespireSettings,
    onSettingsChange: ((RespireSettings) -> RespireSettings) -> Unit,
    onSelectTechnique: (BreathingTechnique) -> Unit,
    onOpenTimePicker: () -> Unit,
    onOpenTechniquePicker: () -> Unit,
    onDismiss: () -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        BreathingSettingsSheetContent(
            modifier = modifier,
            settings = settings,
            onSettingsChange = onSettingsChange,
            onSelectTechnique = onSelectTechnique,
            onOpenTimePicker = onOpenTimePicker,
            onOpenTechniquePicker = onOpenTechniquePicker,
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun BreathingSettingsSheetContent(
    modifier: Modifier = Modifier,
    settings: RespireSettings,
    onSettingsChange: ((RespireSettings) -> RespireSettings) -> Unit = {},
    onSelectTechnique: (BreathingTechnique) -> Unit = {},
    onOpenTimePicker: () -> Unit = {},
    onOpenTechniquePicker: () -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    val colors = MaterialTheme.respire
    val technique = settings.breathingTechnique
    val customPhases = settings.customTechniquePhases
    val largeFont = LocalDensity.current.fontScale >= 1.3f

    Sheet(
        modifier = modifier,
        title = "Breathing",
        support = null,
        maxBodyHeight = 516.dp,
        bodySpacing = 0.dp,
        actions = { QuietButton(label = "Done", onClick = onDismiss) },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = "DEFAULT TECHNIQUE", style = RespireTextStyles.label, color = colors.inkMuted)
                TechniqueGrid(
                    selected = technique,
                    customPhases = customPhases,
                    onSelect = onSelectTechnique,
                    rowGap = 4.dp,
                )
                TechniquePatternBlock(technique = technique, customPhases = customPhases)
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(text = "DEFAULT DURATION", style = RespireTextStyles.label, color = colors.inkMuted)
                if (largeFont) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BreathingDurations.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowItems.forEach { minutes ->
                                    ChoiceChip(
                                        label = "$minutes min",
                                        selected = settings.breathingMinutes == minutes,
                                        onClick = { onSettingsChange { it.copy(breathingMinutes = minutes) } },
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BreathingDurations.forEach { minutes ->
                            ChoiceChip(
                                label = "$minutes min",
                                selected = settings.breathingMinutes == minutes,
                                onClick = { onSettingsChange { it.copy(breathingMinutes = minutes) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                OptionRowSwitch(
                    label = "Haptic pacing",
                    checked = settings.breathingHaptics,
                    onCheckedChange = { on -> onSettingsChange { it.copy(breathingHaptics = on) } },
                )
                OptionRowSwitch(
                    label = "Soft tone",
                    checked = settings.breathingTone,
                    onCheckedChange = { on -> onSettingsChange { it.copy(breathingTone = on) } },
                )
                OptionRowSwitch(
                    label = "Scheduled session",
                    checked = settings.breathingSlotEnabled,
                    onCheckedChange = { on -> onSettingsChange { it.copy(breathingSlotEnabled = on) } },
                    showRule = false,
                )
                if (settings.breathingSlotEnabled) {
                    if (largeFont) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CompactField(
                                modifier = Modifier.fillMaxWidth(),
                                caption = "TIME",
                                value = settings.breathingSlotTime.formatHourMinute(),
                                monospace = true,
                                onClick = onOpenTimePicker,
                            )
                            CompactField(
                                modifier = Modifier.fillMaxWidth(),
                                caption = "TECHNIQUE",
                                value = settings.breathingSlotTechnique.label,
                                monospace = false,
                                onClick = onOpenTechniquePicker,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CompactField(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                caption = "TIME",
                                value = settings.breathingSlotTime.formatHourMinute(),
                                monospace = true,
                                onClick = onOpenTimePicker,
                            )
                            CompactField(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                caption = "TECHNIQUE",
                                value = settings.breathingSlotTechnique.label,
                                monospace = false,
                                onClick = onOpenTechniquePicker,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactField(
    modifier: Modifier = Modifier,
    caption: String,
    value: String,
    monospace: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.respire
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(PillShape)
            .background(colors.ground)
            .border(1.dp, colors.ruleStrong, PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = caption, style = RespireTextStyles.label, color = colors.inkMuted)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = value,
                style = if (monospace) RespireTextStyles.dataMedium else RespireTextStyles.bodyMedium,
                color = colors.ink,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = RespireIcons.ChevronRight,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 820)
@Preview(showBackground = true, widthDp = 412, heightDp = 820, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BreathingSettingsSheetPreview() {
    RespireTheme {
        PracticeSheetScrim {
            BreathingSettingsSheetContent(settings = RespireSettings())
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 860)
@Composable
private fun BreathingSettingsSheetScheduledPreview() {
    RespireTheme {
        PracticeSheetScrim {
            BreathingSettingsSheetContent(
                settings = RespireSettings(
                    breathingSlotEnabled = true,
                    breathingTechnique = BreathingTechnique.Custom,
                ),
            )
        }
    }
}

@Composable
internal fun PracticeSheetScrim(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.respire.scrim)
            .padding(20.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        content()
    }
}
