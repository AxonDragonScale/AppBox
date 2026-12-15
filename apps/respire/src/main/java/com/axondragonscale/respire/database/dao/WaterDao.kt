package com.axondragonscale.respire.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.axondragonscale.respire.database.entity.WaterLog
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

@Dao
interface WaterDao {

    // region Observe

    @Query("SELECT * FROM water_log ORDER BY at DESC")
    fun observeAll(): Flow<List<WaterLog>>

    /** Logs in the half-open range `[start, end)`, newest first. */
    @Query("SELECT * FROM water_log WHERE at >= :start AND at < :end ORDER BY at DESC")
    fun observeBetween(start: Instant, end: Instant): Flow<List<WaterLog>>

    // endregion

    // region Write

    @Insert
    suspend fun insert(log: WaterLog): Long

    @Upsert
    suspend fun upsert(log: WaterLog)

    @Query("DELETE FROM water_log WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM water_log")
    suspend fun clear()

    // endregion
}
