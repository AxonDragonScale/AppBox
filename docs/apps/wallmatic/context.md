---
title: "Wallmatic — wallpaper auto-changer"
status: current
summary: "Cycles user-created wallpaper albums on a schedule, with separate home and lock configurations, per-wallpaper crops, and quick settings tiles."
read_when: "Changing albums, config, scheduling, or the wallpaper apply path."
---

> Context: [Main](../../context.md) > Wallmatic

# Wallmatic - Wallpaper Auto-Changer App

## Overview

Wallmatic automatically cycles through user-created albums of wallpapers on a schedule. Supports separate configurations for home and lock screens, quick settings tiles, and scheduling that survives reboots.

- **Package**: `com.axondragonscale.wallmatic`
- **Module path**: `:apps:wallmatic`
- **Key Tech**: Room (persistence), Proto + Preferences DataStore (settings), DocumentFile (SAF), AlarmManager + WorkManager (scheduling), Quick Settings Tiles

## Architecture

- **UI**: Jetpack Compose with Material3
- **Navigation**: Navigation 3 (`rememberNavBackStack` + `NavDisplay`, with `@Serializable` `Route` keys implementing `NavKey`)
- **DI**: Koin (`WallmaticApplication` initializes `WallmaticModule`)
- **State Management**: ViewModel + StateFlow
- **Persistence**: normalised Room database; Proto DataStore for the cycle config; Preferences DataStore for appearance and grid size
- **Background Work**: `AlarmManager` tick + `TickReceiver` → expedited `ApplyDueWorker` → `UpdateCoordinator` → `WallpaperCycler` → `WallpaperApplier`; tiles use `ApplyNowWorker`, with `SyncWorker` for sync and `FallbackWorker` as the net — see [Background Services sub-context](./background-services.md) for details
- **Image Loading**: Coil

## Package Structure

