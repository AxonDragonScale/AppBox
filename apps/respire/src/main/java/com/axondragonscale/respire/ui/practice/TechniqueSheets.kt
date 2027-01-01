package com.axondragonscale.respire.ui.practice

import android.content.res.Configuration
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.model.BreathPhaseSpec
import com.axondragonscale.respire.model.BreathingTechnique
import com.axondragonscale.respire.model.CustomTechnique
import com.axondragonscale.respire.model.formatBreathPattern
import com.axondragonscale.respire.model.formatBreathSeconds
import com.axondragonscale.respire.ui.component.ChoiceChip
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.RespireIcons
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.component.StepperRow
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** Which breathing setting a technique picker edits. */
enum class TechniqueTarget { Breathing, WindDown, ScheduledSlot }

@Composable
internal fun TechniqueGrid(
    modifier: Modifier = Modifier,
    selected: BreathingTechnique,
    customPhases: List<BreathPhaseSpec>,
    onSelect: (BreathingTechnique) -> Unit,
    rowGap: Dp = 8.dp,
) {
    val techniques = BreathingTechnique.entries
    val singleColumn = LocalDensity.current.fontScale >= 1.3f
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(rowGap),
    ) {
        if (singleColumn) {
            techniques.forEach { technique ->
                ChoiceChip(
                    label = technique.label,
                    selected = selected == technique,
                    onClick = { onSelect(technique) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            techniques.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { technique ->
                        ChoiceChip(
                            label = technique.label,
                            selected = selected == technique,
                            onClick = { onSelect(technique) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TechniquePatternBlock(
    modifier: Modifier = Modifier,
    technique: BreathingTechnique,
    customPhases: List<BreathPhaseSpec>,
) {
    val colors = MaterialTheme.respire
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = technique.pattern(customPhases),
            style = RespireTextStyles.data,
            color = colors.inkMuted,
        )
        Text(
            text = technique.intendedFor,
            style = RespireTextStyles.micro,
            color = colors.inkMuted,
        )
    }
}

@Composable
fun TechniquePickerSheet(
    modifier: Modifier = Modifier,
    selected: BreathingTechnique,
    customPhases: List<BreathPhaseSpec>,
    slotTimeText: String,
    onSelect: (BreathingTechnique) -> Unit,
    onDismiss: () -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        TechniquePickerSheetContent(
            modifier = modifier,
            selected = selected,
            customPhases = customPhases,
            slotTimeText = slotTimeText,
            onSelect = onSelect,
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun TechniquePickerSheetContent(
    modifier: Modifier = Modifier,
    selected: BreathingTechnique = BreathingTechnique.Box,
    customPhases: List<BreathPhaseSpec> = CustomTechnique.DEFAULT_PHASES,
    slotTimeText: String = "15:00",
    onSelect: (BreathingTechnique) -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    Sheet(
        modifier = modifier,
        title = "Scheduled technique",
        support = "Used for the daily session at $slotTimeText.",
        bodySpacing = 8.dp,
        actions = { QuietButton(label = "Done", onClick = onDismiss) },
    ) {
        TechniqueGrid(
            selected = selected,
            customPhases = customPhases,
            onSelect = onSelect,
        )
        TechniquePatternBlock(technique = selected, customPhases = customPhases)
    }
}

@Composable
fun CustomTechniqueSheet(
    modifier: Modifier = Modifier,
    phases: List<BreathPhaseSpec>,
    onPhasesChange: (List<BreathPhaseSpec>) -> Unit,
    onDismiss: () -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        CustomTechniqueSheetContent(
            modifier = modifier,
            phases = phases,
            onPhasesChange = onPhasesChange,
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun CustomTechniqueSheetContent(
    modifier: Modifier = Modifier,
    phases: List<BreathPhaseSpec>,
    onPhasesChange: (List<BreathPhaseSpec>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val safePhases = CustomTechnique.sanitize(phases)

    Sheet(
        modifier = modifier,
        title = "Custom technique",
        support = null,
        bodySpacing = 12.dp,
        actions = { QuietButton(label = "Done", onClick = onDismiss) },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            safePhases.forEachIndexed { index, spec ->
                StepperRow(
                    label = "Phase ${index + 1} · ${spec.phase.label}",
                    value = "${formatBreathSeconds(spec.seconds)} s",
                    onDecrement = {
                        val next = safePhases.replacePhase(index, (spec.seconds - 1.0).coerceAtLeast(CustomTechnique.MIN_SECONDS))
                        onPhasesChange(CustomTechnique.sanitize(next))
                    },
                    onIncrement = {
                        val next = safePhases.replacePhase(index, (spec.seconds + 1.0).coerceAtMost(CustomTechnique.MAX_SECONDS))
                        onPhasesChange(CustomTechnique.sanitize(next))
                    },
                    canDecrement = spec.seconds > CustomTechnique.MIN_SECONDS,
                    canIncrement = spec.seconds < CustomTechnique.MAX_SECONDS,
                    showRule = index < safePhases.lastIndex,
                )
            }
        }
        if (safePhases.size < CustomTechnique.MAX_PHASES) {
            PhaseActionRow(
                icon = RespireIcons.Plus,
                label = "Add phase",
                onClick = {
                    val next = safePhases + BreathPhaseSpec(CustomTechnique.phaseAt(safePhases.size), 1.0)
                    onPhasesChange(CustomTechnique.sanitize(next))
                },
            )
        } else {
            PhaseActionRow(
                icon = RespireIcons.Minus,
                label = "Remove phase ${safePhases.size}",
                onClick = { onPhasesChange(CustomTechnique.sanitize(safePhases.dropLast(1))) },
            )
        }
        Text(
            text = formatBreathPattern(safePhases),
            style = RespireTextStyles.data,
            color = colors.inkMuted,
        )
        Text(
            text = BreathingTechnique.Custom.intendedFor,
            style = RespireTextStyles.micro,
            color = colors.inkMuted,
        )
    }
}

@Composable
private fun PhaseActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.respire
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.inkMuted,
            modifier = Modifier.size(18.dp),
        )
        androidx.compose.foundation.layout.Spacer(Modifier.size(4.dp))
        Text(
            text = label,
            style = RespireTextStyles.bodyMedium,
            color = colors.ink,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

private fun List<BreathPhaseSpec>.replacePhase(index: Int, seconds: Double): List<BreathPhaseSpec> =
    mapIndexed { i, spec -> if (i == index) spec.copy(seconds = seconds) else spec }

@Preview(showBackground = true, widthDp = 412, heightDp = 720)
@Preview(showBackground = true, widthDp = 412, heightDp = 720, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TechniquePickerSheetPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            TechniquePickerSheetContent()
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 720)
@Preview(showBackground = true, widthDp = 412, heightDp = 720, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CustomTechniqueSheetPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            CustomTechniqueSheetContent(
                phases = CustomTechnique.DEFAULT_PHASES,
                onPhasesChange = {},
                onDismiss = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 720)
@Composable
private fun CustomTechniqueSheetFourPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            CustomTechniqueSheetContent(
                phases = CustomTechnique.DEFAULT_PHASES + BreathPhaseSpec(
                    com.axondragonscale.respire.model.BreathPhase.Hold,
                    1.0,
                ),
                onPhasesChange = {},
                onDismiss = {},
            )
        }
    }
}
