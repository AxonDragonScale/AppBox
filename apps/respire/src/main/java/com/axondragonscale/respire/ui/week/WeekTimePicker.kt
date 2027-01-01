package com.axondragonscale.respire.ui.week

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.axondragonscale.respire.model.Timetable
import com.axondragonscale.respire.ui.component.sheet.TimePickerMode
import com.axondragonscale.respire.ui.component.sheet.TimePickerSheet
import kotlinx.datetime.LocalTime

/**
 * The shared draft 24-hour picker over a week day editor: one origin title, Cancel / Set, and no
 * support line or 24-hour note.
 */
@Composable
fun WeekTimePicker(
    modifier: Modifier = Modifier,
    target: TimePickerTarget,
    timetable: Timetable,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    TimePickerSheet(
        modifier = modifier,
        title = target.title(timetable),
        initialTime = timetable.boundTime(target),
        mode = TimePickerMode.Draft,
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}
