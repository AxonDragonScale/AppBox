package com.axondragonscale.respire.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Instant

/** One logged drink; the day it belongs to is the local day of [at]. */
@Entity(tableName = "water_log", indices = [Index("at")])
data class WaterLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Instant,
    val amountMl: Int,
)