```
com.axondragonscale.wallmatic/
├── WallmaticActivity.kt              # Entry point with edge-to-edge display
├── WallmaticApplication.kt           # Koin startup
├── background/                       # See background-services.md for details
│   ├── ApplyDueWorker.kt             # Expedited durable apply-if-due worker
│   ├── ApplyNowWorker.kt             # Expedited durable tile apply worker + tile feedback
│   ├── FallbackWorker.kt             # Periodic safety net: re-evaluates the rule
│   ├── ScheduleClock.kt              # Monotonic/boot-aware cadence and retry arithmetic
│   ├── SyncWorker.kt                 # Deferred album sync + config reconcile (WorkManager)
│   ├── TickReceiver.kt               # Tick alarm + boot/time/update broadcasts
│   ├── TickScheduler.kt              # The single AlarmManager tick
│   ├── TileServices.kt               # Shared tile base + the three Quick Settings tiles
│   └── UpdateCoordinator.kt          # Bounded mutex + alarm/worker arming around the cycler
├── core/
│   ├── AlbumEditor.kt                # User-driven folder/wallpaper adds and removes (AlbumEditResult, grant cleanup)
│   ├── AlbumSyncer.kt                # Reconciles album rows with the filesystem; keeps unreadable entries
│   ├── ConfigReconciler.kt           # Reconciles config with albums, re-applies stale wallpapers
│   ├── CropGeometry.kt               # cropBox()/viewport(): the one crop resolver
│   ├── WallpaperApplier.kt           # Decode, crop and hand off to WallpaperManager
│   ├── WallpaperCropTransformation.kt # Coil transformation that crops a preview
│   └── WallpaperCycler.kt            # Selection, persistence and the cadence rule
├── database/
│   ├── WallmaticDatabase.kt          # Room database definition (version 1, schema exported)
│   ├── dao/                          # Data Access Objects
│   └── entity/
│       ├── Album.kt                  # Album entity
│       ├── Folder.kt                 # Folder entity (owns its album)
│       └── Wallpaper.kt              # Wallpaper entity (owns album, optional folder, crop)
├── devtools/                         # Dev Tools entry points (`src/debug`; no-ops in `src/release`)
│   ├── DevTools.kt                   # `installDevTools`: forwards to `:core:devtools`
│   └── WallmaticDevTools.kt          # The Wallmatic Dev Tools screen
├── di/
│   └── WallmaticModule.kt            # Koin dependency injection module
├── model/
│   ├── FullAlbum.kt                  # Album with resolved folders/wallpapers and a derived cover
│   ├── FullFolder.kt                 # Folder with resolved wallpapers and a derived cover
│   ├── Interval.kt                   # Tick list, bounds, labels and coercion
│   ├── TargetScreen.kt               # Home/Lock/Both enum
│   ├── WallmaticConfig.kt            # Domain config: interval, screens, mirroring, failure
│   ├── WallpaperCrop.kt              # Focal point + zoom value object
│   └── WallpaperUpdateResult.kt      # Updated / NotDue / Skipped / Failed
├── repository/
│   ├── ConfigRepository.kt           # Proto DataStore config + serializer
│   ├── PreferencesRepository.kt      # Preferences DataStore (core:datastore): uiMode, dynamicTheme, gridSize
│   └── WallmaticRepository.kt        # Data layer operations
├── ui/
│   ├── Route.kt                      # Navigation keys (sealed Route : NavKey)
│   ├── WallmaticApp.kt               # Root composable with NavDisplay
│   ├── album/                        # Album detail screen
│   ├── bottombar/                    # Tab definitions
│   ├── component/                    # Paper/ink kit incl. ErrorState, WallpaperImage, WallmaticConfirmDialog, WallmaticSnackbarHost (see ui.md)
│   ├── dashboard/                    # Main dashboard with tabs
│   ├── folder/                       # Folder detail screen
│   ├── home/                         # Home tab (current wallpaper)
│   ├── library/                      # Library (album list) screen
│   ├── settings/                     # Settings screen
│   ├── theme/                        # Wallmatic-specific theming + WallmaticSystemBars
│   ├── util/                         # UI helpers incl. Adaptive grid columns, UpdateResultExt
│   └── wallpaper/                    # Wallpaper viewer and crop editor (one screen, two modes)
└── util/
    ├── ConfigMapping.kt              # Proto <-> WallmaticConfig mapping
    ├── ContextExt.kt                 # Persistable URI permission take/release helpers
    ├── FileUtil.kt                   # SAF scanning/validation: Present / Absent / Unreadable
    └── WallmaticConstants.kt         # Shared constants
```

## Navigation Routes

```kotlin
sealed interface Route : NavKey {
    @Serializable data class Dashboard(val tab: String = Tab.Home.name) : Route
    @Serializable data class Album(val albumId: Int) : Route
    @Serializable data class Folder(val folderId: Int) : Route
    @Serializable data class Wallpaper(val wallpaperId: Int, val edit: Boolean = false) : Route
    @Serializable data object DevTools : Route
}
```

`WallmaticApp` holds one `rememberNavBackStack(Route.Dashboard())` and renders `NavDisplay` with
`entryProvider`, the `SaveableStateHolder` and `ViewModelStore` entry decorators, and the slide
left/right transitions. Screens take `onNavigate: (Route) -> Unit` and `onBack: () -> Unit`
callbacks instead of a `NavController`; the entry passes each route's arguments to the screen, and
the screen fetches its ViewModel with `koinViewModel { parametersOf(...) }` from the Koin
`viewModel { ... }` binding. Route arguments are explicit ViewModel constructor parameters — there
is no `SavedStateHandle` key lookup.

### Main Screens

- **Dashboard**: Tabbed container (Home, Library, Settings)
- **Home**: The active album's current wallpaper, the Home/Lock switcher, schedule and shared interval, album selection, and the failure row
- **Library**: Album grid with target badges and the create action; the first-run empty state is the
  shared `EmptyAlbumScreen`, also used by Home
- **Album**: Album detail with folders and wallpapers
- **Folder**: Folder contents
- **Wallpaper**: One full-screen screen with two modes. View mode shows the full-bleed image with the
  stored crop and a chrome that carries `ADJUST`; edit mode is the crop editor — draft focal point and
  zoom, `CENTER` and `RESET` — switched to in place, or entered directly with
  `Route.Wallpaper(edit = true)` from the long-press `Adjust` row
