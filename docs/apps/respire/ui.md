---
title: "Respire UI — system and screens"
status: in-progress
summary: "Respire's visual contract at a high level: the quiet-room idea, tokens, the small component kit, and what each screen holds."
read_when: "Deciding how a Respire surface looks or reads before building it."
---

> Context: [Main](../../context.md) > [Respire](./spec.md) > UI

# Respire UI

Behaviour is in [the spec](./spec.md). This doc is the visual contract at a high level — the
system every surface shares, then what each screen holds. Exact sizes, spacing and copy land with
the build; this is the direction, not the pixel list.

Design source: [`apps/respire/respire.fig`](../../../apps/respire/respire.fig) — three pages,
Foundations (cover, colour, typography, shape/spacing/layout, app icon), Components (14 masters)
and Screens (9: Today light and dark, eye break, breathing, desk routine, wind-down, pause sheet,
history, settings). When the design and the app disagree, the `.fig` is fixed first, then this doc,
then the code.

## The idea

A quiet room with a clock in it. The app should feel like rest, not a dashboard being checked.

- **Most of the screen is empty.** One practice at a time gets attention; the rest waits in a list.
- **One accent colour, and it means "breath is moving".** The guide, the water fill, the active
  state. Everything else is ink on a tinted ground.
- **Soft shapes.** Rounded cards and a circular guide — the opposite of a clinical, hard-edged
  tracker. Nothing here should look like a medical device.
- **The screen is not the point.** Sessions are designed to survive being looked away from: the
  guide, haptics and copy carry the meaning without demanding a stare.
- **No red for failure.** A missed reminder is grey, never an alarm colour. The only red in the app
  is an actual error to fix (permission, storage).

## Theme

Light and dark, following the system. Two palettes, one accent, seven tokens.

| Role | Light | Dark |
|---|---|---|
| Ground | `#F4F6F2` mist | `#0F1514` deep slate |
| Surface (cards, sheets) | `#FFFFFF` | `#182120` |
| Ink | `#1B2422` | `#E4EDE9` |
| InkMuted | `#616F6C` | `#8FA39D` |
| Rule | `#E1E7E4` | `#243130` |
| Accent — Breath | `#2A7362` | `#5FBFA4` |
| BreathSoft (guide ground, tints) | `#DCEDE7` | `#123027` |

- **Breath** is used only for the breathing guide, the hydration fill, the active mode and the
  primary action. Never as decoration, never for a headline.
- One accent, no secondary colours. Done, skipped and missed are ink at three strengths, not three
  hues.
- Numerals are tabular everywhere a number changes on screen (the 20-second count, remaining time).

## Typography

A single sans family — Roboto, the face the app ships — with weight and size doing the work. No
serif; the calm comes from space, not from a bookish face.

| Style | Use |
|---|---|
| Display — large, light | The one hero number or name on a screen: today's water total, the practice name during a session |
| Title — medium weight | Section heads, practice names, sheet titles |
| Body | Instructions and reminder copy |
| Label — small caps | Eyebrows, button labels, day headings |
| Timer — large, light, tabular | The 20-second eye-break countdown and the session's remaining time |

- The breathing guide carries the rhythm; the phase name sits under it and a timer is not the
  primary element of a session.
- Text never goes below the system's small-body size, and caps are short.

## Layout

- Phone-first, one column, generous outer margin. Portrait is the tuned case; larger screens centre
  the same column with more air, not a second column.
- Three destinations on the top-level nav: **Today**, **History**, **Settings**.
- Sessions are full-screen and outside the nav: breathing, desk routine, eye-break countdown,
  wind-down. Back leaves one; nothing else is reachable while it runs.
- Sheets for choices and sub-pages (technique picker, pause-all, schedule). Cards for practice
  summaries on Today.
- Status and navigation bars are transparent; icons follow the theme.

## Components

The kit is deliberately small. A component exists because two screens share it.

| Component | What it is |
|---|---|
| `PracticeCard` | The unit of Today: practice name, one line of state, a progress mark, and the primary action |
| `PaceBar` | Thin fill showing today against goal or against what is due — hydration, breaks, resets. The same mark on `PracticeCard` and History |
| `QuickAdd` | A row of rounded amount buttons for water, plus a custom entry |
| `ModePill` | The header's mode and next-reminder line — the app is never silent about what it is doing |
| `BreathGuide` | One circle that grows and shrinks with the phase; the only continuous motion in the app |
| `SessionFrame` | The full-screen session surface: practice name, phase label, remaining time, guide, stop |
| `RoutineStep` | A desk routine step — instruction, step dots, next; the same tick that paces breathing |
| `WindDownFlow` | A sequence card with its steps and where you are in them |
| `HistoryDay` | One day: how much and how many, one row per practice, blank when nothing was recorded |
| `SettingsRow`, `Switch`, `SegmentedChoice` | The standard settings vocabulary |
| `Sheet` | Rounded top corners, one title, one job |
| `EmptyState` | One line and one action. No illustration |

## Screens

