package com.axondragonscale.limitless.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.AndroidUiModes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.axondragonscale.commons.isDarkTheme
import com.axondragonscale.limitless.R
import com.axondragonscale.limitless.database.entity.HabitEntity
import com.axondragonscale.limitless.repository.AppPrefsRepository
import com.axondragonscale.limitless.repository.LimitlessRepository
import com.axondragonscale.limitless.ui.theme.LimitlessTheme
import com.axondragonscale.limitless.ui.theme.SystemBarsEffect
import com.axondragonscale.limitless.ui.theme.color
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.android.inject

/**
 * Shared configuration screen for both Limitless widgets. Returns the standard appwidget
 * result contract so the launcher can add or reconfigure the instance.
 */
class WidgetConfigActivity : ComponentActivity() {

    companion object {
        fun intent(context: Context, appWidgetId: Int): Intent =
            Intent(context, WidgetConfigActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    }

    private val appPrefsRepository: AppPrefsRepository by inject()
    private val repository: LimitlessRepository by inject()
    private val widgetUpdater: WidgetUpdater by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }

        setResult(RESULT_CANCELED)

        val isSingleHabit = AppWidgetManager.getInstance(this)
            .getAppWidgetInfo(appWidgetId)
            ?.provider
            ?.className == SingleHabitWidgetReceiver::class.java.name
        val glanceId = GlanceAppWidgetManager(this).getGlanceIdBy(appWidgetId)
        val initialUiMode = runBlocking { appPrefsRepository.uiMode.get() }

        setContent {
            val uiMode by appPrefsRepository.uiMode.flow.collectAsStateWithLifecycle(
                initialValue = initialUiMode,
            )
            val darkTheme = uiMode.isDarkTheme()
            SystemBarsEffect(darkTheme = darkTheme)
            LimitlessTheme(darkTheme = darkTheme) {
                WidgetConfigRoute(
                    appWidgetId = appWidgetId,
                    isSingleHabit = isSingleHabit,
                    loadState = {
                        val prefs = getAppWidgetState<Preferences>(
                            this,
                            PreferencesGlanceStateDefinition,
                            glanceId,
                        )
                        val habits = repository.getHabitsOnce()
                        WidgetConfigLoaded(
                            habits = habits,
                            config = prefs.toWidgetConfig(),
                        )
                    },
                    onSave = { config ->
                        lifecycleScope.launch {
                            try {
                                updateAppWidgetState(this@WidgetConfigActivity, glanceId) { prefs ->
                                    prefs.setWidgetConfig(config)
                                }
                                setResult(
                                    RESULT_OK,
                                    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                                )
                                widgetUpdater.updateAllAndAwait()
                            } finally {
                                finish()
                            }
                        }
                    },
                    onCancel = {
                        setResult(RESULT_CANCELED)
                        finish()
                    },
                )
            }
        }
    }
}

private data class WidgetConfigLoaded(
    val habits: List<HabitEntity>,
    val config: WidgetConfig,
)

