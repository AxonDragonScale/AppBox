---
title: "Respire — health habits app"
status: current
summary: "Android app for maintenance habits — hydration, 20-20-20 eye breaks, breathing, Body reset routines and a wind-down — built from the Windowsill design: theme, onboarding week editor, Now, practice sheets, sessions, History, Settings with local backup, reminders and notifications, all wired in Kotlin."
read_when: "Working in apps/respire, or checking what exists before changing the app."
---

> Context: [Main](../../context.md) > Respire

# Respire — App

Behaviour: [spec](./spec.md). Visuals: [UI](./ui.md). Design-project conventions:
[apps/respire/design/AGENTS.md](../../../apps/respire/design/AGENTS.md).

## Overview

A health app that measures nothing: nudges and short guided sessions for the things a desk-bound
person skips, logged with a tap and never scored.

- **Package**: `com.axondragonscale.respire`
- **Module path**: `:apps:respire`
- **Platform**: Android only, `minSdk 31` / `compileSdk 37.2` from the app convention plugin
- **Network**: none. The manifest carries no `INTERNET` permission and nothing here needs it;
  Data export/import uses Android's system file pickers (Storage Access Framework), never a
  network or a storage permission.

## Design and code

The Elyx project in `apps/respire/design/` and [ui.md](./ui.md) are the **Windowsill** design:
warm paper palette (`ground`, `surface`, `ink`, `inkMuted`, `rule`, `ruleStrong`, `breath`,
`breathSoft`, `wash`, plus the lantern's `paper` / `paperRib` tones and the theme-aware `scrim`),
Fraunces / DM Sans / DM Mono typography, 28/18/pill shapes, object instruments, phases
Day / Evening / Night, the Now page and tab, the shared seven-day timetable with inline day
editing, Now's stacked banners and practice settings sheets, History rows/day detail, Settings,
the Schedule editor, the session runners, the wind-down sequence, notification RemoteViews
content and the two-card permission surfaces. The Compose UI now implements that design:
`ui/theme/` carries the Windowsill palette, bundled fonts and type scale, and the retired v1
components (`ModePill`, `PracticeCard`, `PaceBar`, `BreathGuide`, `HydrationCard`, `QuickAdd`) are
removed. When the design and the app disagree, fix the Elyx project first, then `ui.md`, then the
code. Internal symbol IDs such as `todayScreen`, `deskRoutine`, `deskBodyCard`, `workRow` and
`quietRow` keep their older names.

Code decisions worth knowing when reading the app:

- **Clear history** deletes every water and practice record and cancels all reminder alarms,
  notifications and stored reminder state, but keeps settings (timetable, preferences, pause
  state). It aligns with the confirm copy "Scheduled reminders are cleared too"; reminders arm
  again on the next app launch or explicit reschedule (schedule save, import, pause change).
  Clearing history does not reset the user's settings.
- **Reminder scheduling is reactive.** The `ReminderScheduler` singleton observes onboarding,
  settings, pause and the water/practice repositories, coalesces changes, and recomputes the next
  alarm; it does nothing until onboarding is finished. Explicit schedule saves still drop a live
  reminder before rebuilding.
- **Notification RemoteViews** use the platform sans-serif faces (48dp action rows, token
  colours/drawables) rather than bundled DM Sans/Fraunces, because custom fonts are unreliable in
  RemoteViews across launchers.

## What exists

- **Shell and navigation**: `RespireActivity` (edge-to-edge, splash, `singleTop`) parses
  notification-open extras (`ReminderOpen` route and routine) into a pending target and routes it
  to the full-screen session or Now once onboarding is done; `RespireApplication` starts the Koin
  graph; `RespireApp` / `RespireAppVM` gate onboarding and host the Navigation 3 shell
  (`rememberNavBackStack` + `NavDisplay` with saveable-state and per-entry ViewModel-store
  decorators). Now, History and Settings are the three tabs; History day detail, the Schedule
  editor and the four session routes run full-screen with the tab bar hidden. System back pops
  the stack; screens with unsaved session/draft state intercept back as specified.
- **Onboarding**: `OnboardingScreen` + `OnboardingVM` implement Welcome, the seven-day Hours week
  list with inline day editor, copy tray and edge times, Permissions with two-card
  notification/alarm surfaces, and Ready. Hours writes the shared `Timetable`; finishing sets
  `onboardingDone` and arms reminders. Permission grants are read from the system and refreshed on
  resume; `notificationsAsked` remembers the first ask.
- **Now**: `TodayScreen` + `TodayVM` build the Windowsill home from a minute clock, settings,
  today's logs, pause, permissions and DND: five object instruments, stacked banners (permissions,
  paused, DND) with compact/expanded states, Pause sheet (1 hour / Tonight / Until I resume),
  permissions sheet, hydration quick-adds / Water log / Log amount / Edit log with undo snackbar,
  and the five simplified practice settings sheets with the shared 24-hour time picker,
  technique picker/custom editor and odometer steppers. Evening/Night ordering, complete and
  over-goal states are derived live.
