package com.axondragonscale.respire.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.PracticeOutcome
import kotlin.time.Instant

/** One answered or missed reminder. [seconds] is a real session length; [detail] names the
 * technique or routine, empty for a practice that has neither. */
@Entity(tableName = "practice_log", indices = [Index("at")])
data class PracticeLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: PracticeKind,
    val outcome: PracticeOutcome,
    val at: Instant,
    val seconds: Int = 0,
    val detail: String = "",
)
