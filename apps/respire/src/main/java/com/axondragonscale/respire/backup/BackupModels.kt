package com.axondragonscale.respire.backup

import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.PracticeOutcome
import com.axondragonscale.respire.model.RespireSettings
import kotlinx.serialization.Serializable

/** Counts shown on the export and import confirmation sheets. */
data class BackupCounts(
    val recordedDays: Int,
    val waterEntries: Int,
    val practiceEntries: Int,
    val settingsIncluded: Boolean,
)

/** The generated backup document and the default filename for Android's save picker. */
data class BackupExport(
    val json: String,
    val fileName: String,
    val counts: BackupCounts,
)

/** What the import confirmation sheet shows about a validated file. */
data class ImportSummary(
    val exportedAt: String?,
    val appVersion: String?,
    val counts: BackupCounts,
)

sealed interface ImportValidation {
    data class Valid(val data: BackupData, val summary: ImportSummary) : ImportValidation
    data object WrongFile : ImportValidation
    data object Damaged : ImportValidation
    data class NewerVersion(
        val schemaVersion: Int,
        val currentSchemaVersion: Int,
    ) : ImportValidation
}

/** Typed contents of a V1 backup file's `data` object. */
@Serializable
data class BackupData(
    val waterLog: List<BackupWaterLog> = emptyList(),
    val practiceLog: List<BackupPracticeLog> = emptyList(),
    val settings: RespireSettings = RespireSettings(),
)

@Serializable
data class BackupWaterLog(
    val id: Long = 0,
    val at: String,
    val amountMl: Int,
)

@Serializable
data class BackupPracticeLog(
    val id: Long = 0,
    val kind: PracticeKind,
    val outcome: PracticeOutcome,
    val at: String,
    val seconds: Int = 0,
    val detail: String = "",
)

@Serializable
internal data class BackupEnvelope(
    val format: String,
    val schemaVersion: Int,
    val appVersion: String,
    val exportedAt: String,
    val data: BackupData,
)

internal const val BACKUP_FORMAT = "respire-backup"
internal const val BACKUP_SCHEMA_VERSION = 1