- **Practice settings and week editing**: `ui/practice/` holds Hydration, Eye breaks, Breathing,
  Body reset and Wind-down sheets plus shared water/format helpers; `ui/week/` holds the
  `WeekTimetableCard`, row/phase band, inline `WeekDayEditor`, copy tray, rhythm summary and
  shared week time picker used by onboarding and the Schedule editor.
- **Sessions**: `ui/session/` runs Eye breaks (20 s countdown with second line and tap-to-finish),
  Breathing (technique patterns, haptics/tone feedback, pause/resume/end, completion/ended
  states), Body reset (four routines with auto-advancing steps, back/next, completion) and
  Wind-down (Breathe/Neck/Lights steps, tick box once lights are current, complete/partial
  records). All record `PracticeLog` rows; haptics/tone respect settings.
- **Schedule engine**: `DayPlan` derives Day / Evening / Night per day from the shared
  `Timetable` and `RespireSettings` through the clock, with `slotsOn`, `nextAfter`, hydration
  pacing, wind-down time fallback, Body reset rotation and Night precedence; a week may mix
  rest days, split times, past-midnight days, full days and empty windows. The Schedule editor
  (`ui/settings/schedule/`) edits the week and per-day Reminders in a local draft with explicit
  Save, per-draft discard, copy tray and derived rhythm summary; save updates settings, notifies
  the scheduler, records the Settings pill and returns.
- **History**: `HistoryScreen` / `HistoryVM` list recorded days with labeled metric rows and an
  empty state; `HistoryDayScreen` / `HistoryDayVM` show a day's water rows on the shared
  `WaterLogRow` plus recorded practices, with water add/edit/delete, practice delete and delete
  day confirms. Per-practice record editing remains deferred as specified.
- **Settings and backup**: `SettingsScreen` / `SettingsVM` hold the Schedule row, reminder
  sound/vibration switches, permission rows opening the state-aware permissions sheet (with
  exact-alarm fallback note), Data section (Export data, Import data, Clear history with the
  compact `Export saved` / `Data imported` pill), About, and the quiet confirm/outcome/error
  sheets. `BackupService` encodes/validates the versioned JSON backup (`format:
  respire-backup`, schema 1) and replaces records + settings transactionally with rollback;
  `BackupFileIo` uses SAF create/open document pickers with no storage permission; import keeps
  OS permissions and pause state, drops any live reminder and rebuilds the schedule. Clear
  history deletes records and cancels reminder state without resetting settings.
- **Reminders, notifications and pause**: `ReminderScheduler` owns the single live/scheduled
  reminder, snooze count, missed recording, pause wake alarms, hydration pacing checkpoints and
  live-notification state in `ReminderStateStore` (SharedPreferences), with all mutations under a
  mutex. It reacts to pause, onboarding, settings and repository changes, and reacts to alarm
  broadcasts, boot, time/timezone/date changes, app update and exact-alarm permission changes.
  `ReminderReceivers` route alarms, notification actions (Done / Skip / Snooze / hydration
  quick-add) and system broadcasts through Koin. `ReminderNotifications` posts the single
  notification with four fixed sound/vibration channels, optional eye-break second line, RemoteViews
  action row, timeout and a content intent carrying `ReminderOpen` extras for the activity.
  Pausing cancels alarms/live reminders and arms a pause-end wake; resuming rebuilds from now.
