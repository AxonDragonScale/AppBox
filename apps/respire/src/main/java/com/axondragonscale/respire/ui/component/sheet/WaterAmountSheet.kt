package com.axondragonscale.respire.ui.component.sheet

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.component.Stepper
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

/** The four copy variants of the one water amount sheet. */
enum class WaterAmountKind(val title: String) {
    Log("Log amount"),
    EditLog("Edit log"),
    HistoryAdd("Add water"),
    HistoryEdit("Edit water");

    fun primaryLabel(amountMl: Int): String = when (this) {
        Log -> "Log $amountMl ml"
        EditLog -> "Save change"
        HistoryAdd -> "Add water"
        HistoryEdit -> "Save"
    }
}

/**
 * The one shared water amount sheet: 50–2000 ml in 50 ml steps, big centred DM Mono amount between
 * − and + 48dp steppers, a primary naming the action and quiet Cancel. [support] carries the
 * History date context for the History variants.
 */
@Composable
fun WaterAmountSheet(
    modifier: Modifier = Modifier,
    kind: WaterAmountKind,
    initialAmountMl: Int = 300,
    support: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        WaterAmountSheetContent(
            modifier = modifier,
            kind = kind,
            initialAmountMl = initialAmountMl,
            support = support,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
    }
}

@Composable
private fun WaterAmountSheetContent(
    modifier: Modifier = Modifier,
    kind: WaterAmountKind,
    initialAmountMl: Int,
    support: String?,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var amount by remember(initialAmountMl) { mutableStateOf(initialAmountMl.coerceIn(MIN_ML, MAX_ML)) }

    Sheet(
        modifier = modifier,
        title = kind.title,
        support = support,
        actions = {
            PrimaryButton(
                label = kind.primaryLabel(amount),
                onClick = { onConfirm(amount) },
            )
            QuietButton(label = "Cancel", onClick = onDismiss)
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Stepper(
                modifier = Modifier.fillMaxWidth(),
                value = "$amount ml",
                onDecrement = { amount = (amount - STEP_ML).coerceAtLeast(MIN_ML) },
                onIncrement = { amount = (amount + STEP_ML).coerceAtMost(MAX_ML) },
                canDecrement = amount > MIN_ML,
                canIncrement = amount < MAX_ML,
                valueWidth = null,
                valueStyle = RespireTextStyles.waterTotal,
                decrementContentDescription = "Decrease amount",
                incrementContentDescription = "Increase amount",
            )
        }
    }
}

private const val MIN_ML = 50
private const val MAX_ML = 2000
private const val STEP_ML = 50

@Preview(showBackground = true, widthDp = 412, heightDp = 780)
@Preview(showBackground = true, widthDp = 412, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WaterAmountLogPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            WaterAmountSheetContent(
                kind = WaterAmountKind.Log,
                initialAmountMl = 300,
                support = null,
                onDismiss = {},
                onConfirm = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 780)
@Preview(showBackground = true, widthDp = 412, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WaterAmountEditPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            WaterAmountSheetContent(
                kind = WaterAmountKind.HistoryEdit,
                initialAmountMl = 650,
                support = "Thu 12 at 11:05.",
                onDismiss = {},
                onConfirm = {},
            )
        }
    }
}
