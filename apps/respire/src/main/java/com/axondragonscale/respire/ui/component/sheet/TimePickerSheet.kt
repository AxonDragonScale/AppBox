package com.axondragonscale.respire.ui.component.sheet

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.component.StepperRow
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import kotlinx.datetime.LocalTime

enum class TimePickerMode { Draft, ApplyOnTap }

/**
 * The one shared 24-hour time picker.
 *
 * - [TimePickerMode.Draft]: quiet Cancel / primary Set; title only, no support line. On Set,
 *   [onConfirm] receives the picked time and the caller closes the sheet.
 * - [TimePickerMode.ApplyOnTap]: changes apply immediately ([onConfirm] runs on every step) and a
 *   quiet full-width Done closes the sheet via [onDismiss]. [support] is shown in this mode.
 */
@Composable
fun TimePickerSheet(
    modifier: Modifier = Modifier,
    title: String,
    initialTime: LocalTime,
    mode: TimePickerMode = TimePickerMode.Draft,
    support: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        TimePickerSheetContent(
            modifier = modifier,
            title = title,
            initialTime = initialTime,
            mode = mode,
            support = support,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
    }
}

@Composable
private fun TimePickerSheetContent(
    modifier: Modifier = Modifier,
    title: String,
    initialTime: LocalTime,
    mode: TimePickerMode,
    support: String?,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    val colors = MaterialTheme.respire
    var time by remember(initialTime) { mutableStateOf(initialTime) }

    fun update(next: LocalTime) {
        time = next
        if (mode == TimePickerMode.ApplyOnTap) onConfirm(next)
    }

    Sheet(
        modifier = modifier,
        title = title,
        support = if (mode == TimePickerMode.ApplyOnTap) support else null,
        maxBodyHeight = 478.dp,
        bodySpacing = 12.dp,
        actions = {
            if (mode == TimePickerMode.Draft) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuietButton(
                        label = "Cancel",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    PrimaryButton(
                        label = "Set",
                        onClick = { onConfirm(time) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            } else {
                QuietButton(label = "Done", onClick = onDismiss)
            }
        },
    ) {
        Text(
            text = time.formatHourMinute(),
            style = RespireTextStyles.clock,
            color = colors.ink,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StepperRow(
                label = "Hour",
                value = time.hour.toString().padStart(2, '0'),
                onDecrement = { update(LocalTime(time.hour - 1, time.minute)) },
                onIncrement = { update(LocalTime(time.hour + 1, time.minute)) },
                canDecrement = time.hour > 0,
                canIncrement = time.hour < 23,
                valueWidth = 72.dp,
                showRule = true,
            )
            StepperRow(
                label = "Minute",
                value = time.minute.toString().padStart(2, '0'),
                onDecrement = { update(LocalTime(time.hour, (time.minute - 5).coerceAtLeast(0))) },
                onIncrement = { update(LocalTime(time.hour, (time.minute + 5).coerceAtMost(55))) },
                canDecrement = time.minute > 0,
                canIncrement = time.minute < 55,
                valueWidth = 72.dp,
                showRule = false,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 800)
@Preview(showBackground = true, widthDp = 412, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TimePickerDraftPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            TimePickerSheetContent(
                title = "Every day · starts",
                initialTime = LocalTime(8, 0),
                mode = TimePickerMode.Draft,
                support = null,
                onDismiss = {},
                onConfirm = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 800)
@Preview(showBackground = true, widthDp = 412, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TimePickerApplyPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            TimePickerSheetContent(
                title = "Wind-down time",
                initialTime = LocalTime(23, 30),
                mode = TimePickerMode.ApplyOnTap,
                support = "When the wind-down sequence starts.",
                onDismiss = {},
                onConfirm = {},
            )
        }
    }
}
