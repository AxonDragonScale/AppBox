package com.axondragonscale.respire.ui.settings.schedule

import com.axondragonscale.respire.model.Weekday
import kotlinx.datetime.LocalTime

sealed interface ScheduleEditorUiEvent {
    data class ToggleDay(val day: Weekday) : ScheduleEditorUiEvent
    data object OpenDefaultStart : ScheduleEditorUiEvent
    data object OpenDefaultEnd : ScheduleEditorUiEvent
    data class OpenStart(val day: Weekday) : ScheduleEditorUiEvent
    data class OpenEnd(val day: Weekday) : ScheduleEditorUiEvent
    data object DismissPicker : ScheduleEditorUiEvent
    data class SetPickedTime(val time: LocalTime) : ScheduleEditorUiEvent
    data class UseEveryDay(val day: Weekday) : ScheduleEditorUiEvent
    data object RequestBack : ScheduleEditorUiEvent
    data object ShowDiscard : ScheduleEditorUiEvent
    data object KeepEditing : ScheduleEditorUiEvent
    data object Discard : ScheduleEditorUiEvent
    data object Save : ScheduleEditorUiEvent
}

sealed interface ScheduleEditorUiEffect {
    data object Saved : ScheduleEditorUiEffect
}
