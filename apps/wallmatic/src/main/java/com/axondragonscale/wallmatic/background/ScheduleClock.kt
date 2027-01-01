package com.axondragonscale.wallmatic.background

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.axondragonscale.commons.catching
import com.axondragonscale.wallmatic.model.WallmaticConfig
import com.axondragonscale.wallmatic.model.WallpaperFailure

/**
 * Cadence arithmetic against both the wall clock and the boot-relative monotonic clock.
 *
 * The monotonic anchor keeps `TIME_SET` from shortening or stretching the interval; when the boot
 * id differs (or is unavailable) the stored wall-clock deadline is the fallback.
 */
class ScheduleClock(context: Context) {

    private val appContext = context.applicationContext
    private val currentBootCount: Int? by lazy {
        "ScheduleClock".catching {
            Settings.Global.getInt(appContext.contentResolver, Settings.Global.BOOT_COUNT, 0)
        }.getSuccessResultOrNull()?.takeIf { it > 0 }
    }

    fun nowMillis(): Long = System.currentTimeMillis()

    fun elapsedRealtime(): Long = SystemClock.elapsedRealtime()

    fun bootCount(): Int? = currentBootCount

    /** Milliseconds until `lastUpdated + interval`; negative when overdue, null when never applied. */
    fun remainingUntilNextUpdate(config: WallmaticConfig): Long? {
        val intervalMs = config.interval.inWholeMilliseconds
        val anchorElapsed = config.lastUpdatedElapsedRealtime
        if (anchorElapsed != null && isCurrentBoot(config.bootCount)) {
            val nowElapsed = elapsedRealtime()
            if (anchorElapsed <= nowElapsed) return intervalMs - (nowElapsed - anchorElapsed)
        }
        val next = config.nextUpdate?.toEpochMilliseconds() ?: return null
        return next - nowMillis()
    }

    /** Milliseconds until the bounded failure retry is due, or null when auto-retries are exhausted. */
    fun remainingUntilFailureRetry(failure: WallpaperFailure): Long? {
        val delayMs = failure.retryDelay?.inWholeMilliseconds ?: return null
        return remainingFromAnchor(
            anchorElapsed = failure.atElapsedRealtime,
            anchorBoot = failure.bootCount,
            anchorWall = failure.at.toEpochMilliseconds(),
            delayMs = delayMs,
        )
    }

    /** Milliseconds until the next normal-interval evaluation after the fast retries are exhausted. */
    fun remainingUntilFailureFallback(failure: WallpaperFailure, interval: Long): Long =
        remainingFromAnchor(
            anchorElapsed = failure.atElapsedRealtime,
            anchorBoot = failure.bootCount,
            anchorWall = failure.at.toEpochMilliseconds(),
            delayMs = interval,
        )

    /** The single wall-clock instant the next wake-up should aim for. */
    fun nextTriggerAtMillis(config: WallmaticConfig): Long {
        val now = nowMillis()
        val failure = config.failure
        if (failure != null) {
            val retryRemaining = remainingUntilFailureRetry(failure)
            if (retryRemaining != null) return now + retryRemaining.coerceAtLeast(0)
            val fallbackRemaining = remainingUntilFailureFallback(failure, config.interval.inWholeMilliseconds)
            val updateRemaining = remainingUntilNextUpdate(config)
            val remaining = listOfNotNull(fallbackRemaining, updateRemaining).maxOrNull() ?: 0
            return now + remaining.coerceAtLeast(0)
        }
        val remaining = remainingUntilNextUpdate(config) ?: return now
        return now + remaining.coerceAtLeast(0)
    }

    private fun remainingFromAnchor(
        anchorElapsed: Long?,
        anchorBoot: Int?,
        anchorWall: Long,
        delayMs: Long,
    ): Long {
        if (anchorElapsed != null && isCurrentBoot(anchorBoot)) {
            val nowElapsed = elapsedRealtime()
            if (anchorElapsed <= nowElapsed) return delayMs - (nowElapsed - anchorElapsed)
        }
        return anchorWall + delayMs - nowMillis()
    }

    private fun isCurrentBoot(anchorBoot: Int?): Boolean {
        val boot = currentBootCount ?: return false
        return anchorBoot != null && anchorBoot == boot
    }

}
