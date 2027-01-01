package com.axondragonscale.respire.backup

import com.axondragonscale.commons.AppInfo
import com.axondragonscale.commons.withContextCatching
import com.axondragonscale.respire.database.entity.PracticeLog
import com.axondragonscale.respire.database.entity.WaterLog
import com.axondragonscale.respire.model.DayHours
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.reminder.ReminderScheduler
import com.axondragonscale.respire.repository.PracticeRepository
import com.axondragonscale.respire.repository.RespireDataRepository
import com.axondragonscale.respire.repository.RespirePrefsRepository
import com.axondragonscale.respire.repository.WaterRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Local JSON backup codec and transactional importer. Validation never touches stored data; import
 * replaces records and settings through [RespireDataRepository.replaceAll] and rolls back a
 * snapshot if the write or the settings save fails.
 */
class BackupService(
    private val waterRepository: WaterRepository,
    private val practiceRepository: PracticeRepository,
    private val prefsRepository: RespirePrefsRepository,
    private val dataRepository: RespireDataRepository,
    private val scheduler: ReminderScheduler,
) {

    private val mutex = Mutex()

    // region Export

    suspend fun exportBackup(): BackupExport {
        val water = waterRepository.getAll()
        val practice = practiceRepository.getAll()
        val settings = prefsRepository.currentSettings()
        val now = Clock.System.now()
        val tz = TimeZone.currentSystemDefault()
        val exportedAt = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        val date = now.toLocalDateTime(tz).date
        val fileName = "respire-backup-${date}.json"
        val data = BackupData(
            waterLog = water.map { BackupWaterLog(id = it.id, at = it.at.toIsoString(), amountMl = it.amountMl) },
            practiceLog = practice.map {
                BackupPracticeLog(
                    id = it.id,
                    kind = it.kind,
                    outcome = it.outcome,
                    at = it.at.toIsoString(),
                    seconds = it.seconds,
                    detail = it.detail,
                )
            },
            settings = settings,
        )
        val envelope = BackupEnvelope(
            format = BACKUP_FORMAT,
            schemaVersion = BACKUP_SCHEMA_VERSION,
            appVersion = AppInfo.versionName,
            exportedAt = exportedAt,
            data = data,
        )
        val json = BackupJson.encodeToString(BackupEnvelope.serializer(), envelope)
        return BackupExport(
            json = json,
            fileName = fileName,
            counts = counts(water, practice),
        )
    }

    // endregion

    // region Validation

    suspend fun validateBackup(json: String): ImportValidation {
        val root = try {
            BackupJson.parseToJsonElement(json)
        } catch (_: Exception) {
            return ImportValidation.Damaged
        }
        val obj = root as? JsonObject ?: return ImportValidation.WrongFile
        val format = (obj["format"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        if (format != BACKUP_FORMAT) return ImportValidation.WrongFile

        val schemaEl = obj["schemaVersion"] as? JsonPrimitive
        val schema = schemaEl?.takeIf { !it.isString }?.content?.toIntOrNull()
            ?: return ImportValidation.Damaged
        if (schema > BACKUP_SCHEMA_VERSION) {
            return ImportValidation.NewerVersion(
                schemaVersion = schema,
                currentSchemaVersion = BACKUP_SCHEMA_VERSION,
            )
        }
        if (schema != BACKUP_SCHEMA_VERSION) return ImportValidation.Damaged

        val appVersion = (obj["appVersion"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            ?.takeIf { it.isNotBlank() } ?: return ImportValidation.Damaged
        val exportedAt = (obj["exportedAt"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            ?.takeIf { it.isNotBlank() } ?: return ImportValidation.Damaged
        if (parseTimestampMs(exportedAt) == null) return ImportValidation.Damaged
        val dataObj = obj["data"] as? JsonObject ?: return ImportValidation.Damaged
        if (dataObj["waterLog"] !is JsonArray || dataObj["practiceLog"] !is JsonArray || dataObj["settings"] !is JsonObject) {
            return ImportValidation.Damaged
        }
        val data = try {
            BackupJson.decodeFromJsonElement(BackupData.serializer(), dataObj)
        } catch (_: Exception) {
            return ImportValidation.Damaged
        }
        val summary = validateData(data) ?: return ImportValidation.Damaged
        return ImportValidation.Valid(
            data = data,
            summary = ImportSummary(
                exportedAt = exportedAt,
                appVersion = appVersion,
                counts = summary,
            ),
        )
    }

    /** Validates every field and returns its counts, or null when the data is damaged/out of range. */
    internal fun validateData(data: BackupData): BackupCounts? {
        if (!validateSettings(data.settings)) return null
        if (data.waterLog.size > MAX_ENTRIES || data.practiceLog.size > MAX_ENTRIES) return null

        val tz = TimeZone.currentSystemDefault()
        val days = HashSet<LocalDate>()
        for (entry in data.waterLog) {
            if (entry.id < 0) return null
            if (entry.amountMl !in WATER_MIN_ML..WATER_MAX_ML) return null
            val at = parseTimestampMs(entry.at) ?: return null
            days += Instant.fromEpochMilliseconds(at).toLocalDateTime(tz).date
        }
        for (entry in data.practiceLog) {
            if (entry.id < 0) return null
            if (entry.seconds !in 0..MAX_SECONDS) return null
            if (entry.detail.length > MAX_DETAIL_LENGTH) return null
            val at = parseTimestampMs(entry.at) ?: return null
            days += Instant.fromEpochMilliseconds(at).toLocalDateTime(tz).date
        }
        return BackupCounts(
            recordedDays = days.size,
            waterEntries = data.waterLog.size,
            practiceEntries = data.practiceLog.size,
            settingsIncluded = true,
        )
    }

    private fun validateSettings(settings: RespireSettings): Boolean {
        if (settings.waterGoalMl !in GOAL_MIN_ML..GOAL_MAX_ML) return false
        if (settings.quickAddMl.size != 3) return false
        if (settings.quickAddMl.any { it !in QUICK_ADD_MIN_ML..QUICK_ADD_MAX_ML }) return false
        if (settings.eyeBreakIntervalMinutes !in 15..40 || settings.eyeBreakIntervalMinutes % 5 != 0) return false
        if (settings.bodyResetIntervalMinutes !in 30..120 || settings.bodyResetIntervalMinutes % 15 != 0) return false
        if (settings.breathingMinutes !in ALLOWED_BREATHING_MINUTES) return false
        if (settings.enabledRoutines.isEmpty()) return false
        val phases = settings.customTechniquePhases
        if (phases.size !in 1..4) return false
        if (phases.any { !it.seconds.isFinite() || it.seconds < 1.0 || it.seconds > 20.0 }) return false
        if (!validateTimetable(settings.timetable)) return false
        return true
    }

    /** Default hours are always present; every override must name a real weekday and valid hours. */
    private fun validateTimetable(timetable: Timetable): Boolean {
        if (!validateHours(timetable.default)) return false
        if (timetable.overrides.size > Weekday.entries.size) return false
        return timetable.overrides.all { (weekday, hours) ->
            weekday in Weekday.entries && validateHours(hours)
        }
    }

    private fun validateHours(hours: DayHours): Boolean =
        hours.start.hour in 0..23 &&
            hours.start.minute in 0..59 &&
            hours.end.hour in 0..23 &&
            hours.end.minute in 0..59

    // endregion

    // region Import

    suspend fun importBackup(data: BackupData): Boolean = mutex.withLock {
        if (validateData(data) == null) return@withLock false
        val water = data.waterLog.map { entry ->
            WaterLog(
                id = 0,
                at = Instant.fromEpochMilliseconds(parseTimestampMs(entry.at) ?: return@withLock false),
                amountMl = entry.amountMl,
            )
        }
        val practice = data.practiceLog.map { entry ->
            PracticeLog(
                id = 0,
                kind = entry.kind,
                outcome = entry.outcome,
                at = Instant.fromEpochMilliseconds(parseTimestampMs(entry.at) ?: return@withLock false),
                seconds = entry.seconds,
                detail = entry.detail,
            )
        }

        val snapshot = this.withContextCatching(Dispatchers.IO) {
            ImportSnapshot(
                water = waterRepository.getAll(),
                practice = practiceRepository.getAll(),
                settings = prefsRepository.currentSettings(),
            )
        }
        val existing = snapshot.getSuccessResultOrNull() ?: return@withLock false

        val replaced = this.withContextCatching(Dispatchers.IO) {
            dataRepository.replaceAll(water, practice, data.settings)
        }
        if (replaced.getFailureResultOrNull() != null) {
            this.withContextCatching(Dispatchers.IO) {
                dataRepository.replaceAll(existing.water, existing.practice, existing.settings)
            }
            return@withLock false
        }

        scheduler.cancelLiveReminder()
        scheduler.reschedule()
        true
    }

    private data class ImportSnapshot(
        val water: List<WaterLog>,
        val practice: List<PracticeLog>,
        val settings: RespireSettings,
    )

    // endregion

    // region Helpers

    private fun counts(water: List<WaterLog>, practice: List<PracticeLog>): BackupCounts {
        val tz = TimeZone.currentSystemDefault()
        val days = HashSet<LocalDate>()
        water.forEach { days += it.at.toLocalDateTime(tz).date }
        practice.forEach { days += it.at.toLocalDateTime(tz).date }
        return BackupCounts(
            recordedDays = days.size,
            waterEntries = water.size,
            practiceEntries = practice.size,
            settingsIncluded = true,
        )
    }

    private fun Instant.toIsoString(): String =
        java.time.Instant.ofEpochMilli(toEpochMilliseconds()).toString()

    private fun parseTimestampMs(text: String): Long? = try {
        OffsetDateTime.parse(text).toInstant().toEpochMilli()
    } catch (_: Exception) {
        null
    }

    // endregion

    companion object {
        const val CURRENT_SCHEMA_VERSION = BACKUP_SCHEMA_VERSION
        const val FORMAT = BACKUP_FORMAT

        private const val GOAL_MIN_ML = 1000
        private const val GOAL_MAX_ML = 5000
        private const val QUICK_ADD_MIN_ML = 50
        private const val QUICK_ADD_MAX_ML = 2000
        private const val WATER_MIN_ML = 50
        private const val WATER_MAX_ML = 2000
        private const val MAX_SECONDS = 86_400
        private const val MAX_DETAIL_LENGTH = 200
        private const val MAX_ENTRIES = 200_000
        private val ALLOWED_BREATHING_MINUTES = setOf(1, 2, 3, 5)
        private val BackupJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
            prettyPrintIndent = "  "
        }
    }
}