- **Settings**: App configuration

`WallmaticActivity` is the entry point. It requests one album sync/config reconcile
(`UpdateCoordinator.refresh()`) per process on first creation — configuration-change recreation does
not rerun it — applies the cycle if due on every `onStart`, and lets Compose collect the theme flows
with defaults instead of blocking the main thread.

Every feature screen has the same failure and feedback shape: a load error renders the shared
`ErrorState` with `Retry`; one-shot outcomes arrive as `UiEffect.ShowMessage` and are shown through
`WallmaticSnackbarHost` (successful applies are silent, while `UpdateResultExt.errorMessage()` maps
`Failed`/`Skipped` results to copy); album/folder add outcomes and delete failures are mapped from
`AlbumEditResult`. An in-flight apply or save sets `isApplying` / `isSaving` and disables the actions that would start
a duplicate one. Deleting an album or folder asks for confirmation in `WallmaticConfirmDialog`.

## Database

### Entities

Ownership is a foreign key on the child with `ON DELETE CASCADE`: a folder belongs to an album, and
a wallpaper belongs to an album and optionally to a folder. Foreign-key columns are indexed, and
uniqueness is enforced by `(albumId, folderUri)` on folders and `(folderId, uri)` on folder
wallpapers; SQLite treats `NULL` folder ids as distinct, so direct album wallpaper duplicates are
checked inside the DAO transaction instead. There are no id lists and no stored covers — a cover is
derived from the first folder or wallpaper.

**Album**
```kotlin
@Entity(tableName = "album")
data class Album(
    val name: String,
) {
    @PrimaryKey(autoGenerate = true)
    var id: Int = 0
}
```

**Folder**: `name`, `folderUri` (the persisted SAF reference) and `albumId`; cascades from its album,
with `(albumId, folderUri)` unique.

**Wallpaper**: `uri`, `albumId`, an optional `folderId` (`null` for a wallpaper added directly to the
album; cascades from album or folder), `isBlacklisted`, and the `@Embedded` crop — `focalX` /
`focalY` (fractions of the source, default `0.5f`) and `zoom` (default `1f`). `hasCustomCrop` is
computed from `crop.isDefault`; nothing stores it.

`WallmaticDao` keeps reads and writes atomic: `snapshotAlbums` / `snapshotAlbum` read all relevant
tables in one transaction, inserts use `@Transaction` helpers (`insertFolderWithWallpapersIfAbsent`,
`upsertFolderWithWallpapers`, `insertWallpapersSkippingDuplicates`), deletes return the URIs they
removed (`deleteFullFolderReturningUris`, `deleteFullAlbumReturningUris`), and `reconcileFolder`
applies a sync diff atomically. The repository's snapshot reads use these transactions and
`observeFullAlbums()` combines the three observed tables.

`WallmaticDatabase` is at version 1 with `exportSchema = true`; KSP exports the schema JSON to
`apps/wallmatic/schemas` through `room.schemaLocation`. There is no handwritten migration and no
`@TypeConverters` — the normalised schema has no list columns to convert. The destructive fallback
is debug-only (`if (BuildConfig.DEBUG) fallbackToDestructiveMigration(dropAllTables = true)`), so a
debug install on an older schema is recreated, while release builds never wipe user data and need a
real migration before any future version bump.

### Models

- `FullAlbum`: Album with its resolved folders and direct wallpapers (assembled from the three
  tables); `cover` is the first folder's cover or else the first direct wallpaper, and
  `allWallpapers` is the direct rows plus every folder's rows
- `FullFolder`: Folder with its resolved wallpapers; `cover` is the first wallpaper
- `TargetScreen`: Enum — `Home`, `Lock`, `Both`
- `WallpaperCrop`: Focal point plus zoom value object, embedded on `Wallpaper` and reused as the
  editor's draft; `isDefault` marks the centre `1x` crop
