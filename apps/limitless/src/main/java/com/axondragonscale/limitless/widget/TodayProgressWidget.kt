package com.axondragonscale.limitless.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.axondragonscale.commons.today
import com.axondragonscale.limitless.R
import com.axondragonscale.limitless.model.HabitColor
import com.axondragonscale.limitless.repository.LimitlessRepository
import kotlinx.datetime.LocalDate
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private data class TodayHabitRow(
    val habitId: Long,
    val name: String,
    val color: HabitColor,
    val count: Int,
    val isCompleted: Boolean,
)

private data class TodayProgressWidgetState(
    val completed: Int,
    val total: Int,
    val habits: List<TodayHabitRow>,
)

private enum class ProgressLayout { Compact, Wide, Large }

class TodayProgressWidget : GlanceAppWidget(), KoinComponent {

    override val sizeMode: SizeMode = SizeMode.Exact

    private val repository: LimitlessRepository by inject()

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.today()
        val habits = repository.getHabitsOnce()
        val countsByHabit = if (habits.isEmpty()) {
            emptyMap()
        } else {
            repository.getDayCountsForDateOnce(today).associate { it.habitId to it.count }
        }
        val rows = habits.map { habit ->
            val count = countsByHabit[habit.id] ?: 0
            TodayHabitRow(
                habitId = habit.id,
                name = habit.name,
                color = habit.color,
                count = count,
                isCompleted = count > 0,
            )
        }
        val state = TodayProgressWidgetState(
            completed = rows.count { it.isCompleted },
            total = habits.size,
            habits = rows,
        )

        provideContent {
            currentState<Preferences>()
            TodayProgressWidgetContent(state = state)
        }
    }
}

@Composable
private fun TodayProgressWidgetContent(state: TodayProgressWidgetState) {
    val context = LocalContext.current
    val config = currentState<Preferences>().toWidgetConfig()
    val size = LocalSize.current

    val layout = when {
        size.width >= 190.dp && size.height >= 170.dp -> ProgressLayout.Large
        size.width >= 190.dp -> ProgressLayout.Wide
        else -> ProgressLayout.Compact
    }

    val ordered = state.habits.sortedBy { if (it.isCompleted) 1 else 0 }
    val allDone = state.total > 0 && state.completed == state.total

    val rootModifier = GlanceModifier
        .fillMaxSize()
        .background(WidgetPalette.surface)
        .clickable(openHomeAction(context))
        .semantics { contentDescription = context.getString(R.string.widget_open_home) }

    if (state.total == 0) {
        Box(
            modifier = rootModifier.padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = context.getString(R.string.widget_no_habits_title),
                    style = TextStyle(
                        color = WidgetPalette.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(3.dp))
                Text(
                    text = context.getString(R.string.widget_no_habits_body),
                    style = TextStyle(
                        color = WidgetPalette.onSurfaceVariant,
                        fontSize = 11.sp,
                    ),
                    maxLines = 2,
                )
            }
        }
        return
    }

    when (layout) {
        ProgressLayout.Compact -> CompactProgressLayout(
            context = context,
            state = state,
            ordered = ordered,
            allDone = allDone,
            config = config,
            size = size,
            modifier = rootModifier,
        )
        ProgressLayout.Wide, ProgressLayout.Large -> WideProgressLayout(
            context = context,
            state = state,
            ordered = ordered,
            allDone = allDone,
            config = config,
            layout = layout,
            modifier = rootModifier,
        )
    }
}

