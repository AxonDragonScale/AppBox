package com.axondragonscale.commons.room

import androidx.room.TypeConverter
import kotlin.time.Instant

/**
 * Created by Ronak Harkhani on 22 November 2026.
 *
 * Room TypeConverter for kotlin.time.Instant.
 * Converts between Instant and Long (epoch milliseconds).
 */
object InstantConverter {

    @TypeConverter
    fun fromInstant(instant: Instant?): Long? = instant?.toEpochMilliseconds()

    @TypeConverter
    fun toInstant(epochMilliseconds: Long?): Instant? =
        epochMilliseconds?.let(Instant::fromEpochMilliseconds)
}