- `WallmaticConfig`: The domain config — `interval`, `lastUpdated`, `mirrorHomeForLock`, a
  `ScreenConfig` for Home and Lock (`albumId` and `currentWallpaperId`, both nullable), an optional
  `WallpaperFailure` (`target`, `at`, `attempts`, monotonic `atElapsedRealtime` / `bootCount`), an
  optional `PendingApply` (the chosen wallpaper ids for an apply in flight), and the monotonic
  `lastUpdatedElapsedRealtime` / `bootCount` anchor. It owns `isInitialised`, `nextUpdate`, target
  and current-id resolution, activation, target-scoped `clearHome()` / `clearLock()` /
  `clearFailureFor()`, and failure recording/clearing, so no caller derives those from raw ids

## Core services

- `WallpaperApplier` — the Android half of an apply: `applyScreens(wallpaper, target)` reports each
  screen independently via `ApplyOutcome(appliedHome, appliedLock, error, usedStreamFallback)`.
  Home and Lock are always written with single flags (`FLAG_SYSTEM` / `FLAG_LOCK`), never combined.
  A custom-crop decode, `OutOfMemoryError` or bitmap write failure falls back to the stream path.
  It has no config or repository dependency; `applySize()` falls back from current to maximum window
  metrics to display metrics to a fixed size, and `applySize()`/`sourceSize()` are public for Dev
  Tools. Logs identify wallpapers by id, not URI.
- `WallpaperCycler` — selection, persistence and cadence: `cycleIfDue()`, `cycle(target)`,
  `applyWallpaper(wallpaper, target)`, `reapply(wallpaper)` and `reconcilePending()`. It picks a
  random non-blacklisted wallpaper per screen, avoiding the current one when the album has more
  than one; a single-item album already showing it advances the schedule without decoding. Picks a
  `PendingApply` record before touching `WallpaperManager`, applies under `NonCancellable`, then
  commits config and clears the pending marker. It records outcomes through
  `WallmaticConfig.recordApplied` or `recordFailure`; a missing/empty album skips only that screen,
  while a failure is recorded only when nothing applied (or for the failed screen of a partial
  apply). `Skipped` clears a failure that overlaps the skipped screen. Manual/reapply failures do not
  record a failure or arm a retry. One `effectiveTarget` rule covers mirroring: every apply and
  record is `Both`, including a manual `Set Home`.
- `UpdateCoordinator` — the bounded mutex and alarm/worker arming. Every trigger (`applyIfDue`,
  `applyNow`, `applyWallpaper`, `reapply`, `albumsChanged`, `refresh`, `reschedule`) converges on the
  same lock with a bounded wait; apply + commit + re-arm run under `NonCancellable`. `refresh` runs
  the SAF sync outside the lock, then reconciles any pending apply and the config under it. Failures
  from cycle/tile/reconcile/refresh back off through the bounded retry; manual apply and reapply
  failures keep the existing deadline. `SyncWorker` enqueues are throttled (about 5 minutes).
- `AlbumEditor` — user-driven adds and removes: `addFolder`, `addWallpapers`, `removeFolder`,
  `removeAlbum`, serialized by a mutex. It validates duplicates, existence/type and contents
  **before** taking persistable read grants, returns an `AlbumEditResult` (`Added` with
  counts/skipped, `Rejected(reason)`, `Failed(cause)` or `Removed`), and releases unreferenced grants
  when a save fails or after a removal/delete through `ContextExt.releasePersistableUriPermission`.
  It never rewrites covers. `ContextExt.takePersistableUriPermission` returns `Boolean` instead of
  throwing.
- `AlbumSyncer` — filesystem reconciliation only (`syncAlbums()`), single-flight through a mutex,
  with no config writes. `FileUtil` distinguishes `Present` / `Absent` / `Unreadable` via
  `ContentResolver` / `DocumentsContract` queries and persisted-grant checks; failures are isolated
  per album and folder, unreadable entries are kept/skipped, and only confirmed-absent rows are
  pruned through transactional DAO methods (`reconcileFolder`, `deleteWallpapers`,
  `deleteFullFolder`).
