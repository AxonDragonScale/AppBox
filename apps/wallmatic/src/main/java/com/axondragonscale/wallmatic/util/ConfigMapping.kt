package com.axondragonscale.wallmatic.util

import com.axondragonscale.wallmatic.model.Interval
import com.axondragonscale.wallmatic.model.PendingApply
import com.axondragonscale.wallmatic.model.ScreenConfig
import com.axondragonscale.wallmatic.model.TargetScreen
import com.axondragonscale.wallmatic.model.WallmaticConfig
import com.axondragonscale.wallmatic.model.WallpaperFailure
import com.axondragonscale.wallmatic.proto.Config
import com.axondragonscale.wallmatic.proto.Screen
import com.axondragonscale.wallmatic.proto.ScreenConfig as ProtoScreenConfig
import com.axondragonscale.wallmatic.proto.config
import com.axondragonscale.wallmatic.proto.failure
import com.axondragonscale.wallmatic.proto.pendingApply
import com.axondragonscale.wallmatic.proto.screenConfig
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * Created by Ronak Harkhani on 11/13/26
 */

internal fun Config.toDomain(): WallmaticConfig {
    val updatedAt = lastUpdated.takeIf { it > 0 }?.let(Instant::fromEpochMilliseconds)
    val boot = bootCount.takeIf { it > 0 }
    val elapsedAtUpdate = lastUpdatedElapsedRealtime.takeIf { it > 0 && updatedAt != null && boot != null }
    return WallmaticConfig(
        interval = updateInterval.takeIf { it > 0 }?.milliseconds?.let(Interval::coerce) ?: Interval.default,
        lastUpdated = updatedAt,
        mirrorHomeForLock = mirrorHomeForLock,
        home = home.toDomain(),
        lock = lock.toDomain(),
        failure = failureOrNull(),
        pendingApply = pendingApplyOrNull(),
        lastUpdatedElapsedRealtime = elapsedAtUpdate,
        bootCount = boot,
    )
}

internal fun WallmaticConfig.toProto(): Config = config {
    updateInterval = interval.inWholeMilliseconds
    lastUpdated = this@toProto.lastUpdated?.toEpochMilliseconds() ?: 0
    mirrorHomeForLock = this@toProto.mirrorHomeForLock
    home = this@toProto.home.toProto()
    lock = this@toProto.lock.toProto()
    this@toProto.failure?.let { recorded ->
        failure = failure {
            target = recorded.target.toScreen()
            at = recorded.at.toEpochMilliseconds()
            attempts = recorded.attempts
            atElapsedRealtime = recorded.atElapsedRealtime ?: 0
            bootCount = recorded.bootCount ?: 0
        }
    }
    this@toProto.pendingApply?.let { pending ->
        pendingApply = pendingApply {
            target = pending.target.toScreen()
            homeWallpaperId = pending.homeWallpaperId ?: 0
            lockWallpaperId = pending.lockWallpaperId ?: 0
            startedAt = pending.startedAt.toEpochMilliseconds()
            recordFailureOnFailure = pending.recordFailureOnFailure
        }
    }
    lastUpdatedElapsedRealtime = this@toProto.lastUpdatedElapsedRealtime ?: 0
    bootCount = this@toProto.bootCount ?: 0
}

private fun Config.failureOrNull(): WallpaperFailure? {
    if (!hasFailure()) return null
    val target = failure.target.toTargetScreenOrNull() ?: return null
    if (failure.at <= 0) return null
    val boot = failure.bootCount.takeIf { it > 0 }
    return WallpaperFailure(
        target = target,
        at = Instant.fromEpochMilliseconds(failure.at),
        attempts = failure.attempts.coerceAtLeast(1),
        atElapsedRealtime = failure.atElapsedRealtime.takeIf { it > 0 && boot != null },
        bootCount = boot,
    )
}

private fun Config.pendingApplyOrNull(): PendingApply? {
    if (!hasPendingApply()) return null
    val target = pendingApply.target.toTargetScreenOrNull() ?: return null
    if (pendingApply.startedAt <= 0) return null
    val homeId = pendingApply.homeWallpaperId.takeIf { it > 0 }
    val lockId = pendingApply.lockWallpaperId.takeIf { it > 0 }
    if (homeId == null && lockId == null) return null
    return PendingApply(
        target = target,
        homeWallpaperId = homeId,
        lockWallpaperId = lockId,
        startedAt = Instant.fromEpochMilliseconds(pendingApply.startedAt),
        recordFailureOnFailure = pendingApply.recordFailureOnFailure,
    )
}

private fun ScreenConfig.toProto() = screenConfig {
    albumId = this@toProto.albumId ?: 0
    currentWallpaperId = this@toProto.currentWallpaperId ?: 0
}

private fun ProtoScreenConfig.toDomain() = ScreenConfig(
    albumId = albumId.takeIf { it > 0 },
    currentWallpaperId = currentWallpaperId.takeIf { it > 0 },
)

private fun Screen.toTargetScreenOrNull(): TargetScreen? = when (this) {
    Screen.SCREEN_HOME -> TargetScreen.Home
    Screen.SCREEN_LOCK -> TargetScreen.Lock
    Screen.SCREEN_BOTH -> TargetScreen.Both
    else -> null
}

private fun TargetScreen.toScreen(): Screen = when (this) {
    TargetScreen.Home -> Screen.SCREEN_HOME
    TargetScreen.Lock -> Screen.SCREEN_LOCK
    TargetScreen.Both -> Screen.SCREEN_BOTH
}
