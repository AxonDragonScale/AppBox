package com.axondragonscale.limitless.backup

import kotlinx.serialization.Serializable

/**
 * Created by Ronak Harkhani on 01/01/27
 *
 * Versioned JSON backup of all user data. Enums and dates are stored as names/ISO strings so the
 * format stays readable and independent of Room's storage representation.
 */
@Serializable
data class LimitlessBackup(
    val version: Int = CURRENT_VERSION,
    val exportedAt: Long,
    val habits: List<BackupHabit>,
    val records: List<BackupRecord>,
    val reminders: List<BackupReminder>,
    val goals: List<BackupGoal>,
    val preferences: BackupPreferences = BackupPreferences(),
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

@Serializable
data class BackupHabit(
    val id: Long,
    val name: String,
    val description: String,
    val color: String,
    val view: String,
)

@Serializable
data class BackupRecord(
    val id: Long,
    val habitId: Long,
    val timestamp: Long,
    val message: String,
)

@Serializable
data class BackupReminder(
    val id: Long,
    val habitId: Long,
    val type: String,
    val time: String,
    val date: String? = null,
    val daysOfWeek: Int? = null,
    val dayOfMonth: Int? = null,
)

@Serializable
data class BackupGoal(
    val id: Long,
    val habitId: Long,
    val type: String,
    val target: Int,
)

@Serializable
data class BackupPreferences(
    val uiMode: String = "DEFAULT",
    val dynamicTheme: Boolean = false,
    val uiAlign: String = "Bottom",
    val highlightCurrentDay: Boolean = true,
)
