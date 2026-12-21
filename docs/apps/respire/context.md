---
title: "Respire — health habits app"
status: in-progress
summary: "Android app for desk-bound maintenance habits — hydration, 20-20-20 eye breaks, breathing, desk-body resets and a wind-down. Shell, theme, local storage, first-run onboarding and Today; History and Settings are placeholders."
read_when: "Working in apps/respire, or checking what exists before building a practice."
---

> Context: [Main](../../context.md) > Respire

# Respire — App

Behaviour: [spec](./spec.md). Visuals: [UI](./ui.md).

## Overview

A health app that measures nothing: nudges and short guided sessions for the things a desk-bound
person skips, logged with a tap and never scored.

- **Package**: `com.axondragonscale.respire`
- **Module path**: `:apps:respire`
- **Platform**: Android only, `minSdk 31` / `compileSdk 37.2` from the app convention plugin
- **Network**: none. The manifest carries no `INTERNET` permission and nothing here will need it.

## What exists

- **Shell**: `RespireActivity` (edge-to-edge, splash), `RespireApplication` starting the Koin graph,
  type-safe routes in `Route` (Today, History, Settings), and a three-segment `RespireTabBar`.
- **Onboarding**: `OnboardingScreen` + `OnboardingVM` — three full-screen steps (welcome, hours,
  permissions) plus the notifications-on and ready states, on first run only. `RespireAppVM` reads
  the stored `onboardingDone` pref and opens the shell once it is set. The hours step writes
  `DayHours.toSchedule()` — the single derivation of work, evening, quiet hours and wind-down; the
  permissions step asks for the missing `ReminderPermission`, re-reading both grants on every
  resume.
- **Today**: `TodayScreen` + `TodayVM` — the mode pill, the hydration card (total against goal,
  the fill, one-tap amounts logging to `WaterRepository` with an undo snackbar), the four
  practice cards, and the notifications-off `Banner`, which reuses the onboarding ask. The state
  is derived from a minute clock, the settings and today's logs, so the pill and the due counts
  move without a refresh.
- **Schedule engine**: `DayPlan` reads `RespireSettings` through the clock — `modeAt` (Work,
  Evening or quiet hours), `slotsOn` per practice for a day, `nextAfter` for the next reminder,
  and the desk routine rotation. Quiet hours swallow any slot inside them; a window with no days
  or no time fires nothing; a window past midnight runs into the next morning.
- **Navigation**: Navigation 3 — `rememberNavBackStack` plus `NavDisplay`, with `Route` keys
  implementing `NavKey`. Respire, Wallmatic and Cardy are on it; the rest of the repo is still on
  Navigation Compose 2 and the coding-conventions rule still says so.
- **Theme**: the palette (`ground`, `surface`, `ink`, `inkMuted`, `rule`, `breath`,
  `breathSoft`), the type scale (display, timer, title, body, bodyStrong, label, micro,
  microStrong) and the spacing and radius tokens from the UI doc. Soft shapes: cards 20, inner 12,
  buttons 16, pills by `PillShape`. Every Material colour slot a stock dialog reaches is pinned to
  the same palette.
- **Design project**: `apps/respire/design/` — a self-contained Elyx project (conventions and
  checks in `apps/respire/design/AGENTS.md`). `tokens/` holds colours with a dark `appearance`
  derivation, typography, spacing and shape; `foundations/design-system.elyx` is the visible
  design-system board; `components/` holds actions, cards, guides and feedback with state variants;
  `blocks/` composes the hours card, permissions card, pause sheet and permissions sheet;
  `screens/` holds Onboarding (5), Today (base, banners, pause and permission sheets, dark), Eye
  break, Breathing, Desk routine, Wind-down, History (recorded and empty) and Settings; `flows/` wires
  onboarding, Today, the sessions and the three destinations with connections.
- **Screens**: History and Settings are honest placeholders — each says plainly that nothing has
  been recorded yet. No fake data, no sample day. Today's practice cards report what is due and
  what is next; nothing on them is tappable until the sessions land.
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

## Not built yet

Reminder scheduling and the notification's actions, the 20-20-20 session, breathing sessions and
the technique library, desk routines, the wind-down flow, the permissions sheet, pause all, the
Do Not Disturb banner, hydration pacing, history, settings.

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
    ├── component/            # RespireTabBar, PrimaryButton, BreathGuide, PermissionRow,
    │                         # PaceBar, ModePill, Banner, HydrationCard, QuickAdd, PracticeCard
    ├── today/                # TodayScreen, TodayVM, UiState, UiEvent
    ├── history/              # Placeholder
    ├── settings/             # Placeholder
    └── theme/                # Color, Theme, Type, Dimens
```

## Invariants

- **One accent.** `breath` marks the breathing guide, the water fill and the active state; a white
  card on the ground takes no colour of its own. No second accent, no red for a missed reminder.
- **Soft by default.** Cards are 20, inner elements 12, buttons 16, pills fully round — the opposite
  of a hard-edged tracker.
- **No fake data.** A screen either shows real state or says plainly that there is none yet.
- **Copy never scolds.** Say what to do now, never what was missed.

## On-device risks

| Risk | What to check on a device |
|---|---|
| `SCHEDULE_EXACT_ALARM` denied by default on API 34+ | Grant Alarms & reminders; the next reminder lands within a minute. Without it the app must fall back to inexact delivery and say so once in Settings |
| OEM battery manager kills background receivers | Reboot, let a reminder come due, confirm it still fires and the schedule re-arms |
| Notifications paused or Do Not Disturb on | The system suppresses delivery; Today shows the reason rather than claiming a failure |

## Commands

```bash
./gradlew :apps:respire:assembleDebug
```