- `ConfigReconciler` — reconciles config with the albums that still exist (`reconcile()`), never a
  SAF scan. It reconciles each configured screen: a missing or empty album clears only that screen
  through target-scoped `clearHome()` / `clearLock()`, and a screen whose current wallpaper is no
  longer in its album is re-applied. When both screens reconcile, a `Failed` result wins so the
  coordinator arms the bounded retry. `UpdateCoordinator.refresh()` / `albumsChanged()` run
  `reconcilePending()` before `reconcile()`, so an interrupted apply is finished first.

## Wallpaper crop

A wallpaper's crop is a focal point plus a zoom, stored on its row as an embedded `WallpaperCrop`.
The default — `0.5 / 0.5` at `1x` — is the centre crop the app has always applied and drawn;
`hasCustomCrop` selects the crop-aware paths below. Because the crop lives on the row, the same file
added to two folders carries two independent crops.

### Resolver

`apps/wallmatic/src/main/java/com/axondragonscale/wallmatic/core/CropGeometry.kt` holds the one
crop resolver, in fractions and in pixels:

```kotlin
fun cropBox(sourceAspect, targetAspect, crop: WallpaperCrop): CropBox
fun viewport(sourceWidth, sourceHeight, crop: WallpaperCrop, targetAspect): Rect
```

`cropBox` takes the largest rect at `targetAspect` that fits the source, divides it by `zoom`
(clamped 1–4), centres it on the focal point and clamps it inside the source. Non-finite aspect,
zoom or focal values fall back to safe defaults (`1f`, `1f`, `0.5f`) instead of propagating
`NaN`/`Infinity`. `viewport` is the same rect in source pixels, rounded outward so it covers the
region asked for. At default values both return the centre crop. The apply path, the editor and the
preview transformation all resolve through `cropBox`/`viewport`.

### Apply

`WallpaperApplier.applyScreens(wallpaper, target)` is `suspend`, returns an `ApplyOutcome` (and
`apply()` wraps its error as a `Result`), branching on `hasCustomCrop`:

- **No custom crop** — the wallpaper is streamed untouched with
  `setStream(stream, null, true, singleFlag)`, so nothing is decoded and the system performs its own
  crop. Home and Lock are written separately with their single flags.
- **Custom crop** — on `Dispatchers.IO`: probe the stored bounds with `BitmapFactory` in
  `inJustDecodeBounds` mode, choose a decode size that puts the crop region on the target at 1:1,
  decode through Coil (`Precision.INEXACT`, hardware bitmaps off, memory and disk caches disabled),
  crop with `viewport` and scale into an `ARGB_8888` bitmap at the target size with a filtering
  `Canvas` draw, then apply with `setBitmap` to each requested screen. The decode budget is
  heap-scaled: half the heap is shared between the two source-copy allocations and the cropped
  output bitmap, with a floor/ceiling scaled to the heap (4 MB floor, 64 MB ceiling) and a 4096 px
  absolute dimension guard, so a 12 MP photo at 1x is not downsampled below the crop region. Any
  decode exception, `OutOfMemoryError` or bitmap apply failure recycles what it can and falls back
  to the stream path (`usedStreamFallback = true`), so the wallpaper is still set.
- The cropped output is screen-sized by design: the target is
  `WindowManager.currentWindowMetrics.bounds` when available (falling back through maximum window
  metrics and display metrics to a fixed size), which includes the system bars, so the editor's
  frame and the applied wallpaper share one aspect. A launcher that pans a wider virtual desktop
  may shift the framing — accepted rather than compensated for. A higher zoom can upscale the crop
  region to the target — accepted rather than refused.

### Previews

`WallpaperCropTransformation` (cache key `WallpaperCrop:<focalX>:<focalY>:<zoom>`) resolves the
rect against each request's own target size, so the Home preview, the 178 × 395 tile and the
full-bleed viewer show the same region at their own sizes. `wallpaperModel(uri, crop)` wraps the
URI in an `ImageRequest` carrying that transformation, and returns the plain URI when the crop is
the default. `WallpaperPlate` and `WallpaperTile` take a non-null `WallpaperCrop`; the album and
folder grids, the Home preview, the action overlay and the full-screen viewer pass the row's own
`crop`. Covers are derived, not stored: `AlbumCard` and `AlbumRow` take the album's
`cover: Wallpaper?` and pass its `uri` and `crop`, so an album with no wallpaper rows shows the empty
mark. `FullAlbum` and `FullFolder` are observed whole, so a crop edit repaints any visible card, row
or picker entry in place; folder strips pass each wallpaper's own `crop` from the same observed
`FullFolder`.

