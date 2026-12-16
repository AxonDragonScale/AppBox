package com.axondragonscale.respire.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.abbreviated
import com.axondragonscale.commons.combine
import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.commons.minuteClock
import com.axondragonscale.commons.now
import com.axondragonscale.respire.database.entity.PracticeLog
import com.axondragonscale.respire.database.entity.WaterLog
import com.axondragonscale.respire.model.DayPlan
import com.axondragonscale.respire.model.Mode
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.PracticeOutcome
import com.axondragonscale.respire.model.ReminderSlot
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.permission.ReminderPermission
import com.axondragonscale.respire.permission.ReminderPermissions
import com.axondragonscale.respire.repository.PracticeRepository
import com.axondragonscale.respire.repository.RespirePrefsRepository
import com.axondragonscale.respire.repository.WaterRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/**
 * The day as it stands: the clock, the settings, today's logs and the two things the app can be
 * silent about (the notification grant and a glass waiting to be undone). Everything the screen
 * shows is derived from those, so nothing goes stale while it is open.
 */
class TodayVM(
    private val prefsRepository: RespirePrefsRepository,
    private val waterRepository: WaterRepository,
    private val practiceRepository: PracticeRepository,
    private val permissions: ReminderPermissions,
) : ViewModel() {

    // region State

    private val granted = MutableStateFlow(readGrants())
    private val notice = MutableStateFlow<LogNotice?>(null)
    private val clock: StateFlow<LocalDateTime> =
        minuteClock().stateIn(viewModelScope, SharingStarted.Eagerly, LocalDateTime.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dayLogs = clock
        .map { it.date }
        .distinctUntilChanged()
        .flatMapLatest { date ->
            combine(
                waterRepository.observeDay(date),
                practiceRepository.observeDay(date),
                ::DayLogs,
            )
        }

    val uiState: StateFlow<TodayUiState> = combine(
        clock,
        prefsRepository.settings,
        dayLogs,
        prefsRepository.notificationsAsked,
        granted,
        notice,
    ) { now, settings, logs, asked, grants, pending ->
        state(now, settings, logs, asked, grants, pending)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        // The app's own defaults, so the first frame is already a real day rather than an empty one.
        state(LocalDateTime.now(), RespireSettings(), DayLogs(), false, granted.value, null),
    )

    // endregion

    // region Event Handling

    fun onEvent(event: TodayUiEvent): Any = when (event) {
        TodayUiEvent.Refresh -> granted.value = readGrants()
        TodayUiEvent.AllowNotifications -> Unit // The system surface is opened in Compose.
        TodayUiEvent.NotificationsAsked -> markNotificationsAsked()
        is TodayUiEvent.QuickAdd -> log(event.amountMl)
        is TodayUiEvent.Undo -> undo(event.id)
        TodayUiEvent.DismissNotice -> notice.value = null
    }

    private fun readGrants(): Set<ReminderPermission> =
        ReminderPermission.entries.filter { permissions.isGranted(it) }.toSet()

    private fun markNotificationsAsked() = viewModelScope.launch {
        prefsRepository.setNotificationsAsked()
    }

    private fun log(amountMl: Int) = viewModelScope.launch {
        notice.value = LogNotice(id = waterRepository.log(amountMl), amountMl = amountMl)
    }

    private fun undo(id: Long) = viewModelScope.launch {
        waterRepository.delete(id)
        notice.value = null
    }

    // endregion
}

private data class DayLogs(
    val water: List<WaterLog> = emptyList(),
    val practices: List<PracticeLog> = emptyList(),
)

private const val EYE_BREAK_COPY = "Look 20 feet away for 20 seconds"

private fun state(
    now: LocalDateTime,
    settings: RespireSettings,
    logs: DayLogs,
    notificationsAsked: Boolean,
    granted: Set<ReminderPermission>,
    notice: LogNotice?,
): TodayUiState {
    val plan = DayPlan(settings)
    val totalMl = logs.water.sumOf { it.amountMl }

    return TodayUiState(
        pill = pill(plan.modeAt(now), plan.nextAfter(now), now.date),
        banner = if (ReminderPermission.Notifications in granted) null else TodayBanner.NotificationsOff,
        water = HydrationUi(
            total = volume(totalMl),
            goal = "Goal ${volume(settings.waterGoalMl)}",
            progress = if (settings.waterGoalMl > 0) totalMl.toFloat() / settings.waterGoalMl else 0f,
            quickAdds = settings.quickAddMl,
        ),
        practices = cards(plan, now, logs.practices),
        notificationsAsked = notificationsAsked,
        notice = notice,
    )
}

/** The header line: the mode now, then the next reminder, with its weekday once it is not today. */
private fun pill(mode: Mode?, next: ReminderSlot?, today: LocalDate): String {
    val label = mode?.label ?: "Off"
    val slot = next ?: return label
    val time = slot.at.time.formatHourMinute()
    val at = if (slot.at.date == today) time else "${slot.at.dayOfWeek.abbreviated} $time"
    return "$label · next $at"
}

private fun cards(
    plan: DayPlan,
    now: LocalDateTime,
    logs: List<PracticeLog>,
): List<PracticeUi> {
    val done = logs.filter { it.outcome == PracticeOutcome.DONE }
    return PracticeKind.entries.map { kind ->
        when (kind) {
            PracticeKind.EYE_BREAK -> prompted(plan, now, kind, done) { EYE_BREAK_COPY }
            PracticeKind.DESK_BODY -> prompted(plan, now, kind, done) { index ->
                val routine = plan.deskRoutine(index)
                "${routine.label}, ${routine.seconds} s"
            }
            PracticeKind.BREATHING -> breathing(plan, now, done)
            PracticeKind.WIND_DOWN -> windDown(plan, now, done)
        }
    }
}

/** A practice on a rhythm in its window: answered slots against the ones already due. */
private fun prompted(
    plan: DayPlan,
    now: LocalDateTime,
    kind: PracticeKind,
    done: List<PracticeLog>,
    instruction: (slotIndex: Int) -> String,
): PracticeUi {
    val slots = plan.slotsOn(now.date, kind)
    val next = slots.indexOfFirst { it > now }
    val due = slots.count { it <= now }
    val answered = done.count { it.kind == kind }
    val shown = if (next >= 0) next else slots.lastIndex.coerceAtLeast(0)

    return PracticeUi(
        kind = kind,
        count = "$answered of $due",
        meta = if (next >= 0) {
            "Next ${slots[next].time.formatHourMinute()} · ${instruction(shown)}"
        } else {
            instruction(shown)
        },
        progress = if (due > 0) answered.toFloat() / due else 0f,
        done = due > 0 && answered >= due,
    )
}

private fun breathing(plan: DayPlan, now: LocalDateTime, done: List<PracticeLog>): PracticeUi {
    val slot = plan.slotsOn(now.date, PracticeKind.BREATHING).firstOrNull()
    val sessions = done.filter { it.kind == PracticeKind.BREATHING }
    val last = sessions.maxByOrNull { it.at }
    val minutes = sessions.sumOf { it.seconds } / 60
    val meta = buildList {
        slot?.let { add("At ${it.time.formatHourMinute()}") }
        last?.let { add("Last: ${lastLabel(it)}") }
    }.joinToString(" · ").ifEmpty { "Not scheduled" }

    return PracticeUi(
        kind = PracticeKind.BREATHING,
        count = if (minutes > 0) "$minutes min" else "",
        meta = meta,
        progress = if (sessions.isNotEmpty()) 1f else 0f,
        done = sessions.isNotEmpty(),
    )
}

private fun lastLabel(log: PracticeLog): String {
    val length = "${log.seconds / 60} min"
    return if (log.detail.isEmpty()) length else "${log.detail} · $length"
}

private fun windDown(plan: DayPlan, now: LocalDateTime, done: List<PracticeLog>): PracticeUi {
    val slot = plan.slotsOn(now.date, PracticeKind.WIND_DOWN).firstOrNull()
    val finished = done.any { it.kind == PracticeKind.WIND_DOWN }
    return PracticeUi(
        kind = PracticeKind.WIND_DOWN,
        count = slot?.time?.formatHourMinute().orEmpty(),
        meta = if (slot != null) "3 steps · breathe, neck, dim the lights" else "Not scheduled",
        progress = if (finished) 1f else 0f,
        done = finished,
    )
}

/** Volumes read in litres once they pass one: "1.4 L", "1.25 L", "250 ml". */
private fun volume(ml: Int): String {
    if (ml < 1000) return "$ml ml"
    val fraction = (ml % 1000).toString().padStart(3, '0').trimEnd('0')
    return if (fraction.isEmpty()) "${ml / 1000}.0 L" else "${ml / 1000}.$fraction L"
}
