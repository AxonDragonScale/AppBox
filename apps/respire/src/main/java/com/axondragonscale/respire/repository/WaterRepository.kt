package com.axondragonscale.respire.repository

import com.axondragonscale.commons.TIMEZONE
import com.axondragonscale.commons.endOfDay
import com.axondragonscale.commons.startOfDay
import com.axondragonscale.respire.database.dao.WaterDao
import com.axondragonscale.respire.database.entity.WaterLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

class WaterRepository(
    private val dao: WaterDao,
) : WaterDao by dao {

    /** Answers the row id so the last log can be undone. */
    suspend fun log(amountMl: Int, at: Instant = Clock.System.now()): Long =
        dao.insert(WaterLog(at = at, amountMl = amountMl))

    suspend fun logAt(amountMl: Int, at: Instant): Long = dao.insert(WaterLog(at = at, amountMl = amountMl))

    /** Changes the amount of an existing log in place. */
    suspend fun editAmount(id: Long, amountMl: Int) = dao.updateAmount(id, amountMl)

    /** [date]'s logs oldest first, as the Water log sheet and History day detail list them. */
    fun observeDay(date: LocalDate, tz: TimeZone = TIMEZONE): Flow<List<WaterLog>> =
        dao.observeBetween(date.startOfDay(tz), date.endOfDay(tz))
            .map { logs -> logs.sortedBy { it.at } }
}
