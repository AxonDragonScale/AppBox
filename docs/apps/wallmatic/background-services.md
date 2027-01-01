---
title: "Wallmatic — background services"
status: current
summary: "The nextUpdate = lastUpdated + interval rule, how Doze, reboots, alarms and workers keep exactly one wake-up armed, and how a saved crop is re-applied."
read_when: "Debugging missed updates, Doze or reboot behaviour, or alarm and worker wiring."
---

> Context: [Main](../../context.md) > [Wallmatic](./context.md) > Background Services

# Wallmatic — Background Services

This document covers the wallpaper update system: what triggers a cycle, how the timer survives Doze and reboots, and the workers around it. For module overview, database schema and config, see [Wallmatic context](./context.md).

## The rule

```
nextUpdate = lastUpdated + interval
```

A cycle is due once `nextUpdate` has passed. Every trigger runs the same rule — apply if due, then leave exactly one wake-up armed. The schedule is derived from `lastUpdated` in the DataStore, never encoded in a chain of enqueued work, so a lost trigger costs at most one cycle and any later trigger repairs it.

`UpdateCoordinator.applyIfDue()` is the only scheduled entry point, guarded by a `Mutex` so an alarm,
an app start and a fallback run cannot apply twice. Every coordinator entry point (`applyIfDue`,
`applyNow`, `applyWallpaper`, `reapply`, `albumsChanged`, `refresh`, `reschedule`) waits for that
lock with a bounded timeout; apply + commit + re-arm run under `NonCancellable` so cancellation
cannot leave the schedule half-updated. A timed-out `applyIfDue` returns `NotDue`; the other
operations return `Failed` with a lock-timeout cause. `refresh` and `albumsChanged` reconcile any
interrupted pending apply before reconciling config. Outputs are `WallpaperUpdateResult`; UI callers
map `Failed` and `Skipped` to snackbar copy through `UpdateResultExt.errorMessage()` while `Updated`
and `NotDue` stay silent.

| Outcome of the attempt | Next wake-up |
|---|---|
| `Updated` | `nextUpdate` computed from the new `lastUpdated`, plus a throttled `SyncWorker` enqueue |
| `NotDue` | the current deadline (failure backoff or `nextUpdate`) |
| `Failed` from cycle/tile/reconcile/refresh | bounded failure backoff (5 m → 15 m → 1 h), then the normal interval; plus a throttled `SyncWorker` enqueue |
| `Failed` from manual apply/reapply | existing deadline — no failure record, no retry, no sync enqueue |
| `Skipped` | `now + interval` — never retried early; no `SyncWorker` enqueue |
| config missing or not initialised | alarm cancelled |

`Skipped` does not advance `lastUpdated`; a `Failed` attempt advances it only when at least one
screen applied. When nothing applied, `nextUpdate` is already in the past and arming it would tick
again immediately, so the recorded `failure` drives a bounded retry instead. The failure record
keeps `target`, `at`, `attempts` and a monotonic anchor; `WallpaperFailure.retryDelay` is 5 minutes
after the first failure, 15 after the second and 1 hour after the third, returning `null` once fast
retries are exhausted. With no retry delay left, the next wake-up is the later of the normal
interval from the failure and the normal `nextUpdate`. A successful apply that resolves the target
clears the record; a retried target that is `Skipped` clears its failure (via target-scoped
`clearFailureFor`) so it cannot starve the other screen on every wake-up, and a successful cycle
clears a failure that overlaps a skipped screen. `clearHome()` / `clearLock()` only clear a failure
for that screen, so the other screen's failure survives. Manual `applyWallpaper` and `reapply`
failures are not recorded: the schedule keeps its existing deadline and does not retry that target.

The two cycle outcomes age differently: a failed apply can clear on its own, so it retries on the
bounded backoff and enqueues `SyncWorker` so a wallpaper deleted from disk is pruned before the
retry picks again. A skip is a condition only the user can clear — the album is gone, or every
wallpaper in it is blacklisted — so it waits a full interval instead of burning a wake-up on
something that cannot change. `Skipped` deliberately does not enqueue `SyncWorker`: a permanently
skipped album would otherwise rescan its SAF folders on every cycle.

### Pending apply

