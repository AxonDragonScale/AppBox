package com.axondragonscale.respire.ui.history

import com.axondragonscale.respire.ui.component.ObjectKind
import kotlinx.datetime.LocalDate

data class HistoryMetricUi(
    val label: String,
    val value: String,
    val glyph: ObjectKind,
)

data class HistoryDayUi(
    val date: LocalDate,
    val title: String,
    val recorded: Boolean,
    val metrics: List<HistoryMetricUi> = emptyList(),
)

data class HistoryUiState(
    val loaded: Boolean = false,
    val days: List<HistoryDayUi> = emptyList(),
) {
    val isEmpty: Boolean get() = loaded && days.isEmpty()
}