### Viewer and editor

`Route.Wallpaper(wallpaperId, edit = false)` opens `ui/wallpaper/`: `Wallpaper.kt`, `WallpaperVM`,
`WallpaperUiState` and `WallpaperUiEvent`. One VM and one state cover both modes: `isLoading`, the
loaded `wallpaper` (null when the row is missing), `error` for a load failure, `mode` (`View` /
`Edit`), the draft `draftCrop: WallpaperCrop`, `isSaving`, and a computed `isDirty` that compares the
draft with the stored crop. Loading, load-error (`Retry`) and not-found states render the shared
state scaffold with a top bar back affordance. `edit = true` selects `Edit` at construction;
otherwise the mode changes in place and never navigates. The screen keeps the screen on in edit mode.

View mode draws the stored crop full-bleed with the chrome hidden until a tap; image loading and
failure states show `LOADING` or a retry panel. Edit mode draws the draft crop full-bleed through
`CropViewport`, which shows loading, times out to an error panel and retries on request: pinch and
drag move the draft, `CENTER` returns the focal point to `0.5 / 0.5` and keeps the zoom, and
`RESET` restores both. `DONE` is enabled only while `isDirty` and not saving (`isSaving`); it saves
the crop as a single `UPDATE wallpaper SET focalX / focalY / zoom WHERE id`, so the row is never
duplicated, then returns the screen to view mode rather than popping. A failed write keeps the
editor open and reports it through a snackbar. Back in edit mode with a dirty draft opens a
`Discard changes?` confirmation; a clean draft returns to view. Back in view mode pops. Both the
top-bar back and the system back gesture share that rule.

