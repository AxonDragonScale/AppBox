package com.axondragonscale.respire.repository

import com.axondragonscale.commons.TIMEZONE
import com.axondragonscale.commons.endOfDay
import com.axondragonscale.commons.startOfDay
import com.axondragonscale.respire.database.dao.PracticeDao
import com.axondragonscale.respire.database.entity.PracticeLog
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.PracticeOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

class PracticeRepository(
    private val dao: PracticeDao,
) : PracticeDao by dao {

    /** The records of the local day containing [date], newest first. */
    fun observeDay(date: LocalDate, tz: TimeZone = TIMEZONE): Flow<List<PracticeLog>> =
        dao.observeBetween(date.startOfDay(tz), date.endOfDay(tz))

    suspend fun record(
        kind: PracticeKind,
        outcome: PracticeOutcome,
        at: Instant = Clock.System.now(),
        seconds: Int = 0,
        detail: String = "",
    ): Long = dao.insert(PracticeLog(kind = kind, outcome = outcome, at = at, seconds = seconds, detail = detail))
}
