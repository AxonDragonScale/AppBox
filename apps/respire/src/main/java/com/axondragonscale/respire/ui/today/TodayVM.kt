package com.axondragonscale.respire.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.commons.TIMEZONE
import com.axondragonscale.commons.abbreviated
import com.axondragonscale.commons.combine
import com.axondragonscale.commons.formatHourMinute
import com.axondragonscale.commons.minuteClock
import com.axondragonscale.commons.now
import com.axondragonscale.respire.database.entity.PracticeLog
import com.axondragonscale.respire.database.entity.WaterLog
import com.axondragonscale.respire.model.BreathingTechnique
import com.axondragonscale.respire.model.CustomTechnique
import com.axondragonscale.respire.model.DayPlan
import com.axondragonscale.respire.model.DeskRoutine
import com.axondragonscale.respire.model.Mode
import com.axondragonscale.respire.model.PauseState
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.PracticeOutcome
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.permission.ReminderPermissionState
import com.axondragonscale.respire.permission.ReminderPermissions
import com.axondragonscale.respire.repository.PracticeRepository
import com.axondragonscale.respire.repository.RespirePrefsRepository
import com.axondragonscale.respire.repository.WaterRepository
import com.axondragonscale.respire.ui.practice.TechniqueTarget
import com.axondragonscale.respire.ui.practice.WaterLogRowUi
import com.axondragonscale.respire.ui.practice.formatVolume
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
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