- **Theme**: `ui/theme/` provides Windowsill light/dark colours (`Color.kt`), shapes and theme
  (`Theme.kt`), Dimens/Spacing, Fraunces/DM Sans/DM Mono type scale with bundled font resources
  under `apps/respire/src/main/res/font/`, and pins every Material colour slot to the palette.
- **Components**: `ui/component/` holds the implemented visual kit — `RespireTabBar`/`NavBar`,
  buttons, `ShelfCard`, sheet scaffolding, `ConfirmSheet`, `PermissionsCard`/`PermissionsSheet`,
  `PermissionRow`, `OptionRow`, `SettingsRow` family, `Switch`, `ChoiceChip`, `Stepper`, `TickBox`,
  `Snackbar`, `Banner`, `EmptyState`, `WaterLogRow`, time sheets, icons, and object drawings
  (`GlassMeter`, `Lantern`, `Lamp`, `WindowGlyph`, `PoseFigure`, `ShelfCard` etc.).
- **Storage**: `RespireDatabase` (Room v1, schema exported to `apps/respire/schemas/`) holds
  `water_log` and `practice_log`; `WaterRepository`, `PracticeRepository` and
  `RespireDataRepository` own data/transaction operations; `RespirePrefsRepository` stores one
  serialized `RespireSettings` plus `onboardingDone`, `notificationsAsked` and `PauseState` in a
  Preferences DataStore. Pause and onboarding flags never enter a backup.
- **Permissions**: the manifest declares `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM` and
  `RECEIVE_BOOT_COMPLETED` (no `INTERNET`), registers the alarm/action/system receivers and the
  activity with `launchMode="singleTop"`. `ReminderPermission` carries copy and ask labels,
  `ReminderPermissions` reads system state and DND, and `rememberReminderPermissionAsk` opens the
  right system surface.
- **Icon and resources**: adaptive ring icon, splash and theme colours, notification icon,
  RemoteViews layout and notification drawables/colours (light and night).
- **Design project**: `apps/respire/design/` remains the self-contained Elyx source with tokens,
  foundations, components, blocks, screens, seven flow boards and bundled font files; canonical
  rendered previews live in `respire-previews/`, and `respire-previews-v1/` is the archived v1
  reference.

## Known gaps and tradeoffs

- Wind-down's "while a wind-down is pending or running, interval reminders are suppressed" rule
  from the spec is not implemented in the scheduler; a wind-down does not pause eye-break/body
  interval reminders.
- Per-practice History record editing is deferred past v1 (water logs add/edit/delete; practice
  records delete with confirm only).
- Notification RemoteViews use platform sans-serif text rather than the bundled DM Sans body face.
- Clear history cancels reminder state but leaves settings; reminders re-arm on the next app
  launch or explicit reschedule, not immediately from the cleared state.
- No tablet/foldable-specific layout, iOS/desktop build, home-screen widgets or Quick Settings
  tiles (explicitly deferred in the spec).
- The app has no unit/instrumentation tests by house rule; verify on device with Compose previews
  and the risk checks below.

## Structure

```
com.axondragonscale.respire/
├── RespireActivity.kt        # Edge-to-edge entry point, notification-open intent handling
├── RespireApplication.kt     # Koin startup
├── backup/                   # BackupModels, BackupService (export/validate/import)
├── database/                 # RespireDatabase, entities, DAOs
├── di/RespireModule.kt       # The app's single Koin module
├── model/                    # Practice kinds/routines, Timetable/Schedule/DayPlan, settings, pause, techniques
├── permission/               # ReminderPermission, ReminderPermissions, rememberReminderPermissionAsk
├── reminder/                 # ReminderScheduler, state, notifications, receivers, contract
├── repository/               # Water/Practice/Prefs/Data repositories
└── ui/
    ├── RespireApp.kt         # Onboarding gate, Navigation 3 shell, reminder-open routing
    ├── RespireAppVM.kt       # Reads the onboardingDone pref
    ├── Route.kt              # @Serializable NavKey destinations + ReminderTarget
    ├── onboarding/           # Onboarding screen/VM/state/events + reminder preview
    ├── today/                # Now screen/VM/state/events, widgets, pause sheet
    ├── practice/             # Five practice settings sheets, pickers, water log/format helpers
    ├── week/                 # Week timetable card/rows/band, inline editor, copy, rhythm summary, picker
    ├── session/              # Eye break, Breathing, Body reset, Wind-down screens/VMs + scaffold
    ├── history/              # History list, day detail/VM, formatting
    ├── settings/             # Settings screen/VM/state/events, notice store, schedule/, data/
    ├── component/            # Windowsill shared components + sheet/ composables
    └── theme/                # Color, Theme, Type, Dimens; Windowsill tokens and fonts
```

