package com.axondragonscale.limitless.ui.devtools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dataset
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.axondragonscale.commons.AppInfo
import com.axondragonscale.commons.devtools.DevToolsScreen
import com.axondragonscale.limitless.database.dao.GoalDao
import com.axondragonscale.limitless.database.dao.HabitDao
import com.axondragonscale.limitless.database.dao.RecordDao
import com.axondragonscale.limitless.database.dao.ReminderDao
import com.axondragonscale.limitless.widget.WidgetUpdater
import org.koin.compose.koinInject

/**
 * Limitless-specific developer tools screen.
 * Uses the common DevToolsScreen and adds Limitless-specific tools.
 */
@Composable
fun LimitlessDevTools(
    modifier: Modifier = Modifier,
    habitDao: HabitDao = koinInject(),
    recordDao: RecordDao = koinInject(),
    reminderDao: ReminderDao = koinInject(),
    goalDao: GoalDao = koinInject(),
    widgetUpdater: WidgetUpdater = koinInject(),
) {
    val seeder = remember(habitDao, recordDao, reminderDao, goalDao, widgetUpdater) {
        SampleDataSeeder(habitDao, recordDao, reminderDao, goalDao, widgetUpdater)
    }

    DevToolsScreen(
        modifier = modifier,
        title = "Limitless Dev Tools",
        subtitle = "Debug utilities for Limitless",
        tools = {
            section("App Info", Icons.Rounded.Storage)
            info("Version", "${AppInfo.versionName} (${AppInfo.versionCode})")
            info("Package", AppInfo.packageName)

            section("Test Data", Icons.Rounded.Science)
            action(
                title = "Seed Sample Data",
                subtitle = "Create 7 habits with different records",
                icon = Icons.Rounded.Dataset,
                onClick = { seeder.seed() },
            )
            action(
                title = "Clear All Habits",
                subtitle = "Delete all habits and their records",
                icon = Icons.Rounded.DeleteSweep,
                destructive = true,
                onClick = { seeder.clearAll() },
            )
        }
    )
}