The screen saves its mode and draft crop with `rememberSaveable` and replays them through
`WallpaperUiEvent.Restore` after process death finds the row again. The editor is reached from
`ADJUST` in view mode and from `Adjust` in a wallpaper's long-press menu. After the update, the VM
copies the saved crop into its state (no re-read) and calls `UpdateCoordinator.reapply()`: the crop
is always written, and the wallpaper is re-applied only if it is already showing on Home or Lock —
see [Background Services](./background-services.md#saving-a-crop).

The album and folder screens observe `WallmaticRepository.observeFullAlbums()` /
`observeFullFolders()`, so a changed row — a crop included — repaints the grid and the folder strips
immediately without a reload.

## Configuration (Proto DataStore)

The domain type is `WallmaticConfig`; the generated protobuf `Config` exists only inside
`apps/wallmatic/src/main/java/com/axondragonscale/wallmatic/util/ConfigMapping.kt` and the DataStore
serializer. `ConfigRepository` is the only config read/write path — `configFlow` maps proto
to domain, and `update {}` is a read-modify-write against the latest stored document. The store is
the file `wallmatic_config_store`. `ConfigSerializer` wraps an unreadable proto
(`InvalidProtocolBufferException`) as `CorruptionException`; `ConfigRepository` installs a
`ReplaceFileCorruptionHandler` that logs and resets to the default config, and `configFlow` catches
`IOException`, logs it and emits the default config, so unreadable state cannot crash the app.
Writes run inside `catching` so DataStore failures are absorbed rather than thrown. `ConfigMapping`
validates the stored document on read: clamped intervals, non-positive sentinels to `null`, and
unknown `Screen` enums or malformed failure/pending records dropped.

```protobuf
message Config {
  int64 updateInterval = 1;  // Shared interval for both screens (millis)
  int64 lastUpdated = 2;     // Shared last update timestamp (epoch millis)
  bool mirrorHomeForLock = 3;
  ScreenConfig home = 4;
  ScreenConfig lock = 5;
  Failure failure = 6;
  PendingApply pendingApply = 7;
  int64 lastUpdatedElapsedRealtime = 8;
  int32 bootCount = 9;
}

message ScreenConfig {
  int32 albumId = 1;
  int32 currentWallpaperId = 2;
}

message Failure {
  Screen target = 1;
  int64 at = 2;
  int32 attempts = 3;
  int64 atElapsedRealtime = 4;
  int32 bootCount = 5;
}

message PendingApply {
  Screen target = 1;
  int32 homeWallpaperId = 2;
  int32 lockWallpaperId = 3;
  int64 startedAt = 4;
  bool recordFailureOnFailure = 5;
}

enum Screen {
  SCREEN_UNSPECIFIED = 0;
  SCREEN_HOME = 1;
  SCREEN_LOCK = 2;
  SCREEN_BOTH = 3;
}
```

Key settings:
- **`interval`** (`updateInterval` in the proto): one shared `Duration` for both screens, defaulting
  to `Interval.default` (15 minutes) when the stored value is zero
- **`lastUpdated`**: shared `Instant?` — used with `interval` to compute `nextUpdate`; zero in the
  proto maps to `null`
- **`mirrorHomeForLock`**: when true, Lock follows Home — `albumIdFor(Lock)` and the current
  wallpaper both resolve to Home's
- **`home` / `lock`**: a `ScreenConfig` each, with nullable `albumId` and `currentWallpaperId`. Zero
  in the proto is the storage sentinel for `null`; the domain has no `-1`/`0` sentinels and no
  `isInit` flag. `isInitialised` is true when Home is set, or when mirroring is off and Lock is set,
  so a Lock-only config schedules and cycles; `albumIdFor(Both)` and `currentWallpaperIdFor(Both)`
  fall back to Lock
- **`failure`**: the last failed apply as `target`, `at`, `attempts` and monotonic anchor. Auto-retry
  backs off 5 m → 15 m → 1 h, then falls back to the normal interval. It is
  cleared by a successful apply that resolves that target, by target-scoped `clearHome()` /
  `clearLock()`, or when the retried/skipped screen is skipped; it drives the `LAST UPDATE FAILED`
  row and the coordinator's early retry. Manual apply and reapply failures never record it.
- **`pendingApply`**: the wallpaper ids chosen for an apply in flight, written before
  `WallpaperManager` is touched and cleared after the config commit; reconciliation finishes it if
  the process died mid-apply.
- **`lastUpdatedElapsedRealtime` / `bootCount`** (and the failure's copies): the monotonic anchor
  used while the same boot is current, with wall-clock `lastUpdated + interval` as the reboot/clock
  fallback.

`PreferencesRepository` owns the separate Preferences DataStore through `:core:datastore`'s
`createPreferencesDataStore` / `pref` / `enumPref` helpers, so it takes no `Context`. It installs a
`ReplaceFileCorruptionHandler` that logs and resets to empty preferences (the shared helper accepts
an optional corruption handler). It exposes the three public preference handles — `uiMode` (stored
by enum name), `dynamicTheme` and `gridSize` — and the screens collect and set them directly;
`gridSize` is read and written through `GridSizePref`, which clamps it to 2–4 on both paths. There is
no `fastAutoCycle` preference; the Dev Tools toggle writes a short test interval through
`ConfigRepository` and restores `Interval.default` when turned off.

## Data Flow

### Album Creation
1. User creates album → a row in `album`
2. User adds a folder → `AlbumEditor` validates name/type/contents and duplicates before taking the
   persistable read grant, then `saveFolderWithWallpapers` inserts the folder with its `albumId` and
   its scanned wallpapers with that `folderId` in one transaction; a failed save releases the grant
3. User adds images directly → URIs the album already holds or that fail validation are skipped,
   grants are taken per surviving URI, and wallpapers are inserted with the album's `albumId` and a
   null `folderId`; unreferenced grants are released on failure or deletion
4. Nothing is written back to the album row — ownership is the child's foreign key, and covers are
   derived

### Manual Set
`Set Home` / `Set Lock` / `Set Both` from the wallpaper menu calls
`UpdateCoordinator.applyWallpaper()`: the chosen row is applied immediately, `currentWallpaperId` is
written for the applied screens (`Both` writes both) and `lastUpdated` advances, so the Home preview
and `CURRENT` follow the change. With mirroring on, every target is applied and recorded as `Both`,
`Set Home` included, so Home and Lock never diverge. The schedule re-arms from the new timestamp. A
failed manual apply is returned as `Failed` but not recorded in `failure`, so the schedule keeps its
existing deadline and does not retry that target; the next due cycle proceeds normally.

### Wallpaper Auto-Cycle (Summary)
1. `TickScheduler` keeps exactly one `AlarmManager` tick armed for `ScheduleClock.nextTriggerAtMillis(config)` — `lastUpdated + interval`, or the current failure backoff/fallback
2. `TickReceiver` handles the tick plus `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED` and `MY_PACKAGE_REPLACED`, arms a provisional tick, and enqueues expedited `ApplyDueWorker` for `UpdateCoordinator.applyIfDue()`
3. `applyIfDue()` first reconciles any `pendingApply`, then `WallpaperCycler.cycleIfDue()` applies if due (or retries the recorded failed target within its bounded backoff), re-arms the next tick, and schedules `SyncWorker` on updated/failed cycles (throttled, about 5 minutes)
4. `FallbackWorker` re-evaluates the same rule every 15 minutes in case the alarm was dropped; `SyncWorker` delegates to `UpdateCoordinator.refresh()` so albums are synced and the config reconciled off the timed path; `WallmaticActivity.onStart` applies the cycle if due on every return to the foreground, while its one-time per-process `refresh()` runs on `onCreate`

For full details on scheduling, workers, tiles, and the update lifecycle, see [Background Services](./background-services.md).

## Permissions

```xml
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.SET_WALLPAPER" />
```

The manifest sets `android:allowBackup="false"`: Wallmatic takes no cloud or device-to-device
backup. SAF access is held only through persisted per-URI read grants taken at album edit time.

## Resources

### Launcher Icon
- Accent Color: `#4B46C0` (Purple/Indigo)
- Icon files in `mipmap-*/wallmatic_icon*`

### Quick Settings Icons
- `ic_replace_image`: Both wallpapers
- `ic_home_replace_image`: Home screen
- `ic_lock_replace_image`: Lock screen

## Dependencies

- **Local Modules**: `:core:common`, `:core:ui`, `:core:devtools` (debug builds only), `:core:datastore`, `:core:room`
- **AndroidX**: Compose BOM + Material3, Navigation 3 (runtime, ui, lifecycle-viewmodel-navigation3; no Navigation 2), Room, Proto + Preferences DataStore, DocumentFile, WorkManager
- **Koin**: direct artifacts — `koin-core`, `koin-android`, `koin-compose`, `koin-androidx-compose`, `koin-androidx-workmanager` (no Ktor)
- **Coil**: direct `coil` artifact
- **kotlinx**: serialization, coroutines
- **Protobuf**: protobuf-kotlin-lite

## Build Info

- **Namespace**: `com.axondragonscale.wallmatic`
- **Min SDK**: 31 (Android 12)
- **Java/Kotlin**: JVM 21
- **Release**: R8 minification and resource shrinking (`isShrinkResources = true`); `proguard-rules.pro` keeps the `UIMode` enum (persisted by name from `:core:ui`) and fields on protobuf-lite `GeneratedMessageLite` subclasses; `@Keep` protects `Route` types and `Tab`; release `devtools` stubs match the debug signatures
- **Logging**: `Logger.isLoggingEnabled` is `BuildConfig.DEBUG || BuildConfig.DEV_TOOLS`; Koin's logger is `DEBUG` in dev builds and `ERROR` in release

## Related Context

- [Main Context](../../context.md) — Project overview, tech stack, architecture patterns
- [Core Modules](../../core/context.md) — Shared utilities, networking, DI module
- [Coding Conventions](../../coding-conventions.md) — Compose patterns, Kotlin idioms, naming
- [Build System](../../build-system.md) — Convention plugins, version catalog
- **Sub-context:**
  - [Background Services](./background-services.md) — Scheduling, tiles, receivers, wallpaper update lifecycle
