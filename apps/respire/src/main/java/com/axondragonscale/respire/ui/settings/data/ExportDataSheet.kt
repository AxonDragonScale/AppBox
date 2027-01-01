package com.axondragonscale.respire.ui.settings.data

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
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

@Composable
fun ExportInfoSheet(
    modifier: Modifier = Modifier,
    fileName: String,
    empty: Boolean,
    onChoose: () -> Unit,
    onDismiss: () -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        ExportInfoSheetContent(
            modifier = modifier,
            fileName = fileName,
            empty = empty,
            onChoose = onChoose,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun ExportInfoSheetContent(
    modifier: Modifier = Modifier,
    fileName: String,
    empty: Boolean,
    onChoose: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.respire
    Sheet(
        modifier = modifier,
        title = "Export data",
        support = if (empty) {
            "No records yet. The backup includes your settings."
        } else {
            "A backup of what Respire keeps on this phone."
        },
        maxBodyHeight = 478.dp,
        bodySpacing = 12.dp,
        actions = {
            PrimaryButton(label = "Choose where to save", onClick = onChoose)
            QuietButton(label = "Cancel", onClick = onDismiss)
        },
    ) {
        SettingsInfoCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "What's included", style = RespireTextStyles.bodyStrong, color = colors.ink)
                InfoLine(
                    title = "Water log",
                    detail = if (empty) "No entries yet." else "Every logged glass, with its amount and time.",
                )
                InfoLine(
                    title = "Practice history",
                    detail = if (empty) {
                        "No entries yet."
                    } else {
                        "Eye breaks, body resets, breathing and wind-down records."
                    },
                )
                InfoLine(
                    title = "Settings",
                    detail = "Weekly schedule, reminder sound and vibration, and practice preferences.",
                )
            }
        }
        FileInfoCard(
            fileName = fileName,
            meta = "Version 1 backup, named for today. You can rename it in the picker.",
        )
        Text(
            text = "Android asks where to save it. Respire has no internet permission; the file goes only where you choose.",
            style = RespireTextStyles.micro,
            color = colors.inkMuted,
        )
    }
}

@Composable
fun ExportingSheet(
    modifier: Modifier = Modifier,
    fileName: String,
) {
    val colors = MaterialTheme.respire
    // Transient writing state: no scrim dismiss and no actions until the write finishes.
    SheetOverlay(onDismiss = {}) {
        Sheet(
            modifier = modifier,
            title = "Export data",
            support = "Saving your backup.",
            maxBodyHeight = 478.dp,
            bodySpacing = 12.dp,
            actions = null,
        ) {
            FileInfoCard(fileName = fileName, meta = "Version 1 backup.")
            Text(
                text = "Writing the file where you chose.",
                style = RespireTextStyles.micro,
                color = colors.inkMuted,
            )
        }
    }
}

@Composable
fun ExportFailedSheet(
    modifier: Modifier = Modifier,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.respire
    SheetOverlay(onDismiss = onDismiss) {
        Sheet(
            modifier = modifier,
            title = "Couldn't save the backup",
            support = "The backup file wasn't saved. Your data on this phone is unchanged.",
            maxBodyHeight = 478.dp,
            bodySpacing = 12.dp,
            actions = {
                PrimaryButton(label = "Try another location", onClick = onRetry)
                QuietButton(label = "Done", onClick = onDismiss)
            },
        ) {
            Text(
                text = "Android didn't finish writing the file. Try another location, or check that the storage is available.",
                style = RespireTextStyles.micro,
                color = colors.inkMuted,
            )
        }
    }
}

@Composable
internal fun SettingsInfoCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.respire
    val shape = RoundedCornerShape(Dimens.radiusInner)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.ground)
            .border(Dimens.rule, colors.rule, shape)
            .padding(16.dp),
    ) {
        content()
    }
}

@Composable
internal fun InfoLine(
    modifier: Modifier = Modifier,
    title: String,
    detail: String,
) {
    val colors = MaterialTheme.respire
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Text(text = title, style = RespireTextStyles.body, color = colors.ink)
        Text(text = detail, style = RespireTextStyles.micro, color = colors.inkMuted)
    }
}

@Composable
internal fun FileInfoCard(
    modifier: Modifier = Modifier,
    fileName: String,
    meta: String,
) {
    val colors = MaterialTheme.respire
    val shape = RoundedCornerShape(Dimens.radiusInner)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.ground)
            .border(Dimens.rule, colors.rule, shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = "FILE", style = RespireTextStyles.label, color = colors.inkMuted)
        FittedDataText(
            text = fileName,
            style = RespireTextStyles.data,
            color = colors.ink,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(text = meta, style = RespireTextStyles.micro, color = colors.inkMuted)
    }
}


/** One stable line that scales down to fit instead of wrapping a filename mid-token. */
@Composable
internal fun FittedDataText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minFontSize: TextUnit = 8.sp,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        autoSize = TextAutoSize.StepBased(
            minFontSize = minFontSize,
            maxFontSize = style.fontSize,
            stepSize = 0.25.sp,
        ),
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 800)
@Preview(showBackground = true, widthDp = 412, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ExportInfoSheetPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            ExportInfoSheetContent(
                fileName = "respire-backup-2027-01-01.json",
                empty = false,
                onChoose = {},
                onDismiss = {},
            )
        }
    }
}