The design project sits beside the app at `apps/respire/design/` (Elyx project; not part of the
Gradle build). Canonical rendered previews are generated into root `respire-previews/` with
`gallery.html`; old v1 previews are archived in `respire-previews-v1/`.

## Invariants

- **Naming.** User-visible copy says Now (page and tab), Day / Evening / Night (phases),
  Reminders (per-day switch), Body reset, `Eye breaks` (plural everywhere, including the session
  title) and `Breathing` (the Now band heading; its pill reads `Begin`); errors are ink and words;
  calendar words today/tonight stay natural. Internal symbol IDs may keep their older names.
- **One accent, no red.** `breath` marks water fill and its meniscus, the active breathing lantern,
  the current step bead, the eye-break far point and remaining beads, the On / Granted permission
  tag text and outline, the primary action and the active nav/state; cards stay on surface, wash
  or breathSoft planes. No second accent, no red token, no red for a missed reminder or error —
  errors and warnings are ink and words. `ruleStrong` is a neutral for control outlines and state
  marks, never an accent.
- **Flat by default.** Cards are 28 with a 1px rule border, inner elements 18, buttons and chips
  pills, interactive controls outlined in `ruleStrong`; tonal planes separate cards, never
  elevation or shadows — the opposite of a clinical tracker. Scrim is the token-driven overlay, not
  faded ink.
- **Touch and legibility.** Every interactive target is at least 48dp except each Now widget's
  quiet adjust control, a deliberate 44dp target around a 36px circle used consistently in all five
  widget headers. Night and paused states keep full contrast and use copy/state lines, never faded
  cards. Practice sheets have no save/discard dialog and no cue above Done.
- **Local by default.** No network permission. Export/import use Android's system file pickers only;
  no storage permission, no in-app file browser; contracts are validated in memory and applied
  atomically with rollback; permissions and pause state are never in a backup.
- **No fake data.** A screen either shows real state or says plainly that there is none yet.
- **Copy never scolds.** Say what to do now, never what was missed.

## On-device risks

| Risk | What to check on a device |
|---|---|
| `SCHEDULE_EXACT_ALARM` denied by default on API 34+ | Grant Alarms & reminders; the next reminder lands within a minute. Without it the app falls back to inexact delivery and Settings says so |
| OEM battery manager kills background receivers | Reboot, let a reminder come due, confirm it still fires and the schedule re-arms; check boot/timezone receivers and pause-end wake |
| Notifications paused or Do Not Disturb on | The system suppresses delivery; Now shows the reason rather than claiming a failure; pause keeps alarms cancelled |
| Notification actions and tap routing | Done/Skip/Snooze/quick-add record or snooze as specified; tapping a reminder opens the matching session (or Now for hydration) and drops the live reminder without marking it missed |
| Export save picker cancelled or storage unavailable | Partial file is deleted and the failure sheet shown; `Export saved` must never appear unless the write succeeded |
| Import with a damaged, wrong or newer file | Nothing on the phone changes; rollback on write failure; OS permissions and current pause state stay as they were after a successful replace |
| Clear history | Records disappear, live/scheduled reminders cancel, and settings (timetable/preferences/pause) remain; next launch or reschedule re-arms reminders |
| Scheduler reactivity | Changing schedule/practice settings, pausing/resuming, logging water and completing sessions update the next alarm; onboarding completion arms reminders |

## Commands

```bash
./gradlew :apps:respire:assembleDebug
```
