package com.axondragonscale.limitless.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.axondragonscale.commons.Result
import com.axondragonscale.commons.UIMode
import com.axondragonscale.commons.enumOrNull
import com.axondragonscale.limitless.core.ReminderScheduler
import com.axondragonscale.limitless.database.LimitlessDatabase
import com.axondragonscale.limitless.database.dao.GoalDao
import com.axondragonscale.limitless.database.dao.HabitDao
import com.axondragonscale.limitless.database.dao.RecordDao
import com.axondragonscale.limitless.database.dao.ReminderDao
import com.axondragonscale.limitless.database.entity.GoalEntity
import com.axondragonscale.limitless.database.entity.HabitEntity
import com.axondragonscale.limitless.database.entity.RecordEntity
import com.axondragonscale.limitless.database.entity.ReminderEntity
import com.axondragonscale.limitless.model.BitWeek
import com.axondragonscale.limitless.model.GoalType
import com.axondragonscale.limitless.model.HabitColor
import com.axondragonscale.limitless.model.HabitView
import com.axondragonscale.limitless.model.ReminderType
import com.axondragonscale.limitless.model.UIAlign
import com.axondragonscale.limitless.repository.AppPrefsRepository
import com.axondragonscale.limitless.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlin.time.Clock

/**
 * Created by Ronak Harkhani on 01/01/27
 *
 * Reads and writes a full JSON backup of Limitless data through a user-selected SAF [Uri].
 */
class BackupManager(
    private val context: Context,
    private val database: LimitlessDatabase,
    private val habitDao: HabitDao,
    private val recordDao: RecordDao,
    private val reminderDao: ReminderDao,
    private val goalDao: GoalDao,
    private val appPrefsRepository: AppPrefsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val widgetUpdater: WidgetUpdater,
) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    suspend fun exportTo(uri: Uri): Result<Unit, String> = withContext(Dispatchers.IO) {
        try {
            val prefs = BackupPreferences(
                uiMode = appPrefsRepository.uiMode.get().name,
                dynamicTheme = appPrefsRepository.dynamicTheme.get(),
                uiAlign = appPrefsRepository.uiAlign.get().name,
                highlightCurrentDay = appPrefsRepository.highlightCurrentDay.get(),
            )
            val backup = LimitlessBackup(
                exportedAt = Clock.System.now().toEpochMilliseconds(),
                habits = habitDao.getAllHabits().map { it.toBackup() },
                records = recordDao.getAllRecords().map { it.toBackup() },
                reminders = reminderDao.getAllReminders().map { it.toBackup() },
                goals = goalDao.getAllGoals().map { it.toBackup() },
                preferences = prefs,
            )
            val output = context.contentResolver.openOutputStream(uri)
                ?: return@withContext Result.Failure("Could not open the selected file")
            output.use { it.write(json.encodeToString(backup).toByteArray()) }
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure("Export failed: ${e.message ?: "unknown error"}")
        }
    }

    suspend fun importFrom(uri: Uri): Result<Unit, String> = withContext(Dispatchers.IO) {
        try {
            val text = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
                ?: return@withContext Result.Failure("Could not open the selected file")
            if (text.isBlank()) return@withContext Result.Failure("The selected file is empty")

            val backup = json.decodeFromString<LimitlessBackup>(text)
            if (backup.version != LimitlessBackup.CURRENT_VERSION) {
                return@withContext Result.Failure(
                    "Unsupported backup version ${backup.version}. Expected ${LimitlessBackup.CURRENT_VERSION}."
                )
            }

            val habits = backup.habits.map { it.toEntity() }
            val records = backup.records.map { it.toEntity() }
            val reminders = backup.reminders.map { it.toEntity() }
            val goals = backup.goals.map { it.toEntity() }

            val oldReminders = reminderDao.getAllReminders()

            database.withTransaction {
                goalDao.clearAll()
                reminderDao.clearAll()
                recordDao.clearAll()
                habitDao.clearAll()
                habitDao.upsertAll(habits)
                recordDao.upsertAll(records)
                reminderDao.upsertAll(reminders)
                goalDao.upsertAll(goals)
            }

            val prefs = backup.preferences
            appPrefsRepository.uiMode.set(enumOrNull<UIMode>(prefs.uiMode) ?: UIMode.DEFAULT)
            appPrefsRepository.dynamicTheme.set(prefs.dynamicTheme)
            appPrefsRepository.uiAlign.set(enumOrNull<UIAlign>(prefs.uiAlign) ?: UIAlign.DEFAULT)
            appPrefsRepository.highlightCurrentDay.set(prefs.highlightCurrentDay)

            oldReminders.forEach { reminderScheduler.cancel(it.id, it.habitId) }
            reminders.forEach { reminderScheduler.schedule(it) }
            widgetUpdater.updateAllAndAwait()
            Result.Success(Unit)
        } catch (e: Exception) {
            Result.Failure("Import failed: ${e.message ?: "invalid backup file"}")
        }
    }

    private fun HabitEntity.toBackup() = BackupHabit(
        id = id,
        name = name,
        description = description,
        color = color.name,
        view = view.name,
    )

    private fun BackupHabit.toEntity() = HabitEntity(
        id = id,
        name = name,
        description = description,
        color = enumOrNull<HabitColor>(color) ?: throw IllegalArgumentException("Unknown habit color: $color"),
        view = enumOrNull<HabitView>(view) ?: throw IllegalArgumentException("Unknown habit view: $view"),
    )

    private fun RecordEntity.toBackup() = BackupRecord(
        id = id,
        habitId = habitId,
        timestamp = timestamp,
        message = message,
    )

    private fun BackupRecord.toEntity() = RecordEntity(
        id = id,
        habitId = habitId,
        timestamp = timestamp,
        message = message,
    )

    private fun ReminderEntity.toBackup() = BackupReminder(
        id = id,
        habitId = habitId,
        type = type.name,
        time = time.toString(),
        date = date?.toString(),
        daysOfWeek = daysOfWeek?.value,
        dayOfMonth = dayOfMonth,
    )

    private fun BackupReminder.toEntity() = ReminderEntity(
        id = id,
        habitId = habitId,
        type = enumOrNull<ReminderType>(type) ?: throw IllegalArgumentException("Unknown reminder type: $type"),
        time = LocalTime.parse(time),
        date = date?.let { LocalDate.parse(it) },
        daysOfWeek = daysOfWeek?.let { BitWeek(it) },
        dayOfMonth = dayOfMonth,
    )

    private fun GoalEntity.toBackup() = BackupGoal(
        id = id,
        habitId = habitId,
        type = type.name,
        target = target,
    )

    private fun BackupGoal.toEntity() = GoalEntity(
        id = id,
        habitId = habitId,
        type = enumOrNull<GoalType>(type) ?: throw IllegalArgumentException("Unknown goal type: $type"),
        target = target,
    )
}
