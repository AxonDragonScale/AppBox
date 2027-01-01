---
title: "Limitless — habit tracker"
status: current
summary: "Android habit tracker with completions, goals, reminders, statistics and home-screen widgets."
read_when: "Changing Limitless features, schema, or its Android app setup."
---

> Context: [Main](../../context.md) > Limitless

# Limitless — Habit Tracking App

## Overview

Limitless is a fully-featured Android habit tracking app. Users can create habits, record
completions, configure goals and reminders, and explore rich statistics.

**Package**: `com.axondragonscale.limitless`
**Module path**: `:apps:limitless`
**Platform**: Android

## Architecture

- **UI**: Jetpack Compose + Material 3 + custom Kodchasan font family
- **Navigation**: Navigation Compose with type-safe `@Serializable` routes
- **DI**: Koin — one `LimitlessModule` started from `LimitlessApplication`
- **Database**: Room with KSP; `createDatabase<LimitlessDatabase>()` from commons
- **Preferences**: DataStore Preferences via `createPreferencesDataStore()` from commons
- **Reminders**: `ReminderScheduler` backed by `AlarmManager`
- **Theme**: MaterialKolor (`rememberDynamicColorScheme`) with optional Material You override on Android 12+
- **Widgets**: Jetpack Glance home-screen widgets (Today's Progress + Single Habit) with per-widget state, deep links and a scheduled day-rollover refresh
- **Backup**: JSON export/import via SAF in Settings + Android cloud backup / device transfer
- **Dev Tools**: debug builds only — `DevToolsScreen` from `:core:devtools` with app-specific tools and `SampleDataSeeder`

## Source Layout

```
apps/limitless/
├── build.gradle.kts                     # android-app-convention, KSP, Room, serialization
├── schemas/                             # exported Room schemas (version 1)
└── src/
    ├── main/
    │   ├── AndroidManifest.xml          # Activity, reminder/boot receivers, permissions
    │   ├── res/
    │   │   ├── drawable/                # ic_github.xml, limitless_icon_foreground.xml,
    │   │   │                            # ic_widget_check.xml, ic_widget_circle.xml, ic_widget_add.xml
    │   │   ├── font/                    # 12 Kodchasan .ttf variants
    │   │   ├── mipmap-anydpi/           # launcher icons
    │   │   ├── values/, values-night/   # colors, themes, strings
    │   │   └── xml/                     # backup / data-extraction rules,
    │   │                                # today_progress_widget_info.xml, single_habit_widget_info.xml
    │   └── java/com/axondragonscale/limitless/
    │       ├── Link.kt                  # GitHub / source URLs
    │       ├── LimitlessActivity.kt     # Splash screen, edge-to-edge, Material You colors, deep-link intent parsing
    │       ├── LimitlessApplication.kt  # AppInfo.init + Koin start + day-rollover alarm scheduling
    │       ├── backup/
    │       │   ├── LimitlessBackup.kt   # @Serializable JSON backup DTOs (version 1)
    │       │   └── BackupManager.kt     # Export/import via SAF (import triggers widget refresh)
    │       ├── core/
    │       │   ├── BootReceiver.kt
    │       │   ├── ReminderNotificationManager.kt # Content intent uses AppIntents.habit
    │       │   ├── ReminderReceiver.kt
    │       │   └── ReminderScheduler.kt # AlarmManager scheduling
    │       ├── database/
    │       │   ├── LimitlessDatabase.kt
    │       │   ├── converter/           # GoalType, HabitColor, HabitView, ReminderType
    │       │   ├── dao/                 # Habit, Record, HabitDayCount, HabitHourCount, Reminder, Goal
    │       │   ├── entity/              # Habit, Record, Reminder, Goal
    │       │   └── view/                # HabitDayCountView, HabitHourCountView
    │       ├── di/
    │       │   └── LimitlessModule.kt   # Whole Koin graph + all ViewModels + WidgetUpdater
    │       ├── model/                   # BitWeek, GoalStatus, GoalType, HabitColor,
    │       │                            # HabitHeatMapData, HabitMaxCount, HabitView,
    │       │                            # ReminderType, UIAlign, StreakCalculator
    │       ├── repository/
    │       │   ├── AppPrefsRepository.kt# DataStore
    │       │   └── LimitlessRepository.kt # Record/habit/goal writes trigger WidgetUpdater
    │       ├── ui/
    │       │   ├── LimitlessApp.kt      # Root NavHost + AppNavigation intent handling
    │       │   ├── AppIntents.kt        # AppNavigation + explicit deep-link Intent helpers/parser
    │       │   ├── Route.kt
    │       │   ├── common/              # AppBar, HabitCard, HabitMonthView, HabitWeekView,
    │       │   │                        # HeatMapGrid, PickerChip, RecordHabitSheet,
    │       │   │                        # RecordItem, SummaryStatCard
    │       │   ├── day/                 # HabitDay screen + VM
    │       │   ├── editor/              # Editor screen + VM, GoalsSection, RemindersSection,
    │       │   │                        # NotificationPermission.kt
    │       │   ├── habit/               # Habit screen + VM, HabitTab
    │       │   │   ├── calendar/        # HabitCalendar screen + VM
    │       │   │   ├── history/         # History screen + VM
    │       │   │   └── stats/           # HabitStats screen + VM + model/ + widget/
    │       │   ├── home/                # Home screen + VM (opens record sheet from widget intent)
    │       │   ├── model/               # MonthCount, MonthlyTrendData, WeeklyPatternData
    │       │   ├── settings/            # Settings screen + VM
    │       │   ├── stats/               # Stats screen + VM + model/ + widget/
    │       │   └── theme/               # Color.kt, HabitTheme.kt, Theme.kt, Type.kt, SystemBars.kt
    │       └── widget/                  # Glance widgets + config activity
    │           ├── WidgetConfig.kt          # Per-widget state keys / WidgetConfig
    │           ├── WidgetTheme.kt           # Neutral monochrome day/night palette + habit accents
    │           ├── WidgetComponents.kt      # Shared Glance status icons / actions / add button
    │           ├── WidgetUpdater.kt         # Central updateAll + midnight alarm scheduling
    │           ├── WidgetUpdateReceiver.kt  # Boot/package/time/date/timezone + rollover receiver
    │           ├── QuickRecordAction.kt     # Glance ActionCallback quick-record
    │           ├── TodayProgressWidget.kt   # Today's Progress Glance widget
    │           ├── TodayProgressWidgetReceiver.kt
    │           ├── SingleHabitWidget.kt     # Single Habit Glance widget
    │           ├── SingleHabitWidgetReceiver.kt
    │           └── WidgetConfigActivity.kt  # Shared Compose config activity for both widgets
    ├── debug/java/.../ui/devtools/
    │   ├── LimitlessDevTools.kt         # Real dev tools screen (uses :core:devtools)
    │   └── SampleDataSeeder.kt          # Seeds/clears sample habits
    └── release/java/.../ui/devtools/
        └── LimitlessDevTools.kt         # No-op; :core:devtools is not on release classpath
```

## Navigation Routes

```kotlin
object Route {
    @Serializable data object Home
    @Serializable data object Settings
    @Serializable data object Stats
    @Serializable data class Habit(val habitId: Long)
    @Serializable data class Editor(val habitId: Long? = null)   // null = create, non-null = edit
    @Serializable data class HabitDay(val habitId: Long, date: String)
    @Serializable data object DevTools
}
```

Transitions use slide-up enter / fade-out exit / fade-in pop-enter / slide-down pop-exit.

## Koin DI

`LimitlessApplication` starts Koin with `androidLogger()` and `androidContext(...)`, loading the
single `LimitlessModule`:

```kotlin
val LimitlessModule = module {
    single { createDatabase<LimitlessDatabase>(LimitlessDatabase.DB_NAME) }
    single { get<LimitlessDatabase>().habitDao() }
    single { get<LimitlessDatabase>().recordDao() }
    single { get<LimitlessDatabase>().habitDayCountDao() }
    single { get<LimitlessDatabase>().habitHourCountDao() }
    single { get<LimitlessDatabase>().reminderDao() }
    single { get<LimitlessDatabase>().goalDao() }
    singleOf(::AppPrefsRepository)
    singleOf(::LimitlessRepository)
    singleOf(::BackupManager)
    singleOf(::ReminderScheduler)
    singleOf(::ReminderNotificationManager)
    singleOf(::WidgetUpdater)
    viewModelOf(::HomeVM)
    viewModelOf(::EditorVM)
    viewModelOf(::HabitVM)
    viewModelOf(::HistoryVM)
    viewModelOf(::HabitCalendarVM)
    viewModelOf(::HabitDayVM)
    viewModelOf(::HabitStatsVM)
    viewModelOf(::StatsVM)
    viewModelOf(::SettingsVM)
}
```

## Database Schema

### Entities

#### HabitEntity (`habit`)

| Column | Type | Notes |
|--------|------|-------|
| id | Long | PK, auto-generated |
| name | String | Habit name |
| description | String | Habit description |
| color | HabitColor | Enum (stored as name string) |
| view | HabitView | Enum — HEAT_MAP (default), MONTH, WEEK |

#### RecordEntity (`record`)

| Column | Type | Notes |
|--------|------|-------|
| id | Long | PK, auto-generated |
| habitId | Long | FK → habit.id (CASCADE) |
| timestamp | Long | Epoch millis — `Clock.System.now().toEpochMilliseconds()` |
| message | String | Optional note |

Indices: `habitId`, `timestamp`, composite `(habitId, timestamp)`.

#### ReminderEntity (`reminder`)

| Column | Type | Notes |
|--------|------|-------|
| id | Long | PK, auto-generated |
| habitId | Long | FK → habit.id (CASCADE) |
| type | ReminderType | ONE_TIME, DAILY, WEEKLY, MONTHLY |
| time | LocalTime | Stored via `LocalTimeConverter` |
| date | LocalDate? | ONE_TIME only |
| daysOfWeek | BitWeek? | WEEKLY — bitmask of ISO days (bit 0 = Mon) |
| dayOfMonth | Int? | MONTHLY — 1..31, clamped to month length |

#### GoalEntity (`goal`)

| Column | Type | Notes |
|--------|------|-------|
| id | Long | PK, auto-generated |
| habitId | Long | FK → habit.id (CASCADE) |
| type | GoalType | DAILY, WEEKLY, MONTHLY |
| target | Int | Times-per-period goal |

Unique index on `(habitId, type)` — max one goal per type per habit.

### Database Views

#### `HabitDayCountView`

Pre-aggregates record counts per habit per calendar date. Used by heat maps and streak calculations.

```sql
SELECT habitId,
       DATE(timestamp / 1000, 'unixepoch', 'localtime') as date,
       COUNT(*) as count
FROM record
GROUP BY habitId, date
```

#### `HabitHourCountView`

Pre-aggregates record counts per habit per hour of day. Used by the Time of Day histogram in habit stats.

```sql
SELECT habitId,
       CAST(STRFTIME('%H', timestamp / 1000, 'unixepoch', 'localtime') AS INTEGER) AS hour,
       COUNT(*) AS count
FROM record
GROUP BY habitId, hour
```

DB version: **1**. No migrations yet — the app has not shipped; add proper migrations before
bumping the schema version.

## Domain Models

| Model | Description |
|-------|-------------|
| `HabitColor` | 18-color enum with ARGB values; use `HabitColor.color` extension for Compose `Color` |
| `HabitView` | Display mode: HEAT_MAP, MONTH, WEEK |
| `GoalType` | Period for a goal: DAILY, WEEKLY, MONTHLY |
| `GoalStatus` | Pairs `GoalEntity` with computed `current`, `isAchieved`, `progress` |
| `ReminderType` | ONE_TIME, DAILY, WEEKLY, MONTHLY |
| `BitWeek` | `@JvmInline value class` wrapping an `Int` bitmask for day-of-week selection |
| `UIAlign` | App bar position: Top / Bottom |
| `HabitHeatMapData` | Habit + day-count map + maxCount for heat map rendering |
| `HabitMaxCount` | Habit + its maximum single-day record count |

## Preferences (DataStore)

Stored in `app_prefs_store` via commons `createPreferencesDataStore`:

| Key | Type | Default | Description |
|-----|------|---------|-------------|
| `uiMode` | String (enum name) | `UIMode.DEFAULT` | Light / Dark / System |
| `dynamicTheme` | Boolean | `false` | Material You dynamic colors (Android 12+ only) |
| `uiAlign` | String (enum name) | `UIAlign.Bottom` | App bar position |
| `highlightCurrentDay` | Boolean | `true` | Highlight today's cell on heat map / month views |

## Backup & Restore

- **Manual export/import**: Settings → Data → Export Data / Import Data uses Android's Storage
  Access Framework (`CreateDocument` / `OpenDocument`) to read and write
  `limitless-backup-YYYY-MM-DD.json`.
- **Format**: `LimitlessBackup` (version 1, `backup/LimitlessBackup.kt`) contains all habits,
  records, reminders, goals, and preferences. Enums and dates are stored as names/ISO strings.
- **Import semantics**: replaces all existing data inside one Room transaction, then re-applies
  preferences, cancels old alarms, and schedules the imported reminders. Unsupported versions and
  invalid files return a failure message without touching existing data.
- **Android backup**: `res/xml/backup_rules.xml` and `data_extraction_rules.xml` explicitly include
  the Room database (`database`) and DataStore files (`file`/`datastore`) for cloud backup and
  device-to-device transfer.
- **Widgets**: import runs `WidgetUpdater.updateAll()` after replacing data. Per-widget Glance
  configuration state is not part of the JSON backup; a Single Habit widget whose habit ID no
  longer exists after import shows the "Habit removed" fallback and can be reconfigured.

## Reminders System

- **`ReminderScheduler`**: `AlarmManager.setExactAndAllowWhileIdle` implementation with
  `computeNextTriggerMillis` logic for all four reminder types.
- **`BootReceiver`**: reschedules all alarms after device reboot.
- **`ReminderReceiver`**: fires the notification via `ReminderNotificationManager`.
- **`RemindersSection`**: uses `rememberNotificationPermissionState()` and
  `rememberExactAlarmState()` from `NotificationPermission.kt` for permission UI.

## Home-Screen Widgets

Two Jetpack Glance 1.2 widgets live in the `widget/` package and use `SizeMode.Exact` with
`LocalSize` to adapt between 2×2, 4×2 and 4×4 layouts. Both are resizable and interactive (no
read-only size), including 2×2.

### Today's Progress (`TodayProgressWidget`)

- 2×2 compact, 4×2 wide, 4×4 large layouts; default target 4×2, minResize 110dp.
- Mirrors Stats `TodayProgress`: `completed` is distinct habits with at least one record today,
  `total` is all habits, rows are pending-first then completed, status indicators use both shape
  (circle vs check) and habit color, and the completed/total count + left-anchored progress bar
  (`completed / total`, e.g. 2/5 = 40%) are always shown.
- Every visible row has an open-area deep link to `Route.Habit(habitId)` and a trailing action
  using the widget's configured record behavior. Rows are capped per size (`+N more` opens Stats);
  the all-done message is shown in the compact footer or wide/large progress column. No-habits
  shows an empty state; initial layout is Glance's default loading layout. Root background opens
  Home; the progress header / `+N more` opens Stats.
- Data loading uses one-shot queries: `getHabitsOnce()`, `getDayCountsForDateOnce(today)` (the
  aggregated `habit_day_count_view` filtered by date, not historical records).

### Single Habit (`SingleHabitWidget`)

- 2×2 compact, 4×2 wide, 4×4 large; default target 2×2, minResize 110dp. Configured with one habit.
- Shows habit accent/color, habit name, today's count / "No activity yet", and a 7-day strip.
  Every day cell deep-links to `Route.HabitDay(habitId, date)`;
  the body/name deep-links to `Route.Habit(habitId)`; the trailing add button uses the configured
  record behavior.
- 4×2 adds current streak; 4×4 adds current streak and, when a `DAILY` goal exists, daily-goal
  progress (`GoalStatus` with today's count). Streak computation is shared with `HabitStatsVM`
  through `model/StreakCalculator.kt` (`computeStreakCounts`), so "today must be active" matches
  the app's stats.
- Missing/deleted or not-yet-configured habit shows a friendly fallback ("Habit removed" /
  "Choose a habit") that opens the config activity; it never crashes.
- Data loading: `getHabit`, `getDayCountsForDateRangeOnce(today-6..today)`,
  `getActiveDatesForHabitOnce` (aggregated dates from the day-count view for the streak), and
  `getGoalsForHabitOnce` for the daily goal.

### Configuration and per-widget state

- One `WidgetConfigActivity` (Compose + `LimitlessTheme`, standard appwidget config result
  contract) serves both widget types. It determines the type from `AppWidgetManager.getAppWidgetInfo`
  and returns `RESULT_OK` + `AppWidgetManager.EXTRA_APPWIDGET_ID`, or `RESULT_CANCELED`.
- Config controls: habit picker (Single Habit only, required) and `Quick record` (default) vs
  `Open record sheet`. Widgets always show real habit names, including action and row content
  descriptions.
- State is stored per widget instance in Glance/DataStore state (`WidgetStateKeys`):
  `widget_habit_id` (`Long`) and `widget_record_behavior` (`QUICK_RECORD` | `OPEN_SHEET`).
  Multiple instances are independent. Unknown legacy preference keys in existing widget state
  are ignored.
- Config loading clears a stored habit ID that no longer exists; Single Habit requires a new
  selection before Save. Config save updates state for that Glance ID, returns `RESULT_OK` before
  triggering `WidgetUpdater`, and refreshes widgets with `updateAll()`.

### Record behavior and deep links

- Quick record (`QuickRecordAction`, a Glance `ActionCallback`): verifies the habit still exists,
  then inserts one `RecordEntity` with the current timestamp and empty message (same default
  semantics as `RecordHabitSheet` saving without pickers). `LimitlessRepository.saveRecord` then
  triggers `WidgetUpdater.updateAll()`. Multi-count habits increment on every tap; completion is
  still `>= 1` record today.
- Open record sheet launches `LimitlessActivity` explicitly via `ui/AppIntents.kt` with
  `DESTINATION = record_habit` and `HABIT_ID`. `LimitlessActivity` parses the intent on cold start
  and in `onNewIntent` (activity is `singleTop`), sends a one-shot `AppNavigation` through a
  channel to `LimitlessApp`, which navigates Home and passes the pending habit ID to `Home` to open
  `RecordHabitSheet` once; the pending ID is consumed immediately.
- Deep-link intent extras (explicit to `LimitlessActivity`, shared by `AppIntents`):
  `com.axondragonscale.limitless.extra.DESTINATION` (`home` | `stats` | `habit` | `habit_day` |
  `record_habit`), `com.axondragonscale.limitless.extra.HABIT_ID` (`Long`), and
  `com.axondragonscale.limitless.extra.DATE` (`String` ISO `yyyy-MM-dd` — exactly the string
  `Route.HabitDay` expects and `HabitDayVM` parses with `LocalDate.parse`). `AppIntents.consume`
  validates the date and destination and clears the consumed extras from the intent.
- Reminder notifications now use `AppIntents.habit(...)` instead of an ignored `EXTRA_HABIT_ID`,
  opening `Route.Habit(habitId)` on tap; `AppIntents.parse` still accepts the legacy
  `extra_habit_id` extra.

### Refresh and update contract

- `WidgetUpdater.updateAll()` is the single refresh entry point: it schedules the next-midnight
  alarm and calls `updateAll(context)` for both Glance widgets (each `provideGlance` reloads its
  data from Room via Koin). It runs on a process-scoped `Dispatchers.IO` worker and debounces
  bursts (150 ms) so consecutive writes coalesce into one refresh without dropping updates;
  lifecycle-bound callers that must wait for completion use `updateAllAndAwait()`.
- Triggered after app-side record saves/deletes (`saveRecord`, `deleteRecord`,
  `recordHabitForDate`, `deleteLatestRecordForDate`), habit saves, goal saves/deletes, backup
  import, widget quick-record actions, config save, and debug `SampleDataSeeder` writes.
- Day rollover: an inexact `AlarmManager.setAndAllowWhileIdle(RTC_WAKEUP, ...)` is scheduled for
  the next local midnight (`WidgetUpdater.ACTION_DAY_ROLLOVER`). `WidgetUpdateReceiver` also
  listens for `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED` and
  `DATE_CHANGED` in the manifest, reschedules the alarm and redraws both widgets. No exact-alarm
  permission is needed for this alarm. Provider XML keeps `updatePeriodMillis="1800000"` as a weak
  fallback.
- Actions are process-death safe: quick-record is a Glance `ActionCallback`; deep links are
  explicit intents; per-widget config lives in Glance state; alarms use immutable
  `PendingIntent`s; receivers use `goAsync()` and finish in `finally`.

### Widget theme and limitations

- Widgets use a dedicated neutral monochrome day/night palette (`WidgetTheme.kt`, `ColorProvider`
  day/night colors) with habit colors only as accents; they do not use wallpaper Material You
  colors or `GlanceTheme`. Text uses the system font (not Kodchasan) for RemoteViews reliability.
- Glance/RemoteViews constraints: no scroll/lazy lists, charts or gestures; fixed row caps with
  `+N more`; 2×2 7-day cells are necessarily narrow; initial loading uses
  `@layout/glance_default_loading_layout`; no generated widget preview images. Streak loading
  reads aggregated active dates for the single configured habit (no `RecordEntity` history rows).
- Widgets are interactive in all sizes; pending vs completed is encoded by icon shape, text
  weight and accessibility description, not color alone.

## Theme System

### `LimitlessTheme`

```kotlin
@Composable
fun LimitlessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorScheme: ColorScheme? = null,   // Activity passes Material You colors; others use MaterialKolor
    content: @Composable () -> Unit,
)
```

Falls back to `rememberDynamicColorScheme(Color.Black, darkTheme, PaletteStyle.Monochrome)` when no override is provided.

### `HabitTheme`

Wraps habit-specific screens (`Habit`, `Editor`, `HabitDay`) with a full M3 scheme seeded from the habit's `HabitColor`. Derives dark/light from the parent scheme's surface luminance.

### Font

`kodchasanTypography()` — `@Composable` function that loads all 12 Kodchasan variants via `R.font.*`. Applied globally in `LimitlessTheme`.

### Android system bars

`SystemBarsEffect(darkTheme)` in `ui/theme/SystemBars.kt` applies `isAppearanceLightStatusBars` / `isAppearanceLightNavigationBars` and disables contrast enforcement on Android R+. Called from `LimitlessActivity` before `LimitlessTheme`.

## Key Component Notes

### `LimitlessActivity`

1. Installs splash screen, holds it while reading initial prefs via `runBlocking`.
2. Resolves `dynamicColorScheme` from `dynamicDarkColorScheme`/`dynamicLightColorScheme` on API 31+.
3. Calls `SystemBarsEffect`, then `LimitlessTheme(colorScheme = dynamicColorScheme)`.
4. Parses widget/reminder deep links with `AppIntents` on cold start (`savedInstanceState == null`)
   and `onNewIntent` (activity is `singleTop`), forwarding one-shot `AppNavigation` to `LimitlessApp`.

### `AppBar`

Configurable top/bottom bar driven by `UIAlign`. Accepts `leadingItems` / `trailingItems` as `List<AppBarItem>`. Inserts `HorizontalDivider` on the correct edge automatically.

### `EditorVM`

- Temporary IDs for unsaved reminders/goals use plain `var` counters starting at -1, decrementing on each add (not `AtomicLong` — VM event handling is sequential).
- On save: diffs current vs original reminder IDs, cancels deleted ones via `ReminderScheduler.cancel`, saves new/updated ones, then schedules them via `ReminderScheduler.schedule`.
- Uses `Channel<EditorUiEffect>` for one-shot navigation effects.

### `HabitStatsVM`

Computes streak data from `HabitDayCountView` using a sorted date list: walks backwards from today for current streak, scans forward for best streak.

### `SampleDataSeeder`

Creates 7 sample habits with varied colors, views, goals, and historical records spanning several months. Accessed via `LimitlessDevTools`.

## UI Pattern Conventions

- **Screen composables**: outer function wires VM + navigation, calls inner stateless function that is previewable
- **VM naming**: `HomeVM`, `EditorVM`, `HabitVM`, `HistoryVM`, `HabitCalendarVM`, `HabitDayVM`, `HabitStatsVM`, `StatsVM`, `SettingsVM`
- **Events**: `vm.onEvent(event)` for all state mutations; navigation events handled at composable layer
- **State collection**: `collectAsStateWithLifecycle()`
- **ViewModel injection**: `koinViewModel()`
- **Previews**: `@Preview(showBackground = true)` + `@Preview(showBackground = true, uiMode = AndroidUiModes.UI_MODE_NIGHT_YES)` for light/dark pairs
- **Data processing**: done in repository layer (combine flows, transform views), not in ViewModels

## Build Configuration

- **Namespace**: `com.axondragonscale.limitless`
- **Min SDK**: 31 (Android 12)
- **JVM target**: 21
- **Convention plugin**: `android-app-convention`
- **KSP**: configured for Room
- **Room schema dir**: `$projectDir/schemas`
- **Glance**: `implementation(libs.bundles.glance)` (Glance 1.2.0) for the widgets
- **Dev Tools**: `appBox { devBuildTypes = setOf("debug"); devDependencies(projects.core.devtools) }` —
  Settings row gated on `BuildConfig.DEV_TOOLS`; release source set supplies a no-op
  `LimitlessDevTools`
- **App info**: runtime app info uses `AppInfo` from commons

## Related Context

- [Main Context](../../context.md) — Project overview, tech stack, module index
- [Core Modules](../../core/context.md) — `createDatabase`, `createPreferencesDataStore`, `AppInfo`, `DevToolsScreen`
- [Jest Context](../jest/context.md) — Reference KMP implementation (same patterns)
- [Coding Conventions](../../coding-conventions.md) — Compose patterns, Kotlin idioms, naming
- [Build System](../../build-system.md) — Convention plugins, version catalog
