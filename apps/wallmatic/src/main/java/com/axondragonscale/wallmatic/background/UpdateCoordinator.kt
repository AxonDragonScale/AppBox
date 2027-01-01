package com.axondragonscale.wallmatic.background

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.axondragonscale.commons.catching
import com.axondragonscale.commons.catchingSuspend
import com.axondragonscale.commons.logD
import com.axondragonscale.commons.logE
import com.axondragonscale.commons.logW
import com.axondragonscale.wallmatic.core.AlbumSyncer
import com.axondragonscale.wallmatic.core.ConfigReconciler
import com.axondragonscale.wallmatic.core.WallpaperCycler
import com.axondragonscale.wallmatic.database.entity.Wallpaper
import com.axondragonscale.wallmatic.model.TargetScreen
import com.axondragonscale.wallmatic.model.WallpaperUpdateResult
import com.axondragonscale.wallmatic.repository.ConfigRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.minutes

/**
 * Owns the auto-cycle rule: change the wallpaper once `lastUpdated + interval` has passed, then
 * leave exactly one wake-up armed. The schedule is derived state, never a chain of enqueued work,
 * so every trigger can converge on the correct state independently.
 */
class UpdateCoordinator(
    private val configRepository: ConfigRepository,
    private val cycler: WallpaperCycler,
    private val reconciler: ConfigReconciler,
    private val albumSyncer: AlbumSyncer,
    private val tickScheduler: TickScheduler,
    private val workManager: WorkManager,
    private val scheduleClock: ScheduleClock,
) {

    companion object {
        private const val SYNC_WORK_NAME = "wallpaper_sync"
        private const val FALLBACK_WORK_NAME = "wallpaper_fallback"
        private const val LOCK_WAIT_TIMEOUT_MS = 60_000L
        private val SYNC_THROTTLE_MS = 5.minutes.inWholeMilliseconds

        val MAX_RETRY_DELAY = 5.minutes
    }

    private val mutex = Mutex()
    private var lastSyncEnqueueElapsedMs: Long? = null

    /** Applies the cycle if it is due — or the recorded failed target — then re-arms. */
    suspend fun applyIfDue(): WallpaperUpdateResult = withBoundedLock(
        onTimeout = { WallpaperUpdateResult.NotDue },
    ) {
        armForResult(cycler.cycleIfDue(), retryOnFailure = true)
    }

    /** Applies immediately, bypassing the interval, then re-arms from the new `lastUpdated`. */
    suspend fun applyNow(target: TargetScreen): WallpaperUpdateResult = withBoundedLock(
        onTimeout = { WallpaperUpdateResult.Failed(lockTimeout()) },
    ) {
        armForResult(cycler.cycle(target), retryOnFailure = true)
    }

    /**
     * Applies a chosen [wallpaper] to [target], skipping the cycle's random pick. The apply is
     * recorded like a cycle apply, so the schedule re-arms from the new `lastUpdated`.
     */
    suspend fun applyWallpaper(wallpaper: Wallpaper, target: TargetScreen): WallpaperUpdateResult =
        withBoundedLock(onTimeout = { WallpaperUpdateResult.Failed(lockTimeout()) }) {
            armForResult(cycler.applyWallpaper(wallpaper, target), retryOnFailure = false)
        }

    /**
     * Re-applies [wallpaper] to the screens already showing it. A wallpaper that is not current
     * anywhere changes nothing and leaves the existing tick in place.
     */
    suspend fun reapply(wallpaper: Wallpaper): WallpaperUpdateResult = withBoundedLock(
        onTimeout = { WallpaperUpdateResult.Failed(lockTimeout()) },
    ) {
        armForResult(cycler.reapply(wallpaper), retryOnFailure = false)
    }

    /** Reconciles config after an album was deleted, then re-arms. */
    suspend fun albumsChanged(): WallpaperUpdateResult = withBoundedLock(
        onTimeout = { WallpaperUpdateResult.Failed(lockTimeout()) },
    ) {
        armForResult(reconcileWithPending(), retryOnFailure = true)
    }

    /**
     * Syncs albums with the filesystem, then reconciles config and re-arms. The scan runs outside
     * the mutex so a slow SAF walk cannot block a scheduled apply.
     */
    suspend fun refresh(): WallpaperUpdateResult {
        this.catchingSuspend(onFinally = {}) { albumSyncer.syncAlbums() }
        return withBoundedLock(onTimeout = { WallpaperUpdateResult.Failed(lockTimeout()) }) {
            armForResult(reconcileWithPending(), retryOnFailure = true)
        }
    }

    /** Re-arms after the interval or mirroring changed. */
    suspend fun reschedule() = withBoundedLock(onTimeout = { Unit }) {
        armAtNextUpdate()
    }

    private suspend fun reconcileWithPending(): WallpaperUpdateResult {
        val pending = cycler.reconcilePending()
        val reconciled = reconciler.reconcile()
        return when {
            reconciled is WallpaperUpdateResult.Failed -> reconciled
            pending is WallpaperUpdateResult.Failed -> pending
            else -> reconciled ?: pending ?: WallpaperUpdateResult.NotDue
        }
    }

    private suspend fun <T> withBoundedLock(
        onTimeout: () -> T,
        block: suspend () -> T,
    ): T {
        val acquired = withTimeoutOrNull(LOCK_WAIT_TIMEOUT_MS) { mutex.lock() } != null
        if (!acquired) {
            this.logW { "Wallpaper update lock wait timed out" }
            return onTimeout()
        }
        return try {
            // Apply + commit + re-arm must finish even if the caller is cancelled; the pending
            // marker covers process death on top of this.
            withContext(NonCancellable) { block() }
        } finally {
            mutex.unlock()
        }
    }

    private suspend fun armForResult(
        result: WallpaperUpdateResult,
        retryOnFailure: Boolean,
    ): WallpaperUpdateResult {
        when (result) {
            WallpaperUpdateResult.Updated -> {
                this.logD { "Applied. Scheduling the next tick" }
                enqueueSync()
                armAtNextUpdate()
            }
            WallpaperUpdateResult.NotDue -> armAtNextUpdate()
            is WallpaperUpdateResult.Failed -> {
                if (retryOnFailure) {
                    this.logE { "Failed, retrying. cause: ${result.cause.message}" }
                    enqueueSync()
                    armRetry()
                } else {
                    this.logE { "Manual apply failed; keeping the existing schedule. cause: ${result.cause.message}" }
                    armAtNextUpdate()
                }
            }
            is WallpaperUpdateResult.Skipped -> {
                this.logW { "Skipped, waiting for the next cycle. reason: ${result.reason}" }
                armAfterInterval()
            }
        }
        return result
    }

    private suspend fun armAtNextUpdate() {
        val config = schedulableConfig() ?: return tickScheduler.cancel()
        arm(scheduleClock.nextTriggerAtMillis(config))
    }

    private suspend fun armRetry() {
        val config = schedulableConfig() ?: return tickScheduler.cancel()
        if (config.failure == null) return armAtNextUpdate()
        arm(scheduleClock.nextTriggerAtMillis(config))
    }

    /**
     * A skip leaves `lastUpdated` untouched, so `nextUpdate` is already in the past and arming it
     * would tick again immediately, forever. A skip is a condition only the user can clear (album
     * deleted, every wallpaper blacklisted), so spend the wake-up on the next full interval.
     */
    private suspend fun armAfterInterval() {
        val config = schedulableConfig() ?: return tickScheduler.cancel()
        arm(scheduleClock.nowMillis() + config.interval.inWholeMilliseconds)
    }

    private fun arm(triggerAtMillis: Long) {
        ensureFallbackScheduled()
        tickScheduler.armAt(triggerAtMillis)
    }

    private suspend fun schedulableConfig() =
        configRepository.configFlow.firstOrNull()?.takeIf { it.isInitialised }

    private fun enqueueSync() {
        val now = scheduleClock.elapsedRealtime()
        val last = lastSyncEnqueueElapsedMs
        if (last != null && now >= last && now - last < SYNC_THROTTLE_MS) {
            this.logD { "SyncWorker enqueue throttled" }
            return
        }
        lastSyncEnqueueElapsedMs = now
        this.catching {
            workManager.enqueueUniqueWork(
                SYNC_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<SyncWorker>().build(),
            )
        }
    }

    private fun lockTimeout() = IllegalStateException("Another wallpaper update is still running")

    /**
     * A periodic job evaluating the same rule. WorkManager persists its state, so it survives the
     * process death, reboot and app update that can silently drop the alarm.
     */
    private fun ensureFallbackScheduled() {
        this.catching {
            workManager.enqueueUniquePeriodicWork(
                FALLBACK_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<FallbackWorker>(15, TimeUnit.MINUTES).build(),
            )
        }
    }

}
