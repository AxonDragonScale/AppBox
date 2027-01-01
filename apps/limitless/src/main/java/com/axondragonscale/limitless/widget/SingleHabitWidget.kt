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
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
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
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.axondragonscale.commons.formatShort
import com.axondragonscale.commons.today
import com.axondragonscale.limitless.R
import com.axondragonscale.limitless.model.GoalStatus
import com.axondragonscale.limitless.model.GoalType
import com.axondragonscale.limitless.model.HabitColor
import com.axondragonscale.limitless.model.computeStreakCounts
import com.axondragonscale.limitless.repository.LimitlessRepository
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private data class HabitDayWidgetItem(
    val date: LocalDate,
    val count: Int,
    val isToday: Boolean,
)

private sealed interface SingleHabitWidgetState {
    val appWidgetId: Int

    data class Unconfigured(override val appWidgetId: Int) : SingleHabitWidgetState
    data class MissingHabit(override val appWidgetId: Int) : SingleHabitWidgetState
    data class Loaded(
        override val appWidgetId: Int,
        val habitId: Long,
        val name: String,
        val color: HabitColor,
        val todayCount: Int,
        val days: List<HabitDayWidgetItem>,
        val currentStreak: Int,
        val dailyGoal: GoalStatus?,
    ) : SingleHabitWidgetState
}

private enum class SingleHabitLayout { Compact, Wide, Large }

class SingleHabitWidget : GlanceAppWidget(), KoinComponent {

    override val sizeMode: SizeMode = SizeMode.Exact

    private val repository: LimitlessRepository by inject()

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = getAppWidgetState<Preferences>(context, PreferencesGlanceStateDefinition, id)
        val config = prefs.toWidgetConfig()
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val today = LocalDate.today()

        val state = if (config.habitId == null) {
            SingleHabitWidgetState.Unconfigured(appWidgetId)
        } else {
            val habit = repository.getHabit(config.habitId)
            if (habit == null) {
                SingleHabitWidgetState.MissingHabit(appWidgetId)
            } else {
                val startDate = today.minus(6, DateTimeUnit.DAY)
                val dayCounts = repository.getDayCountsForDateRangeOnce(habit.id, startDate, today)
                    .associate { it.date to it.count }
                val days = (6 downTo 0).map { daysAgo ->
                    val date = today.minus(daysAgo, DateTimeUnit.DAY)
                    HabitDayWidgetItem(
                        date = date,
                        count = dayCounts[date] ?: 0,
                        isToday = date == today,
                    )
                }
                val todayCount = dayCounts[today] ?: 0
                val activeDates = repository.getActiveDatesForHabitOnce(habit.id, today)
                val dailyGoal = repository.getGoalsForHabitOnce(habit.id)
                    .firstOrNull { it.type == GoalType.DAILY }
                    ?.let { GoalStatus(goal = it, current = todayCount) }
                SingleHabitWidgetState.Loaded(
                    appWidgetId = appWidgetId,
                    habitId = habit.id,
                    name = habit.name,
                    color = habit.color,
                    todayCount = todayCount,
                    days = days,
                    currentStreak = computeStreakCounts(activeDates, today).current,
                    dailyGoal = dailyGoal,
                )
            }
        }

        provideContent {
            currentState<Preferences>()
            SingleHabitWidgetContent(state = state)
        }
    }
}

@Composable
private fun SingleHabitWidgetContent(state: SingleHabitWidgetState) {
    val context = LocalContext.current
    val config = currentState<Preferences>().toWidgetConfig()
    val size = LocalSize.current

    when (state) {
        is SingleHabitWidgetState.Unconfigured,
        is SingleHabitWidgetState.MissingHabit -> {
            FallbackWidgetContent(
                context = context,
                appWidgetId = state.appWidgetId,
                title = if (state is SingleHabitWidgetState.MissingHabit) {
                    context.getString(R.string.widget_habit_removed)
                } else {
                    context.getString(R.string.widget_choose_habit)
                },
                body = context.getString(R.string.widget_tap_to_configure),
            )
        }
        is SingleHabitWidgetState.Loaded -> {
            val layout = when {
                size.width >= 190.dp && size.height >= 170.dp -> SingleHabitLayout.Large
                size.width >= 190.dp -> SingleHabitLayout.Wide
                else -> SingleHabitLayout.Compact
            }
            LoadedHabitWidgetContent(
                context = context,
                state = state,
                config = config,
                layout = layout,
                size = size,
            )
        }
    }
}

