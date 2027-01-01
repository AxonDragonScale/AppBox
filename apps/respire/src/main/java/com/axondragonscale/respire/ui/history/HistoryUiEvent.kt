package com.axondragonscale.respire.ui.history

import kotlinx.datetime.LocalDate

sealed interface HistoryUiEvent {
    data class OpenDay(val date: LocalDate) : HistoryUiEvent
    data object GoToNow : HistoryUiEvent
}
