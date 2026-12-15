package com.axondragonscale.respire.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.axondragonscale.commons.room.InstantConverter
import com.axondragonscale.commons.room.createDatabase
import com.axondragonscale.respire.database.dao.PracticeDao
import com.axondragonscale.respire.database.dao.WaterDao
import com.axondragonscale.respire.database.entity.PracticeLog
import com.axondragonscale.respire.database.entity.WaterLog

@Database(
    entities = [WaterLog::class, PracticeLog::class],
    version = RespireDatabase.DB_VERSION,
)
@TypeConverters(InstantConverter::class)
abstract class RespireDatabase : RoomDatabase() {

    companion object {
        const val DB_NAME = "respire.db"
        const val DB_VERSION = 1

        /** Must be called only once; call it from DI. */
        fun create(): RespireDatabase = createDatabase<RespireDatabase>(DB_NAME)
    }

    abstract fun waterDao(): WaterDao
    abstract fun practiceDao(): PracticeDao
}
