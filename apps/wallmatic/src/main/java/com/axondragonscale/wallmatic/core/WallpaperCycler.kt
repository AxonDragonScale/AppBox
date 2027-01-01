package com.axondragonscale.wallmatic.core

import com.axondragonscale.commons.logD
import com.axondragonscale.commons.logE
import com.axondragonscale.commons.logW
import com.axondragonscale.wallmatic.background.ScheduleClock
import com.axondragonscale.wallmatic.database.entity.Wallpaper
import com.axondragonscale.wallmatic.model.PendingApply
import com.axondragonscale.wallmatic.model.TargetScreen
import com.axondragonscale.wallmatic.model.WallmaticConfig
import com.axondragonscale.wallmatic.model.WallpaperUpdateResult
import com.axondragonscale.wallmatic.repository.ConfigRepository
import com.axondragonscale.wallmatic.repository.WallmaticRepository
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/**
 * Created by Ronak Harkhani on 11/13/26
 */

/**
 * Picks and persists wallpaper changes. The Android side of an apply lives in [WallpaperApplier];
 * this class owns config, album selection and the cadence rule.
 */
class WallpaperCycler(
    private val configRepository: ConfigRepository,
    private val repository: WallmaticRepository,
    private val applier: WallpaperApplier,
    private val scheduleClock: ScheduleClock,
) {

    /**
     * Applies the cycle if it is due, or retries the recorded failed target within its bounded
     * backoff, then returns the outcome. This is the only path that honours the interval.
     */
    suspend fun cycleIfDue(): WallpaperUpdateResult {
        reconcilePending()?.let { return it }

        val config = configRepository.configFlow.firstOrNull() ?: run {
            this.logD { "Wallpaper update skipped. Config is null" }
            return WallpaperUpdateResult.Skipped("Config is null")
        }

        if (!config.isInitialised) {
            this.logD { "Wallpaper update skipped. isInitialised: false" }
            return WallpaperUpdateResult.Skipped("Config is not initialised")
        }

        config.failure?.let { failure ->
            val retryRemaining = scheduleClock.remainingUntilFailureRetry(failure)
            if (retryRemaining != null) {
                if (retryRemaining > 0) {
                    this.logD { "Failed target retry not due yet. target: ${failure.target}" }
                    return WallpaperUpdateResult.NotDue
                }
                this.logD { "Wallpaper update retrying failed target: ${failure.target}, attempts: ${failure.attempts}" }
                val result = cycle(failure.target)
                if (result is WallpaperUpdateResult.Skipped) {
                    // The retried target can no longer be applied; clear it so it cannot starve the
                    // other screen on every wake-up.
                    configRepository.update { current -> current.clearFailureFor(failure.target) }
                }
                return result
            }
            // Fast retries are exhausted: fall back to the normal interval from the last failure.
            val fallbackRemaining = scheduleClock.remainingUntilFailureFallback(
                failure = failure,
                interval = config.interval.inWholeMilliseconds,
            )
            if (fallbackRemaining > 0) {
                this.logD { "Failed target fast retries exhausted; waiting for the next cycle." }
                return WallpaperUpdateResult.NotDue
            }
        }

        val nextRemaining = scheduleClock.remainingUntilNextUpdate(config)
        if (nextRemaining != null && nextRemaining > 0) {
            this.logD { "Wallpaper update skipped. Next update not due yet." }
            return WallpaperUpdateResult.NotDue
        }

        val homeConfigured = config.home.albumId != null
        val lockConfigured = config.lock.albumId != null
        val mirror = config.mirrorHomeForLock && homeConfigured
        val target = when {
            homeConfigured && (lockConfigured || mirror) -> TargetScreen.Both
            homeConfigured -> TargetScreen.Home
            lockConfigured -> TargetScreen.Lock
            else -> null
        }
        if (target == null) {
            this.logD { "Wallpaper update skipped. No album configured." }
            return WallpaperUpdateResult.Skipped("No album configured")
        }

        return cycle(target)
    }

    /**
     * Reconciles an interrupted apply from a previous process: the chosen wallpapers persisted in
     * `pendingApply` are re-applied to the same screens instead of picking different ones.
     */
    suspend fun reconcilePending(): WallpaperUpdateResult? {
        val pending = configRepository.configFlow.firstOrNull()?.pendingApply ?: return null
        this.logW {
            "Resuming interrupted apply. target: ${pending.target}, " +
                "homeId: ${pending.homeWallpaperId}, lockId: ${pending.lockWallpaperId}"
        }

        val homeWallpaper = pending.homeWallpaperId?.let { repository.getWallpaper(it) }
        val lockWallpaper = pending.lockWallpaperId?.let { repository.getWallpaper(it) }
        if (homeWallpaper == null && lockWallpaper == null) {
            configRepository.update { it.copy(pendingApply = null) }
            this.logW { "Pending apply had no surviving wallpaper; cleared" }
            return null
        }

        val now = Clock.System.now()
        val elapsedNow = scheduleClock.elapsedRealtime()
        val boot = scheduleClock.bootCount()

        return withContext(NonCancellable) {
            var homeAppliedId: Int? = null
            var lockAppliedId: Int? = null
            var failure: Exception? = null
            var failedTarget: TargetScreen? = null
            val sameWallpaper = pending.homeWallpaperId != null &&
                pending.homeWallpaperId == pending.lockWallpaperId &&
                homeWallpaper != null

            if (sameWallpaper && homeWallpaper != null) {
                val wallpaper = homeWallpaper
                val outcome = applier.applyScreens(wallpaper, TargetScreen.Both)
                if (outcome.usedStreamFallback) {
                    this@WallpaperCycler.logW {
                        "Custom crop not applied; stream fallback used. wallpaperId: ${wallpaper.id}"
                    }
                }
                if (outcome.appliedHome) homeAppliedId = wallpaper.id
                if (outcome.appliedLock) lockAppliedId = wallpaper.id
                val screenFailed = when {
                    !outcome.appliedHome && !outcome.appliedLock -> TargetScreen.Both
                    !outcome.appliedHome -> TargetScreen.Home
                    !outcome.appliedLock -> TargetScreen.Lock
                    else -> null
                }
                if (screenFailed != null) {
                    failure = outcome.error ?: IllegalStateException("Pending apply failed. wallpaperId: ${wallpaper.id}")
                    failedTarget = screenFailed
                }
            } else {
                if (homeWallpaper != null) {
                    val outcome = applier.applyScreens(homeWallpaper, TargetScreen.Home)
                    if (outcome.usedStreamFallback) {
                        this@WallpaperCycler.logW {
                            "Custom crop not applied; stream fallback used. wallpaperId: ${homeWallpaper.id}"
                        }
                    }
                    if (outcome.appliedHome) {
                        homeAppliedId = homeWallpaper.id
                    } else {
                        failure = outcome.error ?: IllegalStateException("Pending home apply failed. wallpaperId: ${homeWallpaper.id}")
                        failedTarget = TargetScreen.Home
                    }
                }
                if (lockWallpaper != null) {
                    val outcome = applier.applyScreens(lockWallpaper, TargetScreen.Lock)
                    if (outcome.usedStreamFallback) {
                        this@WallpaperCycler.logW {
                            "Custom crop not applied; stream fallback used. wallpaperId: ${lockWallpaper.id}"
                        }
                    }
                    if (outcome.appliedLock) {
                        lockAppliedId = lockWallpaper.id
                    } else {
                        failure = failure ?: outcome.error
                            ?: IllegalStateException("Pending lock apply failed. wallpaperId: ${lockWallpaper.id}")
                        failedTarget = failedTarget ?: TargetScreen.Lock
                    }
                }
            }

            val cause = failure
            val target = failedTarget ?: pending.target
            val applied = homeAppliedId != null || lockAppliedId != null
            if (!applied) {
                configRepository.update { current ->
                    var next = current.copy(pendingApply = null)
                    if (cause != null && pending.recordFailureOnFailure) {
                        next = next.recordFailure(target, now, elapsedNow, boot)
                    }
                    next
                }
                if (cause != null) {
                    this@WallpaperCycler.logE { "Pending apply failed. cause: ${cause.message}" }
                    return@withContext WallpaperUpdateResult.Failed(cause)
                }
                return@withContext null
            }

            val recordedTarget = when {
                homeAppliedId != null && lockAppliedId != null -> TargetScreen.Both
                homeAppliedId != null -> TargetScreen.Home
                lockAppliedId != null -> TargetScreen.Lock
                else -> pending.target
            }
            configRepository.update { current ->
                val recordedFailure = if (cause != null && pending.recordFailureOnFailure) {
                    current.nextFailure(target, now, elapsedNow, boot)
                } else {
                    null
                }
                current.recordApplied(
                    target = recordedTarget,
                    homeWallpaperId = homeAppliedId,
                    lockWallpaperId = lockAppliedId,
                    at = now,
                    failure = recordedFailure,
                    atElapsedRealtime = elapsedNow,
                    bootCount = boot,
                ).copy(pendingApply = null)
            }
            if (cause == null) {
                this@WallpaperCycler.logD { "Pending apply committed" }
                return@withContext WallpaperUpdateResult.Updated
            }
            this@WallpaperCycler.logE { "Pending apply partially committed. cause: ${cause.message}" }
            return@withContext WallpaperUpdateResult.Failed(cause)
        }
    }

    /**
     * Applies a random wallpaper for [target], bypassing the interval.
     *
     * Config is only persisted for screens that actually applied: `currentWallpaperId` is written
     * per applied screen, and `lastUpdated` advances as soon as one screen applied so a screen that
     * rejects the change cannot block the cadence.
     *
     * A screen whose album is missing or has no whitelisted wallpaper is skipped independently and
     * the other screen is still attempted. [WallpaperUpdateResult.Failed] is reserved for an apply
     * that actually failed and always wins over a skip reason.
     */
    suspend fun cycle(target: TargetScreen): WallpaperUpdateResult {
        reconcilePending()

        this.logD { "Wallpaper update start. target: $target" }

        val config = configRepository.configFlow.firstOrNull() ?: run {
            this.logD { "Wallpaper update skipped. Config is null" }
            return WallpaperUpdateResult.Skipped("Config is null")
        }

        if (!config.isInitialised) {
            this.logD { "Wallpaper update skipped. isInitialised: false" }
            return WallpaperUpdateResult.Skipped("Config is not initialised")
        }

        val now = Clock.System.now()
        val elapsedNow = scheduleClock.elapsedRealtime()
        val boot = scheduleClock.bootCount()

        val homeConfigured = config.home.albumId != null
        val lockConfigured = config.lock.albumId != null
        // Without a Home album there is nothing to mirror from.
        val mirror = config.mirrorHomeForLock && homeConfigured

        val applyHome = homeConfigured && (target.isHome() || mirror)
        val applyLock = lockConfigured && target.isLock() && !mirror

        val homeAlbumId = config.home.albumId
        val lockAlbumId = config.albumIdFor(TargetScreen.Lock)
        val homeAlbum = homeAlbumId?.takeIf { applyHome }?.let { repository.getFullAlbum(it) }
        val lockAlbum = lockAlbumId?.takeIf { applyLock }?.let { repository.getFullAlbum(it) }

        var homeSelectedId: Int? = null
        var lockSelectedId: Int? = null
        var homePending: Wallpaper? = null
        var lockPending: Wallpaper? = null
        var homeSkipped = false
        var lockSkipped = false
        var skipReason: String? = null
        var pendingHomeId: Int? = null
        var pendingLockId: Int? = null

        if (applyHome) {
            if (homeAlbum == null) {
                this.logD { "Home album not found. homeAlbumId: $homeAlbumId" }
                homeSkipped = true
                skipReason = skipReason ?: "Album not found. home: $homeAlbumId"
            } else {
                val whitelist = homeAlbum.whitelistedWallpapers()
                if (whitelist.isEmpty()) {
                    this.logW { "Home wallpaper skipped. No whitelisted wallpaper. homeAlbumId: $homeAlbumId" }
                    homeSkipped = true
                    skipReason = skipReason ?: "No whitelisted wallpaper in album. homeAlbumId: $homeAlbumId"
                } else {
                    this.logD { "Updating home wallpaper. homeAlbumId: $homeAlbumId" }
                    val currentId = config.currentWallpaperIdFor(TargetScreen.Home)
                    val onlyCurrent = whitelist.size == 1 && whitelist.single().id == currentId
                    val picked = if (onlyCurrent) {
                        whitelist.single()
                    } else {
                        val pool = if (currentId != null && whitelist.size > 1) {
                            whitelist.filter { it.id != currentId }.ifEmpty { whitelist }
                        } else {
                            whitelist
                        }
                        pool.randomOrNull()
                    }
                    if (picked == null) {
                        homeSkipped = true
                        skipReason = skipReason ?: "No whitelisted wallpaper in album. homeAlbumId: $homeAlbumId"
                    } else if (onlyCurrent) {
                        // Single-item album already showing it: advance the cadence without decoding.
                        homeSelectedId = picked.id
                        if (mirror) lockSelectedId = picked.id
                        this.logD { "Home wallpaper already current. wallpaperId: ${picked.id}" }
                    } else {
                        homePending = picked
                        val applyTarget = effectiveTarget(config, TargetScreen.Home)
                        pendingHomeId = picked.id
                        if (applyTarget == TargetScreen.Both) pendingLockId = picked.id
                    }
                }
            }
        }

        if (applyLock) {
            if (lockAlbum == null) {
                this.logD { "Lock album not found. lockAlbumId: $lockAlbumId" }
                lockSkipped = true
                skipReason = skipReason ?: "Album not found. lock: $lockAlbumId"
            } else {
                val whitelist = lockAlbum.whitelistedWallpapers()
                if (whitelist.isEmpty()) {
                    this.logW { "Lock wallpaper skipped. No whitelisted wallpaper. lockAlbumId: $lockAlbumId" }
                    lockSkipped = true
                    skipReason = skipReason ?: "No whitelisted wallpaper in album. lockAlbumId: $lockAlbumId"
                } else {
                    this.logD { "Updating lock wallpaper. lockAlbumId: $lockAlbumId" }
                    val currentId = config.currentWallpaperIdFor(TargetScreen.Lock)
                    val onlyCurrent = whitelist.size == 1 && whitelist.single().id == currentId
                    val picked = if (onlyCurrent) {
                        whitelist.single()
                    } else {
                        val pool = if (currentId != null && whitelist.size > 1) {
                            whitelist.filter { it.id != currentId }.ifEmpty { whitelist }
                        } else {
                            whitelist
                        }
                        pool.randomOrNull()
                    }
                    if (picked == null) {
                        lockSkipped = true
                        skipReason = skipReason ?: "No whitelisted wallpaper in album. lockAlbumId: $lockAlbumId"
                    } else if (onlyCurrent) {
                        lockSelectedId = picked.id
                        this.logD { "Lock wallpaper already current. wallpaperId: ${picked.id}" }
                    } else {
                        lockPending = picked
                        pendingLockId = picked.id
                    }
                }
            }
        }

        val homeToApply = homePending
        val lockToApply = lockPending
        val hasPendingApply = homeToApply != null || lockToApply != null

        // Persist the pick before touching WallpaperManager and commit non-cancellably, so process
        // death or cancellation between apply and config write resumes the same wallpaper.
        return withContext(NonCancellable) {
            if (hasPendingApply) {
                configRepository.update { current ->
                    current.copy(
                        pendingApply = PendingApply(
                            target = target,
                            homeWallpaperId = pendingHomeId,
                            lockWallpaperId = pendingLockId,
                            startedAt = now,
                            recordFailureOnFailure = true,
                        ),
                    )
                }
            }

            var firstFailure: Exception? = null
            var firstFailedTarget: TargetScreen? = null

            if (homeToApply != null) {
                val applyTarget = effectiveTarget(config, TargetScreen.Home)
                val outcome = applier.applyScreens(homeToApply, applyTarget)
                if (outcome.usedStreamFallback) {
                    this@WallpaperCycler.logW {
                        "Custom crop not applied; stream fallback used. wallpaperId: ${homeToApply.id}"
                    }
                }
                if (applyTarget == TargetScreen.Both) {
                    if (outcome.appliedHome) homeSelectedId = homeToApply.id
                    if (outcome.appliedLock) lockSelectedId = homeToApply.id
                    val screenFailed = when {
                        !outcome.appliedHome && !outcome.appliedLock -> TargetScreen.Both
                        !outcome.appliedHome -> TargetScreen.Home
                        !outcome.appliedLock -> TargetScreen.Lock
                        else -> null
                    }
                    if (screenFailed != null) {
                        firstFailure = firstFailure ?: outcome.error
                            ?: IllegalStateException("Home apply failed. wallpaperId: ${homeToApply.id}")
                        firstFailedTarget = firstFailedTarget ?: screenFailed
                    }
                } else if (outcome.appliedHome) {
                    homeSelectedId = homeToApply.id
                } else {
                    firstFailure = firstFailure ?: outcome.error
                        ?: IllegalStateException("Home apply failed. wallpaperId: ${homeToApply.id}")
                    firstFailedTarget = firstFailedTarget ?: TargetScreen.Home
                }
            }

            if (lockToApply != null) {
                val outcome = applier.applyScreens(lockToApply, TargetScreen.Lock)
                if (outcome.usedStreamFallback) {
                    this@WallpaperCycler.logW {
                        "Custom crop not applied; stream fallback used. wallpaperId: ${lockToApply.id}"
                    }
                }
                if (outcome.appliedLock) {
                    lockSelectedId = lockToApply.id
                } else {
                    firstFailure = firstFailure ?: outcome.error
                        ?: IllegalStateException("Lock apply failed. wallpaperId: ${lockToApply.id}")
                    firstFailedTarget = firstFailedTarget ?: TargetScreen.Lock
                }
            }

            val cause = firstFailure
            val applied = homeSelectedId != null || lockSelectedId != null
            if (!applied) {
                if (cause != null) {
                    this@WallpaperCycler.logE { "Wallpaper update failed. Nothing applied. cause: ${cause.message}" }
                    // Nothing applied, so the cadence must not advance: record the failure only and let
                    // the coordinator retry the recorded target.
                    configRepository.update { current ->
                        current.recordFailure(firstFailedTarget ?: target, now, elapsedNow, boot)
                            .copy(pendingApply = null)
                    }
                    return@withContext WallpaperUpdateResult.Failed(cause)
                }

                val reason = skipReason ?: "No target applied and no failure recorded. target: $target"
                this@WallpaperCycler.logW { "Wallpaper update skipped. Nothing applied. reason: $reason" }
                configRepository.update { current ->
                    var next = current.copy(pendingApply = null)
                    val failed = next.failure
                    if (failed != null && failureOverlapsSkipped(failed.target, homeSkipped, lockSkipped)) {
                        next = next.copy(failure = null)
                    }
                    next
                }
                return@withContext WallpaperUpdateResult.Skipped(reason)
            }

            // Record exactly the screens that applied, so a lock-only config writes the Lock id.
            val recordedTarget = when {
                homeSelectedId != null && lockSelectedId != null -> TargetScreen.Both
                homeSelectedId != null -> TargetScreen.Home
                lockSelectedId != null -> TargetScreen.Lock
                else -> target
            }
            configRepository.update { current ->
                val failure = cause?.let {
                    current.nextFailure(firstFailedTarget ?: target, now, elapsedNow, boot)
                }
                var next = current.recordApplied(
                    target = recordedTarget,
                    homeWallpaperId = homeSelectedId,
                    lockWallpaperId = lockSelectedId,
                    at = now,
                    failure = failure,
                    atElapsedRealtime = elapsedNow,
                    bootCount = boot,
                ).copy(pendingApply = null)
                val oldFailure = current.failure
                if (failure == null && next.failure != null && oldFailure != null &&
                    failureOverlapsSkipped(oldFailure.target, homeSkipped, lockSkipped)
                ) {
                    next = next.copy(failure = null)
                }
                next
            }
            if (cause == null) {
                this@WallpaperCycler.logD { "Wallpaper update complete" }
                return@withContext WallpaperUpdateResult.Updated
            }

            this@WallpaperCycler.logE { "Wallpaper update partially applied. cause: ${cause.message}" }
            return@withContext WallpaperUpdateResult.Failed(cause)
        }
    }

    /**
     * Applies [wallpaper] to [target] and records it as current, exactly as a cycle apply does.
     * Only the pick is bypassed, so the next tick stays a full interval away.
     *
     * While mirroring, Home and Lock are one wallpaper, so any request is applied and recorded as
     * Both; otherwise a request for one screen would leave the other on an older wallpaper.
     */
    suspend fun applyWallpaper(wallpaper: Wallpaper, target: TargetScreen): WallpaperUpdateResult {
        reconcilePending()

        val now = Clock.System.now()
        val elapsedNow = scheduleClock.elapsedRealtime()
        val boot = scheduleClock.bootCount()
        val config = configRepository.configFlow.firstOrNull()
            ?: return WallpaperUpdateResult.Skipped("Config is null")
        val appliedTarget = effectiveTarget(config, target)
        val pendingHomeId = wallpaper.id.takeIf { appliedTarget.isHome() }
        val pendingLockId = wallpaper.id.takeIf { appliedTarget.isLock() }

        return withContext(NonCancellable) {
            configRepository.update { current ->
                current.copy(
                    pendingApply = PendingApply(
                        target = appliedTarget,
                        homeWallpaperId = pendingHomeId,
                        lockWallpaperId = pendingLockId,
                        startedAt = now,
                        recordFailureOnFailure = false,
                    ),
                )
            }

            val outcome = applier.applyScreens(wallpaper, appliedTarget)
            if (outcome.usedStreamFallback) {
                this@WallpaperCycler.logW {
                    "Custom crop not applied; stream fallback used. wallpaperId: ${wallpaper.id}"
                }
            }
            val homeId = wallpaper.id.takeIf { outcome.appliedHome }
            val lockId = wallpaper.id.takeIf { outcome.appliedLock }
            val cause = outcome.error ?: if (!outcome.appliedAny) {
                IllegalStateException("Wallpaper apply applied nothing. wallpaperId: ${wallpaper.id}")
            } else {
                null
            }

            if (!outcome.appliedAny) {
                this@WallpaperCycler.logE { "Wallpaper apply failed. wallpaperId: ${wallpaper.id}, cause: ${cause?.message}" }
                configRepository.update { it.copy(pendingApply = null) }
                return@withContext WallpaperUpdateResult.Failed(cause!!)
            }

            val recordedTarget = when {
                homeId != null && lockId != null -> TargetScreen.Both
                homeId != null -> TargetScreen.Home
                lockId != null -> TargetScreen.Lock
                else -> appliedTarget
            }
            configRepository.update { current ->
                current.recordApplied(
                    target = recordedTarget,
                    homeWallpaperId = homeId,
                    lockWallpaperId = lockId,
                    at = now,
                    atElapsedRealtime = elapsedNow,
                    bootCount = boot,
                ).copy(pendingApply = null)
            }
            if (cause == null) {
                this@WallpaperCycler.logD { "Wallpaper applied. wallpaperId: ${wallpaper.id}, target: $appliedTarget" }
                return@withContext WallpaperUpdateResult.Updated
            }
            this@WallpaperCycler.logE { "Wallpaper partially applied. wallpaperId: ${wallpaper.id}, cause: ${cause.message}" }
            return@withContext WallpaperUpdateResult.Failed(cause)
        }
    }

    /** Re-applies [wallpaper] to the screens already showing it; not current anywhere -> NotDue. */
    suspend fun reapply(wallpaper: Wallpaper): WallpaperUpdateResult {
        reconcilePending()
        val config = configRepository.configFlow.firstOrNull() ?: return WallpaperUpdateResult.NotDue
        val target = config.currentTargetFor(wallpaper.id) ?: return WallpaperUpdateResult.NotDue
        return applyWallpaper(wallpaper, target)
    }

    /** Mirroring makes Home and Lock one target; every apply and record goes through this. */
    private fun effectiveTarget(config: WallmaticConfig, target: TargetScreen): TargetScreen =
        if (config.mirrorHomeForLock && config.home.albumId != null) TargetScreen.Both else target

    private fun failureOverlapsSkipped(
        failed: TargetScreen,
        homeSkipped: Boolean,
        lockSkipped: Boolean,
    ): Boolean = when (failed) {
        TargetScreen.Home -> homeSkipped
        TargetScreen.Lock -> lockSkipped
        TargetScreen.Both -> homeSkipped || lockSkipped
    }

}
