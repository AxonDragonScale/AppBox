package com.axondragonscale.respire.ui.settings.schedule

import com.axondragonscale.respire.model.Weekday
import kotlinx.datetime.LocalTime

sealed interface ScheduleEditorUiEvent {
    data class ToggleDay(val day: Weekday) : ScheduleEditorUiEvent
    data class RemindersChange(val day: Weekday, val enabled: Boolean) : ScheduleEditorUiEvent
    data class OpenStart(val day: Weekday) : ScheduleEditorUiEvent
    data class OpenEnd(val day: Weekday) : ScheduleEditorUiEvent
    data object DismissPicker : ScheduleEditorUiEvent
    data class SetPickedTime(val time: LocalTime) : ScheduleEditorUiEvent
    data object OpenCopy : ScheduleEditorUiEvent
    data class ToggleCopyTarget(val day: Weekday) : ScheduleEditorUiEvent
    data object CopyAll : ScheduleEditorUiEvent
    data object CopyCancel : ScheduleEditorUiEvent
    data object CopyConfirm : ScheduleEditorUiEvent
    data object RequestBack : ScheduleEditorUiEvent
    data object ShowDiscard : ScheduleEditorUiEvent
    data object KeepEditing : ScheduleEditorUiEvent
    data object Discard : ScheduleEditorUiEvent
    data object Save : ScheduleEditorUiEvent
}

sealed interface ScheduleEditorUiEffect {
    data object Saved : ScheduleEditorUiEffect
}
