package com.axondragonscale.limitless.widget

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.axondragonscale.commons.enumOrNull

enum class WidgetRecordBehavior {
    QUICK_RECORD,
    OPEN_SHEET,
}

data class WidgetConfig(
    val habitId: Long? = null,
    val recordBehavior: WidgetRecordBehavior = WidgetRecordBehavior.QUICK_RECORD,
)

internal object WidgetStateKeys {
    val habitId = longPreferencesKey("widget_habit_id")
    val recordBehavior = stringPreferencesKey("widget_record_behavior")
}

internal fun Preferences.toWidgetConfig(): WidgetConfig = WidgetConfig(
    habitId = this[WidgetStateKeys.habitId],
    recordBehavior = enumOrNull<WidgetRecordBehavior>(this[WidgetStateKeys.recordBehavior])
        ?: WidgetRecordBehavior.QUICK_RECORD,
)

internal fun MutablePreferences.setWidgetConfig(config: WidgetConfig) {
    this[WidgetStateKeys.recordBehavior] = config.recordBehavior.name
    if (config.habitId != null) {
        this[WidgetStateKeys.habitId] = config.habitId
    } else {
        remove(WidgetStateKeys.habitId)
    }
}
