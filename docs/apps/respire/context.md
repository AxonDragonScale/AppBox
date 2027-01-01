---
title: "Respire — health habits app"
status: in-progress
summary: "Android app for maintenance habits — hydration, 20-20-20 eye breaks, breathing, Body reset routines and a wind-down. Shell, theme, local storage, first-run onboarding and the v1 home screen exist in Kotlin; History and Settings are placeholders. The complete Windowsill design (Now, timing editor, History rows, Settings, local Data export/import) and seven flow boards live in the Elyx project as the migration target."
read_when: "Working in apps/respire, or checking what exists before building a practice."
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

## Design vs code

The Elyx project in `apps/respire/design/` and [ui.md](./ui.md) are the **Windowsill** target:
warm paper palette (`ground`, `surface`, `ink`, `inkMuted`, `rule`, `ruleStrong`, `breath`,
`breathSoft`, `wash`) with the theme-aware `scrim` overlay token (`#27231D59` light / `#171411A6`
dark) and dark `ruleStrong` `#8C8170`, object instruments, phases named Day / Evening / Night, the
page and tab named Now, the shared weekly timetable as a seven-row week list with 24-hour phase
ribbons and an in-place inline day editor (no same/different segmented control, no day-chip strip,
no separate inner editor card; tapping the open row collapses back to the overview), a
scrollable Now with five instruments and one quiet 44dp adjust control per widget header, one
simplified practice settings sheet per widget (only Eye breaks and Body reset keep a support
line; no footnotes, range hints or switch hints), app-level-only Settings (Schedule, Reminders,
Data with Export data / Import data / Clear history, About), a Schedule editor for the weekly
timetable and Reminders only, a History list with readable labeled day rows and day
detail/correction, session runners, notifications, two-card permission surfaces, a stacked
banner area on Now with a priority order and multi-banner states, a three-row radio-list pause
sheet, and quiet export/import sheets with outcome, error and success states. Wind-down time and
its breathing technique live in the Wind-down settings sheet
rather than in Settings or the Schedule editor. The complete settled design — tokens, components,
blocks, screens, seven connection-wired flow boards and the canonical preview gallery in
`respire-previews/` — is in `apps/respire/design/`; `elyx diagnostics` is clean.

The Compose UI under `apps/respire/src/main/java/com/axondragonscale/respire/ui/` is still the
**v1** implementation: `ui/theme/` carries the earlier cool palette and shape/type scales, and the
home screen and onboarding still use the retired v1 components (`ModePill`, `PracticeCard`,
`PaceBar`, `BreathGuide`) with their earlier mode labels and one-timetable onboarding. The Compose
theme, naming and UI migration to Windowsill is pending; nothing below claims those Kotlin
changes have landed. When the design and the app disagree, the Elyx project is fixed first, then
`ui.md`, then the code. User-visible copy in the design uses Now, Day / Evening / Night,
Reminders, Body reset and neutralized visible copy; internal symbol IDs such as
`todayScreen`, `deskRoutine`, `deskBodyCard`, `workRow` and `quietRow` keep their older names.

## What exists

- **Shell**: `RespireActivity` (edge-to-edge, splash), `RespireApplication` starting the Koin graph,
  type-safe routes in `Route` for the three destinations (Now, History, Settings), and a
  three-segment `RespireTabBar`.
- **Onboarding (v1 Compose)**: `OnboardingScreen` + `OnboardingVM` — three full-screen steps
  (welcome, hours, permissions) plus the notifications-on and ready states, on first run only.
  `RespireAppVM` reads the stored `onboardingDone` pref and opens the shell once it is set. The
  hours step writes `DayHours.toSchedule()` — the single derivation of Day, Evening, Night and
  wind-down; the permissions step asks for the missing `ReminderPermission`, re-reading both
  grants on every resume. The Windowsill design covers the seven-day Hours week list (per-day
  rows, 24-hour phase ribbons, in-place inline day editor with Reminders switch (no On/Off text
  or hint) and copy tray, edge-time and edit states, derived summary with phase bars and
  wind-down pointer), two-card permission
  surfaces (Off / On / Not granted / Granted states with the reminder-preview hero, special-access
  note in the Alarms card, blocked/ready states and exits to Now); it also designs the
  post-onboarding Schedule editor (Settings → Schedule, full-screen outside the nav, weekly
  timetable and Reminders only, explicit Save, per-draft discard) and all five simplified practice
  settings sheets — designed in `apps/respire/design/` but not yet in Kotlin.
