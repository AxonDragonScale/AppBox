package com.axondragonscale.respire.ui.history

import com.axondragonscale.respire.model.PracticeKind

sealed interface HistoryDayUiEvent {
    data object AddWater : HistoryDayUiEvent
    data class EditWater(val id: Long, val amountMl: Int, val time: String) : HistoryDayUiEvent
    data class DeleteWater(val id: Long) : HistoryDayUiEvent
    data class DeletePractice(val kind: PracticeKind, val logIds: List<Long>) : HistoryDayUiEvent
    data object DeleteDay : HistoryDayUiEvent
    data object DismissSheet : HistoryDayUiEvent
    data class ConfirmAddWater(val amountMl: Int) : HistoryDayUiEvent
    data class ConfirmEditWater(val id: Long, val amountMl: Int) : HistoryDayUiEvent
    data class ConfirmDeleteWater(val id: Long) : HistoryDayUiEvent
    data class ConfirmDeletePractice(val logIds: List<Long>) : HistoryDayUiEvent
    data object ConfirmDeleteDay : HistoryDayUiEvent
}

sealed interface HistoryDayUiEffect {
    data object NavigateBack : HistoryDayUiEffect
}
