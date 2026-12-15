package com.axondragonscale.respire.repository

import com.axondragonscale.commons.TIMEZONE
import com.axondragonscale.commons.endOfDay
import com.axondragonscale.commons.startOfDay
import com.axondragonscale.respire.database.dao.WaterDao
import com.axondragonscale.respire.database.entity.WaterLog
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

class WaterRepository(
    private val dao: WaterDao,
) : WaterDao by dao {

    /** Logs a drink now and answers the row id, so the last one can be undone. */
    suspend fun log(amountMl: Int, at: Instant = Clock.System.now()): Long =
        dao.insert(WaterLog(at = at, amountMl = amountMl))

    /** Every log of the local day containing [date], newest first. */
    fun observeDay(date: LocalDate, tz: TimeZone = TIMEZONE): Flow<List<WaterLog>> =
        dao.observeBetween(date.startOfDay(tz), date.endOfDay(tz))
}