class TodayVM(
    private val prefsRepository: RespirePrefsRepository,
    private val waterRepository: WaterRepository,
    private val practiceRepository: PracticeRepository,
    private val permissions: ReminderPermissions,
) : ViewModel() {

    // region State

    private val overlay = MutableStateFlow<NowOverlay>(NowOverlay.None)
    private val notice = MutableStateFlow<WaterNotice?>(null)
    private val permissionSnapshot = MutableStateFlow(
        PermissionSnapshot(
            state = permissions.state(),
            onDnd = permissions.isDoNotDisturbOn,
        ),
    )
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
        prefsRepository.pause,
        permissionSnapshot,
        prefsRepository.notificationsAsked,
        combine(overlay, notice) { currentOverlay, currentNotice -> OverlayNotice(currentOverlay, currentNotice) },
    ) { now, settings, logs, pause, grants, asked, overlayNotice ->
        buildTodayUiState(
            now = now,
            settings = settings,
            logs = logs,
            pause = pause,
            permissionState = grants.state,
            onDnd = grants.onDnd,
            overlay = overlayNotice.overlay,
            notice = overlayNotice.notice,
            notificationsAsked = asked,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        buildTodayUiState(
            now = LocalDateTime.now(),
            settings = RespireSettings(),
            logs = DayLogs(),
            pause = null,
            permissionState = permissionSnapshot.value.state,
            onDnd = permissionSnapshot.value.onDnd,
            overlay = NowOverlay.None,
            notice = null,
            notificationsAsked = false,
        ),
    )

    // endregion

    // region Event Handling

    fun onEvent(event: TodayUiEvent): Any = when (event) {
        is TodayUiEvent.OpenOverlay -> overlay.value = event.overlay
        TodayUiEvent.CloseOverlay -> closeOverlay()
        is TodayUiEvent.UpdateSettings -> updateSettings(event)
        is TodayUiEvent.SelectTechnique -> selectTechnique(event.target, event.technique)
        is TodayUiEvent.UpdateCustomPhases -> updateCustomPhases(event.phases)
        is TodayUiEvent.Pause -> pause(event.choice)
        TodayUiEvent.ResumeNow -> resumeNow()
        is TodayUiEvent.RefreshPermissions -> refreshPermissions(event.notificationsBlocked)
        TodayUiEvent.NotificationsAsked -> markNotificationsAsked()
        is TodayUiEvent.QuickAdd -> quickAdd(event.amountMl)
        is TodayUiEvent.ConfirmLogAmount -> confirmLogAmount(event.amountMl)
        is TodayUiEvent.ConfirmEditLog -> confirmEditLog(event.id, event.amountMl)
        is TodayUiEvent.DeleteLog -> deleteLog(event.log)
        TodayUiEvent.UndoNotice -> undoNotice()
        TodayUiEvent.DismissNotice -> notice.value = null
    }

    private fun closeOverlay() {
        overlay.value = when (val current = overlay.value) {
            is NowOverlay.EditLog -> NowOverlay.WaterLog
            is NowOverlay.CustomTechnique -> current.returnTo
            NowOverlay.TechniquePicker -> NowOverlay.BreathingSettings
            NowOverlay.BreathingTimePicker -> NowOverlay.BreathingSettings
            NowOverlay.WindTimePicker -> NowOverlay.WindSettings
            else -> NowOverlay.None
        }
    }

    private fun updateSettings(event: TodayUiEvent.UpdateSettings) = viewModelScope.launch {
        prefsRepository.updateSettings(event.transform)
    }

    private fun updateCustomPhases(phases: List<com.axondragonscale.respire.model.BreathPhaseSpec>) =
        viewModelScope.launch {
            val sanitized = CustomTechnique.sanitize(phases)
            prefsRepository.updateSettings { it.copy(customTechniquePhases = sanitized) }
        }

    private fun selectTechnique(target: TechniqueTarget, technique: BreathingTechnique) {
        viewModelScope.launch {
            prefsRepository.updateSettings { settings ->
                when (target) {
                    TechniqueTarget.Breathing -> settings.copy(breathingTechnique = technique)
                    TechniqueTarget.WindDown -> settings.copy(windDownTechnique = technique)
                    TechniqueTarget.ScheduledSlot -> settings.copy(breathingSlotTechnique = technique)
                }
            }
        }
        if (technique == BreathingTechnique.Custom) {
            overlay.value = NowOverlay.CustomTechnique(returnTo = overlay.value, target = target)
        }
    }

    private fun pause(choice: PauseChoice) = viewModelScope.launch {
        when (choice) {
            PauseChoice.Hour -> prefsRepository.pauseForHour()
            PauseChoice.Tonight -> prefsRepository.pauseTonight()
            PauseChoice.UntilResumed -> prefsRepository.pauseUntilResumed()
        }
        overlay.value = NowOverlay.None
    }

    private fun resumeNow() = viewModelScope.launch {
        prefsRepository.clearPause()
    }

    private fun refreshPermissions(notificationsBlocked: Boolean) {
        permissionSnapshot.value = PermissionSnapshot(
            state = permissions.state(notificationsBlocked),
            onDnd = permissions.isDoNotDisturbOn,
        )
    }

    private fun markNotificationsAsked() = viewModelScope.launch {
        prefsRepository.setNotificationsAsked()
    }

    private fun quickAdd(amountMl: Int) = viewModelScope.launch {
        val id = waterRepository.log(amountMl)
        notice.value = WaterNotice.Logged(id)
    }

    private fun confirmLogAmount(amountMl: Int) = viewModelScope.launch {
        val id = waterRepository.log(amountMl)
        notice.value = WaterNotice.Logged(id)
        overlay.value = NowOverlay.None
    }

    private fun confirmEditLog(id: Long, amountMl: Int) = viewModelScope.launch {
        waterRepository.editAmount(id, amountMl)
        overlay.value = NowOverlay.WaterLog
    }

    private fun deleteLog(log: WaterLogRowUi) = viewModelScope.launch {
        waterRepository.delete(log.id)
        notice.value = WaterNotice.Deleted(log.amountMl, log.at)
        overlay.value = NowOverlay.None
    }

    private fun undoNotice() = viewModelScope.launch {
        when (val pending = notice.value) {
            is WaterNotice.Logged -> waterRepository.delete(pending.id)
            is WaterNotice.Deleted -> waterRepository.logAt(pending.amountMl, pending.at)
            null -> Unit
        }
        notice.value = null
    }

    // endregion
}

private data class PermissionSnapshot(
    val state: ReminderPermissionState,
    val onDnd: Boolean,
)

internal data class DayLogs(
    val water: List<WaterLog> = emptyList(),
    val practices: List<PracticeLog> = emptyList(),
)

private data class OverlayNotice(
    val overlay: NowOverlay,
    val notice: WaterNotice?,
)