- **Home screen (v1 Compose)**: `TodayScreen` + `TodayVM` — the mode pill, the hydration card
  (total against goal, the fill, one-tap amounts logging to `WaterRepository` with an undo
  snackbar), the four practice cards, and the notifications-off `Banner`, which reuses the
  onboarding ask. The state is derived from a minute clock, the settings and today's logs, so the
  pill and the due counts move without a refresh. The Windowsill Now (five object instruments,
  scrollable column, stacked 64px banners in priority order with multi-banner states, pause states
  and radio-list pause sheet, two-card permissions sheet, Water log / Log amount / Edit log sheets,
  Evening/Night/complete/over-goal/scheduled/logged states, snackbar with Undo, adjusted 44dp
  controls and simplified practice sheets) lives in the design project only.
- **Schedule engine**: `DayPlan` reads `RespireSettings` through the clock — phase derivation for
  Day, Evening and Night (the Kotlin v1 enum still carries the pre-Windowsill labels),
  `slotsOn` per practice for a day, `nextAfter` for the next reminder, and the Body reset routine
  rotation. Night hours swallow any slot inside them; a window with no days or no time fires
  nothing; a window past midnight runs into the next morning. The design adds the seven-day
  `Schedule` editing surface with inline day editing, copy tray, 24-hour phase ribbons and derived
  per-day summary; the engine rule stays as specified in [spec.md](./spec.md).
- **Navigation**: Navigation 3 — `rememberNavBackStack` plus `NavDisplay`, with `Route` keys
  implementing `NavKey`. Respire, Wallmatic and Cardy are on it; the rest of the repo is still on
  Navigation Compose 2 and the coding-conventions rule still says so.
- **Theme (v1 Compose)**: `ui/theme/` still carries the earlier cool palette (`ground #F4F6F2`,
  `surface #FFFFFF`, `ink #1B2422`, `inkMuted #616F6C`, `rule #E1E7E4`, `breath #2A7362`,
  `breathSoft #DCEDE7`), the earlier shape scale (cards 20, inner 12, buttons 16) and the
  Roboto-based type scale. Every Material colour slot a stock dialog reaches is pinned to that
  palette. The Windowsill palette (nine roles plus scrim), Fraunces / DM Sans / DM Mono type scale
  and the 28/18/pill shapes live in `apps/respire/design/tokens/` and [ui.md](./ui.md) and are
  pending migration into Compose; Compose will need the three faces bundled as font resources.
- **Design project**: `apps/respire/design/` — a self-contained Elyx project specifying Windowsill
  (conventions and checks in `apps/respire/design/AGENTS.md`, design check clean, canonical
  rendered previews in root `respire-previews/`). `tokens/` holds colours with a dark `appearance`
  derivation (including `scrim`), typography, spacing and shape; `foundations/design-system.elyx`
  is the visible design-system board (cover, colour with light/dark panels, scrim row and contrast
  table, typography specimens incl. Title/Meta/Micro, shape/motion and app icon); `components/`
  holds actions (`AdjustButton` 44×44 target, `BackButton`, `Button` primary/quiet, `QuickAdd`,
  `SegmentedChoice` pause radio list, `Stepper` fixed 96px centred value min/max, `Switch`, `TickBox`), cards
  (`BreathingBand`, `ChoiceChip`, `DayToggle` 48×48 copy target, `DeskBodyCard` Body reset tile
  card, `EyeBand`, `HistoryDay` recorded/blank rows, `HydrationCard` base/complete/over,
  `OptionRow` off/on/chevron/locked, `PermissionRow` off/on/blocked, `ReminderPreview` + second
  line, `SettingsRow` chevron/value/switch/summary, `StepperRow`, `TimeField` base/next-day,
  `TimeRow`, `WeekDayRow` collapsed/open/rest/rest-open, `WeekPhaseBand` default/weekend/early-end/
  past-midnight/full-day, `WindCard` base/done), guides (`NavBar` Now/History/Settings,
  `SessionHeader`, `SillLine` day/moon, `StepDots`, `SubPageHeader`), feedback (`Banner` 64px calm
  card with Settings/compact variants, `EmptyState`, `Notification` five variants + eye second
  line, `Sheet`, `Snackbar` + action), objects (`GlassMeter` levels, `Lamp` object/figure/dim,
  `Lantern` inflate/hold/exhale + band, `ObjectGlyph`, `PoseFigure`, `PoseGlyph`, `WindowGlyph`)
  and primitives (`PebbleButton`, `PebbleTile`, `ShelfCard`, `StepBead`). `fonts/` bundles the OFL
  faces. `blocks/` composes the hours week card and variants, the inline `weekDayEditor` with copy
  tray, `rhythmSummary` variants in Day / Evening / Night order, the five simplified practice
  settings sheets, the shared 24-hour `timePickerSheet` (draft Cancel/Set + apply-on-tap Done
  variants, number-centred steppers, one context title per draft picker), the shared
  `waterAmountSheet` (`Log amount`, edit log, add/edit history water, centred amount),
  `hydrationLogSheet` (`Water log` + empty), `techniquePickerSheet`,
  `customTechniqueSheet`, two-card `permissionsCard`/`permissionsSheet` (base + notifications-on,
  blocked, notifications-off, ready), `pauseSheet`, `discardSheet`, `clearHistorySheet`,
  `deleteDaySheet`, `exportDataSheet` (base/empty/exporting/failed) and `importDataSheet`
  (base/reading/confirm/confirm-empty/wrong-file/damaged/newer-version/save-failed). `screens/`
  holds `onboarding/` (Welcome, Hours overview + day-edit + split-week + copy + weekend + edge
  overviews + edge edits + matching default/edge copy trays + per-origin pickers + dark,
  Permissions + notifications-on/blocked/ready + dark), Now (base, single and multi-banner states,
  pause results and radio-list sheet choices, two-card permissions sheet states,
  logged/deleted, Water log / Log amount / Edit log, five practice sheets and pickers, breathing scheduled,
  Evening, Night, complete, over goal, dark), Eye break (+ second line), Breathing
  (Inhale/Hold/Exhale/Paused/PausedResumed Hold 1:30/Complete/Ended early), Body reset routine (all
  steps of all four routines + Complete), Wind-down (Breathe/Neck/Lights/Complete/Partial),
  History (recorded/empty with readable labeled rows + dark), History day detail (row-matching
  variants for each recorded day, water correction + add/edit/delete sheets), Settings
  (saved split-week/early-end/past-midnight/full-day/every-day states, notifications off/exact
  alarms off/permission sheets/clear sheet/export & import sheets and outcomes/pills/dark) and
  Schedule editor (overview, pristine and dirty default-week day edit, by-day, default/split-week
  copy trays, weekend, early end, past midnight, full day, per-origin pickers, eight per-draft
  discards, dark). `flows/` wires seven boards with connections: onboarding,
  today, sessions, navigation, settings, practiceConfig and notifications. The v1 design
  components `PracticeCard`, `PaceBar`, `BreathGuide` and `ModePill` are retired in Windowsill;
  the matching Kotlin files under `ui/component/` are still present because the Compose migration
  is pending. `elyx diagnostics` reports 0 errors and 0 warnings.