`WallpaperCycler` writes the chosen wallpaper ids into `Config.pendingApply` **before** it touches
`WallpaperManager`, under `NonCancellable`, then applies and commits the config and clears the
marker in the same non-cancellable region. If the process dies or is cancelled between apply and
commit, the next entry (`cycleIfDue`, `cycle`, `applyWallpaper`, `reapply`, or
`UpdateCoordinator.refresh`/`albumsChanged`) runs `reconcilePending()` first: it re-applies the same
persisted wallpaper ids instead of picking new ones, commits the applied screens and clears the
marker. A pending record whose wallpaper rows no longer exist is cleared without applying. The
record carries `recordFailureOnFailure` — true for cycle picks, false for manual applies — so a
resumed manual apply never fabricates a failure record.

## TickScheduler — the timer

One `AlarmManager` alarm: `RTC_WAKEUP` with `setAndAllowWhileIdle`, one explicit `PendingIntent` at a fixed request code. Setting an alarm replaces the previous one, so re-arming is idempotent and a duplicate tick is impossible.

Why not the alternatives:

- **`setExactAndAllowWhileIdle`** — precise, but needs `SCHEDULE_EXACT_ALARM`, which Android 14+ denies by default to apps targeting API 33+; the user would have to grant it in settings.
- **`PeriodicWorkRequest`** — 15-minute floor plus up to 5 minutes of flex, and the job is deferrable, so a 15-minute interval would drift to 20–30.
- **`OneTimeWorkRequest` with `setInitialDelay`** — the same JobScheduler deferral as any other job: fine for housekeeping, useless as a clock.

`setAndAllowWhileIdle` needs no permission and is delivered during Doze, throttled to roughly
9 minutes, and batching adds about a minute awake, so intervals near the 5-minute minimum can drift
while idle. In active use alarms are batched to about a minute, so a 15-minute interval lands within
about a minute of due. That idle drift is accepted rather than asking for `SCHEDULE_EXACT_ALARM`.

## ScheduleClock — the cadence arithmetic

`ScheduleClock` stores and evaluates a monotonic anchor alongside the wall clock. Each `lastUpdated`
also writes `lastUpdatedElapsedRealtime` and the current `Settings.Global.BOOT_COUNT`; while that
boot is still current, remaining time is computed from `SystemClock.elapsedRealtime()`, so a
`TIME_SET` or timezone change cannot shorten or stretch the interval. After a reboot (or when the
boot count is unavailable) it falls back to the stored wall-clock deadline. Failure retry and
fallback deadlines use the same anchor rules, and `nextTriggerAtMillis(config)` is the single
function the coordinator arms from.

## TickReceiver — the triggers

One receiver for everything that starts or invalidates a tick.

| Action | Why |
|---|---|
| `ACTION_TICK` | the alarm itself |
| `BOOT_COMPLETED` | alarms do not survive a reboot |
| `TIME_SET`, `TIMEZONE_CHANGED` | an `RTC` trigger is wall-clock, so the deadline must be re-armed after a clock change |
| `MY_PACKAGE_REPLACED` | an app update clears all alarms |

`onReceive` arms a provisional tick at `now + UpdateCoordinator.MAX_RETRY_DELAY` *before* calling
`goAsync()`. The alarm that fired has already been consumed, so without this a process death during
the update would leave nothing armed at all. It then enqueues the expedited unique
`ApplyDueWorker` and waits at most 3 seconds for the enqueue future inside `goAsync()`, so the
receiver is never held open for the wallpaper work itself; the worker refines the provisional tick
to the exact deadline.

## ApplyDueWorker and ApplyNowWorker

`ApplyDueWorker` (unique name `wallpaper_apply_due`, `KEEP`) is an expedited `CoroutineWorker` that
runs `applyIfDue()` and returns `Result.success()` once the coordinator returns. An unexpected
throw is caught and returns `Result.retry()` up to two attempts, then `Result.failure()`, so a
crashing apply cannot loop forever.

`ApplyNowWorker` (unique name per target, `KEEP`) is the durable path for tile taps: it parses the
target, runs `applyNow(target)`, and records tile feedback — `SUCCESS` only when the result is
`Updated`, `FAILED` otherwise, including an exception or invalid target. Both workers are
registered in Koin.

## FallbackWorker — the durability net

A 15-minute periodic `CoroutineWorker` whose whole body is `applyIfDue()`. It is not the timer and
its imprecision does not matter: in the normal case it finds the cycle not due and does a single
DataStore read.