### Today

- Header: the app name, `ModePill` (current mode, next reminder), and a one-tap **Pause all**.
- Hydration card first, named like every other practice card: today's total against goal, the
  `PaceBar`, and the quick-add row.
- Then the prompted and guided practices: eye breaks, desk body, breathing, wind-down — each a
  `PracticeCard` with its own status for the day.
- A paused state or a missing permission appears as one banner above the cards, never buried in
  Settings.
- Everything you would actually do in a day is on this one screen; nothing requires a second tap
  just to see where you stand.

### Sessions — breathing, eye break, desk routine

All three — and Wind-down — share one `SessionFrame` skeleton, and nothing moves between them:

1. **Top-left block**: the session's name in Label caps at the top (20 · 20 · 20, BREATHING,
   DESK BODY, 21:30), the **title** (34 Light) directly under it, then one supporting line
   (15 / 22, muted) — the breathing pattern, the eye instruction, the routine's instruction.
   There is **no close control**: the bottom action row is the only way out, so nothing at the top
   competes with the title.
2. **One 280 circle** (`BreathGuide` ground) at the same position in all three, holding the Breath
   core: 200 when the breath is in, 120 when out, 128 as the still mark for the other two.
3. **State, then countdown**, centred: the state in 20 Medium (`Inhale` / `Look away` / `Step 2 of 3`),
   the countdown below it in the Timer style (`0:47`, `0:12`, `0:15`). Every timed session counts
   the same way, in the same place, in the same type.
4. **One bottom action row** at 851: a single quiet 380-wide button when the only action is to stop or
   finish (`Done`, `End session`); a quiet Back + a primary Next when there is a forward step to take.

Where each differs, it differs in the slot, never the frame:

- **Breathing**: caps name `BREATHING`, title is the technique (`4-7-8`), support is the pattern,
  state is the phase, the note under the countdown is `2 min · 6 cycles`.
- **Eye break**: caps name `20 · 20 · 20`, state is `Look away`, the note is "Tap anywhere to finish
  early. It still counts."
- **Desk routine**: state is `Step 2 of 3`, and the note slot holds the step dots instead of a line.
- All three can run with the screen off where the spec says so; haptics are the pacing.

### Wind-down

- `WindDownFlow` in the same session frame — the same top-left block (caps `21:30`, title
  `Wind-down`) and bottom action row as the timed sessions — with a steps card in place of the
  circle: steps in order, each tickable or skippable, ending on a single done state.
- The dim-lights step is a line of instruction and a tick — never a fake check the app can't make.

### History

- A list of days, newest first, each a `HistoryDay` with the same marks as Today.
- Blank days are blank. No streak, no score, no colour for a bad day.
- A day opens to what was recorded and can be corrected there.

### Settings

- Schedule (work, evening, quiet hours, wind-down time), then per-practice settings, then
  reminders (including the plain-language state of notifications and exact alarms, with a link to
  the system screen when it is off), then Data, then About.
- The permission and delivery state is shown as words, not a toggle that silently does nothing.

### The notification

- This is where most of the app is actually used, so it is a designed surface, not an afterthought.
- One line that says what to do, then the actions: Done, Snooze, Skip (water: quick amounts).
- The same copy as the in-app card. Never a count of missed reminders.

## Copy

- Say what to do now, never what you failed to do. "Look at something 20 feet away for 20 seconds",
  not "You missed your eye break."
- Short, plain, no exclamation marks, no "just", no "don't forget".
- The app never claims a medical benefit. Hints describe the technique ("about 5.5 breaths a minute"),
  not a diagnosis or a promise.
- A reminder names the practice; a session names the phase.
- Where the app can't know something — whether you dimmed the lights, whether you actually stood
  up — the copy says so rather than pretending.

## Motion and haptics

- The breathing guide is the only continuous animation: slow, eased, and matched to the phase
  timing. With reduced motion on it steps at phase boundaries rather than animating.
- One haptic at each phase change; the same tick paces desk routines.
- Screen transitions are quiet — no bounce, no springs, no celebratory effects.
- No confetti, no streak animation, no reward loop.

## Accessibility

- Phase and state are conveyed by label and haptics, never by colour or motion alone.
- A session is fully usable with the screen off or without looking.
- Text scales with the system size; the phase label and timer never clip.
- Every action that exists in the app also exists in the notification with a screen reader.
- Contrast meets AA for body copy in both palettes.

## Cross-cutting states

| State | How it reads |
|---|---|
| Quiet hours | Today says so plainly; pending practices are greyed and tick off the next morning |
| Paused | One banner naming when it ends, and the way to resume |
| Notifications off | A banner on Today with a link to the system notification screen |
| Exact alarms not granted | Stated once in Settings in plain words; the app keeps working, inexactly |
| Do Not Disturb on | Shown as the reason reminders are silent — the app's own state is not blamed |
| Permission just granted | The banner disappears on return; there is no "you're all set" celebration |
| Nothing recorded yet | Empty states say what will appear here and offer the one action to start |
