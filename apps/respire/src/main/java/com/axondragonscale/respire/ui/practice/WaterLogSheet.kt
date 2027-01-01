package com.axondragonscale.respire.ui.practice

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.component.WaterLogRow
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire
import kotlin.time.Instant

/** One logged glass ready for the Water log sheet. */
data class WaterLogRowUi(
    val id: Long,
    val time: String,
    val amountMl: Int,
    val at: Instant,
)

/** Today's water log sheet: entries newest last, quiet support, no note above Done. */
@Composable
fun WaterLogSheet(
    modifier: Modifier = Modifier,
    logs: List<WaterLogRowUi>,
    totalMl: Int,
    goalMl: Int,
    onEdit: (WaterLogRowUi) -> Unit,
    onDelete: (WaterLogRowUi) -> Unit,
    onDismiss: () -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        WaterLogSheetContent(
            modifier = modifier,
            logs = logs,
            totalMl = totalMl,
            goalMl = goalMl,
            onEdit = onEdit,
            onDelete = onDelete,
            onDismiss = onDismiss,
        )
    }
}

@Composable
internal fun WaterLogSheetContent(
    modifier: Modifier = Modifier,
    logs: List<WaterLogRowUi>,
    totalMl: Int,
    goalMl: Int,
    onEdit: (WaterLogRowUi) -> Unit,
    onDelete: (WaterLogRowUi) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.respire

    Sheet(
        modifier = modifier,
        title = "Water log",
        support = if (logs.isEmpty()) null else waterLogSupport(totalMl, goalMl, logs.size),
        bodySpacing = 0.dp,
        actions = { QuietButton(label = "Done", onClick = onDismiss) },
    ) {
        if (logs.isEmpty()) {
            Text(text = "No water logged yet.", style = RespireTextStyles.body, color = colors.inkMuted)
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                logs.forEachIndexed { index, log ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        WaterLogRow(
                            time = log.time,
                            amount = formatMlAmount(log.amountMl),
                            onEdit = { onEdit(log) },
                            onDelete = { onDelete(log) },
                        )
                        if (index < logs.lastIndex) {
                            HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 720)
@Preview(showBackground = true, widthDp = 412, heightDp = 720, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WaterLogSheetPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            WaterLogSheetContent(
                logs = listOf(
                    WaterLogRowUi(1, "09:15", 250, Instant.fromEpochMilliseconds(0)),
                    WaterLogRowUi(2, "11:40", 500, Instant.fromEpochMilliseconds(0)),
                    WaterLogRowUi(3, "13:05", 400, Instant.fromEpochMilliseconds(0)),
                    WaterLogRowUi(4, "14:20", 250, Instant.fromEpochMilliseconds(0)),
                ),
                totalMl = 1400,
                goalMl = 2000,
                onEdit = {},
                onDelete = {},
                onDismiss = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 520)
@Preview(showBackground = true, widthDp = 412, heightDp = 520, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WaterLogSheetEmptyPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            WaterLogSheetContent(
                logs = emptyList(),
                totalMl = 0,
                goalMl = 2000,
                onEdit = {},
                onDelete = {},
                onDismiss = {},
            )
        }
    }
}
