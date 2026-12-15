---
title: "Respire — health habits app"
status: in-progress
summary: "Android app for desk-bound maintenance habits — hydration, 20-20-20 eye breaks, breathing, desk-body resets and a wind-down. Shell, theme and local storage; the screens are placeholders."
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

- **Shell**: `RespireActivity` (edge-to-edge, splash), `RespireApplication` with an empty Koin graph,
  type-safe routes in `Route` (Today, History, Settings), and a three-segment `RespireTabBar`.
- **Navigation**: Navigation 3 — `rememberNavBackStack` plus `NavDisplay`, with `Route` keys
  implementing `NavKey`. Respire and Wallmatic are on it; the rest of the repo is still on
  Navigation Compose 2 and the coding-conventions rule still says so.
- **Theme**: the palette (`ground`, `surface`, `ink`, `inkMuted`, `rule`, `breath`, `breathSoft`), the
  type scale (display, timer, title, body, bodyStrong, label, micro) and the spacing and radius
  tokens from the UI doc. Soft shapes: cards 20, inner 12, buttons 16, pills by `PillShape`.
- **Design board**: `apps/respire/respire.fig` — Foundations (cover, colour, typography,
  shape/spacing/layout, app icon), 14 component masters, and 9 screens: Today light and dark, eye
  break, breathing, desk routine, wind-down, pause sheet, history, settings.
- **Screens**: Today, History and Settings are honest placeholders — each says plainly that nothing
  has been recorded yet. No fake data, no sample day.
- **Storage**: `RespireDatabase` (Room v1, schema exported to `apps/respire/schemas/`) holding
  `water_log` and `practice_log`; `WaterRepository` and `PracticeRepository` over their DAOs;
  `RespirePrefsRepository` over one serialized `RespireSettings` in a Preferences DataStore.
- **Icon**: the ring from the design's 512 master as an adaptive foreground on a `breathSoft` ground,
  with matching splash colours in both themes.

## Not built yet

Reminder scheduling and the notification / exact-alarm permissions, hydration logging, the 20-20-20
session, breathing sessions and the technique library, desk routines, the wind-down flow, history,
settings.

## Structure

```
com.axondragonscale.respire/
├── RespireActivity.kt        # Edge-to-edge entry point
├── RespireApplication.kt     # Koin startup
├── di/RespireModule.kt       # The app's single Koin module
├── database/                 # RespireDatabase, entities, DAOs
├── model/                    # Practice kinds and outcomes, Schedule, RespireSettings
├── repository/               # WaterRepository, PracticeRepository, RespirePrefsRepository
└── ui/
    ├── RespireApp.kt         # Scaffold + NavDisplay + tab bar
    ├── Route.kt              # @Serializable NavKey destinations
    ├── component/            # RespireTabBar
    ├── today/                # Placeholder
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
