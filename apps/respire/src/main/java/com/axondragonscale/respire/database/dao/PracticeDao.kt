package com.axondragonscale.respire.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.axondragonscale.respire.database.entity.PracticeLog
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

@Dao
interface PracticeDao {

    // region Observe

    @Query("SELECT * FROM practice_log ORDER BY at DESC")
    fun observeAll(): Flow<List<PracticeLog>>

    @Query("SELECT * FROM practice_log WHERE at >= :start AND at < :end ORDER BY at DESC")
    fun observeBetween(start: Instant, end: Instant): Flow<List<PracticeLog>>

    @Query("SELECT * FROM practice_log ORDER BY at ASC")
    suspend fun getAll(): List<PracticeLog>

    // endregion

    // region Write

    @Insert
    suspend fun insert(log: PracticeLog): Long

    @Insert
    suspend fun insertAll(logs: List<PracticeLog>)

    @Upsert
    suspend fun upsert(log: PracticeLog)

    @Query("DELETE FROM practice_log WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM practice_log")
    suspend fun clear()

    // endregion
}