- **Screens**: History and Settings in Kotlin are honest placeholders — History says "Nothing
  recorded yet." and explains what will appear here, and Settings says "Nothing to configure yet."
  No fake data, no sample day. The v1 home screen's practice cards report what is due and what is
  next; nothing on them is tappable until the sessions land. The Windowsill design adds the Now
  rebuild, the readable History rows and day-detail/water-correction surfaces, and the full
  Settings, Data export/import and Schedule editor.
- **Storage**: `RespireDatabase` (Room v1, schema exported to `apps/respire/schemas/`) holding
  `water_log` and `practice_log`; `WaterRepository` and `PracticeRepository` over their DAOs;
  `RespirePrefsRepository` over one serialized `RespireSettings` in a Preferences DataStore, plus
  the `onboardingDone` and `notificationsAsked` prefs beside it.
- **Permissions**: the manifest declares `POST_NOTIFICATIONS` and `SCHEDULE_EXACT_ALARM`.
  `ReminderPermission` carries each grant's copy and ask label, `ReminderPermissions` reads its
  state from the system, and `rememberReminderPermissionAsk` opens the one surface that can grant
  it — so onboarding can ask up front.
- **Icon**: the ring from the design's 512 master as an adaptive foreground on a `breathSoft` ground,
  with matching splash colours in both themes.

## Durable docs and previews

- [spec.md](./spec.md) — behaviour: phases Day / Evening / Night, timing UX, Now, sessions,
  History, Settings, Data export/import file format and semantics, edge cases and deferrals.
- [ui.md](./ui.md) — Windowsill visual contract: tokens, components, blocks, every screen and
  state, flows and cross-cutting states.
- [apps/respire/design/AGENTS.md](../../../apps/respire/design/AGENTS.md) — Elyx project layout,
  naming, shared surfaces, copy rules and checks.
- `respire-previews/` — canonical rendered PNGs at 1× with `gallery.html`; regenerate from the
  current design source when the design changes. `respire-previews-v1/` is the archived v1
  reference and is kept.

## Not built yet