@Composable
private fun FallbackWidgetContent(
    context: Context,
    appWidgetId: Int,
    title: String,
    body: String,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetPalette.surface)
            .clickable(openConfigAction(context, appWidgetId))
            .semantics { contentDescription = context.getString(R.string.widget_configure_a11y) }
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = TextStyle(
                    color = WidgetPalette.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 2,
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = body,
                style = TextStyle(
                    color = WidgetPalette.onSurfaceVariant,
                    fontSize = 11.sp,
                ),
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun LoadedHabitWidgetContent(
    context: Context,
    state: SingleHabitWidgetState.Loaded,
    config: WidgetConfig,
    layout: SingleHabitLayout,
    size: DpSize,
) {
    val displayName = state.name
    val recordLabel = when (config.recordBehavior) {
        WidgetRecordBehavior.QUICK_RECORD -> context.getString(R.string.widget_record_habit, displayName)
        WidgetRecordBehavior.OPEN_SHEET -> context.getString(R.string.widget_open_sheet_habit, displayName)
    }
    val rootDescription = context.getString(R.string.widget_open_habit_named, state.name)

    val rootModifier = GlanceModifier
        .fillMaxSize()
        .background(WidgetPalette.surface)
        .clickable(openHabitAction(context, state.habitId))
        .semantics { contentDescription = rootDescription }

    when (layout) {
        SingleHabitLayout.Compact -> CompactLoadedLayout(
            context = context,
            state = state,
            displayName = displayName,
            recordLabel = recordLabel,
            config = config,
            modifier = rootModifier,
        )
        SingleHabitLayout.Wide -> WideLoadedLayout(
            context = context,
            state = state,
            displayName = displayName,
            recordLabel = recordLabel,
            config = config,
            modifier = rootModifier,
        )
        SingleHabitLayout.Large -> LargeLoadedLayout(
            context = context,
            state = state,
            displayName = displayName,
            recordLabel = recordLabel,
            config = config,
            modifier = rootModifier,
        )
    }
}

@Composable
private fun CompactLoadedLayout(
    context: Context,
    state: SingleHabitWidgetState.Loaded,
    displayName: String,
    recordLabel: String,
    config: WidgetConfig,
    modifier: GlanceModifier,
) {
    Column(modifier = modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
        HabitHeader(
            context = context,
            state = state,
            displayName = displayName,
            recordLabel = recordLabel,
            config = config,
            compact = true,
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Text(
            text = todayCountLabel(context, state.todayCount),
            style = TextStyle(
                color = if (state.todayCount > 0) WidgetPalette.onSurface else WidgetPalette.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = if (state.todayCount > 0) FontWeight.Medium else FontWeight.Normal,
            ),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(5.dp))
        SevenDayStrip(
            context = context,
            state = state,
            cellHeight = 30.dp,
            compact = true,
        )
    }
}

@Composable
private fun WideLoadedLayout(
    context: Context,
    state: SingleHabitWidgetState.Loaded,
    displayName: String,
    recordLabel: String,
    config: WidgetConfig,
    modifier: GlanceModifier,
) {
    Column(modifier = modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
        HabitHeader(
            context = context,
            state = state,
            displayName = displayName,
            recordLabel = recordLabel,
            config = config,
            compact = false,
        )
        Spacer(modifier = GlanceModifier.height(2.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = todayCountLabel(context, state.todayCount),
                style = TextStyle(
                    color = if (state.todayCount > 0) WidgetPalette.onSurface else WidgetPalette.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = if (state.todayCount > 0) FontWeight.Medium else FontWeight.Normal,
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = streakLabel(context, state.currentStreak),
                style = TextStyle(
                    color = WidgetPalette.onSurfaceVariant,
                    fontSize = 10.sp,
                ),
                maxLines = 1,
            )
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        SevenDayStrip(
            context = context,
            state = state,
            cellHeight = 32.dp,
            compact = false,
        )
    }
}

@Composable
private fun LargeLoadedLayout(
    context: Context,
    state: SingleHabitWidgetState.Loaded,
    displayName: String,
    recordLabel: String,
    config: WidgetConfig,
    modifier: GlanceModifier,
) {
    Column(modifier = modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
        HabitHeader(
            context = context,
            state = state,
            displayName = displayName,
            recordLabel = recordLabel,
            config = config,
            compact = false,
        )
        Spacer(modifier = GlanceModifier.height(5.dp))
        Text(
            text = todayCountLabel(context, state.todayCount),
            style = TextStyle(
                color = if (state.todayCount > 0) WidgetPalette.onSurface else WidgetPalette.onSurfaceVariant,
                fontSize = 15.sp,
                fontWeight = if (state.todayCount > 0) FontWeight.Bold else FontWeight.Normal,
            ),
            maxLines = 1,
        )

        state.dailyGoal?.let { goal ->
            Spacer(modifier = GlanceModifier.height(8.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = context.getString(R.string.widget_daily_goal),
                    modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(
                        color = WidgetPalette.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = "${goal.current} / ${goal.goal.target}",
                    style = TextStyle(
                        color = WidgetPalette.onSurface,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
            LinearProgressIndicator(
                progress = goal.progress.coerceIn(0f, 1f),
                modifier = GlanceModifier.fillMaxWidth().height(5.dp),
                color = WidgetPalette.habit(state.color),
                backgroundColor = WidgetPalette.surfaceVariant,
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))
        SevenDayStrip(
            context = context,
            state = state,
            cellHeight = 46.dp,
            compact = false,
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.widget_current_streak),
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = WidgetPalette.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
            Text(
                text = streakLabel(context, state.currentStreak),
                style = TextStyle(
                    color = WidgetPalette.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HabitHeader(
    context: Context,
    state: SingleHabitWidgetState.Loaded,
    displayName: String,
    recordLabel: String,
    config: WidgetConfig,
    compact: Boolean,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .width(4.dp)
                .height(if (compact) 16.dp else 20.dp)
                .background(WidgetPalette.habit(state.color))
                .cornerRadius(2.dp),
        ) {}
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
            text = displayName,
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(
                color = WidgetPalette.onSurface,
                fontSize = if (compact) 13.sp else 15.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.width(4.dp))
        WidgetAddButton(
            habitColor = state.color,
            action = recordHabitAction(context, state.habitId, config.recordBehavior),
            label = recordLabel,
            sizeDp = if (compact) 30 else 34,
        )
    }
}

@Composable
private fun SevenDayStrip(
    context: Context,
    state: SingleHabitWidgetState.Loaded,
    cellHeight: Dp,
    compact: Boolean,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        state.days.forEach { day ->
            DayCell(
                context = context,
                habitId = state.habitId,
                color = state.color,
                day = day,
                cellHeight = cellHeight,
                compact = compact,
                modifier = GlanceModifier.defaultWeight(),
            )
        }
    }
}

@Composable
private fun DayCell(
    context: Context,
    habitId: Long,
    color: HabitColor,
    day: HabitDayWidgetItem,
    cellHeight: Dp,
    compact: Boolean,
    modifier: GlanceModifier = GlanceModifier,
) {
    val hasActivity = day.count > 0
    val description = if (day.isToday) {
        buildString {
            append(day.date.formatShort())
            append(", ")
            append(
                context.resources.getQuantityString(
                    R.plurals.widget_records_today,
                    day.count,
                    day.count,
                )
            )
            append(", ")
            append(context.getString(R.string.widget_today_label))
        }
    } else {
        context.resources.getQuantityString(
            R.plurals.widget_records_on_date,
            day.count,
            day.count,
            day.date.formatShort(),
        )
    }
    val dayLetter = day.date.dayOfWeek.name.take(1).uppercase()
    val countLabel = when {
        !hasActivity -> "–"
        day.count > 9 -> "9+"
        else -> day.count.toString()
    }

    Column(
        modifier = modifier
            .padding(horizontal = 1.dp)
            .height(cellHeight)
            .background(if (hasActivity) WidgetPalette.habit(color) else WidgetPalette.surfaceVariant)
            .cornerRadius(6.dp)
            .clickable(openHabitDayAction(context, habitId, day.date))
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = dayLetter,
            style = TextStyle(
                color = if (hasActivity) WidgetPalette.onHabit(color) else WidgetPalette.onSurfaceVariant,
                fontSize = if (compact) 9.sp else 10.sp,
                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
            ),
            maxLines = 1,
        )
        Text(
            text = countLabel,
            style = TextStyle(
                color = if (hasActivity) WidgetPalette.onHabit(color) else WidgetPalette.onSurfaceVariant,
                fontSize = if (compact) 8.sp else 10.sp,
                fontWeight = if (hasActivity) FontWeight.Bold else FontWeight.Normal,
            ),
            maxLines = 1,
        )
    }
}

private fun todayCountLabel(context: Context, count: Int): String = if (count == 0) {
    context.getString(R.string.widget_no_activity)
} else {
    context.resources.getQuantityString(R.plurals.widget_times, count, count)
}

private fun streakLabel(context: Context, streak: Int): String = if (streak == 0) {
    context.getString(R.string.widget_no_streak)
} else {
    context.resources.getQuantityString(R.plurals.widget_day_streak, streak, streak)
}