It exists because an alarm lives in `system_server` and can be cleared without the app ever learning
about it — OEM battery managers, force-stops, an update whose broadcast was missed. WorkManager
persists its own state in a database and reschedules after a reboot, so this is the layer that
cannot silently vanish. Both layers evaluate the same idempotent rule, so running them together is
harmless. Like the other workers, it catches unexpected throws and retries up to two attempts before
failing.

## SyncWorker

Plain one-shot `CoroutineWorker` (unique work name, `KEEP`) that runs
`UpdateCoordinator.refresh()` — `AlbumSyncer.syncAlbums()` outside the mutex, then
`reconcilePending()` and `ConfigReconciler.reconcile()` under it. Enqueued by `UpdateCoordinator`
after an applied or failed cycle, throttled to about five minutes so repeated retries do not pile
up scans, and called directly by `WallmaticActivity.onCreate` once per process (a process-wide guard
means configuration-change recreation does not re-run it) and the Dev Tools sync action. It catches
unexpected throws and retries up to two attempts before failing.

It is deliberately off the timed path: `syncAlbums()` scans SAF folders and can take seconds, while
a tick runs inside the ~10-second window a doze-exempt alarm grants a receiver. Applying a wallpaper
only needs Room, so the tick stays IO-bound. The reconcile half is cheap — Room and config only,
never the filesystem — and repairs any pending apply a dead process left behind.

SAF probes are classified, not guessed. `FileUtil` queries `DocumentsContract` through
`ContentResolver` and checks persisted read grants, returning `Present`, `Absent` or `Unreadable`
(a failed query or missing grant is unreadable, never absent). `AlbumSyncer` isolates failures per
album and per folder, logs and keeps unreadable files/folders, prunes only confirmed-absent direct
wallpapers via `deleteWallpapers` and folders via `reconcileFolder` / `deleteFullFolder`, and wraps
each reconcile in a DAO transaction. A sync failure never blocks the reconcile or update that
follows.

## WallpaperCycler and WallpaperApplier

`WallpaperCycler` owns selection, persistence and the cadence rule; `WallpaperApplier` owns the
Android half of an apply. The cycler never decodes a bitmap and the applier never reads config.

### WallpaperCycler (`apps/wallmatic/src/main/java/com/axondragonscale/wallmatic/core/WallpaperCycler.kt`)

- `cycleIfDue()`: first reconciles any `pendingApply`, then reads config and honours the interval. Config missing or not initialised → `Skipped`. A recorded `failure` retries that target when its bounded backoff is due; while the backoff is still in the future it is `NotDue`, and once fast retries are exhausted it waits for the later of the failure fallback (normal interval from the failure) and `nextUpdate`. A non-null `nextUpdate` still in the future → `NotDue`; a null `nextUpdate` (never applied) is due. Otherwise it resolves the due target from the configured albums (`Home`, `Lock`, or `Both`) and delegates to `cycle(target)`; nothing configured → `Skipped`
- `cycle(target)`: loads the album(s), picks a random non-blacklisted wallpaper per applied screen and applies each through `WallpaperApplier.applyScreens()`. The pick excludes the current wallpaper when the album has more than one, so it cannot repeat immediately. A single-item album already showing its only wallpaper advances the schedule (`currentWallpaperId` + `lastUpdated`) without decoding. Before touching `WallpaperManager` it writes `pendingApply`; the apply, config commit and clearing of that marker run under `NonCancellable`. Config is persisted for the screens that actually applied — `currentWallpaperId` per applied screen, `lastUpdated` as soon as one screen applied — and returns `Updated`, `Skipped(reason)` or `Failed(cause)`. A missing file or a revoked URI grant is a failure, not a leaked descriptor
- A missing album, or one whose whitelist is empty (every wallpaper blacklisted), is not a failure: that screen is skipped independently with a warning, and the other screen is still applied. If no screen applied and nothing threw, the result is `Skipped(reason)` and any recorded failure overlapping a skipped screen is cleared; a failure cause always wins over a skip reason, and `Failed` stays reserved for an apply that actually failed
- A failed apply is never persisted as a success: if nothing applied, `lastUpdated` stays unadvanced and a `WallpaperFailure` is recorded; if only some screens applied, the successes are persisted and `lastUpdated` advances, while `Failed` carries the first failure and the failed screen is recorded. A successful apply that resolves the failed target clears the record; a skipped retried target clears its own failure so it cannot starve the other screen
- `applyWallpaper(wallpaper, target)` skips the random pick but otherwise records like a cycle apply, with `recordFailureOnFailure = false`; a failure clears `pendingApply` but records no `WallpaperFailure`, so the schedule keeps its existing deadline and does not retry that target. Mirroring goes through one `effectiveTarget` rule, so any request — `Set Home` included — is applied and recorded as `Both`; Home and Lock cannot diverge. `reapply(wallpaper)` resolves the screens already showing it through `config.currentTargetFor()` and returns `NotDue` when it is not current anywhere
- When `mirrorHomeForLock = true`: one pick from the home album is applied to both screens, and every apply and record is `Both`
- The explicit `cycle(target)` bypasses the interval check — used by `UpdateCoordinator.applyNow()` for tiles, album changes and the failure row's `RETRY`

