package com.axondragonscale.respire.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.axondragonscale.commons.canScheduleExactAlarms
import com.axondragonscale.commons.catching
import com.axondragonscale.commons.enumOrNull
import com.axondragonscale.commons.launchCatching
import com.axondragonscale.respire.model.DayPlan
import com.axondragonscale.respire.model.Mode
import com.axondragonscale.respire.model.PauseState
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.PracticeOutcome
import com.axondragonscale.respire.model.ReminderSlot
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.repository.PracticeRepository
import com.axondragonscale.respire.repository.RespirePrefsRepository
import com.axondragonscale.respire.repository.WaterRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Owns the one live reminder, snooze state and the next alarm. All mutations run through [mutex]
 * so broadcasts, UI calls and settings saves cannot race each other.
 */
class ReminderScheduler(
    context: Context,
    private val prefs: RespirePrefsRepository,
    private val waterRepository: WaterRepository,
    private val practiceRepository: PracticeRepository,
) {

    private val appContext = context.applicationContext
    private val alarms = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val store = ReminderStateStore(appContext)
    private val notifications = ReminderNotifications(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val wakeups = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private var cancelled = false

    init {
        scope.launchCatching {
            launch {
                prefs.pause.collect {
                    mutex.withLock {
                        cancelled = false
                        applyPauseLocked(nowMs())
                    }
                }
            }
            launch {
                prefs.onboardingDone.collect { done ->
                    mutex.withLock {
                        cancelled = false
                        if (done) rescheduleLocked(nowMs()) else cancelAllLocked()
                    }
                }
            }
            launch {
                merge(
                    prefs.settings.map { },
                    waterRepository.observeAll().map { },
                    practiceRepository.observeAll().map { },
                ).collect { wakeups.emit(Unit) }
            }
            launch {
                wakeups.collect {
                    mutex.withLock {
                        if (!cancelled) rescheduleLocked(nowMs())
                    }
                }
            }
        }
    }

    // region Public controls

    /** Recomputes the next due slot from now, keeping an already live reminder unless it is obsolete. */
    fun reschedule() {
        scope.launchCatching {
            mutex.withLock {
                cancelled = false
                rescheduleLocked(nowMs())
            }
        }
    }

    /** Drops a live reminder and rebuilds the schedule from now after timetable/settings save. */
    fun onScheduleSaved() {
        scope.launchCatching {
            mutex.withLock {
                cancelled = false
                val settings = prefs.currentSettings()
                dropLiveLocked()
                clearScheduledLocked()
                rescheduleWithSettingsLocked(settings, nowMs())
            }
        }
    }

    /** Pause changed: cancel everything while paused, or rebuild from now when it ends/resumes. */
    fun onPauseChanged() {
        scope.launchCatching {
            mutex.withLock {
                cancelled = false
                applyPauseLocked(nowMs())
            }
        }
    }

    /** Cancels all alarms, notifications and persisted reminder state until the next explicit reschedule. */
    fun cancelAll() {
        scope.launchCatching {
            mutex.withLock {
                cancelled = true
                cancelAllLocked()
            }
        }
    }

    /** Drops the live reminder and its notification, then plans the next slot from now. */
    fun cancelLiveReminder() {
        scope.launchCatching {
            mutex.withLock {
                cancelled = false
                val now = nowMs()
                dropLiveLocked()
                rescheduleLocked(now)
            }
        }
    }

    private suspend fun applyPauseLocked(now: Long) {
        val pause = activePause(now)
        if (pause != null) {
            cancelAlarmLocked(ReminderActions.ACTION_REMINDER)
            cancelAlarmLocked(ReminderActions.ACTION_EXPIRY)
            dropLiveLocked()
            clearScheduledLocked()
            armPauseWakeLocked(pause, now)
        } else {
            cancelAlarmLocked(ReminderActions.ACTION_PAUSE_END)
            rescheduleLocked(now)
        }
    }

    private fun cancelAllLocked() {
        cancelAlarmLocked(ReminderActions.ACTION_REMINDER)
        cancelAlarmLocked(ReminderActions.ACTION_EXPIRY)
        cancelAlarmLocked(ReminderActions.ACTION_PAUSE_END)
        store.saveLive(null)
        store.saveScheduled(null)
        notifications.cancel()
    }

    // endregion

    // region Receiver entry points

    suspend fun onAlarm(action: String?) = mutex.withLock {
        cancelled = false
        when (action) {
            ReminderActions.ACTION_REMINDER -> handleReminderAlarmLocked(nowMs())
            ReminderActions.ACTION_EXPIRY -> handleExpiryAlarmLocked(nowMs())
            ReminderActions.ACTION_PAUSE_END -> handlePauseEndLocked(nowMs())
            else -> rescheduleLocked(nowMs())
        }
    }

    suspend fun onSystemEvent(action: String?) = mutex.withLock {
        cancelled = false
        val now = nowMs()
        when (action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            -> {
                dropLiveLocked()
                clearScheduledLocked()
                rescheduleLocked(now)
            }
            else -> reconcileLocked(now, repostNotification = action != ACTION_EXACT_ALARM_PERMISSION)
        }
    }

    suspend fun onAction(
        action: String?,
        kindName: String?,
        slotStartMs: Long,
        amountMl: Int?,
    ) = mutex.withLock {
        cancelled = false
        val now = nowMs()
        val settings = prefs.currentSettings()
        val live = store.live() ?: run {
            notifications.cancel()
            return@withLock
        }
        val kind = enumOrNull<PracticeKind>(kindName) ?: return@withLock
        if (kind != live.kind || (slotStartMs != 0L && slotStartMs != live.slotStartMs)) return@withLock
        if (now >= live.slotEndMs) {
            recordMissedLocked(live, settings)
            finishLiveLocked(settings, now)
            return@withLock
        }
        when (action) {
            ReminderActions.ACTION_DONE -> {
                if (live.kind == PracticeKind.HYDRATION) return@withLock
                recordPracticeLocked(
                    kind = live.kind,
                    outcome = PracticeOutcome.DONE,
                    atMs = now,
                    seconds = doneSeconds(settings, live),
                    detail = doneDetail(settings, live),
                )
                finishLiveLocked(settings, now)
            }
            ReminderActions.ACTION_SKIP -> {
                recordPracticeLocked(
                    kind = live.kind,
                    outcome = PracticeOutcome.SKIPPED,
                    atMs = now,
                    seconds = 0,
                    detail = skipDetail(live),
                )
                finishLiveLocked(settings, now)
            }
            ReminderActions.ACTION_QUICK_ADD -> {
                if (live.kind != PracticeKind.HYDRATION) return@withLock
                val amount = (amountMl ?: settings.quickAddMl.firstOrNull() ?: 250).coerceIn(50, 2000)
                waterRepository.log(amount, Instant.fromEpochMilliseconds(now))
                finishLiveLocked(settings, now)
            }
            ReminderActions.ACTION_SNOOZE -> snoozeLocked(settings, live, now)
        }
    }

    // endregion

    // region Locks: alarms, reconcile, actions

    private suspend fun rescheduleLocked(now: Long) {
        val settings = prefs.currentSettings()
        rescheduleWithSettingsLocked(settings, now)
    }

    private suspend fun rescheduleWithSettingsLocked(settings: RespireSettings, now: Long) {
        if (!prefs.onboardingDone.first()) {
            cancelAllLocked()
            return
        }
        val pause = activePause(now)
        if (pause != null) {
            cancelAlarmLocked(ReminderActions.ACTION_REMINDER)
            cancelAlarmLocked(ReminderActions.ACTION_EXPIRY)
            dropLiveLocked()
            clearScheduledLocked()
            armPauseWakeLocked(pause, now)
            return
        }
        cancelAlarmLocked(ReminderActions.ACTION_PAUSE_END)

        val live = store.live()
        if (live != null) {
            if (now >= live.slotEndMs) {
                recordMissedLocked(live, settings)
                dropLiveLocked()
                scheduleNextLocked(settings, now)
                return
            }
            if (live.kind == PracticeKind.HYDRATION && !hydrationWantedLocked(settings, live, now)) {
                dropLiveLocked()
                scheduleNextLocked(settings, now)
                return
            }
            if (live.isShowing(now)) {
                armAlarmLocked(ReminderActions.ACTION_EXPIRY, live.slotEndMs)
            } else {
                armAlarmLocked(ReminderActions.ACTION_EXPIRY, live.slotEndMs)
                if (live.dueAtMs < live.slotEndMs) {
                    armAlarmLocked(ReminderActions.ACTION_REMINDER, live.dueAtMs)
                } else {
                    cancelAlarmLocked(ReminderActions.ACTION_REMINDER)
                }
            }
            return
        }
        scheduleNextLocked(settings, now)
    }

    private suspend fun reconcileLocked(now: Long, repostNotification: Boolean = true) {
        if (!prefs.onboardingDone.first()) {
            cancelAllLocked()
            return
        }
        val settings = prefs.currentSettings()
        val pause = activePause(now)
        if (pause != null) {
            cancelAlarmLocked(ReminderActions.ACTION_REMINDER)
            cancelAlarmLocked(ReminderActions.ACTION_EXPIRY)
            dropLiveLocked()
            clearScheduledLocked()
            armPauseWakeLocked(pause, now)
            return
        }
        cancelAlarmLocked(ReminderActions.ACTION_PAUSE_END)

        val live = store.live()
        if (live != null) {
            if (now >= live.slotEndMs) {
                recordMissedLocked(live, settings)
                dropLiveLocked()
                clearScheduledLocked()
                scheduleNextLocked(settings, now)
                return
            }
            if (live.kind == PracticeKind.HYDRATION && !hydrationWantedLocked(settings, live, now)) {
                dropLiveLocked()
                clearScheduledLocked()
                scheduleNextLocked(settings, now)
                return
            }
            store.saveScheduled(null)
            if (live.isShowing(now)) {
                cancelAlarmLocked(ReminderActions.ACTION_REMINDER)
                if (repostNotification) {
                    val posted = notifications.show(live, settings, now)
                    if (!posted) {
                        dropLiveLocked()
                        scheduleNextLocked(settings, now)
                        return
                    }
                }
                armAlarmLocked(ReminderActions.ACTION_EXPIRY, live.slotEndMs)
            } else {
                armAlarmLocked(ReminderActions.ACTION_EXPIRY, live.slotEndMs)
                if (live.dueAtMs < live.slotEndMs) {
                    armAlarmLocked(ReminderActions.ACTION_REMINDER, live.dueAtMs)
                } else {
                    cancelAlarmLocked(ReminderActions.ACTION_REMINDER)
                }
            }
            return
        }

        val scheduled = store.scheduled()
        if (scheduled != null) {
            if (now >= scheduled.endMs) {
                recordMissedScheduledLocked(scheduled)
                clearScheduledLocked()
                scheduleNextLocked(settings, now)
                return
            }
            if (now >= scheduled.atMs) {
                clearScheduledLocked()
                fireScheduledLocked(scheduled, settings, now)
                return
            }
            armAlarmLocked(ReminderActions.ACTION_REMINDER, scheduled.atMs)
            return
        }
        scheduleNextLocked(settings, now)
    }

    private suspend fun handleReminderAlarmLocked(now: Long) {
        val settings = prefs.currentSettings()
        val pause = activePause(now)
        if (pause != null) {
            cancelAlarmLocked(ReminderActions.ACTION_EXPIRY)
            dropLiveLocked()
            clearScheduledLocked()
            armPauseWakeLocked(pause, now)
            return
        }

        val live = store.live()
        if (live != null) {
            if (now < live.dueAtMs - EARLY_TOLERANCE_MS) {
                armAlarmLocked(ReminderActions.ACTION_REMINDER, live.dueAtMs)
                return
            }
            if (now >= live.slotEndMs) {
                recordMissedLocked(live, settings)
                dropLiveLocked()
                scheduleNextLocked(settings, now)
                return
            }
            if (!liveStillAllowedLocked(settings, live, now)) {
                dropLiveLocked()
                scheduleNextLocked(settings, now)
                return
            }
            val posted = notifications.show(live, settings, now)
            if (!posted) {
                dropLiveLocked()
                scheduleNextLocked(settings, now)
                return
            }
            armAlarmLocked(ReminderActions.ACTION_EXPIRY, live.slotEndMs)
            return
        }

        val scheduled = store.scheduled()
        if (scheduled == null) {
            scheduleNextLocked(settings, now)
            return
        }
        if (now < scheduled.atMs - EARLY_TOLERANCE_MS) {
            armAlarmLocked(ReminderActions.ACTION_REMINDER, scheduled.atMs)
            return
        }
        if (now >= scheduled.endMs) {
            recordMissedScheduledLocked(scheduled)
            clearScheduledLocked()
            scheduleNextLocked(settings, now)
            return
        }
        if (!scheduledStillValidLocked(settings, scheduled, now)) {
            clearScheduledLocked()
            scheduleNextLocked(settings, now)
            return
        }
        clearScheduledLocked()
        fireScheduledLocked(scheduled, settings, now)
    }

    private suspend fun fireScheduledLocked(
        scheduled: ScheduledReminder,
        settings: RespireSettings,
        now: Long,
    ) {
        val live = LiveReminder(
            kind = scheduled.kind,
            slotStartMs = scheduled.atMs,
            slotEndMs = scheduled.endMs,
            hardEndMs = scheduled.hardEndMs,
            dueAtMs = now,
            snoozeCount = 0,
            routine = scheduled.routine,
        )
        store.saveLive(live)
        val posted = notifications.show(live, settings, now)
        if (!posted) {
            dropLiveLocked()
            scheduleNextLocked(settings, now)
            return
        }
        armAlarmLocked(ReminderActions.ACTION_EXPIRY, live.slotEndMs)
    }

    private suspend fun handleExpiryAlarmLocked(now: Long) {
        val live = store.live()
        if (live == null) {
            cancelAlarmLocked(ReminderActions.ACTION_EXPIRY)
            return
        }
        if (now < live.slotEndMs - EARLY_TOLERANCE_MS) {
            armAlarmLocked(ReminderActions.ACTION_EXPIRY, live.slotEndMs)
            return
        }
        val settings = prefs.currentSettings()
        recordMissedLocked(live, settings)
        dropLiveLocked()
        scheduleNextLocked(settings, now)
    }

    private suspend fun handlePauseEndLocked(now: Long) {
        val pause = activePause(now)
        if (pause != null) {
            armPauseWakeLocked(pause, now)
            return
        }
        cancelAlarmLocked(ReminderActions.ACTION_PAUSE_END)
        rescheduleLocked(now)
    }

    private suspend fun snoozeLocked(settings: RespireSettings, live: LiveReminder, now: Long) {
        val count = live.snoozeCount + 1
        if (count >= MAX_SNOOZES) {
            recordPracticeLocked(
                kind = live.kind,
                outcome = PracticeOutcome.MISSED,
                atMs = now,
                seconds = 0,
                detail = skipDetail(live),
            )
            finishLiveLocked(settings, now)
            return
        }
        val durationMs = snoozeMinutes(live.kind) * 60_000L
        val dueAt = now + durationMs
        val slotEnd = maxOf(live.slotEndMs, dueAt + durationMs).coerceAtMost(live.hardEndMs)
        if (slotEnd <= now) {
            recordMissedLocked(live, settings)
            finishLiveLocked(settings, now)
            return
        }
        val snoozed = live.copy(snoozeCount = count, dueAtMs = dueAt, slotEndMs = slotEnd)
        store.saveLive(snoozed)
        notifications.cancel()
        if (dueAt < slotEnd) {
            armAlarmLocked(ReminderActions.ACTION_REMINDER, dueAt)
        } else {
            cancelAlarmLocked(ReminderActions.ACTION_REMINDER)
        }
        armAlarmLocked(ReminderActions.ACTION_EXPIRY, slotEnd)
    }

    private suspend fun finishLiveLocked(settings: RespireSettings, now: Long) {
        dropLiveLocked()
        clearScheduledLocked()
        rescheduleWithSettingsLocked(settings, now)
    }

    private suspend fun scheduleNextLocked(settings: RespireSettings, now: Long) {
        cancelAlarmLocked(ReminderActions.ACTION_REMINDER)
        cancelAlarmLocked(ReminderActions.ACTION_EXPIRY)
        store.saveScheduled(null)
        val next = computeNextSlot(settings, now) ?: return
        store.saveScheduled(next)
        armAlarmLocked(ReminderActions.ACTION_REMINDER, next.atMs)
    }

    private fun dropLiveLocked() {
        cancelAlarmLocked(ReminderActions.ACTION_EXPIRY)
        store.saveLive(null)
        notifications.cancel()
    }

    private fun clearScheduledLocked() {
        cancelAlarmLocked(ReminderActions.ACTION_REMINDER)
        store.saveScheduled(null)
    }

    private suspend fun activePause(now: Long): PauseState? {
        val stored = prefs.pause.first()
        if (stored != null && !stored.isActiveAt(Instant.fromEpochMilliseconds(now))) {
            prefs.clearPause()
            return null
        }
        return stored?.takeIf { it.isActiveAt(Instant.fromEpochMilliseconds(now)) }
    }

    // endregion

    // region Scheduling logic

    private suspend fun computeNextSlot(settings: RespireSettings, nowMs: Long): ScheduledReminder? {
        val tz = TimeZone.currentSystemDefault()
        val nowLocal = Instant.fromEpochMilliseconds(nowMs).toLocalDateTime(tz)
        val plan = DayPlan(settings)
        val totals = loadWaterTotals(tz)

        val nonHydrationSlot = plan.nextAfter(nowLocal)
        val hydration = nextHydrationCandidate(plan, settings, nowLocal, nowMs, totals, tz)

        if (hydration == null && nonHydrationSlot == null) return null
        val nonHydration = nonHydrationSlot?.let { slot ->
            toScheduled(plan, settings, slot, totals, tz)
        }
        return when {
            hydration == null -> nonHydration
            nonHydration == null -> hydration
            hydration.atMs <= nonHydration.atMs -> if (hydration.atMs == nonHydration.atMs) nonHydration else hydration
            else -> nonHydration
        }
    }

    private fun toScheduled(
        plan: DayPlan,
        settings: RespireSettings,
        slot: ReminderSlot,
        totals: Map<LocalDate, Int>,
        tz: TimeZone,
    ): ScheduledReminder {
        val routine = if (slot.kind == PracticeKind.DESK_BODY) plan.deskRoutineFor(slot.at.date, slot.at) else null
        val bounds = slotBounds(plan, settings, slot.kind, slot.at, totals, tz)
        return ScheduledReminder(
            kind = slot.kind,
            atMs = slot.at.toEpochMillis(tz),
            endMs = bounds.endMs,
            hardEndMs = bounds.hardEndMs,
            routine = routine,
        )
    }

    private suspend fun nextHydrationCandidate(
        plan: DayPlan,
        settings: RespireSettings,
        nowLocal: LocalDateTime,
        nowMs: Long,
        totals: Map<LocalDate, Int>,
        tz: TimeZone,
    ): ScheduledReminder? {
        for (offset in 0..DAYS_AHEAD) {
            val date = nowLocal.date.plus(offset, DateTimeUnit.DAY)
            val dayTotal = totals[date] ?: 0
            if (dayTotal >= settings.waterGoalMl) continue
            val checkpoints = hydrationCheckpoints(plan, date, settings)
            for (checkpoint in checkpoints) {
                val checkpointMs = checkpoint.toEpochMillis(tz)
                if (checkpointMs <= nowMs) continue
                if (plan.modeAt(checkpoint) == Mode.NIGHT) continue
                if (collidesWithSlot(plan, date, checkpoint)) continue
                val target = plan.pacingTargetMl(date, settings.waterGoalMl, checkpoint) ?: continue
                if (dayTotal >= target) continue
                val bounds = slotBounds(plan, settings, PracticeKind.HYDRATION, checkpoint, totals, tz, anchorDate = date)
                return ScheduledReminder(
                    kind = PracticeKind.HYDRATION,
                    atMs = checkpointMs,
                    endMs = bounds.endMs,
                    hardEndMs = bounds.hardEndMs,
                    routine = null,
                )
            }
        }
        return null
    }

    private fun hydrationCheckpoints(plan: DayPlan, date: LocalDate, settings: RespireSettings): List<LocalDateTime> {
        val window = plan.pacingWindow(date)
        if (!window.isPositive) return emptyList()
        val totalMinutes = minutesBetweenLocal(window.start, window.end)
        if (totalMinutes <= 0) return emptyList()
        val count = ((settings.waterGoalMl + PACE_STEP_ML - 1) / PACE_STEP_ML).coerceIn(1, MAX_HYDRATION_CHECKPOINTS)
        return (1..count)
            .map { i ->
                val offset = (totalMinutes.toLong() * i / (count + 1)).toInt()
                window.start.plusMinutesLocal(offset)
            }
            .filter { it >= window.start && it < window.end }
            .distinct()
    }

    private fun collidesWithSlot(plan: DayPlan, date: LocalDate, checkpoint: LocalDateTime): Boolean =
        plan.slotsOn(date).any { it.at == checkpoint }

    private data class SlotBounds(val endMs: Long, val hardEndMs: Long)

    private fun slotBounds(
        plan: DayPlan,
        settings: RespireSettings,
        kind: PracticeKind,
        at: LocalDateTime,
        totals: Map<LocalDate, Int>,
        tz: TimeZone,
        anchorDate: LocalDate = at.date,
    ): SlotBounds {
        val atMs = at.toEpochMillis(tz)
        val midnightBoundary = midnightAfter(at, tz)
        val (rawEndMs, hardEndMs) = when (kind) {
            PracticeKind.EYE_BREAK, PracticeKind.DESK_BODY -> {
                val dayEnd = containingDayEnd(plan, at)?.toEpochMillis(tz) ?: (atMs + 60 * 60_000L)
                val nextSlot = plan.slotsOn(at.date, kind).firstOrNull { it > at }
                    ?: plan.slotsOn(at.date.minus(1, DateTimeUnit.DAY), kind).firstOrNull { it > at }
                val raw = nextSlot?.toEpochMillis(tz) ?: dayEnd
                raw to minOf(dayEnd, midnightBoundary)
            }
            PracticeKind.BREATHING -> {
                val phaseEnd = containingPhaseEnd(plan, at)?.toEpochMillis(tz) ?: (atMs + 30 * 60_000L)
                val hard = minOf(phaseEnd, midnightBoundary, atMs + BREATHING_SLOT_MAX_MS)
                val raw = minOf(hard, atMs + BREATHING_SLOT_MAX_MS)
                raw to hard
            }
            PracticeKind.WIND_DOWN -> {
                val phaseEnd = containingPhaseEnd(plan, at)?.toEpochMillis(tz)
                    ?: (atMs + WIND_DOWN_SLOT_MAX_MS)
                val hard = minOf(phaseEnd, midnightBoundary)
                hard to hard
            }
            PracticeKind.HYDRATION -> {
                val checkpoints = hydrationCheckpoints(plan, anchorDate, settings)
                val next = checkpoints.firstOrNull { it > at }
                    ?: plan.pacingWindow(anchorDate).end
                val raw = next.toEpochMillis(tz)
                val hard = minOf(plan.pacingWindow(anchorDate).end.toEpochMillis(tz), midnightBoundary)
                raw to hard
            }
        }
        val hard = maxOf(hardEndMs, atMs + MIN_SLOT_MS)
        val end = minOf(rawEndMs, hard).let { if (it > atMs) it - 1_000L else it }.coerceAtLeast(atMs + MIN_SLOT_MS)
        return SlotBounds(endMs = end, hardEndMs = hard)
    }

    private fun containingDayEnd(plan: DayPlan, at: LocalDateTime): LocalDateTime? {
        val anchors = listOf(at.date.minus(1, DateTimeUnit.DAY), at.date)
        return anchors.mapNotNull { anchor -> plan.daySpan(anchor)?.takeIf { it.contains(anchor, at) }?.endAt(anchor) }
            .minOrNull()
    }

    private fun containingPhaseEnd(plan: DayPlan, at: LocalDateTime): LocalDateTime? {
        val anchors = listOf(at.date.minus(1, DateTimeUnit.DAY), at.date)
        val ends = buildList {
            anchors.forEach { anchor ->
                val rhythm = plan.rhythm(anchor)
                rhythm.day?.let { span -> if (span.contains(anchor, at)) add(span.endAt(anchor)) }
                rhythm.evening?.let { span -> if (span.contains(anchor, at)) add(span.endAt(anchor)) }
            }
        }
        return ends.minOrNull()
    }

    private fun midnightAfter(at: LocalDateTime, tz: TimeZone): Long =
        LocalDateTime(at.date.plus(1, DateTimeUnit.DAY), LocalTime(0, 0)).toEpochMillis(tz)

    private suspend fun scheduledStillValidLocked(
        settings: RespireSettings,
        scheduled: ScheduledReminder,
        nowMs: Long,
    ): Boolean {
        val tz = TimeZone.currentSystemDefault()
        val atLocal = Instant.fromEpochMilliseconds(scheduled.atMs).toLocalDateTime(tz)
        val plan = DayPlan(settings)
        return when (scheduled.kind) {
            PracticeKind.HYDRATION -> {
                val anchor = pacingAnchor(plan, atLocal) ?: return false
                val window = plan.pacingWindow(anchor)
                if (!window.contains(atLocal) || plan.modeAt(atLocal) == Mode.NIGHT) return false
                val total = loadWaterTotals(tz)[anchor] ?: 0
                if (total >= settings.waterGoalMl) return false
                val target = plan.pacingTargetMl(anchor, settings.waterGoalMl, atLocal) ?: return false
                total < target
            }
            PracticeKind.EYE_BREAK, PracticeKind.DESK_BODY -> {
                plan.modeAt(Instant.fromEpochMilliseconds(nowMs).toLocalDateTime(tz)) == Mode.DAY &&
                    slotExists(plan, scheduled.kind, atLocal)
            }
            PracticeKind.BREATHING, PracticeKind.WIND_DOWN -> {
                plan.modeAt(Instant.fromEpochMilliseconds(nowMs).toLocalDateTime(tz)) != Mode.NIGHT &&
                    slotExists(plan, scheduled.kind, atLocal)
            }
        }
    }

    private suspend fun hydrationWantedLocked(
        settings: RespireSettings,
        live: LiveReminder,
        nowMs: Long,
    ): Boolean {
        val tz = TimeZone.currentSystemDefault()
        val nowLocal = Instant.fromEpochMilliseconds(nowMs).toLocalDateTime(tz)
        val plan = DayPlan(settings)
        if (plan.modeAt(nowLocal) == Mode.NIGHT) return false
        val atLocal = Instant.fromEpochMilliseconds(live.slotStartMs).toLocalDateTime(tz)
        val anchor = pacingAnchor(plan, atLocal) ?: return false
        val totals = loadWaterTotals(tz)
        val total = totals[anchor] ?: 0
        if (total >= settings.waterGoalMl) return false
        val target = plan.pacingTargetMl(anchor, settings.waterGoalMl, atLocal) ?: return false
        return total < target
    }

    private suspend fun liveStillAllowedLocked(
        settings: RespireSettings,
        live: LiveReminder,
        nowMs: Long,
    ): Boolean {
        val tz = TimeZone.currentSystemDefault()
        val nowLocal = Instant.fromEpochMilliseconds(nowMs).toLocalDateTime(tz)
        val plan = DayPlan(settings)
        return when (live.kind) {
            PracticeKind.EYE_BREAK, PracticeKind.DESK_BODY -> plan.modeAt(nowLocal) == Mode.DAY
            PracticeKind.HYDRATION -> hydrationWantedLocked(settings, live, nowMs)
            PracticeKind.BREATHING, PracticeKind.WIND_DOWN -> plan.modeAt(nowLocal) != Mode.NIGHT
        }
    }

    private fun pacingAnchor(plan: DayPlan, at: LocalDateTime): LocalDate? {
        val candidates = listOf(at.date.minus(1, DateTimeUnit.DAY), at.date)
        return candidates.firstOrNull { date -> plan.pacingWindow(date).contains(at) }
    }

    private fun slotExists(plan: DayPlan, kind: PracticeKind, at: LocalDateTime): Boolean {
        val dates = listOf(at.date.minus(1, DateTimeUnit.DAY), at.date, at.date.plus(1, DateTimeUnit.DAY))
        return dates.any { date -> plan.slotsOn(date, kind).any { it == at } }
    }

    private suspend fun loadWaterTotals(tz: TimeZone): Map<LocalDate, Int> {
        val logs = waterRepository.getAll()
        val totals = HashMap<LocalDate, Int>()
        logs.forEach { log ->
            val date = log.at.toLocalDateTime(tz).date
            totals[date] = (totals[date] ?: 0) + log.amountMl
        }
        return totals
    }

    private fun LocalDateTime.toEpochMillis(tz: TimeZone): Long = toInstant(tz).toEpochMilliseconds()

    private fun minutesBetweenLocal(from: LocalDateTime, to: LocalDateTime): Int {
        val days = (to.date.toEpochDays() - from.date.toEpochDays()).toInt()
        val startMin = from.time.hour * 60 + from.time.minute
        val endMin = to.time.hour * 60 + to.time.minute
        return days * 24 * 60 + (endMin - startMin)
    }

    private fun LocalDateTime.plusMinutesLocal(minutes: Int): LocalDateTime {
        val total = time.hour * 60 + time.minute + minutes
        val days = Math.floorDiv(total, 24 * 60)
        val rem = Math.floorMod(total, 24 * 60)
        return LocalDateTime(date.plus(days, DateTimeUnit.DAY), LocalTime(rem / 60, rem % 60))
    }

    // endregion

    // region Recording and alarm plumbing

    private suspend fun recordMissedLocked(live: LiveReminder, settings: RespireSettings) {
        recordPracticeLocked(
            kind = live.kind,
            outcome = PracticeOutcome.MISSED,
            atMs = live.slotStartMs,
            seconds = 0,
            detail = skipDetail(live),
        )
    }

    private suspend fun recordMissedScheduledLocked(scheduled: ScheduledReminder) {
        recordPracticeLocked(
            kind = scheduled.kind,
            outcome = PracticeOutcome.MISSED,
            atMs = scheduled.atMs,
            seconds = 0,
            detail = scheduled.routine?.label.orEmpty(),
        )
    }

    private suspend fun recordPracticeLocked(
        kind: PracticeKind,
        outcome: PracticeOutcome,
        atMs: Long,
        seconds: Int,
        detail: String,
    ) {
        practiceRepository.record(
            kind = kind,
            outcome = outcome,
            at = Instant.fromEpochMilliseconds(atMs),
            seconds = seconds,
            detail = detail,
        )
    }

    private fun doneSeconds(settings: RespireSettings, live: LiveReminder): Int = when (live.kind) {
        PracticeKind.BREATHING -> settings.breathingMinutes * 60
        else -> 0
    }

    private fun doneDetail(settings: RespireSettings, live: LiveReminder): String = when (live.kind) {
        PracticeKind.DESK_BODY -> live.routine?.label.orEmpty()
        PracticeKind.BREATHING -> settings.breathingSlotTechnique.label
        else -> ""
    }

    private fun skipDetail(live: LiveReminder): String = when (live.kind) {
        PracticeKind.DESK_BODY -> live.routine?.label.orEmpty()
        else -> ""
    }

    private fun armPauseWakeLocked(pause: PauseState, now: Long) {
        val until = pause.untilEpochMillis
        if (until != null && until > now) {
            armAlarmLocked(ReminderActions.ACTION_PAUSE_END, until)
        } else {
            cancelAlarmLocked(ReminderActions.ACTION_PAUSE_END)
        }
    }

    private fun armAlarmLocked(action: String, atMs: Long) {
        val pendingIntent = alarmPendingIntent(action)
        val triggerAt = atMs.coerceAtLeast(System.currentTimeMillis())
        appContext.catching {
            val exact = appContext.canScheduleExactAlarms
            try {
                if (exact) {
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                } else {
                    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                }
            } catch (_: SecurityException) {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }
    }

    private fun cancelAlarmLocked(action: String) {
        val pendingIntent = alarmPendingIntent(action)
        appContext.catching { alarms.cancel(pendingIntent) }
    }

    private fun alarmPendingIntent(action: String): PendingIntent {
        val intent = Intent(appContext, ReminderAlarmReceiver::class.java).setAction(action)
        val requestCode = when (action) {
            ReminderActions.ACTION_REMINDER -> 0
            ReminderActions.ACTION_EXPIRY -> 1
            else -> 2
        }
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

    // endregion

    private companion object {
        const val ACTION_EXACT_ALARM_PERMISSION = "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        const val PACE_STEP_ML = 250
        const val MAX_HYDRATION_CHECKPOINTS = 20
        const val DAYS_AHEAD = 7
        const val EARLY_TOLERANCE_MS = 1_000L
        const val MIN_SLOT_MS = 1_000L
        const val BREATHING_SLOT_MAX_MS = 30 * 60_000L
        const val WIND_DOWN_SLOT_MAX_MS = 60 * 60_000L
    }
}
