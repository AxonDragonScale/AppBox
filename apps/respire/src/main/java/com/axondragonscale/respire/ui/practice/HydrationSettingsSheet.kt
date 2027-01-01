package com.axondragonscale.respire.ui.practice

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.component.StepperRow
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

private const val GOAL_MIN_ML = 1000
private const val GOAL_MAX_ML = 5000
private const val GOAL_STEP_ML = 50
private const val QUICK_ADD_MIN_ML = 50
private const val QUICK_ADD_MAX_ML = 2000
private const val QUICK_ADD_STEP_ML = 50

@Composable
fun HydrationSettingsSheet(
    modifier: Modifier = Modifier,
    settings: RespireSettings,
    onSettingsChange: ((RespireSettings) -> RespireSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        HydrationSettingsSheetContent(
            modifier = modifier,
            settings = settings,
            onSettingsChange = onSettingsChange,
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun HydrationSettingsSheetContent(
    modifier: Modifier = Modifier,
    settings: RespireSettings,
    onSettingsChange: ((RespireSettings) -> RespireSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    Sheet(
        modifier = modifier,
        title = "Hydration",
        support = null,
        bodySpacing = 0.dp,
        actions = { QuietButton(label = "Done", onClick = onDismiss) },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            StepperRow(
                label = "Daily goal",
                value = formatVolume(settings.waterGoalMl),
                onDecrement = {
                    val next = (settings.waterGoalMl - GOAL_STEP_ML).coerceAtLeast(GOAL_MIN_ML)
                    onSettingsChange { it.copy(waterGoalMl = next) }
                },
                onIncrement = {
                    val next = (settings.waterGoalMl + GOAL_STEP_ML).coerceAtMost(GOAL_MAX_ML)
                    onSettingsChange { it.copy(waterGoalMl = next) }
                },
                canDecrement = settings.waterGoalMl > GOAL_MIN_ML,
                canIncrement = settings.waterGoalMl < GOAL_MAX_ML,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val quickAdds = List(3) { index -> settings.quickAddMl.getOrElse(index) { defaultQuickAdd(index) } }
                quickAdds.forEachIndexed { index, amount ->
                    StepperRow(
                        label = quickAddLabel(index),
                        value = formatMlAmount(amount),
                        onDecrement = {
                            val next = (amount - QUICK_ADD_STEP_ML).coerceAtLeast(QUICK_ADD_MIN_ML)
                            onSettingsChange { it.copy(quickAddMl = it.quickAddMl.withQuickAdd(index, next)) }
                        },
                        onIncrement = {
                            val next = (amount + QUICK_ADD_STEP_ML).coerceAtMost(QUICK_ADD_MAX_ML)
                            onSettingsChange { it.copy(quickAddMl = it.quickAddMl.withQuickAdd(index, next)) }
                        },
                        canDecrement = amount > QUICK_ADD_MIN_ML,
                        canIncrement = amount < QUICK_ADD_MAX_ML,
                        showRule = index < 2,
                    )
                }
            }
        }
    }
}

private fun defaultQuickAdd(index: Int): Int = when (index) {
    0 -> 250
    1 -> 500
    else -> 750
}

private fun quickAddLabel(index: Int): String = when (index) {
    0 -> "First quick add"
    1 -> "Second quick add"
    else -> "Third quick add"
}

private fun List<Int>.withQuickAdd(index: Int, amount: Int): List<Int> {
    val base = List(3) { i -> getOrElse(i) { defaultQuickAdd(i) } }
    return base.toMutableList().also { it[index] = amount }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 760)
@Preview(showBackground = true, widthDp = 412, heightDp = 760, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HydrationSettingsSheetPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            HydrationSettingsSheetContent(
                settings = RespireSettings(),
                onSettingsChange = {},
                onDismiss = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun HydrationSettingsSheetMaxPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            HydrationSettingsSheetContent(
                settings = RespireSettings(waterGoalMl = 5000, quickAddMl = listOf(250, 500, 2000)),
                onSettingsChange = {},
                onDismiss = {},
            )
        }
    }
}
