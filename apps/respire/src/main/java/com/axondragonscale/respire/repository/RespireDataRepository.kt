package com.axondragonscale.respire.repository

import androidx.room.withTransaction
import com.axondragonscale.respire.database.RespireDatabase
import com.axondragonscale.respire.database.entity.PracticeLog
import com.axondragonscale.respire.database.entity.WaterLog
import com.axondragonscale.respire.model.RespireSettings

/** Cross-table data operations: transactional replace and clear. */
class RespireDataRepository(
    private val database: RespireDatabase,
    private val prefs: RespirePrefsRepository,
) {

    /** Replaces every record and setting atomically for backup import. */
    suspend fun replaceAll(water: List<WaterLog>, practice: List<PracticeLog>, settings: RespireSettings) {
        database.withTransaction {
            database.waterDao().clear()
            database.practiceDao().clear()
            if (water.isNotEmpty()) database.waterDao().insertAll(water)
            if (practice.isNotEmpty()) database.practiceDao().insertAll(practice)
        }
        prefs.replaceSettings(settings)
    }

    /** Deletes every water and practice record; settings and pause state stay untouched. */
    suspend fun clearHistory() {
        database.withTransaction {
            database.waterDao().clear()
            database.practiceDao().clear()
        }
    }
}