internal fun buildTodayUiState(
    now: LocalDateTime,
    settings: RespireSettings,
    logs: DayLogs,
    pause: PauseState?,
    permissionState: ReminderPermissionState,
    onDnd: Boolean,
    overlay: NowOverlay,
    notice: WaterNotice?,
    notificationsAsked: Boolean,
): TodayUiState {
    val plan = DayPlan(settings)
    val mode = plan.modeAt(now)
    val date = now.date
    val nowInstant = now.toInstant(TIMEZONE)
    val pauseUi = pause?.takeIf { it.isActiveAt(nowInstant) }?.let { pauseCopy(it, now) }

    val waterTotalMl = logs.water.sumOf { it.amountMl }
    val goalMl = settings.waterGoalMl.coerceAtLeast(1)
    val waterRows = logs.water
        .sortedBy { it.at }
        .map { log ->
            WaterLogRowUi(
                id = log.id,
                time = log.at.toLocalDateTime(TIMEZONE).time.formatHourMinute(),
                amountMl = log.amountMl,
                at = log.at,
            )
        }

    val doneLogs = logs.practices.filter { it.outcome == PracticeOutcome.DONE }
    val eyeDone = doneLogs.count { it.kind == PracticeKind.EYE_BREAK }
    val bodyDone = doneLogs.count { it.kind == PracticeKind.DESK_BODY }
    val breathingLogs = doneLogs.filter { it.kind == PracticeKind.BREATHING }
    val lastBreathing = breathingLogs.maxByOrNull { it.at }
    val windDone = doneLogs.any { it.kind == PracticeKind.WIND_DOWN }

    val eyeSlots = plan.slotsOn(date, PracticeKind.EYE_BREAK)
    val bodySlots = plan.slotsOn(date, PracticeKind.DESK_BODY)
    val eyeCompleteToday = eyeDone >= eyeSlots.size
    val bodyCompleteToday = bodyDone >= bodySlots.size
    val eveningComplete = mode == Mode.EVENING &&
        eyeCompleteToday &&
        bodyCompleteToday &&
        windDone &&
        lastBreathing != null &&
        waterTotalMl >= goalMl

    val nightEnd = activeNightEnd(plan, now)
    val header = NowHeaderUi(
        actionLabel = if (pauseUi != null) "Resume" else "Pause",
        sillText = sillText(mode, pauseUi, eveningComplete, plan, now, nightEnd),
        nightGlyph = mode == Mode.NIGHT,
        quietNote = if (mode == Mode.NIGHT) "Every practice still works by hand." else null,
    )

    val banners = buildList {
        if (!permissionState.notificationsGranted) add(NowBanner.NotificationsOff)
        if (pauseUi != null) add(NowBanner.Paused(pauseUi.bannerTitle))
        if (onDnd) add(NowBanner.DoNotDisturb)
    }

    val widgetOrder = if (mode == Mode.EVENING || mode == Mode.NIGHT) {
        listOf(
            NowWidgetId.WindDown,
            NowWidgetId.Hydration,
            NowWidgetId.Breathing,
            NowWidgetId.EyeBreaks,
            NowWidgetId.BodyReset,
        )
    } else {
        NowWidgetId.entries.toList()
    }

    val hydration = HydrationUi(
        totalMl = waterTotalMl,
        goalMl = goalMl,
        totalText = formatVolume(waterTotalMl),
        goalText = "of ${formatVolume(goalMl)}",
        fillFraction = (waterTotalMl.toFloat() / goalMl).coerceAtMost(1f),
        meta = when {
            waterTotalMl > goalMl -> "${formatVolume(waterTotalMl - goalMl)} over"
            mode == Mode.NIGHT -> "Back at ${nextDayStartText(settings, now)}"
            else -> null
        },
        quickAdds = settings.quickAddMl,
    )

    val eyeUi = eyeBreaksUi(plan, now, mode, pauseUi != null, eyeSlots, eyeDone)
    val bodyUi = bodyResetUi(plan, now, mode, pauseUi != null, bodySlots)

    val technique = settings.breathingTechnique
    val breathingNote = when {
        mode == Mode.NIGHT -> "Night until ${nightEnd ?: "08:00"}"
        lastBreathing != null -> "Done today · ${sessionLengthLabel(lastBreathing.seconds)}"
        settings.breathingSlotEnabled -> "Scheduled ${settings.breathingSlotTime.formatHourMinute()}"
        else -> null
    }
    val breathing = BreathingUi(
        label = "${settings.breathingMinutes} min · ${technique.label}",
        stateNote = breathingNote,
        support = technique.pattern(settings.customTechniquePhases),
    )

    val windTime = plan.windDownAt(date).time.formatHourMinute()
    val windDown = WindDownUi(
        meta = when {
            windDone -> "Done for tonight"
            pauseUi != null -> "$windTime · paused"
            else -> windTime
        },
        done = windDone,
    )

    return TodayUiState(
        settings = settings,
        header = header,
        banners = banners,
        widgetOrder = widgetOrder,
        hydration = hydration,
        eyeBreaks = eyeUi,
        bodyReset = bodyUi,
        breathing = breathing,
        windDown = windDown,
        overlay = overlay,
        notice = notice,
        waterLogs = waterRows,
        permissions = permissionState,
        notificationsAsked = notificationsAsked,
        pauseHourEnd = addHourText(now.time),
    )
}

