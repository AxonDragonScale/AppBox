package com.axondragonscale.respire.ui.history

import com.axondragonscale.commons.TIMEZONE
import com.axondragonscale.commons.abbreviated
import com.axondragonscale.respire.database.entity.PracticeLog
import com.axondragonscale.respire.database.entity.WaterLog
import com.axondragonscale.respire.model.DayPlan
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.PracticeOutcome
import com.axondragonscale.respire.model.RespireSettings
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import java.util.Locale
import kotlin.math.roundToInt

internal fun formatDayTitle(date: LocalDate): String =
    "${date.dayOfWeek.abbreviated} ${date.day.toString().padStart(2, '0')}"

internal fun formatLitres(ml: Int): String {
    val text = String.format(Locale.US, "%.2f", ml / 1000.0).trimEnd('0')
    return if (text.endsWith('.')) "${text}0" else text
}

internal fun formatWaterOfGoal(totalMl: Int, goalMl: Int): String =
    "${formatLitres(totalMl)}\u00A0of\u00A0${formatLitres(goalMl)}\u00A0L"

internal const val WATER_LABEL = "Water"
internal const val EYE_BREAKS_LABEL = "Eye breaks"
internal const val BODY_RESETS_LABEL = "Body resets"
internal const val BREATHING_LABEL = "Breathing"
internal const val WIND_DOWN_LABEL = "Wind-down"

internal fun PracticeKind.historyLabel(): String = when (this) {
    PracticeKind.HYDRATION -> WATER_LABEL
    PracticeKind.EYE_BREAK -> EYE_BREAKS_LABEL
    PracticeKind.DESK_BODY -> BODY_RESETS_LABEL
    PracticeKind.BREATHING -> BREATHING_LABEL
    PracticeKind.WIND_DOWN -> WIND_DOWN_LABEL
}

internal data class PracticeSummary(
    val kind: PracticeKind,
    val done: Int,
    val due: Int,
    val seconds: Int,
) {
    val historyValue: String
        get() = when (kind) {
            PracticeKind.EYE_BREAK, PracticeKind.DESK_BODY ->
                if (due > 0) "$done of $due" else "$done done"
            PracticeKind.BREATHING -> "${(seconds / 60.0).roundToInt().coerceAtLeast(1)}\u00A0min"
            PracticeKind.WIND_DOWN -> "Done"
            PracticeKind.HYDRATION -> ""
        }

    val detailValue: String
        get() = when (kind) {
            PracticeKind.EYE_BREAK, PracticeKind.DESK_BODY ->
                if (due > 0) "$done of $due done" else "$done done"
            PracticeKind.BREATHING -> historyValue
            PracticeKind.WIND_DOWN -> "Done"
            PracticeKind.HYDRATION -> ""
        }
}

/** The recorded practices for one local day, in the History display order. */
internal fun recordedPractices(
    date: LocalDate,
    logs: List<PracticeLog>,
    settings: RespireSettings,
): List<PracticeSummary> {
    val done = logs.filter { it.outcome == PracticeOutcome.DONE }
    if (done.isEmpty()) return emptyList()
    val plan = DayPlan(settings)
    return listOf(PracticeKind.EYE_BREAK, PracticeKind.DESK_BODY, PracticeKind.BREATHING, PracticeKind.WIND_DOWN)
        .mapNotNull { kind ->
            val sessions = done.filter { it.kind == kind }
            if (sessions.isEmpty()) return@mapNotNull null
            val due = when (kind) {
                PracticeKind.EYE_BREAK, PracticeKind.DESK_BODY -> plan.slotsOn(date, kind).size
                else -> 0
            }
            PracticeSummary(
                kind = kind,
                done = sessions.size,
                due = due,
                seconds = sessions.sumOf { it.seconds },
            )
        }
}

internal fun localDateOf(log: WaterLog): LocalDate =
    log.at.toLocalDateTime(TIMEZONE).date

internal fun localDateOf(log: PracticeLog): LocalDate =
    log.at.toLocalDateTime(TIMEZONE).date

/** Days shown newest first: up to 30 recent days including blank ones, then older recorded days. */
internal fun historyDates(
    today: LocalDate,
    water: List<WaterLog>,
    practice: List<PracticeLog>,
): List<LocalDate> {
    val recorded = buildSet {
        water.forEach { add(localDateOf(it)) }
        practice.filter { it.outcome == PracticeOutcome.DONE }.forEach { add(localDateOf(it)) }
    }.filter { it <= today }
    if (recorded.isEmpty()) return emptyList()
    val recordedDesc = recorded.sortedDescending()
    val recentCutoff = today.minus(HISTORY_WINDOW_DAYS - 1, DateTimeUnit.DAY)
    val recentRecorded = recordedDesc.filter { it >= recentCutoff }
    if (recentRecorded.isEmpty()) return recordedDesc
    val windowStart = recentRecorded.last()
    val recent = generateSequence(today) { date ->
        date.minus(1, DateTimeUnit.DAY).takeIf { it >= windowStart }
    }.toList()
    val older = recordedDesc.filter { it < windowStart }
    return recent + older
}

private const val HISTORY_WINDOW_DAYS = 30
