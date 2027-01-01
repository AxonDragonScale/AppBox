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
import com.axondragonscale.respire.model.DeskRoutine
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.ui.component.OptionRowSwitch
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.component.StepperRow
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

private const val BODY_MIN = 30
private const val BODY_MAX = 120
private const val BODY_STEP = 15

private val RoutineSheetOrder = listOf(
    DeskRoutine.StandAndMove,
    DeskRoutine.NeckAndShoulders,
    DeskRoutine.WristsAndForearms,
    DeskRoutine.JawRelease,
)

@Composable
fun BodySettingsSheet(
    modifier: Modifier = Modifier,
    settings: RespireSettings,
    onSettingsChange: ((RespireSettings) -> RespireSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        BodySettingsSheetContent(
            modifier = modifier,
            settings = settings,
            onSettingsChange = onSettingsChange,
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun BodySettingsSheetContent(
    modifier: Modifier = Modifier,
    settings: RespireSettings,
    onSettingsChange: ((RespireSettings) -> RespireSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val interval = settings.bodyResetIntervalMinutes

    Sheet(
        modifier = modifier,
        title = "Body reset",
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
                    onSettingsChange { it.copy(bodyResetIntervalMinutes = (interval - BODY_STEP).coerceAtLeast(BODY_MIN)) }
                },
                onIncrement = {
                    onSettingsChange { it.copy(bodyResetIntervalMinutes = (interval + BODY_STEP).coerceAtMost(BODY_MAX)) }
                },
                canDecrement = interval > BODY_MIN,
                canIncrement = interval < BODY_MAX,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "ROUTINES IN ROTATION",
                    style = RespireTextStyles.label,
                    color = colors.inkMuted,
                )
                RoutineSheetOrder.forEachIndexed { index, routine ->
                    val enabled = routine in settings.enabledRoutines
                    val locked = enabled && !settings.canDisableRoutine(routine)
                    OptionRowSwitch(
                        label = routine.label,
                        hint = if (locked) "${routine.seconds} s · last routine on" else routine.hint,
                        checked = enabled,
                        onCheckedChange = { on ->
                            onSettingsChange { current -> current.updateRoutine(routine, on) }
                        },
                        locked = locked,
                        showRule = index < RoutineSheetOrder.lastIndex,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 760)
@Preview(showBackground = true, widthDp = 412, heightDp = 760, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BodySettingsSheetPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            BodySettingsSheetContent(
                settings = RespireSettings(),
                onSettingsChange = {},
                onDismiss = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun BodySettingsSheetLockedPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            BodySettingsSheetContent(
                settings = RespireSettings(
                    bodyResetIntervalMinutes = 30,
                    enabledRoutines = setOf(DeskRoutine.JawRelease),
                ),
                onSettingsChange = {},
                onDismiss = {},
            )
        }
    }
}