Reminder scheduling and the notification's actions (incl. hydration quick-add actions and the eye
second line), the 20-20-20 session, breathing sessions and the technique library (incl. Custom
technique editor), Body reset routines, the wind-down runner, the two-card permissions sheet and
all its states, pause all (incl. Until I resume in the radio list), the stacked Now
banner area with its multi-banner states and Do Not Disturb banner, hydration pacing and the Water
log / Log amount / Edit log sheets with centred amounts, the redesigned History labeled rows and day
detail/correction, Settings (incl. permission sheet routing, Clear history confirm, and **Data:
Export data, Import data, Clear history** with their sheets, transient/confirm/error/success
states and local backup format/transaction semantics), and the post-onboarding Schedule editor
(weekly timetable as a seven-row week list with 24-hour phase ribbons, in-place inline day editor,
self-contained copy tray, per-draft discard and inline `Schedule saved` pill), and the five
per-practice settings sheets opened from Now's widget adjust controls (including Wind-down time
and technique, shared 24-hour time picker, simplified spacing and no cue above Done). Also
specified in the design and docs but not yet in Kotlin: the seven-day timetable with Reminders /
Rest days from onboarding (the app still writes one `DayHours` through `DayHours.toSchedule()`),
each practice's settings sheet on its Now widget (Settings stays an app-level placeholder with no
practice settings), and the redesigned onboarding Hours/Permissions steps with their edge states,
two-card layout and previews. Per-practice History record editing is deliberately deferred past
v1; water logs add, edit and delete and practice records delete.

## Structure

```
com.axondragonscale.respire/
├── RespireActivity.kt        # Edge-to-edge entry point
├── RespireApplication.kt     # Koin startup
├── di/RespireModule.kt       # The app's single Koin module
├── database/                 # RespireDatabase, entities, DAOs
├── model/                    # Practice kinds and routines, DayHours → Schedule → DayPlan, RespireSettings
├── permission/               # ReminderPermission, ReminderPermissions, rememberReminderPermissionAsk
├── repository/               # WaterRepository, PracticeRepository, RespirePrefsRepository
└── ui/
    ├── RespireApp.kt         # Onboarding gate + Scaffold/NavDisplay shell
    ├── RespireAppVM.kt       # Reads the onboardingDone pref
    ├── Route.kt              # @Serializable NavKey destinations
    ├── onboarding/           # OnboardingScreen, OnboardingVM, UiState, UiEvent
    ├── component/            # v1 Compose: RespireTabBar, PrimaryButton, BreathGuide, PermissionRow,
    │                         # PaceBar, ModePill, Banner, HydrationCard, QuickAdd, PracticeCard
    │                         # (the v1 components BreathGuide, PaceBar, ModePill and PracticeCard
    │                         # are retired in Windowsill; files await migration)
    ├── today/                # TodayScreen, TodayVM, UiState, UiEvent (v1 home screen)
    ├── history/              # Placeholder ("Nothing recorded yet." / what will appear here)
    ├── settings/             # Placeholder ("Nothing to configure yet.")
    └── theme/                # v1 Color, Theme, Type, Dimens; Windowsill tokens live in apps/respire/design/tokens
```

The design project sits beside the app at `apps/respire/design/` (Elyx project; not part of the
Gradle build). Canonical rendered previews are generated into root `respire-previews/` with
`gallery.html`; old v1 previews are archived in `respire-previews-v1/`.

## Invariants

- **Naming.** User-visible copy says Now (page and tab), Day / Evening / Night (phases),
  Reminders (per-day switch), Body reset (practice); errors are ink and words; calendar words
  today/tonight stay natural. Internal symbol IDs may keep their older names.
- **One accent, no red.** `breath` marks water fill and its meniscus, the active breathing lantern,
  the current step bead, the eye-break far point and remaining beads, the On / Granted permission
  tag text and outline, the primary action and the active nav/state; cards stay on surface, wash
  or breathSoft planes. No second accent, no red token, no red for a missed reminder or error —
  errors and warnings are ink and words. `ruleStrong` is a neutral for control outlines and state
  marks, never an accent.
- **Flat by default.** Cards are 28 with a 1px rule border, inner elements 18, buttons and chips
  pills, interactive controls outlined in `ruleStrong`; tonal planes separate cards, never
  elevation or shadows — the opposite of a clinical tracker. Scrim is the token-driven overlay, not
  faded ink. (Windowsill design target; see Design vs code above.)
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
| `SCHEDULE_EXACT_ALARM` denied by default on API 34+ | Grant Alarms & reminders; the next reminder lands within a minute. Without it the app must fall back to inexact delivery and say so once in Settings |
| OEM battery manager kills background receivers | Reboot, let a reminder come due, confirm it still fires and the schedule re-arms |
| Notifications paused or Do Not Disturb on | The system suppresses delivery; Now shows the reason rather than claiming a failure |
| Export save picker cancelled or storage unavailable | Partial file is deleted and the failure sheet shown; `Export saved` must never appear unless the write succeeded |
| Import with a damaged, wrong or newer file | Nothing on the phone changes; rollback on write failure; OS permissions and current pause state stay as they were after a successful replace |

## Commands

```bash
./gradlew :apps:respire:assembleDebug
```
