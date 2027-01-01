package com.axondragonscale.wallmatic.background

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.work.WorkManager
import com.axondragonscale.commons.catching
import com.axondragonscale.commons.logD
import com.axondragonscale.commons.onFailure
import com.axondragonscale.wallmatic.model.TargetScreen
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Created by Ronak Harkhani on 11/13/26
 */

/** A tile tap applies immediately through durable work, then re-arms from the new apply. */
abstract class TargetTileService : TileService(), KoinComponent {

    protected abstract val target: TargetScreen

    private val workManager: WorkManager by inject()

    override fun onClick() {
        this.logD { "onClick: $target" }
        this.catching {
            val enqueue = Runnable { enqueueApply() }
            if (isLocked) {
                @Suppress("DEPRECATION")
                unlockAndRun(enqueue)
            } else {
                enqueue.run()
            }
        }.onFailure {
            TileFeedback.record(applicationContext, target, TileFeedback.State.FAILED)
            refreshTile()
        }
    }

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    private fun enqueueApply() {
        this.catching {
            TileFeedback.record(applicationContext, target, TileFeedback.State.PENDING)
            refreshTile()
            ApplyNowWorker.enqueue(workManager, target)
        }.onFailure {
            TileFeedback.record(applicationContext, target, TileFeedback.State.FAILED)
            refreshTile()
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val state = TileFeedback.state(applicationContext, target)
        tile.state = if (state == TileFeedback.State.FAILED) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.subtitle = when (state) {
            TileFeedback.State.PENDING -> "Updating…"
            TileFeedback.State.FAILED -> "Couldn't apply"
            TileFeedback.State.SUCCESS, null -> null
        }
        tile.updateTile()
    }

}

class WallmaticTileService : TargetTileService() {
    override val target = TargetScreen.Both
}

class HomeTileService : TargetTileService() {
    override val target = TargetScreen.Home
}

class LockTileService : TargetTileService() {
    override val target = TargetScreen.Lock
}

/** Last manual-apply state per tile, shared between the worker and the tile's listening callback. */
internal object TileFeedback {

    private const val PREFS = "wallmatic_tile_feedback"
    private const val TAG = "TileFeedback"

    enum class State { PENDING, SUCCESS, FAILED }

    private fun key(target: TargetScreen) = "result_${target.name}"

    fun record(context: Context, target: TargetScreen, state: State) {
        val app = context.applicationContext
        TAG.catching {
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(key(target), state.name)
                .apply()
            TileService.requestListeningState(app, ComponentName(app, serviceClass(target)))
        }
    }

    fun state(context: Context, target: TargetScreen): State? =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key(target), null)
            ?.let { stored -> State.entries.firstOrNull { it.name == stored } }

    private fun serviceClass(target: TargetScreen): Class<out TileService> = when (target) {
        TargetScreen.Both -> WallmaticTileService::class.java
        TargetScreen.Home -> HomeTileService::class.java
        TargetScreen.Lock -> LockTileService::class.java
    }

}
