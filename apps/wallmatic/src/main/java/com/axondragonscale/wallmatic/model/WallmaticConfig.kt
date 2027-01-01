package com.axondragonscale.wallmatic.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Created by Ronak Harkhani on 11/13/26
 */

data class ScreenConfig(
    val albumId: Int? = null,
    val currentWallpaperId: Int? = null,
)

data class WallpaperFailure(
    val target: TargetScreen,
    val at: Instant,
    val attempts: Int = 1,
    val atElapsedRealtime: Long? = null,
    val bootCount: Int? = null,
) {
    /** Null once the bounded auto-retries are exhausted; a manual retry still bypasses it. */
    val retryDelay: Duration?
        get() = when (attempts.coerceAtLeast(1)) {
            1 -> 5.minutes
            2 -> 15.minutes
            3 -> 1.hours
            else -> null
        }
}

/** The chosen apply persisted before touching WallpaperManager so a crash resumes the same pick. */
data class PendingApply(
    val target: TargetScreen,
    val homeWallpaperId: Int?,
    val lockWallpaperId: Int?,
    val startedAt: Instant,
    val recordFailureOnFailure: Boolean,
)

data class WallmaticConfig(
    val interval: Duration = Interval.default,
    val lastUpdated: Instant? = null,
    val mirrorHomeForLock: Boolean = true,
    val home: ScreenConfig = ScreenConfig(),
    val lock: ScreenConfig = ScreenConfig(),
    val failure: WallpaperFailure? = null,
    val pendingApply: PendingApply? = null,
    val lastUpdatedElapsedRealtime: Long? = null,
    val bootCount: Int? = null,
) {
    val isInitialised: Boolean get() = home.albumId != null || (!mirrorHomeForLock && lock.albumId != null)
    val nextUpdate: Instant? get() = lastUpdated?.plus(interval)

    fun albumIdFor(target: TargetScreen): Int? = when (target) {
        TargetScreen.Home -> home.albumId
        TargetScreen.Lock -> if (mirrorHomeForLock) home.albumId else lock.albumId
        TargetScreen.Both -> home.albumId ?: lock.albumId
    }

    fun currentWallpaperIdFor(target: TargetScreen): Int? = when (target) {
        TargetScreen.Home -> home.currentWallpaperId
        TargetScreen.Lock -> if (mirrorHomeForLock) home.currentWallpaperId else lock.currentWallpaperId
        TargetScreen.Both -> home.currentWallpaperId ?: lock.currentWallpaperId
    }

    /** Screens already showing [wallpaperId]; a mirrored Lock follows Home. */
    fun currentTargetFor(wallpaperId: Int): TargetScreen? {
        val homeCurrent = home.currentWallpaperId == wallpaperId
        val lockCurrent = if (mirrorHomeForLock) homeCurrent else lock.currentWallpaperId == wallpaperId
        return when {
            homeCurrent && lockCurrent -> TargetScreen.Both
            homeCurrent -> TargetScreen.Home
            lockCurrent -> TargetScreen.Lock
            else -> null
        }
    }

    /** The screens [albumId] is explicitly configured on; mirrored Lock counts as Home. */
    fun activeTargetsFor(albumId: Int): Set<TargetScreen> = buildSet {
        if (home.albumId == albumId) add(TargetScreen.Home)
        if (!mirrorHomeForLock && lock.albumId == albumId) add(TargetScreen.Lock)
    }

    fun activeLabelFor(albumId: Int): String? {
        val targets = activeTargetsFor(albumId)
        if (targets.isEmpty()) return null
        val onHome = TargetScreen.Home in targets
        val onLock = TargetScreen.Lock in targets
        return when {
            onHome && onLock -> TargetScreen.Both.label
            mirrorHomeForLock && onHome -> TargetScreen.Both.label
            onHome -> TargetScreen.Home.label
            else -> TargetScreen.Lock.label
        }
    }

    /** Menu entries that would change [albumId]'s activation. */
    fun activatableTargetsFor(albumId: Int): List<TargetScreen> =
        if (mirrorHomeForLock) {
            if (home.albumId == albumId) emptyList() else listOf(TargetScreen.Both)
        } else {
            buildList {
                if (home.albumId != albumId) add(TargetScreen.Home)
                if (lock.albumId != albumId) add(TargetScreen.Lock)
            }
        }

    fun resolvesFailure(applied: TargetScreen): Boolean {
        val failed = failure?.target ?: return true
        return applied == TargetScreen.Both ||
            applied == failed ||
            (mirrorHomeForLock && applied == TargetScreen.Home)
    }

    fun activate(albumId: Int, target: TargetScreen): WallmaticConfig {
        val screen = ScreenConfig(albumId = albumId)
        return when (target) {
            TargetScreen.Home -> copy(home = screen, failure = null)
            TargetScreen.Lock ->
                if (mirrorHomeForLock) copy(home = screen, failure = null)
                else copy(lock = screen, failure = null)
            TargetScreen.Both -> copy(home = screen, lock = screen, failure = null)
        }
    }

    fun firstRun(albumId: Int): WallmaticConfig = WallmaticConfig(
        interval = Interval.default,
        mirrorHomeForLock = true,
        home = ScreenConfig(albumId = albumId),
        lock = ScreenConfig(albumId = albumId),
    )

    /** Forgets Home's album and any failure recorded for Home; a Lock-only failure survives. */
    fun clearHome(): WallmaticConfig = copy(home = ScreenConfig()).clearFailureFor(TargetScreen.Home)

    /** Forgets Lock's album and any failure recorded for Lock; a Home-only failure survives. */
    fun clearLock(): WallmaticConfig = copy(lock = ScreenConfig()).clearFailureFor(TargetScreen.Lock)

    /** Clears [failure] only when it covers [target]; the other screen's failure is untouched. */
    fun clearFailureFor(target: TargetScreen): WallmaticConfig {
        val failed = failure ?: return this
        val clears = when (failed.target) {
            TargetScreen.Home -> target.isHome()
            TargetScreen.Lock -> target.isLock()
            TargetScreen.Both -> target == TargetScreen.Both || target.isHome() || target.isLock()
        }
        return if (clears) copy(failure = null) else this
    }

    /** Records a failed apply without advancing [lastUpdated], so the cycle stays due. */
    fun recordFailure(
        target: TargetScreen,
        at: Instant,
        atElapsedRealtime: Long? = null,
        bootCount: Int? = null,
    ): WallmaticConfig = copy(
        failure = nextFailure(target, at, atElapsedRealtime, bootCount),
    )

    /** The failure record a failure of [target] at [at] should become, carrying the attempt count. */
    fun nextFailure(
        target: TargetScreen,
        at: Instant,
        atElapsedRealtime: Long? = null,
        bootCount: Int? = null,
    ): WallpaperFailure {
        val attempts = failure?.attempts?.plus(1) ?: 1
        return WallpaperFailure(
            target = target,
            at = at,
            attempts = attempts,
            atElapsedRealtime = atElapsedRealtime,
            bootCount = bootCount,
        )
    }

    /**
     * Records a successful apply. [target] is what was attempted, not necessarily what succeeded.
     * A null [failure] clears the recorded failure only when [target] resolves it.
     */
    fun recordApplied(
        target: TargetScreen,
        homeWallpaperId: Int?,
        lockWallpaperId: Int?,
        at: Instant,
        failure: WallpaperFailure? = null,
        atElapsedRealtime: Long? = null,
        bootCount: Int? = null,
    ): WallmaticConfig {
        var next = copy(
            lastUpdated = at,
            lastUpdatedElapsedRealtime = atElapsedRealtime,
            bootCount = bootCount,
        )
        if (target.isHome() && homeWallpaperId != null) {
            next = next.copy(home = home.copy(currentWallpaperId = homeWallpaperId))
        }
        if (target.isLock() && lockWallpaperId != null) {
            next = next.copy(lock = lock.copy(currentWallpaperId = lockWallpaperId))
        }
        return when {
            failure != null -> next.copy(failure = failure)
            resolvesFailure(target) -> next.copy(failure = null)
            else -> next
        }
    }
}