### WallpaperApplier

`applyScreens(wallpaper, target)` returns an `ApplyOutcome` with independent Home/Lock results,
never throws except cancellation or non-OOM `Error`s, and `apply(wallpaper, target)` wraps the
outcome error as a `Result`. It streams a wallpaper with no custom crop and decodes one with a crop
— both paths are in [Wallmatic context](./context.md#apply) — and writes Home and Lock separately
with single flags. An `OutOfMemoryError` or any custom-crop failure falls back to the stream path
and flags `usedStreamFallback`, which the cycler logs. `applySize()` falls back through window
metrics and display metrics to a fixed size, and `applySize()`/`sourceSize()` expose the target
bounds and probed source dimensions for Dev Tools. Logged failures identify the wallpaper by id
rather than its URI.

## Quick Settings Tiles

Three `TileService`s for immediate manual wallpaper changes from the notification shade, all in
`apps/wallmatic/src/main/java/com/axondragonscale/wallmatic/background/TileServices.kt`. They extend
`TargetTileService`, which owns the tap handling and the injected `WorkManager`; each subclass only
declares its target.

| Service | Target | Icon |
|---|---|---|
| `WallmaticTileService` | Both screens | `ic_replace_image` |
| `HomeTileService` | Home only | `ic_home_replace_image` |
| `LockTileService` | Lock only | `ic_lock_replace_image` |

A tap records `PENDING` feedback, refreshes the tile, and enqueues `ApplyNowWorker` for its target;
on a locked device it uses `unlockAndRun` first. The worker runs `UpdateCoordinator.applyNow(target)`
— bypassing the interval, persisting the applied screens and re-arming from the new `lastUpdated` —
then records `SUCCESS` (`Updated`) or `FAILED` (anything else). `TileFeedback` keeps the last state
per target in shared preferences: `PENDING` shows `Updating…`, `FAILED` shows `Couldn't apply` and
the inactive tile state, and `SUCCESS`/none clear the subtitle. `onStartListening` refreshes the
tile from the stored state.

`Set Home` / `Set Lock` / `Set Both` in a wallpaper's long-press menu takes the same mutex-guarded
path through `UpdateCoordinator.applyWallpaper()`: the chosen wallpaper is applied immediately,
`currentWallpaperId` is written for the targets actually applied (`Both` writes both), and
`lastUpdated` advances before the tick is re-armed. With mirroring on, every target is applied and
recorded as `Both`. A failed apply is not recorded as current and, unlike a cycle failure, records no
`WallpaperFailure`, so the schedule keeps its deadline instead of retrying that target.

## Saving a crop

Saving in the editor's edit mode writes only the three crop columns, then asks the coordinator to
re-apply the wallpaper if it is already showing:

```
1. Wallpaper editor (edit mode) → UPDATE wallpaper SET focalX / focalY / zoom WHERE id
       ↓
2. UpdateCoordinator.reapply(wallpaper)               (mutex)
       ↓
3. Config.currentTargetFor(wallpaperId) → Home / Lock / Both, or null
       ↓
4. WallpaperCycler.applyWallpaper()     → applier.apply() + currentWallpaperId, lastUpdated
       ↓
5. armForResult(Updated)                → next tick a full interval away
```

`reapply()` takes the same mutex as `applyIfDue()`, so a crop save cannot race a scheduled apply.
`currentTargetFor` resolves the screens already showing that wallpaper and honours
`mirrorHomeForLock`, so a mirrored Lock is re-applied as `Both`. The apply goes through
`applyWallpaper` (so it writes a `PendingApply` marker) and is recorded like a cycle apply —
`currentWallpaperId` per screen and `lastUpdated` — and the schedule is re-armed from the new
timestamp. A wallpaper that is not current anywhere gets only its crop written; nothing is applied
and the existing tick stands. A failed reapply is not recorded as a failure and keeps the existing
deadline.

## Data Flows

### Scheduled cycle

```
1. Alarm fires at the ScheduleClock trigger instant
       ↓
2. TickReceiver arms a provisional tick, then goAsync() and enqueues expedited ApplyDueWorker
       ↓
3. ApplyDueWorker → UpdateCoordinator.applyIfDue()         (bounded mutex, NonCancellable)
       ↓
4. WallpaperCycler.reconcilePending() then cycleIfDue()    ← interval check, failure retry
       ↓
5. persist pendingApply → WallpaperApplier.applyScreens() → persist currentWallpaperId + lastUpdated + clear pendingApply
       ↓
6. arm the next tick from ScheduleClock, enqueue SyncWorker (throttled)
```

If step 5 applies nothing, step 6 becomes the bounded failure backoff instead, and `SyncWorker` is enqueued (throttled) so the next attempt sees a pruned album. A `Skipped` outcome arms `now + interval` and enqueues no sync.

### App start

```
1. WallmaticActivity.onCreate() → UpdateCoordinator.refresh()   (first creation per process)
       ↓
2. WallmaticActivity.onStart()  → UpdateCoordinator.applyIfDue()
```

`onStart` fires on first launch and on every return to the foreground, including after the system picker closes. `cycleIfDue()` honours the interval, so the normal case is a cheap `NotDue` no-op; an overdue cycle is applied instead of waiting for a deferred alarm. Syncing stays in `onCreate` because syncing in `onStart` races with the picker writing the same albums; the one-shot guard skips it on configuration-change recreation. `refresh()` also finishes any pending apply before reconciling config.

### Album or folder deleted

```
1. LibraryVM → AlbumEditor.removeAlbum() / AlbumVM → AlbumEditor.removeFolder()
       ↓        deletes album/folder + children in one transaction, releases unreferenced SAF grants
2. UpdateCoordinator.albumsChanged()                    (mutex, returns WallpaperUpdateResult)
3. ConfigReconciler.reconcile()                         clears that screen's album if the configured
                                                        album is gone, else re-applies a stale
                                                        current wallpaper
4. armForResult(result)                                 re-arms from the reconcile apply or the current nextUpdate
```

Deleting a folder from the album screen goes through `AlbumEditor.removeFolder`, which calls
`deleteFullFolder` to remove the folder and its wallpapers in one transaction; `removeAlbum` does the
same through `deleteFullAlbum`. Both return `AlbumEditResult` and release any SAF grant no longer
referenced by another row. Deleting an album or folder first asks for confirmation in
`WallmaticConfirmDialog`; failures are reported via snackbar. There is no single-wallpaper delete
action: `AlbumSyncer` prunes a wallpaper row only when its file is confirmed absent (an unreadable
file is kept), and deletes a folder only when its tree is confirmed absent or its last wallpaper is
gone. There are no dangling id lists to re-read and no cover to recompute, because ownership lives
on the child and covers are derived.

### Reboot / app update

```
1. BOOT_COMPLETED or MY_PACKAGE_REPLACED
       ↓
2. TickReceiver → provisional tick + ApplyDueWorker → applyIfDue() → tick re-armed, fallback re-ensured
```

After a reboot the monotonic boot count no longer matches, so `ScheduleClock` falls back to the
stored wall-clock deadline. A clock change needs no immediate update: the next run re-evaluates the
same rule, using the monotonic anchor when the boot still matches.

## Permissions

```xml
<uses-permission android:name="android.permission.SET_WALLPAPER" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
```

No `SCHEDULE_EXACT_ALARM`: the tick uses an inexact doze-exempt alarm on purpose.

## Related Context

- [Wallmatic Context](./context.md) — Module overview, database schema, config schema
- [Core Modules](../../core/context.md) — Shared utilities
- [Main Context](../../context.md) — Project overview, tech stack