@Composable
private fun CompactProgressLayout(
    context: Context,
    state: TodayProgressWidgetState,
    ordered: List<TodayHabitRow>,
    allDone: Boolean,
    config: WidgetConfig,
    size: DpSize,
    modifier: GlanceModifier,
) {
    val maxRows = when {
        size.height >= 170.dp -> 3
        size.height >= 130.dp -> 2
        else -> 1
    }
    val visible = ordered.take(maxRows)
    val overflow = ordered.size - visible.size
    val headerAction = openStatsAction(context)
    val progress = state.completed.toFloat() / state.total

    Column(modifier = modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(headerAction)
                .semantics {
                    contentDescription = context.getString(
                        R.string.widget_today_progress_a11y,
                        state.completed,
                        state.total,
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.widget_today_title),
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = WidgetPalette.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            Text(
                text = "${state.completed} / ${state.total}",
                style = TextStyle(
                    color = WidgetPalette.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }

        Spacer(modifier = GlanceModifier.height(4.dp))
        WidgetProgressBar(progress = progress)
        Spacer(modifier = GlanceModifier.height(3.dp))

        Column(modifier = GlanceModifier.fillMaxWidth()) {
            visible.forEach { row ->
                ProgressHabitRow(
                    context = context,
                    row = row,
                    config = config,
                    compact = true,
                    rowHeight = 34.dp,
                )
            }
        }

        val footer = when {
            allDone && overflow > 0 -> "${context.getString(R.string.widget_all_done)} · ${
                context.resources.getQuantityString(R.plurals.widget_more_habits, overflow, overflow)
            }"
            allDone -> context.getString(R.string.widget_all_done)
            overflow > 0 -> context.resources.getQuantityString(R.plurals.widget_more_habits, overflow, overflow)
            else -> null
        }
        if (footer != null) {
            val footerModifier = if (overflow > 0) {
                GlanceModifier
                    .fillMaxWidth()
                    .clickable(openStatsAction(context))
                    .semantics { contentDescription = context.getString(R.string.widget_open_stats) }
            } else {
                GlanceModifier.fillMaxWidth()
            }
            Text(
                modifier = footerModifier.padding(top = 2.dp),
                text = footer,
                style = TextStyle(
                    color = if (allDone) WidgetPalette.onSurface else WidgetPalette.onSurfaceVariant,
                    fontSize = 10.sp,
                    fontWeight = if (allDone) FontWeight.Bold else FontWeight.Normal,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WideProgressLayout(
    context: Context,
    state: TodayProgressWidgetState,
    ordered: List<TodayHabitRow>,
    allDone: Boolean,
    config: WidgetConfig,
    layout: ProgressLayout,
    modifier: GlanceModifier,
) {
    val large = layout == ProgressLayout.Large
    val padding = if (large) 12.dp else 10.dp
    val leftWidth = if (large) 92.dp else 76.dp
    val rowHeight = if (large) 38.dp else 36.dp
    val maxRows = if (large) 5 else 2
    val visible = ordered.take(maxRows)
    val overflow = ordered.size - visible.size
    val progress = state.completed.toFloat() / state.total

    Row(modifier = modifier.padding(padding), verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = GlanceModifier
                .width(leftWidth)
                .clickable(openStatsAction(context))
                .semantics { contentDescription = context.getString(R.string.widget_open_stats) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = context.getString(
                    if (large) R.string.widget_today_progress_title else R.string.widget_today_title
                ),
                style = TextStyle(
                    color = WidgetPalette.onSurfaceVariant,
                    fontSize = if (large) 11.sp else 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 2,
            )
            Spacer(modifier = GlanceModifier.height(3.dp))
            Text(
                text = "${state.completed} / ${state.total}",
                style = TextStyle(
                    color = WidgetPalette.onSurface,
                    fontSize = if (large) 24.sp else 20.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(5.dp))
            WidgetProgressBar(progress = progress)
            if (allDone) {
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = context.getString(R.string.widget_all_done),
                    style = TextStyle(
                        color = WidgetPalette.onSurface,
                        fontSize = if (large) 10.sp else 9.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 2,
                )
            }
        }

        Spacer(modifier = GlanceModifier.width(if (large) 10.dp else 8.dp))

        Column(modifier = GlanceModifier.defaultWeight().fillMaxSize()) {
            visible.forEach { row ->
                ProgressHabitRow(
                    context = context,
                    row = row,
                    config = config,
                    compact = false,
                    rowHeight = rowHeight,
                )
            }
            if (overflow > 0) {
                Text(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(openStatsAction(context))
                        .semantics { contentDescription = context.getString(R.string.widget_open_stats) }
                        .padding(top = 1.dp),
                    text = context.resources.getQuantityString(
                        R.plurals.widget_more_habits,
                        overflow,
                        overflow,
                    ),
                    style = TextStyle(
                        color = WidgetPalette.onSurfaceVariant,
                        fontSize = 10.sp,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WidgetProgressBar(progress: Float) {
    LinearProgressIndicator(
        progress = progress.coerceIn(0f, 1f),
        modifier = GlanceModifier.fillMaxWidth().height(4.dp),
        color = WidgetPalette.onSurface,
        backgroundColor = WidgetPalette.surfaceVariant,
    )
}

@Composable
private fun ProgressHabitRow(
    context: Context,
    row: TodayHabitRow,
    config: WidgetConfig,
    compact: Boolean,
    rowHeight: Dp,
) {
    val statusLabel = if (row.isCompleted) {
        context.getString(R.string.widget_status_completed)
    } else {
        context.getString(R.string.widget_status_pending)
    }
    val recordLabel = when (config.recordBehavior) {
        WidgetRecordBehavior.QUICK_RECORD -> context.getString(R.string.widget_record_habit, row.name)
        WidgetRecordBehavior.OPEN_SHEET -> context.getString(R.string.widget_open_sheet_habit, row.name)
    }
    val rowDescription = buildString {
        append(row.name)
        append(", ")
        append(statusLabel)
        if (row.count > 1) {
            append(", ")
            append(
                context.resources.getQuantityString(
                    R.plurals.widget_records_today,
                    row.count,
                    row.count,
                )
            )
        }
    }

    Row(
        modifier = GlanceModifier.fillMaxWidth().height(rowHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier
                .defaultWeight()
                .height(rowHeight)
                .clickable(openHabitAction(context, row.habitId))
                .semantics { contentDescription = rowDescription },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HabitStatusIndicator(
                isCompleted = row.isCompleted,
                habitColor = row.color,
            )
            Spacer(modifier = GlanceModifier.width(7.dp))
            Text(
                text = row.name,
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = if (row.isCompleted) WidgetPalette.onSurfaceVariant else WidgetPalette.onSurface,
                    fontSize = if (compact) 12.sp else 13.sp,
                    fontWeight = if (row.isCompleted) FontWeight.Normal else FontWeight.Medium,
                ),
                maxLines = 1,
            )
            if (row.count > 1 && !compact) {
                Spacer(modifier = GlanceModifier.width(4.dp))
                Text(
                    text = "×${row.count}",
                    style = TextStyle(
                        color = WidgetPalette.onSurfaceVariant,
                        fontSize = 10.sp,
                    ),
                    maxLines = 1,
                )
            }
            Spacer(modifier = GlanceModifier.width(4.dp))
        }

        WidgetAddButton(
            habitColor = row.color,
            action = recordHabitAction(context, row.habitId, config.recordBehavior),
            label = recordLabel,
            sizeDp = if (compact) 30 else 32,
        )
    }
}
