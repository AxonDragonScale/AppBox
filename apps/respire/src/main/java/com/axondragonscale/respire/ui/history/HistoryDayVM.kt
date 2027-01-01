package com.axondragonscale.respire.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.TIMEZONE
import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.commons.today
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.PracticeOutcome
import com.axondragonscale.respire.repository.PracticeRepository
import com.axondragonscale.respire.repository.RespirePrefsRepository
import com.axondragonscale.respire.repository.WaterRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class HistoryDayVM(
    private val date: LocalDate,
    private val prefsRepository: RespirePrefsRepository,
    private val waterRepository: WaterRepository,
    private val practiceRepository: PracticeRepository,
) : ViewModel() {

    // region State

    private val sheet = MutableStateFlow<HistoryDaySheet>(HistoryDaySheet.None)

    private val uiEffectChannel = Channel<HistoryDayUiEffect>(Channel.BUFFERED)
    val uiEffect = uiEffectChannel.receiveAsFlow().flowOn(Dispatchers.Main.immediate)

    val uiState: StateFlow<HistoryDayUiState> = combine(
        prefsRepository.settings,
        waterRepository.observeDay(date),
        practiceRepository.observeDay(date),
        sheet,
    ) { settings, water, practice, activeSheet ->
        val title = formatDayTitle(date)
        val waterEntries = water.sortedBy { it.at }.map { log ->
            WaterEntryUi(
                id = log.id,
                time = log.at.toLocalDateTime(TIMEZONE).time.formatHourMinute(),
                amount = "${log.amountMl}\u00A0ml",
                amountMl = log.amountMl,
            )
        }
        val summaries = recordedPractices(date, practice, settings)
        val practiceEntries = summaries.map { summary ->
            PracticeEntryUi(
                kind = summary.kind,
                label = summary.kind.historyLabel(),
                detail = summary.detailValue,
                logIds = practice
                    .filter { it.kind == summary.kind && it.outcome == PracticeOutcome.DONE }
                    .map { it.id },
            )
        }
        HistoryDayUiState(
            date = date,
            title = title,
            loaded = true,
            waterTotal = if (waterEntries.isEmpty()) null else {
                formatWaterOfGoal(waterEntries.sumOf { it.amountMl }, settings.waterGoalMl)
            },
            water = waterEntries,
            practices = practiceEntries,
            sheet = activeSheet,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        HistoryDayUiState(date = date, title = formatDayTitle(date)),
    )

    // endregion

    // region Event Handling

    fun onEvent(event: HistoryDayUiEvent): Any = when (event) {
        HistoryDayUiEvent.AddWater -> sheet.value = HistoryDaySheet.AddWater
        is HistoryDayUiEvent.EditWater ->
            sheet.value = HistoryDaySheet.EditWater(event.id, event.amountMl, event.time)
        is HistoryDayUiEvent.DeleteWater -> sheet.value = HistoryDaySheet.DeleteWater(event.id)
        is HistoryDayUiEvent.DeletePractice ->
            sheet.value = HistoryDaySheet.DeletePractice(event.kind, event.logIds)
        HistoryDayUiEvent.DeleteDay -> sheet.value = HistoryDaySheet.DeleteDay
        HistoryDayUiEvent.DismissSheet -> sheet.value = HistoryDaySheet.None
        is HistoryDayUiEvent.ConfirmAddWater -> addWater(event.amountMl)
        is HistoryDayUiEvent.ConfirmEditWater -> editWater(event.id, event.amountMl)
        is HistoryDayUiEvent.ConfirmDeleteWater -> deleteWater(event.id)
        is HistoryDayUiEvent.ConfirmDeletePractice -> deletePractice(event.logIds)
        HistoryDayUiEvent.ConfirmDeleteDay -> deleteDay()
    }

    private fun addWater(amountMl: Int) = viewModelScope.launch {
        waterRepository.logAt(amountMl, instantForDate())
        sheet.value = HistoryDaySheet.None
    }

    private fun editWater(id: Long, amountMl: Int) = viewModelScope.launch {
        waterRepository.editAmount(id, amountMl)
        sheet.value = HistoryDaySheet.None
    }

    private fun deleteWater(id: Long) = viewModelScope.launch {
        waterRepository.delete(id)
        sheet.value = HistoryDaySheet.None
    }

    private fun deletePractice(logIds: List<Long>) = viewModelScope.launch {
        logIds.forEach { practiceRepository.delete(it) }
        sheet.value = HistoryDaySheet.None
    }

    private fun deleteDay() = viewModelScope.launch {
        val water = waterRepository.observeDay(date).first()
        val practice = practiceRepository.observeDay(date).first()
        water.forEach { waterRepository.delete(it.id) }
        practice.forEach { practiceRepository.delete(it.id) }
        sheet.value = HistoryDaySheet.None
        uiEffectChannel.send(HistoryDayUiEffect.NavigateBack)
    }

    /** Today's added glass lands now; a past day's lands at local noon so it sits inside that day. */
    private fun instantForDate() = if (date == LocalDate.today()) {
        Clock.System.now()
    } else {
        LocalDateTime(date, LocalTime(12, 0)).toInstant(TIMEZONE)
    }

    // endregion
}