private data class PauseUi(
    val bannerTitle: String,
    val sillSuffix: String,
)

private fun pauseCopy(pause: PauseState, now: LocalDateTime): PauseUi {
    if (pause.untilResumed) {
        return PauseUi(
            bannerTitle = "Paused until you resume",
            sillSuffix = "paused until you resume",
        )
    }
    val until = pause.until?.toLocalDateTime(TIMEZONE) ?: return PauseUi(
        bannerTitle = "Paused until you resume",
        sillSuffix = "paused until you resume",
    )
    val end = until.time.formatHourMinute()
    val endText = if (until.date > now.date) "tomorrow $end" else end
    return PauseUi(
        bannerTitle = "Paused until $endText",
        sillSuffix = "paused until $endText",
    )
}

private fun sillText(
    mode: Mode?,
    pauseUi: PauseUi?,
    eveningComplete: Boolean,
    plan: DayPlan,
    now: LocalDateTime,
    nightEnd: String?,
): String {
    val modeLabel = mode?.label ?: "Off"
    if (pauseUi != null) return "$modeLabel · ${pauseUi.sillSuffix}"
    if (mode == Mode.NIGHT) return "Night · until ${nightEnd ?: "08:00"}"
    if (eveningComplete) return "Evening · done for today"
    val next = plan.nextAfter(now)
    return if (next == null) {
        modeLabel
    } else {
        val time = next.at.time.formatHourMinute()
        val at = if (next.at.date == now.date) time else "${next.at.dayOfWeek.abbreviated} $time"
        "$modeLabel · next $at"
    }
}

private fun eyeBreaksUi(
    plan: DayPlan,
    now: LocalDateTime,
    mode: Mode?,
    paused: Boolean,
    slots: List<LocalDateTime>,
    done: Int,
): EyeBreaksUi {
    val due = slots.count { it <= now }
    val nextTodayIndex = slots.indexOfFirst { it > now }
    val nextToday = slots.getOrNull(nextTodayIndex)
    val nextUpcoming = nextForKind(plan, now, PracticeKind.EYE_BREAK)
    val countText = "$done of $due"
    val meta = when {
        paused -> "$countText · paused"
        mode == Mode.NIGHT -> nextUpcoming?.let { "Back at ${it.time.formatHourMinute()}" } ?: countText
        nextToday != null -> "$countText · next ${nextToday.time.formatHourMinute()}"
        mode == Mode.EVENING -> nextUpcoming?.let { "Back tomorrow ${it.time.formatHourMinute()}" } ?: countText
        done >= slots.size && slots.isNotEmpty() -> "$countText · Done for today"
        else -> nextUpcoming?.let { "Back tomorrow ${it.time.formatHourMinute()}" } ?: countText
    }
    val taken = done.coerceAtMost(slots.size)
    val beads = slots.mapIndexed { index, _ ->
        when {
            index < taken -> EyeBeadUi.Taken
            index == nextTodayIndex -> EyeBeadUi.Next
            else -> EyeBeadUi.Ahead
        }
    }
    return EyeBreaksUi(countText = countText, meta = meta, beads = beads)
}

