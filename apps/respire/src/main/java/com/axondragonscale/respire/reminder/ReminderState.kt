package com.axondragonscale.respire.reminder

import android.content.Context
import android.content.SharedPreferences
import com.axondragonscale.commons.catching
import com.axondragonscale.commons.enumOrNull
import com.axondragonscale.commons.log
import com.axondragonscale.respire.model.DeskRoutine
import com.axondragonscale.respire.model.PracticeKind

internal data class ScheduledReminder(
    val kind: PracticeKind,
    val atMs: Long,
    val endMs: Long,
    val hardEndMs: Long,
    val routine: DeskRoutine?,
)

internal data class LiveReminder(
    val kind: PracticeKind,
    val slotStartMs: Long,
    val slotEndMs: Long,
    val hardEndMs: Long,
    val dueAtMs: Long,
    val snoozeCount: Int,
    val routine: DeskRoutine?,
) {
    fun isShowing(nowMs: Long): Boolean = dueAtMs <= nowMs
}

/** Persists pending and live reminder state across process death, reboot and app update. */
internal class ReminderStateStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun scheduled(): ScheduledReminder? {
        val kind = enumOrNull<PracticeKind>(prefs.getString(KEY_SCHED_KIND, null)) ?: return null
        if (!prefs.contains(KEY_SCHED_AT)) return null
        return ScheduledReminder(
            kind = kind,
            atMs = prefs.getLong(KEY_SCHED_AT, 0),
            endMs = prefs.getLong(KEY_SCHED_END, 0),
            hardEndMs = prefs.getLong(KEY_SCHED_HARD_END, 0),
            routine = enumOrNull<DeskRoutine>(prefs.getString(KEY_SCHED_ROUTINE, null)),
        )
    }

    fun saveScheduled(reminder: ScheduledReminder?) = commit {
        if (reminder == null) {
            remove(KEY_SCHED_KIND)
            remove(KEY_SCHED_AT)
            remove(KEY_SCHED_END)
            remove(KEY_SCHED_HARD_END)
            remove(KEY_SCHED_ROUTINE)
        } else {
            putString(KEY_SCHED_KIND, reminder.kind.name)
            putLong(KEY_SCHED_AT, reminder.atMs)
            putLong(KEY_SCHED_END, reminder.endMs)
            putLong(KEY_SCHED_HARD_END, reminder.hardEndMs)
            if (reminder.routine == null) remove(KEY_SCHED_ROUTINE) else putString(KEY_SCHED_ROUTINE, reminder.routine.name)
        }
    }

    fun live(): LiveReminder? {
        val kind = enumOrNull<PracticeKind>(prefs.getString(KEY_LIVE_KIND, null)) ?: return null
        if (!prefs.contains(KEY_LIVE_SLOT_START)) return null
        return LiveReminder(
            kind = kind,
            slotStartMs = prefs.getLong(KEY_LIVE_SLOT_START, 0),
            slotEndMs = prefs.getLong(KEY_LIVE_SLOT_END, 0),
            hardEndMs = prefs.getLong(KEY_LIVE_HARD_END, 0),
            dueAtMs = prefs.getLong(KEY_LIVE_DUE_AT, 0),
            snoozeCount = prefs.getInt(KEY_LIVE_SNOOZE_COUNT, 0),
            routine = enumOrNull<DeskRoutine>(prefs.getString(KEY_LIVE_ROUTINE, null)),
        )
    }

    fun saveLive(reminder: LiveReminder?) = commit {
        if (reminder == null) {
            remove(KEY_LIVE_KIND)
            remove(KEY_LIVE_SLOT_START)
            remove(KEY_LIVE_SLOT_END)
            remove(KEY_LIVE_HARD_END)
            remove(KEY_LIVE_DUE_AT)
            remove(KEY_LIVE_SNOOZE_COUNT)
            remove(KEY_LIVE_ROUTINE)
        } else {
            putString(KEY_LIVE_KIND, reminder.kind.name)
            putLong(KEY_LIVE_SLOT_START, reminder.slotStartMs)
            putLong(KEY_LIVE_SLOT_END, reminder.slotEndMs)
            putLong(KEY_LIVE_HARD_END, reminder.hardEndMs)
            putLong(KEY_LIVE_DUE_AT, reminder.dueAtMs)
            putInt(KEY_LIVE_SNOOZE_COUNT, reminder.snoozeCount)
            if (reminder.routine == null) remove(KEY_LIVE_ROUTINE) else putString(KEY_LIVE_ROUTINE, reminder.routine.name)
        }
    }

    private fun commit(block: SharedPreferences.Editor.() -> Unit) {
        catching {
            val editor = prefs.edit()
            editor.block()
            editor.commit()
        }.also { result ->
            result.getFailureResultOrNull()?.let { error -> this@ReminderStateStore.log { error } }
        }
    }

    private companion object {
        const val PREFS_NAME = "respire_reminder_state"
        const val KEY_SCHED_KIND = "scheduled_kind"
        const val KEY_SCHED_AT = "scheduled_at"
        const val KEY_SCHED_END = "scheduled_end"
        const val KEY_SCHED_HARD_END = "scheduled_hard_end"
        const val KEY_SCHED_ROUTINE = "scheduled_routine"
        const val KEY_LIVE_KIND = "live_kind"
        const val KEY_LIVE_SLOT_START = "live_slot_start"
        const val KEY_LIVE_SLOT_END = "live_slot_end"
        const val KEY_LIVE_HARD_END = "live_hard_end"
        const val KEY_LIVE_DUE_AT = "live_due_at"
        const val KEY_LIVE_SNOOZE_COUNT = "live_snooze_count"
        const val KEY_LIVE_ROUTINE = "live_routine"
    }
}
