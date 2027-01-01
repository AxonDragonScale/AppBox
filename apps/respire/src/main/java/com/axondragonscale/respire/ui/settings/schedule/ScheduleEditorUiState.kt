package com.axondragonscale.respire.ui.settings.schedule

import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.ui.week.WeekEditorState
import kotlinx.datetime.LocalTime

data class ScheduleEditorUiState(
    val loaded: Boolean = false,
    val savedTimetable: Timetable = Timetable.Default,
    val windDownTime: LocalTime = LocalTime(21, 30),
    val week: WeekEditorState = WeekEditorState(),
    val showDiscard: Boolean = false,
) {
    val dirty: Boolean get() = week.timetable != savedTimetable
}
