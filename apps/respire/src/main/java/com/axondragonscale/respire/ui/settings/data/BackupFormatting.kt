package com.axondragonscale.respire.ui.settings.data

import com.axondragonscale.commons.monthAbbreviations
import com.axondragonscale.respire.backup.BackupCounts
import com.axondragonscale.respire.backup.ImportSummary
import com.axondragonscale.respire.ui.settings.ImportCountsUi
import java.time.OffsetDateTime

internal fun importMeta(summary: ImportSummary): String {
    val date = summary.exportedAt?.let { formatExportDate(it) } ?: "Unknown date"
    val version = summary.appVersion?.takeIf { it.isNotBlank() }
    return if (version != null) "Exported $date · Respire\u00A0$version" else "Exported $date"
}

internal fun importCountsUi(counts: BackupCounts): ImportCountsUi = ImportCountsUi(
    recordedDays = when (counts.recordedDays) {
        0 -> "None"
        1 -> "1\u00A0day"
        else -> "${counts.recordedDays}\u00A0days"
    },
    waterEntries = entryCount(counts.waterEntries),
    practiceEntries = entryCount(counts.practiceEntries),
    settings = if (counts.settingsIncluded) "Included" else "Not included",
)

internal fun isImportEmpty(counts: BackupCounts): Boolean =
    counts.recordedDays == 0 && counts.waterEntries == 0 && counts.practiceEntries == 0

private fun entryCount(count: Int): String = when (count) {
    0 -> "No entries"
    1 -> "1\u00A0entry"
    else -> "$count\u00A0entries"
}

private fun formatExportDate(raw: String): String {
    val date = runCatching { OffsetDateTime.parse(raw).toLocalDate() }.getOrNull() ?: return raw
    return "${date.dayOfMonth}\u00A0${monthAbbreviations[date.monthValue - 1]}\u00A0${date.year}"
}
