package com.axondragonscale.respire.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.today
import com.axondragonscale.respire.database.entity.PracticeLog
import com.axondragonscale.respire.database.entity.WaterLog
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.repository.PracticeRepository
import com.axondragonscale.respire.repository.RespirePrefsRepository
import com.axondragonscale.respire.repository.WaterRepository
import com.axondragonscale.respire.ui.component.ObjectKind
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate

class HistoryVM(
    prefsRepository: RespirePrefsRepository,
    waterRepository: WaterRepository,
    practiceRepository: PracticeRepository,
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = combine(
        prefsRepository.settings,
        waterRepository.observeAll(),
        practiceRepository.observeAll(),
    ) { settings, water, practice ->
        buildHistory(settings, water, practice, LocalDate.today())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun onEvent(event: HistoryUiEvent): Any = when (event) {
        is HistoryUiEvent.OpenDay, HistoryUiEvent.GoToNow -> Unit // Handled in Compose
    }
}

private fun buildHistory(
    settings: RespireSettings,
    water: List<WaterLog>,
    practice: List<PracticeLog>,
    today: LocalDate,
): HistoryUiState {
    val dates = historyDates(today, water, practice)
    val waterByDate = water.groupBy(::localDateOf)
    val practiceByDate = practice.groupBy(::localDateOf)

    val days = dates.map { date ->
        val waterLogs = waterByDate[date].orEmpty()
        val practiceLogs = practiceByDate[date].orEmpty()
        val metrics = buildList {
            if (waterLogs.isNotEmpty()) {
                val total = waterLogs.sumOf { it.amountMl }
                add(
                    HistoryMetricUi(
                        label = WATER_LABEL,
                        value = formatWaterOfGoal(total, settings.waterGoalMl),
                        glyph = ObjectKind.Glass,
                    ),
                )
            }
            recordedPractices(date, practiceLogs, settings).forEach { summary ->
                add(
                    HistoryMetricUi(
                        label = summary.kind.historyLabel(),
                        value = summary.historyValue,
                        glyph = summary.kind.historyGlyph(),
                    ),
                )
            }
        }
        HistoryDayUi(
            date = date,
            title = formatDayTitle(date),
            recorded = metrics.isNotEmpty(),
            metrics = metrics,
        )
    }
    return HistoryUiState(loaded = true, days = days)
}

internal fun PracticeKind.historyGlyph(): ObjectKind = when (this) {
    PracticeKind.HYDRATION -> ObjectKind.Glass
    PracticeKind.EYE_BREAK -> ObjectKind.Window
    PracticeKind.DESK_BODY -> ObjectKind.Figure
    PracticeKind.BREATHING -> ObjectKind.Lantern
    PracticeKind.WIND_DOWN -> ObjectKind.Lamp
}
