package com.axondragonscale.limitless.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.axondragonscale.limitless.database.entity.RecordEntity
import com.axondragonscale.limitless.repository.LimitlessRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.time.Clock

/**
 * Widget quick-record action: one tap adds one record at the current time.
 */
class QuickRecordAction : ActionCallback, KoinComponent {

    companion object {
        val habitIdKey = ActionParameters.Key<Long>("widget_habit_id")
    }

    private val repository: LimitlessRepository by inject()
    private val widgetUpdater: WidgetUpdater by inject()

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val habitId = parameters[habitIdKey] ?: return
        withContext(Dispatchers.IO) {
            // Skip writes for a habit deleted while the widget still references it.
            repository.getHabit(habitId) ?: return@withContext
            repository.saveRecord(
                RecordEntity(
                    habitId = habitId,
                    timestamp = Clock.System.now().toEpochMilliseconds(),
                    message = "",
                )
            )
            widgetUpdater.updateAllAndAwait()
        }
    }
}