@Composable
private fun WidgetConfigRoute(
    appWidgetId: Int,
    isSingleHabit: Boolean,
    loadState: suspend () -> WidgetConfigLoaded,
    onSave: (WidgetConfig) -> Unit,
    onCancel: () -> Unit,
) {
    var loaded by remember { mutableStateOf<WidgetConfigLoaded?>(null) }
    var selectedHabitId by remember { mutableStateOf<Long?>(null) }
    var recordBehavior by remember { mutableStateOf(WidgetRecordBehavior.QUICK_RECORD) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(appWidgetId, isSingleHabit) {
        val result = loadState()
        loaded = result
        selectedHabitId = result.config.habitId?.takeIf { storedId ->
            result.habits.any { it.id == storedId }
        }
        recordBehavior = result.config.recordBehavior
    }

    val state = loaded
    if (state == null) {
        Box(
            modifier = Modifier.fillMaxSize().systemBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    WidgetConfigScreen(
        isSingleHabit = isSingleHabit,
        habits = state.habits,
        selectedHabitId = selectedHabitId,
        recordBehavior = recordBehavior,
        isSaving = isSaving,
        onSelectHabit = { selectedHabitId = it },
        onRecordBehaviorChange = { recordBehavior = it },
        onSave = {
            isSaving = true
            onSave(
                WidgetConfig(
                    habitId = if (isSingleHabit) selectedHabitId else null,
                    recordBehavior = recordBehavior,
                )
            )
        },
        onCancel = onCancel,
    )
}

@Composable
private fun WidgetConfigScreen(
    modifier: Modifier = Modifier,
    isSingleHabit: Boolean,
    habits: List<HabitEntity>,
    selectedHabitId: Long?,
    recordBehavior: WidgetRecordBehavior,
    isSaving: Boolean,
    onSelectHabit: (Long) -> Unit = {},
    onRecordBehaviorChange: (WidgetRecordBehavior) -> Unit = {},
    onSave: () -> Unit = {},
    onCancel: () -> Unit = {},
) {
    val canSave = !isSaving && (!isSingleHabit || selectedHabitId != null)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = stringResource(
                    if (isSingleHabit) {
                        R.string.widget_config_title_single
                    } else {
                        R.string.widget_config_title_today
                    }
                ),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    if (isSingleHabit) {
                        R.string.widget_config_description_single
                    } else {
                        R.string.widget_config_description_today
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isSingleHabit) {
                    SectionCard(title = stringResource(R.string.widget_config_section_habit)) {
                        if (habits.isEmpty()) {
                            Text(
                                text = stringResource(R.string.widget_config_no_habits),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            habits.forEach { habit ->
                                HabitChoiceRow(
                                    habit = habit,
                                    selected = habit.id == selectedHabitId,
                                    onSelect = { onSelectHabit(habit.id) },
                                )
                            }
                        }
                    }
                }

                SectionCard(title = stringResource(R.string.widget_config_section_record_action)) {
                    ChoiceRow(
                        title = stringResource(R.string.widget_config_quick_record_title),
                        supporting = stringResource(R.string.widget_config_quick_record_supporting),
                        selected = recordBehavior == WidgetRecordBehavior.QUICK_RECORD,
                        onSelect = { onRecordBehaviorChange(WidgetRecordBehavior.QUICK_RECORD) },
                    )
                    ChoiceRow(
                        title = stringResource(R.string.widget_config_open_sheet_title),
                        supporting = stringResource(R.string.widget_config_open_sheet_supporting),
                        selected = recordBehavior == WidgetRecordBehavior.OPEN_SHEET,
                        onSelect = { onRecordBehaviorChange(WidgetRecordBehavior.OPEN_SHEET) },
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f).height(48.dp),
                    onClick = onCancel,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(stringResource(R.string.widget_config_cancel))
                }
                Button(
                    modifier = Modifier.weight(1f).height(48.dp),
                    onClick = onSave,
                    enabled = canSave,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(stringResource(R.string.widget_config_save))
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    modifier: Modifier = Modifier,
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun HabitChoiceRow(
    habit: HabitEntity,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(12.dp),
            shape = CircleShape,
            color = habit.color.color,
            content = {},
        )
        Spacer(modifier = Modifier.size(10.dp))
        Text(
            text = habit.name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
        RadioButton(selected = selected, onClick = onSelect)
    }
}

@Composable
private fun ChoiceRow(
    title: String,
    supporting: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        RadioButton(selected = selected, onClick = onSelect)
    }
}

// region Previews

@Preview(name = "Light — Single Habit", showBackground = true)
@Preview(name = "Dark — Single Habit", showBackground = true, uiMode = AndroidUiModes.UI_MODE_NIGHT_YES)
@Composable
private fun SingleHabitConfigPreview() {
    LimitlessTheme {
        WidgetConfigScreen(
            isSingleHabit = true,
            habits = listOf(
                HabitEntity(id = 1, name = "Meditation", description = "", color = com.axondragonscale.limitless.model.HabitColor.TEAL),
                HabitEntity(id = 2, name = "Reading", description = "", color = com.axondragonscale.limitless.model.HabitColor.BLUE),
            ),
            selectedHabitId = 1,
            recordBehavior = WidgetRecordBehavior.QUICK_RECORD,
            isSaving = false,
        )
    }
}

@Preview(name = "Light — Today", showBackground = true)
@Preview(name = "Dark — Today", showBackground = true, uiMode = AndroidUiModes.UI_MODE_NIGHT_YES)
@Composable
private fun TodayConfigPreview() {
    LimitlessTheme {
        WidgetConfigScreen(
            isSingleHabit = false,
            habits = emptyList(),
            selectedHabitId = null,
            recordBehavior = WidgetRecordBehavior.OPEN_SHEET,
            isSaving = false,
        )
    }
}

// endregion
