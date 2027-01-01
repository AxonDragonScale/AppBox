package com.axondragonscale.respire.ui.history

import com.axondragonscale.respire.model.PracticeKind
import kotlinx.datetime.LocalDate

data class WaterEntryUi(
    val id: Long,
    val time: String,
    val amount: String,
    val amountMl: Int,
)

data class PracticeEntryUi(
    val kind: PracticeKind,
    val label: String,
    val detail: String,
    val logIds: List<Long>,
)

sealed interface HistoryDaySheet {
    data object None : HistoryDaySheet
    data object AddWater : HistoryDaySheet
    data class EditWater(val id: Long, val amountMl: Int, val time: String) : HistoryDaySheet
    data class DeleteWater(val id: Long) : HistoryDaySheet
    data class DeletePractice(val kind: PracticeKind, val logIds: List<Long>) : HistoryDaySheet
    data object DeleteDay : HistoryDaySheet
}

data class HistoryDayUiState(
    val date: LocalDate,
    val title: String,
    val loaded: Boolean = false,
    val waterTotal: String? = null,
    val water: List<WaterEntryUi> = emptyList(),
    val practices: List<PracticeEntryUi> = emptyList(),
    val sheet: HistoryDaySheet = HistoryDaySheet.None,
)
