package com.axondragonscale.respire.ui.settings.data

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.axondragonscale.respire.ui.component.PrimaryButton
import com.axondragonscale.respire.ui.component.QuietButton
import com.axondragonscale.respire.ui.component.Sheet
import com.axondragonscale.respire.ui.component.SheetOverlay
import com.axondragonscale.respire.ui.settings.ImportCountsUi
import com.axondragonscale.respire.ui.settings.SettingsSheet
import com.axondragonscale.respire.ui.theme.Dimens
import com.axondragonscale.respire.ui.theme.RespireTextStyles
import com.axondragonscale.respire.ui.theme.RespireTheme
import com.axondragonscale.respire.ui.theme.respire

@Composable
fun ImportOverviewSheet(
    modifier: Modifier = Modifier,
    onChoose: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.respire
    SheetOverlay(onDismiss = onDismiss) {
        Sheet(
            modifier = modifier,
            title = "Import data",
            support = "Restore a backup file saved from Respire.",
            maxBodyHeight = 478.dp,
            bodySpacing = 12.dp,
            actions = {
                PrimaryButton(label = "Choose file", onClick = onChoose)
                QuietButton(label = "Cancel", onClick = onDismiss)
            },
        ) {
            SettingsInfoCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "What importing does", style = RespireTextStyles.bodyStrong, color = colors.ink)
                    InfoLine(
                        title = "Replaces everything",
                        detail = "Every water and practice record, and all settings, are replaced by the backup's.",
                    )
                    InfoLine(
                        title = "Rebuilds reminders",
                        detail = "Reminder schedules restart from the backup's timetable.",
                    )
                    InfoLine(
                        title = "Stays on this phone",
                        detail = "The file is read here. Nothing is uploaded.",
                    )
                }
            }
            Text(
                text = "Android's file picker opens next. You'll see what's in the file before anything changes.",
                style = RespireTextStyles.micro,
                color = colors.inkMuted,
            )
        }
    }
}

@Composable
fun ImportReadingSheet(
    modifier: Modifier = Modifier,
    fileName: String,
) {
    val colors = MaterialTheme.respire
    // Transient reading state: no scrim dismiss and no actions while the file is checked.
    SheetOverlay(onDismiss = {}) {
        Sheet(
            modifier = modifier,
            title = "Import data",
            support = "Reading the backup.",
            maxBodyHeight = 478.dp,
            bodySpacing = 12.dp,
            actions = null,
        ) {
            SettingsInfoCard {
                FittedDataText(
                    text = fileName,
                    style = RespireTextStyles.data,
                    color = colors.ink,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = "Checking the file before anything changes.",
                style = RespireTextStyles.micro,
                color = colors.inkMuted,
            )
        }
    }
}

@Composable
fun ImportConfirmSheet(
    modifier: Modifier = Modifier,
    sheet: SettingsSheet.ImportConfirm,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    SheetOverlay(onDismiss = onDismiss) {
        ImportConfirmSheetContent(
            modifier = modifier,
            sheet = sheet,
            onConfirm = onConfirm,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun ImportConfirmSheetContent(
    modifier: Modifier = Modifier,
    sheet: SettingsSheet.ImportConfirm,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.respire
    val consequence = if (sheet.empty) {
        "Every record and setting on this phone is replaced by this backup's."
    } else {
        "Every record and setting on this phone is replaced, and your reminder schedule is rebuilt from the backup. This can't be undone."
    }
    Sheet(
        modifier = modifier,
        title = "Replace all data?",
        support = "This backup will replace what's on this phone.",
        maxBodyHeight = 478.dp,
        bodySpacing = 12.dp,
        actions = {
            PrimaryButton(label = "Replace data", onClick = onConfirm)
            QuietButton(label = "Keep it", onClick = onDismiss)
        },
    ) {
        SettingsInfoCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FittedDataText(
                        text = sheet.fileName,
                        style = RespireTextStyles.data,
                        color = colors.ink,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(text = sheet.meta, style = RespireTextStyles.micro, color = colors.inkMuted)
                }
                HorizontalDivider(color = colors.rule, thickness = Dimens.rule)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CountLine("Recorded days", sheet.counts.recordedDays)
                    CountLine("Water log", sheet.counts.waterEntries)
                    CountLine("Practice history", sheet.counts.practiceEntries)
                    CountLine("Settings", sheet.counts.settings)
                }
            }
        }
        Text(text = consequence, style = RespireTextStyles.body, color = colors.ink)
        if (sheet.empty) {
            Text(
                text = "This backup has no recorded days. Importing replaces your records with none and restores the backup's settings.",
                style = RespireTextStyles.micro,
                color = colors.inkMuted,
            )
        }
        Text(
            text = "Nothing changes until you tap Replace data.",
            style = RespireTextStyles.micro,
            color = colors.inkMuted,
        )
    }
}

@Composable
private fun CountLine(label: String, value: String) {
    val colors = MaterialTheme.respire
    val stacked = LocalDensity.current.fontScale >= 1.4f
    if (stacked) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 28.dp)
                .padding(vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            Text(text = label, style = RespireTextStyles.body, color = colors.ink)
            Text(
                text = value,
                style = RespireTextStyles.data,
                color = colors.ink,
                maxLines = 1,
                softWrap = false,
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = RespireTextStyles.body,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = RespireTextStyles.data,
                color = colors.ink,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun ImportErrorSheet(
    modifier: Modifier = Modifier,
    title: String,
    support: String,
    detail: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.respire
    SheetOverlay(onDismiss = onDismiss) {
        Sheet(
            modifier = modifier,
            title = title,
            support = support,
            maxBodyHeight = 478.dp,
            bodySpacing = 12.dp,
            actions = {
                PrimaryButton(label = primaryLabel, onClick = onPrimary)
                QuietButton(label = "Done", onClick = onDismiss)
            },
        ) {
            Text(text = detail, style = RespireTextStyles.body, color = colors.ink)
            Text(
                text = "Nothing on this phone has changed.",
                style = RespireTextStyles.micro,
                color = colors.inkMuted,
            )
        }
    }
}

private val PreviewConfirm = SettingsSheet.ImportConfirm(
    fileName = "respire-backup-2026-12-28.json",
    meta = "Exported 28 Dec 2026 · Respire 1.0.0",
    counts = ImportCountsUi("12 days", "14 entries", "38 entries", "Included"),
    empty = false,
)

@Preview(showBackground = true, widthDp = 412, heightDp = 800)
@Preview(showBackground = true, widthDp = 412, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ImportConfirmSheetPreview() {
    RespireTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.respire.scrim)
                .padding(20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            ImportConfirmSheetContent(
                sheet = PreviewConfirm,
                onConfirm = {},
                onDismiss = {},
            )
        }
    }
}