private fun bodyResetUi(
    plan: DayPlan,
    now: LocalDateTime,
    mode: Mode?,
    paused: Boolean,
    slots: List<LocalDateTime>,
): BodyResetUi {
    val nextTodayIndex = slots.indexOfFirst { it > now }
    val nextToday = slots.getOrNull(nextTodayIndex)
    val nextRoutineToday = nextTodayIndex.takeIf { it >= 0 }?.let { plan.deskRoutine(it) }
    val nextUpcoming = nextDeskSlot(plan, now)
    val nextForCopy = nextRoutineToday ?: nextUpcoming?.second
    val meta = when {
        paused -> nextForCopy?.let { "Paused · ${it.label}" } ?: "Paused"
        mode == Mode.NIGHT -> nextUpcoming?.let { "Back at ${it.first.time.formatHourMinute()}" } ?: "Back tomorrow"
        mode == Mode.EVENING -> nextUpcoming?.let { "Back tomorrow ${it.first.time.formatHourMinute()}" } ?: "Back tomorrow"
        nextToday != null && nextRoutineToday != null ->
            "Next ${nextToday.time.formatHourMinute()} · ${nextRoutineToday.label}"
        nextUpcoming != null ->
            if (nextUpcoming.first.date == now.date) {
                "Next ${nextUpcoming.first.time.formatHourMinute()} · ${nextUpcoming.second.label}"
            } else {
                "Back tomorrow ${nextUpcoming.first.time.formatHourMinute()}"
            }
        else -> "Back tomorrow"
    }
    val dotRoutine = if (mode == Mode.DAY) nextRoutineToday else null
    return BodyResetUi(meta = meta, nextRoutine = dotRoutine)
}

private fun nextForKind(plan: DayPlan, now: LocalDateTime, kind: PracticeKind): LocalDateTime? {
    for (offset in 0..7) {
        val date = now.date.plus(offset, DateTimeUnit.DAY)
        val next = plan.slotsOn(date, kind).firstOrNull { it > now }
        if (next != null) return next
    }
    return null
}

private fun nextDeskSlot(plan: DayPlan, now: LocalDateTime): Pair<LocalDateTime, DeskRoutine>? {
    for (offset in 0..7) {
        val date = now.date.plus(offset, DateTimeUnit.DAY)
        val next = plan.slotsOn(date, PracticeKind.DESK_BODY).firstOrNull { it > now } ?: continue
        val routine = plan.deskRoutineFor(date, next) ?: continue
        return next to routine
    }
    return null
}

private fun activeNightEnd(plan: DayPlan, now: LocalDateTime): String? {
    val dates = listOf(now.date, now.date.minus(1, DateTimeUnit.DAY))
    for (date in dates) {
        val night = plan.rhythm(date).night ?: continue
        if (night.contains(date, now)) return night.endAt(date).time.formatHourMinute()
    }
    return null
}

private fun nextDayStartText(settings: RespireSettings, now: LocalDateTime): String {
    for (offset in 0..7) {
        val date = now.date.plus(offset, DateTimeUnit.DAY)
        val start = settings.timetable[Weekday.of(date)].start
        val candidate = LocalDateTime(date, start)
        if (candidate > now) return start.formatHourMinute()
    }
    return settings.timetable[Weekday.of(now.date)].start.formatHourMinute()
}

private fun sessionLengthLabel(seconds: Int): String = when {
    seconds >= 60 -> "${seconds / 60} min"
    seconds > 0 -> "$seconds s"
    else -> "0 min"
}

private fun addHourText(time: LocalTime): String {
    val total = (time.hour * 60 + time.minute + 60) % (24 * 60)
    return "${(total / 60).toString().padStart(2, '0')}:${(total % 60).toString().padStart(2, '0')}"
}

private fun LocalDateTime.minus(value: Int, unit: DateTimeUnit.DateBased): LocalDateTime =
    kotlinx.datetime.LocalDateTime(date.minus(value, unit), time)
