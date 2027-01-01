package com.axondragonscale.limitless.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import com.axondragonscale.limitless.R
import com.axondragonscale.limitless.model.HabitColor
import com.axondragonscale.limitless.ui.AppIntents

internal fun recordHabitAction(
    context: Context,
    habitId: Long,
    behavior: WidgetRecordBehavior,
): Action = when (behavior) {
    WidgetRecordBehavior.QUICK_RECORD -> actionRunCallback<QuickRecordAction>(
        actionParametersOf(QuickRecordAction.habitIdKey to habitId)
    )
    WidgetRecordBehavior.OPEN_SHEET -> actionStartActivity(AppIntents.recordHabit(context, habitId))
}

internal fun openHabitAction(context: Context, habitId: Long): Action =
    actionStartActivity(AppIntents.habit(context, habitId))

internal fun openHabitDayAction(context: Context, habitId: Long, date: kotlinx.datetime.LocalDate): Action =
    actionStartActivity(AppIntents.habitDay(context, habitId, date))

internal fun openHomeAction(context: Context): Action =
    actionStartActivity(AppIntents.home(context))

internal fun openStatsAction(context: Context): Action =
    actionStartActivity(AppIntents.stats(context))

internal fun openConfigAction(context: Context, appWidgetId: Int): Action =
    actionStartActivity(WidgetConfigActivity.intent(context, appWidgetId))

@Composable
internal fun HabitStatusIndicator(
    modifier: GlanceModifier = GlanceModifier,
    isCompleted: Boolean,
    habitColor: HabitColor,
) {
    if (isCompleted) {
        Box(
            modifier = modifier
                .size(16.dp)
                .background(WidgetPalette.habit(habitColor))
                .cornerRadius(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_check),
                contentDescription = null,
                modifier = GlanceModifier.size(11.dp),
                colorFilter = ColorFilter.tint(WidgetPalette.onHabit(habitColor)),
            )
        }
    } else {
        Box(
            modifier = modifier.size(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_circle),
                contentDescription = null,
                modifier = GlanceModifier.size(16.dp),
                colorFilter = ColorFilter.tint(WidgetPalette.onSurfaceVariant),
            )
            Box(modifier = GlanceModifier.size(6.dp).background(WidgetPalette.habit(habitColor)).cornerRadius(3.dp)) {}
        }
    }
}

@Composable
internal fun WidgetAddButton(
    modifier: GlanceModifier = GlanceModifier,
    habitColor: HabitColor,
    action: Action,
    label: String,
    sizeDp: Int = 34,
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .background(WidgetPalette.habit(habitColor))
            .cornerRadius(9.dp)
            .clickable(action)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_add),
            contentDescription = null,
            modifier = GlanceModifier.size((sizeDp - 14).coerceAtLeast(12).dp),
            colorFilter = ColorFilter.tint(WidgetPalette.onHabit(habitColor)),
        )
    }
}
