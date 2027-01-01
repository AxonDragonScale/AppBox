---
title: "Respire — feature and behaviour spec"
status: in-progress
summary: "Behavioural spec for Respire: recurring maintenance habits — hydration, eye breaks, breathing, body resets, wind-down — prompted and lightly logged, never scored, with Now, History, Settings, a weekly timetable editor and local backup export/import."
read_when: "Deciding what Respire does, when it prompts, or what it deliberately refuses to do."
---

> Context: [Main](../../context.md) > Respire

# Respire — Feature & Behaviour Spec

Behaviour only. No modules, libraries or architecture — those land in `context.md` once code exists.

## Premise

- A health app that measures nothing. No vitals, no steps, no heart rate, no sleep score, no
  wearable, no medical claims.
- It is about the small physical things a desk-bound person skips: drinking water, resting the eyes,
  breathing deliberately, unclenching the body, winding down.
- Each one is a **practice**: a prompt, a duration, and at most one tap to record. The app's job is
  timing and tone, not analytics.
- Phone-first, local only. No account, no sync, no server, no telemetry.

### Principles

1. **A nudge is an offer, not a debt.** Nothing in the app accumulates guilt — no streak to break,
   no red missed-day, no "you're behind".
2. **One rung at a time.** An ignored reminder is not repeated louder or more often; it is simply
   recorded as missed and the next one arrives on schedule.
3. **Never lie about state.** Now shows the real phase, the real next reminder, and the real reason
   a reminder cannot fire (notifications off, exact alarms not granted, Do Not Disturb, paused).
4. **The best practice runs with the phone down.** Sessions are paced by haptics and a guide you can
   look away from; the app never asks you to keep watching it.
5. **Nothing leaves the device.** No network permission is needed for anything in v1, including
   backup export and import, which use Android's system file pickers only.

Not in v1 (deliberate, not forgotten):

- Blink-rate or eye tracking through the camera.
- Posture, standing or movement detection through device sensors.
- Air quality, ventilation or CO2 nudges — no feedback loop, so it would be filler.
- Wearables, Health Connect, vitals, sleep staging, anything clinical.
- Accounts, cloud sync, sharing, leaderboards.

## The practice model

Every practice is one of three kinds, and the kind decides what gets logged:

| Kind | Practices | Recorded |
|---|---|---|
| **Measured** | Hydration | an amount, in millilitres |
| **Prompted** | 20-20-20 eye breaks, Body reset | done / skipped / missed |
| **Guided** | Breathing, Wind-down | a session with its real duration |

A reminder's life is the same for all of them:

```mermaid
stateDiagram-v2
  [*] --> Scheduled
  Scheduled --> Due: trigger time reached
  Due --> Reminded: notification posted
  Reminded --> Done: Done action
  Reminded --> Snoozed: Snooze action
  Reminded --> Skipped: Skip action
  Reminded --> Missed: slot ends unanswered
  Snoozed --> Due: snooze expires
  Due --> Dropped: phase changed or day rolled over
  Done --> [*]
  Skipped --> [*]
  Missed --> [*]
  Dropped --> [*]
```

- At most **one reminder is live at a time**. A second practice that comes due while one is
  unanswered waits for its next slot — reminders never stack into a burst.
- A missed reminder is never replayed. Reopening the app after a dead battery shows the history, not
  a backlog of notifications.
- **Snooze** is one fixed duration per practice (eye breaks 5 min, hydration 15 min, Body reset
  10 min, breathing 10 min, wind-down 10 min). Snoozing is unlimited; the third consecutive snooze
  of the same reminder records it as missed and moves on.
- **Skip** is a first-class answer, not a failure: it records the reminder as skipped and the
  schedule continues.
- Hydration swaps the notification's Done for its quick-add amounts (250 ml and 500 ml) plus
  Snooze and Skip, because logging a glass is the answer; every other practice carries Done,
  Snooze and Skip.

## Phases: Day, Evening and Night

Everything the app does is gated by which phase the clock is in.

| Phase | Default window | Fires |
|---|---|---|
| **Day** | Mon–Fri 09:00–18:00 | Interval practices — 20-20-20 eye breaks and Body reset — plus hydration pacing |
| **Evening** | Every day 18:00–22:00 | Hydration pacing, the wind-down sequence, breathing if chosen |
| **Night** | Every day 22:00–08:00 | Nothing, at all |

Each weekday carries its own **day hours** (a start and an end) and a **Reminders** switch.
Reminders on makes it a Day day; off makes it a rest day. The defaults are day hours 09:00–22:00
every day, with Reminders on Mon–Fri and off Sat–Sun (shown as `Rest` in the week list) — the week
the table above shows. The schedule is derived for each weekday from its own pair of times and
Reminders flag:

- **The 18:00 seam is fixed.** Onboarding never asks for it. On a day with Reminders on, **Day**
  runs from the day's start to 18:00 when 18:00 falls inside the day, or to the day's end when the
  day ends earlier; a day starting exactly at 18:00 has no Day window; a day starting after 18:00
  runs Day to its end unless the day lasts until the next 18:00, where Day ends at that seam.
  **Evening** runs on every day, including rest days: from 18:00 to the day's end when 18:00 falls
  inside the day, all of a day that starts at exactly 18:00, and from the next 18:00 to the end when
  a later-starting day lasts past it. A day that ends before 18:00 has no Evening window. On a rest
  day Day is simply empty.
- **Wind-down** runs at the **Wind-down time**, default 21:30, set in the Wind-down widget's
  settings sheet on Now. It applies every day, including rest days, at that clock time on days
  whose day hours include it. A day whose hours do not include the time — it ends at or before it,
  or starts after it — keeps the 30-minute-before-end wind-down instead (an end of 01:00 gives
  00:30), so wind-down is never pushed into Night. A full 24-hour day includes every clock time.
- **Night hours** for the night after a day run from that day's end (on the next calendar day if
  the day wraps past midnight) until one hour before the next day's start. There are no Night
  hours that night when the interval has no positive length, including after a full 24-hour day.
- A **rest day** has no Day window, so eye breaks and Body reset do not run; hydration pacing,
  Evening, wind-down and Night still follow that day's own times.
- Every day's start, end and Reminders switch are editable later in Settings → Schedule; a window
  may be empty, and **Night always wins** when it overlaps Day or Evening. The Wind-down time and
  its breathing technique are edited in the Wind-down widget's settings sheet on Now.
- A phase change drops pending reminders from the phase just left; nothing carries over.
- **Pause all reminders** is always one tap away on Now via the Pause header action: `1 hour`,
  `Tonight` (until morning 08:00), or `Until I resume`. The pause sheet presents the three choices
  as a radio list — 52px-minimum rows with a 22px ring and 10px dot, hairline dividers, a filled
  Breath dot and SemiBold label on the selected row, and quiet DM Mono end-time meta (`until
  16:00`, `until 08:00`; `Until I resume` has no meta) — with no stacked pills and no support
  paragraph above the list. The primary button names the choice (`Pause until 16:00`, `Pause for
  tonight`, `Pause until I resume`); a quiet Cancel closes without changing anything. A pause is
  always visible — the header action
  reads `Resume` (tapping it resumes immediately), the banner and sill name when the pause ends or
  that it lasts until resumed, and only the widgets whose next cue changes swap that cue for a
  short paused line (`3 of 6 · paused`, `Paused · Wrists and forearms`, `21:30 · paused` while
  Hydration and Breathing keep their normal lines); every manual action still works at full
  contrast.
- Now always shows the current phase and the next reminder, so the app is never silently doing
  nothing. In Night the sill swaps the day glyph for a moon and reads `Night · until 08:00` with a
  calm note (`Every practice still works by hand.`); cards stay at full contrast with state lines
  and do not fade.
- Reminders respect system Do Not Disturb and are never exempted from it.

## Hydration

- The daily goal is the one number in the app: default 2,000 ml, editable 1,000–5,000 ml, in 50 ml
  steps, from the Hydration widget's settings sheet on Now.
- The goal is paced across the day's active window rather than delivered as an end-of-day reminder:
  the app knows how much remains and how much of the window is left, and prompts when you are behind
  pace. On pace means silence.
- Prompts stop once the goal is met, and resume at the start of the next day.
- Logging, from the notification or Now:
  - Quick-add amounts, default 250 / 500 / 750 ml, editable from 50 to 2,000 ml each in 50 ml
    steps in the Hydration settings sheet, plus a custom amount from 50 to 2,000 ml entered in
    the shared water amount sheet opened by `Custom` on the shelf (title `Log amount`, default
    sample 300 ml, 50 ml steps, amount centred between − and + steppers, no range/step note or
    subtitle); the notification quick-adds log 250 / 500 ml and offer Snooze and Skip.
  - Logging shows a quiet `Water logged` snackbar with `Undo`; there is no modal or celebration.
  - Tapping the glass or total opens the day's water log sheet, titled `Water log`, with a quiet
    support line (`1.4 L of 2.0 L · four logs.` in the sample) and no note line above Done: each
    logged glass is one shared `WaterLogRow` — time then amount in DM Mono (`09:20` data 13,
    `500 ml` Title/mono 20/26 Medium) — with `Edit` (reopens the shared amount sheet in `Edit log`
    mode, primary `Save change`, no subtitle) and quiet `Delete` (shows a `… log deleted` snackbar
    with Undo), each a 48×48 target with an 8px gap; deleting every entry shows one plain
    `No water logged yet.` line with no explanation and no zero. History day detail uses the same
    `WaterLogRow` in the same order and type.
- Going over the goal shows the excess plainly (`300 ml over` at 2.3 L of 2.0 L). There is no
  warning and no cap.
- The day boundary is local midnight. Anything logged before midnight belongs to that day, including
  a late-night glass — history is a record, not a target to protect.
- Changing the goal or a quick-add amount applies from today forward. Past days keep what they
  recorded; the next tap on the shelf uses the new quick-add amount.
- A day with no logs shows nothing rather than zeroes.

## 20-20-20 eye breaks

- While Day is active, one reminder every 20 minutes (editable 15–40 in 5-minute steps from the Eye
  breaks widget's settings sheet on Now):
  - Main line: "Look at something 20 feet away for 20 seconds." It is always shown.
  - A second line, on by default and switchable off in the Eye breaks settings sheet: "Then sit
    back to arm's length from the screen." The sheet shows a live reminder preview that carries
    both lines when on and the first line alone when off, and the notification and session mirror
    that choice.
- The 20 seconds is a real countdown, not a suggestion: tapping Done on the notification opens the
  countdown (a 336px window panel with horizon, far point and twenty beads retiring one per
  second); a tap anywhere ends it early and still records the break as done, because the point is
  the break.
- Schedule is anchored to the clock, not to when you answered: reminders land on the same 20-minute
  marks all day, so a slow answer never stretches the rhythm.
- Answered, snoozed, skipped or missed per the standard lifecycle. Skipping a break is never
  commented on.
- Hydration and eye breaks share the pacing window but never collide: hydration yields to the eye
  break for its slot.
- The practice display name is `Eye breaks` everywhere — Now band, settings sheet, session title,
  History, notification preview and copy.

## Breathing

### Techniques

Each technique is timing, and nothing more: phases in seconds, in order.

| Technique | Pattern | Intended for |
|---|---|---|
| **Box** | inhale 4 · hold 4 · exhale 4 · hold 4 | a steady reset between tasks |
| **4-7-8** | inhale 4 · hold 7 · exhale 8 | wind-down |
| **Coherent** | inhale 5.5 · exhale 5.5 | stress, at about 5.5 breaths a minute |
| **Extended exhale** | inhale 4 · exhale 8 | a short reset when no time for more |
| **Physiological sigh** | inhale 2 · inhale 2 · exhale 6, one round | fastest acute reset |
| **Custom** | up to four phases, each 1–20 s | anything else |

- The intended-effect column is a one-line "Intended for …" hint shown under the selected
  technique's pattern when picking (default and scheduled technique pickers, Wind-down sheet, and
  the Custom editor). The app makes no medical claim and never prescribes a technique for a
  condition.
- A session runs for a chosen duration — 1, 2, 3 or 5 minutes, default 2 minutes — and shows the
  technique's name, the current phase and the time remaining. The phase word carries its own
  phase length (`Inhale · 4 s`, `Hold · 7 s`, `Exhale · 8 s`) while the big DM Mono timer is the
  session remaining, labelled by the folio `1:41 left · cycle 2 of 6`; cycle counts are computed,
  never typed.
- **Pacing**: a haptic tick at each phase change, on by default. An optional soft tone is off by
  default. Both continue with the screen off (`Paced by haptics. Screen off is fine.`).
- The visual guide grows and shrinks with the phase; with reduced motion on, it steps at each phase
  boundary instead of animating continuously.
- Starting a session takes one tap from Now or from a reminder. Sessions can also be scheduled at a
  fixed time — default off, one optional slot with its own time and technique.
- The practice and Now band are named `Breathing` (Begin is its action); the title stays
  `Breathing` everywhere — Now, settings sheet, History and copy.
- After a session is recorded today, the Now band's state line reads `Done today · 2 min` while
  Begin remains available for another session; the complete-day and over-goal Now states include
  that line so `Evening · done for today` stays factual.
- The defaults and the optional scheduled slot live in the Breathing widget's settings sheet on
  Now: default technique (default 4-7-8) as a six-chip grid (Box, 4-7-8, Coherent, Extended
  exhale, Physiological sigh, Custom), default duration (1 / 2 / 3 / 5 min, default 2 min),
  haptic pacing (on), soft tone (off), scheduled session (off) — labels only, no switch hints —
  and when the slot is on a compact `TIME` field (default 15:00, opening the shared
  time picker) and `TECHNIQUE` field (default Box, opening the scheduled technique picker). The
  sheet has no support line and stays under its 686px cap with
  Done pinned. Choosing Custom selects the Custom chip and opens the shared Custom technique
  editor (up to four phases, each 1–20 s, Add phase / Remove phase 4, pattern restated live, no
  support line); changes apply on tap and persist at once. Changing a default applies to the next session; a
  session already running keeps the technique and duration it started with.
- Session states: `Inhale`, `Hold` and `Exhale` follow the lantern; `Paused` rests the lantern at
  hold, dims the remaining clock, reads `Held for 5 minutes.` and offers primary `Resume` over
  `End session`; Resume returns to the Hold phase at the same remaining time (the sample resumes
  at Hold · 7 s, 1:30 left); `Complete` reads `2 min · 6 cycles recorded` with one quiet `Done`;
  `Ended` (ended early) keeps the elapsed time (`1:12 recorded`) with one quiet `Done`.
- A paused session is held for five minutes, then dropped. An interruption (a call, leaving the
  app, the screen locking while not haptic-paced) pauses the session and offers resume or stop.

## Body reset

- One reset per hour while Day is active (editable 30–120 minutes in 15-minute steps from the Body
  reset widget's settings sheet on Now), rotating through the routines so the same one does not
  land twice in a row.
- Each routine is 20–60 seconds of two or three steps, auto-advancing with the same haptic tick as
  breathing. The routine title names the full routine; the support line is only the current
  step's instruction; beads and `Step 2 of 3` show position. Back is faded and inert on the first
  step, Back repeats the previous move by hand, Next step advances by hand, and the last step's
  primary reads `Done` and records the routine into a shared Complete state (`Recorded for
  today.`). The Complete state's bead rail matches the routine — two beads for Wrists and forearms /
  Neck and shoulders, three for Jaw release / Stand and move, with no trailing hairline after the
  last bead — and the confirmation line appears once in the header support (`Recorded for
  today.`).

| Routine | Default length | Steps, in order |
|---|---|---|
| **Stand and move** | 60 s | Stand up. → Walk a few steps. → Roll your shoulders. |
| **Neck and shoulders** | 30 s | Slow side tilt to one side. → Drop your shoulders. |
| **Wrists and forearms** | 30 s | Roll both wrists slowly. → Stretch each finger back for four seconds. |
| **Jaw release** | 20 s | Unclench your jaw. → Drop your jaw slightly. → Hold, then let go. |

- Manual only: prompted, then a tap. Nothing in the app claims to detect whether you actually stood
  up.
- A routine can be done without the reminder — Now's 2×2 tiles (`Neck and shoulders`, `Wrists`,
  `Jaw`, `Stand and move`) start all four; the next routine in rotation carries a small Breath dot.
- Any routine can be switched off in the Body reset settings sheet; the rotation then uses the
  rest. At least one routine always stays on, so the last remaining switch cannot be turned off —
  it is locked and faded at 38% with the reason in words as its inline row hint (`20 s · last
  routine on`). The sheet support stays `While Day is on.`; the interval stepper carries no range
  hint.
- Snooze is 10 minutes, and the hourly anchor resets to the slot, not to the answer.

## Wind-down

- One sequence, once a day, during Evening, at the **Wind-down time** (default 21:30) and with the
  **breathing technique** for its first step (default 4-7-8), both set in the Wind-down widget's
  settings sheet on Now. The time applies on every day whose day hours include it; a day whose
  hours do not include it keeps wind-down 30 minutes before its own end, so it stays out of Night.
  The sheet's time field opens the shared 24-hour time picker in apply-on-tap mode (`Wind-down
  time`, 21:30, quiet Done); its technique grid has the same six chips and custom editor as
  Breathing. The sheet has no support line and no technique footnote; its short day-end note reads
  "On shorter days, 30 min before day end."
- Steps, in a fixed order, each skippable, shown as one full-screen runner with a steps card
  (`Done` / `Now` / `Later` while running; `Done` / `Skipped` on the closing states) and a quiet
  `Not tonight` exit top-right. The Dim the lights row carries a 48px tick box with no extra
  "Tick when done" note; it is hidden until Dim the lights is the current step, checked in
  Complete, and left empty in Partial:
  1. **Breathe** — the technique chosen for wind-down, default 4-7-8, 2 minutes; lantern stage
     with phase word/phase length, session clock and folio; primary `Start Neck and shoulders`.
  2. **Neck and shoulders** — the body reset instruction `Slow side tilt, shoulders drop.`,
     30 seconds (`Step 1 of 2 · 30 s`); primary `Continue to Dim the lights`.
  3. **Dim the lights** — a single line of instruction and a tap to tick on the row's tick box
     (no "Tick when done" note): turn on the phone's warm light or bedtime mode and lower the room
     lights ("Then tick Dim the lights above."). The app cannot check this and does not pretend to.
     Primary `Done`.
  Running steps offer quiet `Skip this step` over the destination-labeled primary (except the
  lights step's skip leads to a partial record). `Not tonight` leaves to Now without recording.
- The sequence runs as one flow with a next step between them, so it is one interruption instead of
  three.
- It is recorded as done when every step is done (complete state: header support `That's all for
  tonight.`, all rows `Done`, tick box checked, dim lamp, `Recorded for tonight.`, one quiet
  `Done`); a partly finished wind-down is recorded with the steps that were completed (partial
  state: undone/skipped step reads `Skipped` with its box left empty, header support
  `Recorded for tonight.` once with no second closing line, dim lamp, one quiet `Done`). The tick
  box stays hidden until Dim the lights is the current step.
- A missed wind-down is not offered again that night, but the sequence stays manually available from
  Now until Night ends.
- While a wind-down is pending or running, interval reminders are suppressed — the whole point is
  fewer interruptions, not a different set of them.
- Crucially: the wind-down is **not** a curfew. It may state the evening's intended light and screen
  behaviour, but the app never locks the phone, blocks an app, or complains when you ignore it.

## Onboarding and permissions

- First run is still three full-screen steps — the offer, **Hours** and **Permissions** — with the
  permission result states on the same third step, and none of them is required to use the app.
  Each step asks one thing and has a quiet way out in the top-right corner — `Skip` on the first
  two, `Not now` on the permissions states; either one ends onboarding at once, leaving anything
  unanswered at its default. Onboarding is never shown again. Exits: `Skip` on Welcome/Hours and
  `Not now` on the Permissions states land on Now with the notifications-off banner; only Ready's
  `Start` lands on clean Now. Headings are one word (`Hours`, `Permissions`, `Ready`); the welcome
  screen opens with the wordmark instead. The content columns on Hours and Permissions scroll
  between pinned heading/exit and pinned dots/action; nothing clips at larger type.
- **The offer** — `Respire` wordmark, `Skip`, the Fraunces title "Small things, remembered.", the
  promise "Nothing is scored. Nothing leaves the phone.", the paper lantern on a Wash sill, three
  dots and **Continue**.
- **Hours** — the one thing the app cannot guess: when the week runs. The step is always one calm
  seven-day week list inside the shared weekly rhythm card; there is no same/different mode toggle
  and no day-chip strip. The heading is `Hours` with no supporting subtitle, and the card carries
  no `Tap a day to edit` cue. The whole step writes only the weekly timetable; wind-down time and
  its breathing technique start at their defaults (21:30, 4-7-8) and are introduced by a quiet
  pointer ("Wind-down 21:30 · change on Now.") — they are not part of onboarding.
  - *Overview (default)*: the card header reads `Week`. Seven day rows run Mon–Sun, each with the
    short day name, its start–end times in DM Mono (`09:00–22:00` in the default week), a chevron,
    the explicit word `Rest` on Sat–Sun, and a 24-hour phase ribbon underneath (midnight at the
    left edge, next midnight at the right; the day window in Ink, its Evening stretch in
    RuleStrong, Night on the Rule track). Tapping a day expands that same Wash tile in place —
    one seamless accordion with a Breath border, no separate inner card and no repeated day
    title; tapping the open row again collapses it back to the overview.
  - *Inline day editor* (`weekDayEditor`): a quiet **Copy to other days** action aligned right
    (no repeated day name); stacked full-width **Day starts** and **Day ends** fields
    (56px-minimum RuleStrong-outlined Surface fields with label left and DM Mono 32 Light time +
    chevron right; each opens the shared 24-hour picker in draft mode with Cancel / Set); a
    **Reminders** row with label and switch only — state by thumb position/track, no `On` / `Off`
    words and no reminder hint line (on Mon–Fri, off Sat–Sun, where the row shows `Rest`); and the
    day's note — default "Night 22:00–08:00" plus "Wind-down 21:30 · change on Now.", split week
    "Night 23:00–09:00" on Saturday, past midnight "Runs past midnight · Night 01:00–08:00", full
    day "Full 24-hour day · no night hours". The overview's early-end note (09:00–21:00) reads
    "Night 21:00–08:00 · wind-down moves to 20:30". The editor edits only that day; Rest days show
    the switch off. The default week has 09:00–22:00 every day with Reminders on Mon–Fri and off
    Sat–Sun; the worked-week example has Mon–Fri 09:00–22:00 and Sat–Sun 10:00–23:00 with their
    own phase ribbons and Rest tags.
  - *Copy to other days*: opens a self-contained tray in the same expanded tile (fields, header
    and note give way to it), titled `Copy Monday's times to Sunday` (the open day is the origin
    and the selected target day is named), with a quiet **All days** action, one 48×48 `DayToggle`
    for each other day (selected ones filled with Breath plus a Ground dot), **Cancel** and a
    filled **Copy** inside the card, and the note "Times only · reminders aren't copied". Over the
    worked week Monday 09:00–22:00 copies to a visibly different Sunday 10:00–23:00; the weekend
    tray copies Saturday 10:00–23:00 to a differing Friday 09:00–22:00 (`Copy Saturday's times to
    Friday`, Friday selected). The week rows and summary stay visible; the global Continue action
    is hidden while the tray is open. Copy copies start and end only, never the Reminders switches,
    and returns to that day's editor; Cancel returns without changing anything. Copy trays also
    exist over the default week (matching 09:00–22:00 rows and Rest tags), the past-midnight edge
    and the full-day edge, and every editor's Copy action opens the tray for its own draft rather
    than a dead end.
  - *Summary (`What this sets`)*: the flat summary card starts with one 24-hour phase bar per
    matching day group (`Every day`, or `Mon–Fri` and `Sat–Sun`), then the honest derived lines in
    phase order — **Day**, **Evening**, **Night**, **Wind-down**:
    - default week: Day `Mon–Fri 09:00–18:00` / `Sat–Sun no reminders`, Evening `Every day
      18:00–22:00`, Night `Every day 22:00–08:00`, Wind-down `Every day 21:30`;
    - worked week: Day `Mon–Fri 09:00–18:00` / `Sat–Sun no reminders`, Evening `Mon–Fri
      18:00–22:00` / `Sat–Sun 18:00–23:00`, Night `Mon–Fri 22:00–08:00` / `Sat–Sun 23:00–09:00`,
      Wind-down `Every day 21:30`;
    - early end (09:00–21:00): Evening `Every day 18:00–21:00`, Night `Every day 21:00–08:00`,
      Wind-down `Every day 20:30` with "Moves to 20:30 on days that end before 21:30";
    - past midnight (end 01:00 next day): Evening `Every day 18:00–01:00 next day`, Night
      `Every day 01:00–08:00`, Wind-down `Every day 21:30`;
    - full day (09:00–09:00 next day): Evening `Every day 18:00–09:00 next day`, Night `None ·
      24-hour day`, Wind-down `Every day 21:30`.
  - *Edge times are stated, not scolded*: a Day ends at or before Day starts runs past midnight;
    the end field carries the qualifier `next day` under its label, every row states `next day`
    and wraps its phase band honestly, the note says it runs past midnight, and the summary says
    `next day`. Equal start and end times are a full 24-hour day with the note "Full 24-hour day ·
    no night hours" and no Night hours that night. There is no red, no error icon and no blocking
    dialog for any of them. Edge edit states show the open day's field with the `next day`
    qualifier, open their own matching copy trays, and tapping the open row collapses back to the
    matching edge overview.
  - *Time picker*: the shared 24-hour picker opens over the originating day editor — default-week
    Monday (09:00 / 22:00), split-week Monday (09:00 / 22:00), Saturday's rest-day editor (10:00 /
    23:00), past-midnight Monday (start 09:00, end 01:00 next day) or full-day Monday (start 09:00,
    end 09:00 next day). Draft pickers keep one context title per picker and no support line and
    no 24-hour note: `Monday · starts` / `Monday · ends`, `Saturday · starts` / `Saturday · ends`,
    and `Monday · ends next day` on wrapped ends. It shows a centred DM Mono 32 Light readout, Hour
    (0–23) and Minute (00–55 by 5) stepper rows with the value centred in a fixed 72px box between
    − and + targets, quiet Cancel and primary Set. Both Cancel and Set return to the originating
    editor with its open day and context intact; the picker covers the dots and Continue while
    open.
  - **Continue** writes the seven-day timetable (each day's start, end and Reminders switch) to
    settings; **Skip** leaves the default week (09:00–22:00 every day, Reminders Mon–Fri). The
    schedule is derived per weekday exactly as described in Phases: Day, Evening and Night.
- **Permissions** — both permissions are asked for **up front** and both are optional. The step
  opens with "Each is optional. Together they decide whether reminders appear and arrive on
  time." A static sample reminder under the caption "A reminder looks like this." pictures the whole
  system notification — the simulated Android-owned header (`RESPIRE · NOW`, `14:20`) around the
  content line "Look at something 20 feet away for 20 seconds." — with quiet non-interactive ghost
  pills `Done` / `Snooze` / `Skip`, never buttons.
  The permissions block presents **two separate flat cards**, one per permission, with its plain
  state tag (`Off`, `On`, `Not granted`, `Granted`) and one state-aware consequence line, followed
  by one shared footer below both:
  - **Notifications card** — `Off`: "Lets reminders appear on screen. Without it, reminders are
    scheduled but none appear."; `On`: "Reminders can appear on screen."
  - **Alarms and reminders card** — `Not granted`: "Delivers reminders on time. Without it,
    reminders may arrive a few minutes late."; `Granted`: "Reminders arrive on time." The
    special-access note sits inside that card: "Android grants alarms and reminders as special
    access, in its own settings screen." The note disappears once granted.
  - **Footer below both cards** — "Without both, every practice still works by hand. Allow either
    later from Now or Settings." The screen also states "No internet permission. Nothing leaves the
    phone."
  - The one primary button names the single action it takes. **Allow notifications** asks for the
    notification permission; once that is granted the same step comes back as **Permissions ·
    notifications on** — Notifications `On` in a BreathSoft tag with the granted line "Reminders
    can appear on screen." — with **Allow alarms and reminders**, which opens Android's Alarms &
    reminders special access screen. When both are granted the step is **Ready**, intro "Reminders
    and alarms are on.", both tags `On` / `Granted` with their granted lines "Reminders can appear
    on screen." / "Reminders arrive on time.", the special-access note gone, the footer reads "You
    can change either later in Settings.", and the button is **Start**. A refusal leaves the same cards showing the real
    states. If the notification request is refused twice, so Android will not show its dialog
    again, the notifications card reads `Off` with the hint "Android won't show the request again.
    Allow notifications in the app's settings." and the button becomes **Open notification
    settings**; allowing it there returns to the next missing ask (or Ready if both are granted),
    while still refusing leaves the same state. Returning from the Alarms & reminders screen
    without granting keeps that card `Not granted` and repeats the same ask. **Not now** ends
    onboarding at any point.
- After onboarding the same names, states, state-aware reasons (the granted lines `Reminders can
  appear on screen.` / `Reminders arrive on time.` replace the "Without it" lines), separate cards
  and footer live in a permissions sheet, reachable from Settings and from Now's banner; its primary button asks for whichever
  permission is still missing, and opens the matching system settings screen when the system will
  not show a dialog again. Its states are: both off (`Allow notifications`), notifications
  on/alarms missing (`Allow alarms and reminders`), notifications off/alarms granted (special-access
  note hidden, footer "Every practice still works by hand. Allow notifications here or in the
  app's settings.", action `Allow notifications`), notifications blocked (`Open notification
  settings`, hint shown), and both on (`On` / `Granted`, no primary ask, footer "Reminders and
  alarms are on. You can change either later in Settings."). Now wires both-off, notifications-on,
  blocked and ready; Settings wires all-on, notifications-off and alarms-off. Both use the
  theme-aware scrim. Done always lands on the state the sheet shows: Now with notifications still
  off (and its banner) from the both-off and blocked sheets, clean Now once notifications are on,
  and the matching Settings state (notifications off, exact alarms off, or clean both-on) from
  Settings. A visible primary action advances to the next sheet state when granted, never a dead
  end.
- While reminders cannot be delivered, Now carries a **banner stack** above the cards in priority
  order — **Notifications off**, then **Paused**, then **Do Not Disturb** — with an 8px gap.
  Up to three can be true at once. Each is a calm 64px Surface card with a 16px horizontal inset,
  a title, a quieter reason line and one 48px text action:
  - notifications off — "Reminders can't appear yet" / "Notifications are off." with **Turn on**
    (opens the permissions sheet);
  - paused — names when the pause ends (`Paused until 16:00`, `Paused until tomorrow 08:00`,
    `Paused until you resume`) with "Every practice still works by hand." and **Resume**;
  - Do Not Disturb on — "Do Not Disturb is on" / "Reminders stay silent until it ends." with
    **Open settings**.
  One banner at default type still leaves a small Wind-down peek above the nav; two or three push
  the cards down and the column scrolls, so nothing clips or overlaps the nav, snackbar or sheets.
  The compact banner action `Turn on` is intentional; onboarding and the permissions sheet use
  `Allow notifications` / `Allow alarms and reminders` because those buttons name the exact
  permission they ask for. A banner states the reason and one action. It is never red and never a
  count of missed reminders.
- Settings' Reminders permission rows show the one-line state (`On` / `Off`, `Granted` / `Not
  granted`) and open the permissions sheet in every state; they are never dead toggles.

## Reminders and delivery

- Reminders need notifications. Without the notification permission granted, schedules still compute
  and Now shows what is next, with the banner explaining that reminders cannot appear.
- **Exact delivery** uses the Alarms & reminders special access. When it is granted, a reminder fires
  within a minute of its scheduled time. When it is not, the app falls back to inexact delivery,
  which Doze may delay by several minutes, and says so once in Settings in those words rather than
  presenting a broken toggle.
- The access can be revoked at any time. The app re-checks it on every resume, and a revoked grant
  means the fallback is used from the next reminder on.
- After a reboot, an app update, or the system killing the process, every active practice re-arms
  itself from its stored state; a reminder whose slot passed while the app was dead is missed, not
  replayed.
- A reminder's actions are available from the notification without opening the app. Eye breaks,
  breathing, Body reset and wind-down carry Done, Snooze and Skip. Hydration replaces Done with
  quick-add amounts `250 ml` and `500 ml`, followed by Snooze and Skip, because logging a glass is
  the answer. The Eye breaks notification carries the optional second line when it is on; the
  wind-down reminder states the three steps as one imperative sentence ("Breathe, ease your neck
  and shoulders, then dim the lights."). Notification copy states what to do, not what you failed
  to do. Never a count of missed reminders.
- **Android notification contract.** The system owns the notification shell: its container/card
  shape, app identity and small icon, clock and expand affordance. Respire's RemoteViews content
  supplies only the reminder line(s) and the 48px action row — no app-name/time eyebrow and no
  second card shape inside the system card. Preview-only wrappers simulate the system header
  around that content; they are not part of the RemoteViews layout.
- A reminder that is tapped after its slot expired still opens the practice and records it at the
  time it was actually done.

## History

- One simple history view: a pinned header (`History`, "Your days, not a score.") over a
  scrollable flat card of day rows, newest first, with the pinned nav below. **Recorded days** are
  readable rows, not one squeezed detail line: a date header in Ink with a quiet 20px chevron that
  opens that day's detail, then one roomy labeled line per recorded practice — tiny neutral object
  glyph, muted practice label, and a right-aligned Ink DM Mono 13 value (`1.9 of 2.0 L`, `5 of 6`,
  `3 of 4`, `6 min`, `Done`). Only recorded practices render: a day without a wind-down simply
  stops at Breathing. Count convention: `done of due` for eye breaks and Body resets, `L of goal`
  for water, minutes for breathing; wind-down is `Done`.
- Days with nothing recorded are genuinely blank: just the muted date and `Nothing recorded`, no
  glyphs, no lines, no chevron, no zeroes and no warning colour. When nothing has ever been recorded
  the screen shows one plain line, one explanation and a quiet `Go to Now` action.
- **History day detail** is a full-screen sub-page outside the nav with Back to History, opened
  from each recorded row with a matching sample for that row's date and data (`Thu 12`, `Wed 11`,
  `Tue 10`, `Mon 09`, `Fri 06`, `Thu 05`). Water logs list time and amount with Edit and Delete,
  plus **Add water**; adding/editing uses the shared water amount sheet (50–2,000 ml in 50 ml
  steps, contextual support for that day), and deleting asks once (`Delete this glass?`). Practice entries (`Eye breaks`, `Body resets`, `Breathing`, `Wind-down`) show their
  plain record and a quiet Delete with a confirm sheet (`Delete this entry?`); per-practice record
  editing is deferred past v1. **Delete day** asks once (`Delete Thu 12?`) and returns to History.
  All confirms use the same quiet sheet vocabulary with the destructive action as primary and
  `Keep it` as the quiet way out; no red.
- Water entries can be corrected, including for past days — a forgotten glass is a data entry
  error, not a moral one. Practice entries can be deleted with a confirm; editing a recorded
  practice entry is deferred past v1 (see History day detail). Water-only correction is the
  deliberate v1 scope.
- **No streak counter**, no "don't break the chain", no percentage score across practices. The
  history is there to see your own pattern, not to grade you.
- History never leaves the device except as the person's own chosen backup file (see Data export
  and import). Clearing it in Settings asks once (`Clear all history?`, explaining that every
  recorded day and scheduled reminder is deleted and cannot be undone, with `Clear history` primary
  and `Keep it` quiet), then deletes everything, schedules included.

## Settings

Settings holds only app-level sections. Per-practice settings do not live here; each one lives in
its practice's Now widget (see Practice settings below). The page scrolls under the pinned nav.

- **Schedule**: one actionable row on a flat card, with a chevron, opening the Schedule editor.
  `Schedule` summarises the week in plain day groups, one line per matching group (`Mon–Fri
  09:00–22:00` / `Sat–Sun 10:00–23:00`, or `Every day 09:00–22:00`), with the line naming which
  days carry Reminders (`Reminders Mon–Fri`). The derived Day, Evening and Night entries per day
  group live in the editor's `What this sets` card with the same day names onboarding used. There
  is no Wind-down row here. After a save a compact `Schedule saved` pill appears beside the
  `SCHEDULE` section label in the same fixed-height header row, with no layout shift, for a moment.
- **Reminders**: sound and vibration on/off, and the plain-language state of the notification
  permission (`On` / `Off`) and the Alarms & reminders access (`Granted` / `Not granted`) with a
  chevron on every state; tapping either row opens the permissions sheet in its matching state.
  When exact alarms are not granted, the fallback note "Reminders may arrive a few minutes late."
  sits under the rows.
- **Data**: three actionable rows on a flat card — **Export data**, **Import data** and **Clear
  history** — each with a chevron. Export and Import open their quiet sheets (see Data export and
  import); Clear history opens the confirm sheet. Beside the `DATA` section label, in the same
  fixed-height header row, a compact pill appears after a completed action: `Export saved` or
  `Data imported`, with no layout shift and no dialog or celebration.
- **About**: version; one line stating nothing leaves the phone, no account, no telemetry and no
  medical claims.

## Data export and import

Data lives in Settings' DATA section. It is entirely local and uses Android's system file pickers
(Storage Access Framework) — no in-app file browser, no storage permission, no network. The app
never sees a filesystem path. Export and import are intentionally not in Deferred past v1.

### File format

- A backup is UTF-8 JSON saved with the `.json` extension and MIME `application/json`. The default
  file name is `respire-backup-YYYY-MM-DD.json` (named for the day of export; the person can rename
  it in Android's save picker).
- Envelope fields:
  - `format`: the literal string `"respire-backup"` — any other file is **Not a Respire backup**;
  - `schemaVersion`: `1` — a file from a newer schema is **Backup needs a newer Respire**;
  - `appVersion`: the exporting app's version string;
  - `exportedAt`: ISO-8601 timestamp with the local UTC offset;
  - `data`: an object with `waterLog`, `practiceLog` and `settings`.
- `waterLog` carries every `water_log` row (id, timestamp, amount and the row's other fields);
  `practiceLog` carries every `practice_log` row (id, practice kind, timestamps, durations, outcome
  and the row's other fields); `settings` carries every `RespireSettings` value (timed schedule,
  practice preferences, goal and quick-adds, intervals, routines, technique defaults, sound and
  vibration, wind-down time/technique, scheduled breathing slot and so on).
- Excluded from a backup: notification and exact-alarm permissions, `onboardingDone` and
  `notificationsAsked`, the current pause state, and live alarms. Those are device/system state,
  not data.
- An empty backup is valid: with no records it still includes all settings, and the export sheet
  says so (`No records yet. The backup includes your settings.`). Importing an empty backup
  replaces records with none and restores the backup's settings.

### Export

- **Export data** opens a quiet info sheet over the token scrim. Title `Export data`, support "A
  backup of what Respire keeps on this phone." A `What's included` card lists **Water log**
  ("Every logged glass, with its amount and time."), **Practice history** ("Eye breaks, body
  resets, breathing and wind-down records.") and **Settings** ("Weekly schedule, reminder sound
  and vibration, and practice preferences."). A `FILE` card shows `respire-backup-2027-01-01.json`
  and "Version 1 backup, named for today. You can rename it in the picker." The privacy note reads
  "Android asks where to save it. Respire has no internet permission; the file goes only where you
  choose." Primary **Choose where to save**, quiet **Cancel** back to Settings. With no records the
  empty variant says "No records yet. The backup includes your settings.", Water log and Practice
  history read `No entries yet.`, Settings stays included, and export stays available.
- **Choose where to save** hands off to Android's system save picker. Backing out of the picker
  changes nothing and returns to Settings with no message. Choosing a location shows a transient
  exporting sheet (`Saving your backup.`, the file card, "Writing the file where you chose.", no
  actions, nothing else tappable), writes the file, and returns to Settings with the compact
  `Export saved` pill beside `DATA`. On a write failure the partial document is deleted and the
  app never claims saved; the failure sheet reads `Couldn't save the backup`, "The backup file
  wasn't saved. Your data on this phone is unchanged.", "Android didn't finish writing the file.
  Try another location, or check that the storage is available.", with primary **Try another
  location** (reopens the save picker) and quiet **Done** (Settings). No red and no fake
  destination path.

### Import

- **Import data** opens a quiet overview sheet over the token scrim. Title `Import data`, support
  "Restore a backup file saved from Respire." A `What importing does` card states **Replaces
  everything** ("Every water and practice record, and all settings, are replaced by the backup's."),
  **Rebuilds reminders** ("Reminder schedules restart from the backup's timetable.") and **Stays on
  this phone** ("The file is read here. Nothing is uploaded."). A quiet note adds "Android's file
  picker opens next. You'll see what's in the file before anything changes." Primary **Choose
  file**, quiet **Cancel** back to Settings.
- **Choose file** hands off to Android's system file picker; cancel/Back changes nothing and returns
  to Settings. When a file is returned, a transient reading sheet shows `Reading the backup.`, the
  chosen file name and "Checking the file before anything changes.", with no actions; nothing is
  written yet.
- If valid, a **Replace all data?** confirm sheet shows the file name, export date and app version
  (`Exported 28 Dec 2026 · Respire 1.0.0`), the counts — Recorded days, Water log entries, Practice
  history entries and Settings `Included` — the consequence "Every record and setting on this phone
  is replaced, and your reminder schedule is rebuilt from the backup. This can't be undone.", and
  "Nothing changes until you tap Replace data." Primary **Replace data**, quiet **Keep it**
  (returns to Settings unchanged). The empty-backup confirm shows `None` / `No entries` / `No
  entries` / `Included`, with "This backup has no recorded days. Importing replaces your records
  with none and restores the backup's settings." and "Every record and setting on this phone is
  replaced by this backup's." — primary **Replace data**, quiet **Keep it**.
- Every rejection says "Nothing on this phone has changed." in words, with no red and no error
  icon:
  - **Not a Respire backup** — `This file wasn't exported from Respire.` / "Choose a backup file
    saved with Export data. Other files can't be imported."; **Choose another file** /
    **Done** (Settings);
  - **Backup couldn't be read** — `This backup file is incomplete or damaged.` / "It can't be
    opened safely, so none of it was imported."; **Choose another file** / **Done**;
  - **Backup needs a newer Respire** — `This backup was made by a newer version of Respire.` /
    "Update Respire, then try importing this file again."; **Choose another file** / **Done**;
  - **Couldn't import data** — `Android didn't finish saving the backup's data.` / "Try again, or
    choose another file."; **Try again** / **Done**.
  Choosing another file reopens the system file picker and returns to the reading state.
- Import **replaces**, never merges. It is transactional: the entire file is read and validated in
  memory first (format, schema version, required data, integrity); only then are records and
  settings replaced atomically, with rollback on any failure so a partial write is impossible and
  never reported as success. After a successful commit the app drops any live reminder and rebuilds
  the schedule from the moment of import (no missed reminders are replayed). OS permissions and the
  current pause state are kept — they are not in the file. On success Settings returns with the
  updated Schedule row reflecting the backup's timetable and the compact `Data imported` pill
  beside `DATA`. Clear history is unchanged and still deletes everything with its confirm.
  Export/import work on a plain device with no network and no storage permission.

## Practice settings

Each practice is configured from its own widget on Now, never from Settings. Every widget keeps
its status and its one action (quick-adds, a routine tile, Begin, the wind-down steps); its header
also carries one quiet **adjust control** — a 44×44 touch target holding a 36px Ground circle
outlined in RuleStrong with a neutral 18px sliders glyph and a spoken label naming the practice
("Adjust hydration"). The 44dp target is a deliberate documented deviation from the 48dp minimum
so the five headers stay calm; it still gives a comfortable tap target and is never the widget's
primary action. Its ring centre aligns to the title cap-height line across all five widgets.
Tapping it opens one bottom sheet over Now with that practice's controls; one widget, one sheet.

- **Sheet behaviour.** The sheet sits over the full-bleed theme-aware `scrim` token at opacity 1
  (light: ink 35% `#27231D59`; dark: ground 65% `#171411A6`; never an ink fill with layer
  opacity), with its practice name as the title, roomy control groups and a full-width quiet Done
  pinned at the bottom. Only Eye breaks and Body reset keep a quiet support line (`While Day is
  on.`); Hydration, Breathing, Wind-down and the Custom technique editor carry no support line.
  Practice sheets are simplified: there is **no** cue above Done and no redundant footnote above
  Done — no "three pebbles" caps label or long hydration note, no eye first-line note, no default
  Body reset at-least-one note, no interval range hints and no switch hints. The locked Body
  reset reason is the inline row hint `20 s · last routine on`; only Wind-down's short day-end
  note and the technique grid's pattern/intended-for hints remain. Controls use
  the standard vocabulary: rows with switches or steppers, 48dp choice chips, time/time rows (open
  the shared 24-hour picker) and the shared water amount sheet for custom water. Each change
  applies on tap and persists at once — there is no Save and no discard dialog; Done (or Back,
  system back, or tapping the scrim) closes the sheet with changes kept. A sheet never logs water,
  starts a session or ticks a wind-down step. The body scrolls under a 478px cap (the Breathing
  sheet uses 516px and the scheduled Breathing sheet stays under its 686px total cap) rather than
  clipping, with Done pinned. Pickers
  share the same sheet vocabulary: draft fields (Hours, Schedule) use Cancel / Set with one
  context title per origin and no support line or 24-hour note, while apply-on-tap practice time
  fields apply on tap and close with Done on the same `timePickerSheet` component; there is one
  amount sheet for log amount, edit, add and history-edit water.
- **Hydration.** Daily goal, default 2.0 L, stepped 50 ml between 1.0 and 5.0 L. Three quick-add
  amounts labelled `First quick add`, `Second quick add`, `Third quick add`, default 250 / 500 /
  750 ml, each stepped 50 ml between 50 and 2,000 ml; Custom stays a logging action on the shelf
  and logs 50–2,000 ml in the shared `Log amount` sheet. Generous space separates the goal from
  the quick-add group; no support line, caps group label or long footnote sits above Done. The
  upper-bound state shows 5.0 L and 2,000 ml with the + targets faded while keeping their 48px
  footprint; stepper values sit centred in a fixed 96px column. Done.
  
- **Eye breaks.** Support `While Day is on.` Reminder interval, default 20 min, stepped 5 min
  between 15 and 40 min (no range hint). Second line switch, on by
  default, with its sentence in words ("Then sit back to arm's length from the screen."). A
  `REMINDER PREVIEW` live sample shows both lines when on and the first line alone when off; the
  old first-line reminder note is removed. Done.
- **Body reset.** Title `Body reset`; support `While Day is on.` Reminder interval, default
  60 min, stepped 15 min between 30 and 120 min (no range hint). Four routine switches in rotation
  — Stand and move (60 s), Neck and shoulders (30 s), Wrists and forearms (30 s), Jaw release
  (20 s) — all on by default, each with its short hint. The default sheet keeps no footnote above
  Done; at least one routine always stays on, and only in the locked state the last remaining
  switch cannot be turned off — it is locked and faded at 38% and its inline row hint names it
  (`20 s · last routine on`). Done.
- **Breathing.** No support line. Default technique as a six-chip grid — Box, 4-7-8 (default),
  Coherent, Extended exhale, Physiological sigh, Custom — with the chosen pattern restated under
  it ("Inhale 4 · hold 7 · exhale 8") and its one-line intended-for hint (`Intended for
  wind-down.` for the default; `Intended for anything else.` for Custom). Default duration as
  four chips — 1, 2 (default), 3, 5 min. Switch rows carry labels only: Haptic pacing on, Soft
  tone off, Scheduled session off, revealing when scheduled is on a compact `TIME` field (default
  15:00, opening the shared time picker in apply-on-tap mode) and a `TECHNIQUE` row (default Box)
  that opens the scheduled technique picker (same six chips with a restated pattern and one-line
  intended-for hint, Done); no hint line is added. Choosing Custom selects the Custom chip and
  opens the shared Custom technique editor — up to four phases, each 1–20 s, default Inhale 4 /
  Hold 4 / Exhale 6, Add phase / Remove phase 4, pattern restated live, no support line. Changes
  apply on tap; Done.
- **Wind-down.** No support line. Time row, default 21:30, opening the shared time picker in
  apply-on-tap mode (`Wind-down time`); short day-end note "On shorter days, 30 min before day
  end." Breathing technique as the same six-chip grid, default 4-7-8, with its pattern line and
  its intended-for hint; no technique footnote. Custom opens the same Custom technique editor and
  returns here. Done.
- **States around the widget.** A banner stack, a pause, a completed practice or Night never hides
  the adjust control: the sheet is configuration, not a reminder, so it stays reachable while
  paused, while banners are showing, during Night, or after a widget reads done for today. Night
  keeps cards at full contrast with state lines rather than fading them; the sheet still opens and
  saves. Save state is independent of pause and Night gates, which still govern delivery. Widgets
  stay primarily status and action surfaces — opening a sheet is never required to log water,
  start a session or see where today stands.

### Schedule editor

- **Scope.** The editor is for the weekly day timetable and Reminders switches only. The Wind-down
  time and its breathing technique are not configured here; they live in the Wind-down widget on
  Now. Changing day hours still changes when Evening and Night start, so the editor's per-day note
  and `What this sets` say when wind-down falls as a result (for example 21:30, or 30 min before a
  day's own end when that day's hours don't include the chosen time).
- **Where it lives and what opens it.** A full-screen sub-page outside the bottom nav, opened by
  the SCHEDULE row in Settings. Back or Save returns to Settings with the Settings tab still
  active; sessions, History day detail and the Schedule editor are the only surfaces that cover the
  nav.
- **Header and actions.** A sub-page header with a back control at the left (48dp target, spoken
  label naming Settings) and the Fraunces heading `Schedule`; the support line is hidden (no
  subtitle). The content column scrolls under a pinned bottom bar with one primary `Save` button.
  Nothing is written until Save; back is Cancel.
- **Weekly timetable.** The same Hours week component onboarding uses, without dots or Skip: the
  seven-day week list with its 24-hour phase ribbons and `Rest` tags, and no `Tap a day to edit`
  cue. Tapping a day row expands that same Wash tile in place — one seamless accordion with a
  Breath border, no separate inner card and no repeated day title — with stacked `Day starts` /
  `Day ends` fields (the shared `timePickerSheet` in draft mode with Cancel / Set), the
  `Reminders` row with label and switch only (state by thumb/track, no `On` / `Off` words and no
  reminder hint line; rest days carry `Rest` on their row), `Copy to other days` and its
  self-contained tray in the same tile, the per-day derived note with the Now wind-down pointer
  ("Wind-down is set on Now."), and the edge cases stated plainly (past midnight; full 24-hour
  day; early end). Updating one day is: tap the day row, pick start or end, tap Save. It scrolls
  between the header and the pinned Save bar. There is no same/different mode switch and no
  day-chip strip.
- **Opening state and day editing.** Opens on the week overview (or with a day open when editing a
  specific day's draft); each day row summarizes its own start–end, `Rest` state and phase ribbon.
  Tapping another day opens that day's inline editor; only one editor is open at a time, and
  tapping the open row collapses it back to the overview (wired on the pristine default-week
  editor). The
  pristine default-week day-edit state has no unsaved cue and its Save returns to Settings. The
  dirty default-week draft switches weekend reminders on (no Rest tags) with Monday open, shows
  `Unsaved changes`, and saves to a matching every-day Reminders Settings state. Time fields open
  per-origin picker overlays with one context title (`Monday · starts`, `Monday · ends`,
  `Saturday · starts`, `Saturday · ends`), no support line and no 24-hour note, showing that
  draft's current time (default Monday 09:00 / 22:00, split-week Monday 09:00 / 22:00, Saturday
  10:00 / 23:00) and Cancel / Set returns to the originating draft, never the pristine overview.
  Edge states are overview drafts.
- **Copy to other days.** The onboarding copy tray, unchanged: self-contained in the card, titled
  `Copy Monday's times to Sunday` (open day as origin, target named), `All days` plus 48px day
  toggles, `Cancel` and filled `Copy`, note "Times only · reminders aren't copied". The Save bar
  is hidden while copying. Over the worked week Monday 09:00–22:00 copies to a visibly different
  Sunday 10:00–23:00; the weekend tray copies Saturday 10:00–23:00 to Friday 09:00–22:00. The
  pristine default-week editor opens a matching default-week tray with Rest tags, and the dirty
  default-week draft opens its own tray with weekend reminders on; both return to their origin. It
  changes the draft; Save still commits.
- **What this sets.** The same derived summary card under the timetable, recomputed live for Day,
  Evening and Night per matching day group, with phase bars up top. Wind-down is not a row here;
  the per-day note under the times still names the resulting wind-down time. An early end
  (`09:00–21:00`) shows `Night 21:00–08:00 · wind-down moves to 20:30` in the note with the Now
  pointer; the editor's summary card keeps its Wind-down row hidden while the note names the
  resulting time.
- **Unsaved cue.** When the draft differs from the landed week, a quiet `Unsaved changes` line
  sits centred above the pinned Save button; the pristine landed states show no cue.
- **Save.** Save validates the draft (every day has a start, an end and a Reminders state;
  past-midnight and equal times are valid and never blocked), writes the seven-day timetable and
  its Reminders switches in one write, and rebuilds the schedule from the moment of saving. A live
  reminder is dropped as the window changes; nothing carries over. Pause state is kept: a paused
  schedule stays paused with the same end time, and Night still gates delivery, so an edit made
  during Night or while paused saves and applies once the gate lifts. Save with no changes returns
  without rewriting or dropping a reminder — the pristine Save simply returns to Settings. On
  success Settings returns with the updated Schedule row and a compact `Schedule saved` pill beside
  `SCHEDULE` in the fixed header row (no layout shift) for a moment: no dialog, fanfare or
  celebration. The saved samples match the draft: split week, dirty default week with Reminders
  every day, early end, past midnight and full day each land on their own Settings saved state. If
  the write fails, the editor stays open on the draft with a quiet error line in ink and words.
- **Leaving without saving.** Back with no edits returns to Settings at once. Back (or system
  back) with unsaved edits opens a quiet per-draft discard sheet over the scrim: `Discard
  changes?`, "Your edits to this week aren't saved.", primary `Keep editing`, quiet `Discard
  changes`; the Save bar is hidden while the sheet is up. `Keep editing` returns to the exact
  draft/origin that opened it (dirty default-week day edit with weekend reminders on and Monday
  open, Monday-focused worked week, worked weekend, early-end, past-midnight, full-day, or either
  copy tray); Discard leaves to Settings without saving. Nothing is silently lost.
- **Accessibility.** Every day row, time field, Reminders switch, copy toggle, back control and
  Save is at least 48dp and carries a spoken label. The open day is named on its expanded tile
  (the open row shows the day name in SemiBold with a 2px underline, a Breath border and a turned
  chevron, plus `Rest` where it applies) and the row is the collapse target; there is no repeated
  title inside the editor. The Reminders switch carries on/off via its checked state, thumb
  position and track (no `On` / `Off` word; off days also show `Rest` on the row), and the per-day
  note restates Night and the resulting wind-down time in words. State is never colour alone;
  edge times are stated in words, never in red. The pause radio list conveys selection by filled
  dot, ring and SemiBold label as well as colour. The picker's Cancel/Set and practice Done carry
  their labels; the shared water amount sheet announces the amount and any date context.

## Edge cases

| Case | Behaviour |
|---|---|
| Two practices come due at once | One reminder only; the other waits for its next slot |
| Reminder ignored while the phone was in a pocket | Missed, never replayed |
| Snoozed three times in a row | Recorded as missed; schedule moves on |
| Water logged past the goal | Shown plainly, no warning, no cap |
| Day rolls over with a reminder pending | It is dropped; the new day starts clean |
| Goal changed mid-day | Remaining amount recomputes for today; past days keep their record |
| Quick-add amount changed | The next tap on the shelf logs the new amount; past logs keep what they recorded |
| Practice settings sheet opened while paused, banner showing or during Night | Opens and saves; settings are independent of the pause and Night gates, which still govern delivery; pause state and Night are kept; cards stay at full contrast |
| Practice settings sheet dismissed with Done or Back | Every change was applied on tap, so it is kept; no Save or discard dialog appears; no cue above Done is shown |
| Last Body reset routine switched off | Prevented; at least one routine stays on, its switch is locked and faded at 38% with the inline row hint `20 s · last routine on` |
| Time picker opened from onboarding or Schedule vs a practice sheet | Draft fields use the shared `timePickerSheet` with Cancel / Set and one context title per origin (`Monday · starts`, `Monday · ends`, `Monday · ends next day`, `Saturday · starts`, `Saturday · ends`) with no support line or 24-hour note; apply-on-tap fields use its Done variant with their quiet support line; both centre the Hour/Minute value in a fixed 72px box between − and + |
| Water amount sheet from Custom (Log amount), Edit log, Add water or Edit water | One shared centred big-amount stepper sheet (50–2,000 ml in 50 ml steps); base `Log amount` and `Edit log` carry title, amount and actions only, with no range/step note and no subtitle, while `Add water` (support `For Thu 12.`) and `Edit water` (support `Thu 12 at 11:05.`) carry contextual date copy; primary names the action (Log 300 ml / Save change / Add water / Save), Cancel leaves the record untouched |
| Pause chosen as 1 hour / Tonight / Until I resume | Three-row radio list (22px ring, 10px dot, hairline dividers, end-time meta `until 16:00` / `until 08:00`, none on Until I resume), selected row filled dot + Breath ring + SemiBold label; no support paragraph; the primary names the choice (Pause until 16:00 / Pause for tonight / Pause until I resume); Now banner and sill name the pause, only Eye breaks (`3 of 6 · paused`), Body reset (`Paused · Wrists and forearms`) and Wind-down (`21:30 · paused`) swap their next cue, Hydration and Breathing stay clean, and manual actions remain available; header/banner Resume resumes immediately and from a stacked paused state clears only the pause, leaving the remaining banner state |
| Several delivery banners true at once | Stack in priority order Notifications off → Paused → Do Not Disturb with 8px gaps; each is a 64px card; two or three scroll the column, keeping actions reachable and never overlapping the nav, snackbar or sheets |
| Notification for hydration | Shows quick-adds 250 ml / 500 ml with Snooze and Skip; no separate Done |
| Wind-down time changed in the Wind-down widget | Applies at that clock time every day whose hours include it; a day whose hours don't include it keeps wind-down 30 min before its own end; Done keeps the change |
| Wind-down breathing technique changed | Tonight's Breathe step uses the chosen technique for 2 minutes; a wind-down already running keeps the technique it started with |
| Wind-down step skipped or Not tonight tapped | Skip advances to the next step; finishing a later skipped/partial run records the steps done (`Skipped` stays empty); Not tonight leaves to Now and records nothing |
| Window edited while a reminder is live | The live reminder is dropped and the schedule is rebuilt from the moment of Save |
| Schedule saved while paused or during Night | Allowed; the timetable saves, pause state is kept, and Night still gates delivery until it lifts |
| Schedule saved with no changes | Returns to Settings without rewriting the timetable or dropping a live reminder |
| Back with unsaved schedule edits | A quiet Discard changes? sheet offers Keep editing or Discard changes; system back does the same, nothing is silently lost |
| Wind-down time and a day's hours change | The chosen time is kept; days that no longer include it fall back to 30 min before their end and the timetable note says so |
| Wind-down time is left at its default | 21:30, applying every day whose hours include it |
| Night overlaps the Day window | Night wins; nothing fires |
| Travelling across time zones | Schedules are rebuilt from local time; no duplicate or skipped day-long gaps |
| Daylight-saving gap or repeat | A reminder in the skipped hour moves to the next valid time; a repeated hour fires once |
| Reboot or app update | Every practice re-arms from stored state |
| Exact-alarm access revoked | Inexact delivery from the next reminder; Settings states the fallback |
| Do Not Disturb on | The system suppresses delivery; Now shows that it is on rather than claiming failure |
| Notifications off | The banner on Now names it; schedules still compute and Settings shows the same row |
| Onboarding finished with nothing granted | The app opens to Now with the notifications-off banner; both permissions stay one tap away; Skip/Not now never shows onboarding again |
| Both permissions granted in onboarding | The step is **Ready** with **Start**; Now opens with no banner |
| One permission granted in onboarding | The same cards show that row `On` and the button names the missing permission only |
| Notification permission refused twice in onboarding | The Notifications card stays `Off` with the settings hint and the button becomes **Open notification settings** instead of a dialog the system will never show again |
| Alarms & reminders screen left without granting | The card stays `Not granted` and **Allow alarms and reminders** opens the same screen again |
| Hours step scrolled at larger type | Content scrolls between pinned heading/exit and a pinned Ground footer with a top hairline holding dots/Continue; the seven-day week list stays readable and each open inline editor grows downward; copy tray is self-contained with Continue hidden |
| Day row tapped | Expands that day's tile in place into one inline editor (no separate inner card, no repeated day title); only one editor is open; tapping the open row again collapses back to the overview; the summary and Continue stay below |
| Copy to other days used | Tray replaces the editor's fields in the same expanded tile, names open-day origin and selected target; copies only start/end ("Times only · reminders aren't copied"), Reminders switches stay as they were, Save/Continue still commits |
| Scheduled breathing slot changed | Time field opens the shared picker; technique opens the scheduled technique picker; Done returns to the Breathing sheet with the new slot kept |
| Day hours changed for a day or a group | In the Schedule editor the draft's summary, note and derived Day, Evening and Night rebuild live; Save commits them. The Settings Schedule row updates; the chosen Wind-down time is kept and days that don't include it fall back to 30 min before their end |
| Different hours on different days | Each day derives from its own times; Night hours after a day end one hour before the next day starts and still win where windows meet |
| Reminders off on a day (rest day) | No Day window, eye breaks or Body resets; Evening, wind-down and Night still follow that day's own times |
| Copying a day's times | Copies the open day's start and end only to the selected days in the draft; Reminders switches stay as they were, and Save still commits |
| Day end at or before day start | The day runs past midnight and the end field says `next day`; equal times make a full 24-hour day with no Night hours that night |
| Onboarding skipped on Hours | The default week stays: 09:00–22:00 every day, Reminders Mon–Fri |
| Breathing interrupted by a call | Session pauses; resume or stop is offered for five minutes |
| Breathing session left running with the screen off | Haptic pacing continues; the session still ends on time |
| Session ended early | Elapsed time is recorded and kept |
| Wind-down started manually after its time | Runs normally and records against today |
| Wind-down skipped entirely | No follow-up that night; available manually until Night begins |
| Reminder tapped after its slot | Opens the practice and logs it at the actual time |
| History cleared | Everything is deleted, including armed reminders; nothing reappears |
| History water corrected | Add/edit/delete water via the shared amount sheet and confirms; delete a practice entry or the whole day after a confirm; per-practice edit is deferred past v1 |
| Hydration log edited or deleted today | Total updates in place; delete shows a snackbar with Undo; log empty state shows words, never zeroes |
| Night on Now | Sill shows moon and `Night · until 08:00`; calm note reads `Every practice still works by hand.`; cards stay at full contrast with state lines; nothing fades and nothing fires |
| Export data with no records | Empty export sheet says the backup includes settings only; Water log and Practice history read `No entries yet.`; export stays available and produces a valid settings-only backup |
| Export save picker cancelled or failed | Cancel returns to Settings with no message; a write failure deletes any partial file, shows `Couldn't save the backup`, and never shows `Export saved` |
| Import file cancelled or invalid | Picker cancel returns to Settings unchanged; wrong, damaged or newer-version files show their own sheet saying `Nothing on this phone has changed.` with Choose another file / Done |
| Import replace succeeds or fails | Replaces atomically after in-memory validation; failure rolls back with `Couldn't import data` and no partial write; success shows `Data imported` and the backup's schedule row, drops any live reminder, rebuilds from now, keeps OS permissions and pause state |
| Import an empty backup | Valid: records are replaced with none and settings restored, after the empty-backup confirm |

## Accessibility

- Every reminder action is reachable from the notification with a screen reader, and phase changes
  are announced in a breathing session.
- A breathing session is fully usable without looking: haptics, plus an optional tone, carry the
  phase.
- Phase and state are never conveyed by colour or motion alone.
- With reduced motion on, the breathing guide steps at phase boundaries instead of animating.
- Text scales with the system font size; the phase label and remaining time never clip.
- Every core action — log water, start a breathing session, tick a Body reset routine — is
  reachable one-handed on a phone in portrait.
- In the Schedule editor every day row, time field, Reminders switch, copy toggle, back control
  and Save is at least 48dp with a spoken label; the open day is named on its expanded tile (open
  row SemiBold day name with 2px underline, Breath border, turned chevron), the Reminders switch
  carries on/off by its checked state, thumb position and track (no text state word), and the open
  day and edge times are conveyed by words, shape and weight as well as fill.
- Each Now widget's quiet adjust control is a 44dp target with a spoken label naming its practice
  ("Adjust hydration") — a deliberate documented deviation from the 48dp minimum so the five
  headers stay calm, with a 36px circle and its ring aligned to the title cap-height line. Every
  practice settings sheet opens as a focused bottom sheet with its title announced; every stepper
  target, switch, choice chip, time field and Done is at least 48dp with a spoken label, the
  current value and its range or step are announced with the row label, and the selected chip is
  conveyed by a heavier label and a restated pattern or note as well as fill. Stepper, switch and
  locked state are never colour alone (the locked Body reset reason is its inline row hint, and
  the pause radio list conveys selection by filled dot, ring and weight), and the sheet's quiet
  settle respects reduced motion.
- Data sheets announce their titles and focus the primary action; error sheets state
  "Nothing on this phone has changed." in words; success is a text pill beside DATA, never a
  colour-only cue. Export/import rely on Android's system pickers, which carry their own
  accessibility.

## Deferred past v1

- Widgets and Quick Settings tiles (log water, start a breath, pause everything).
- Caffeine cutoff and morning-light nudges.
- Alternate-nostril and humming breathing — both need spoken cues to be worth doing.
- Voice-guided sessions and recorded audio.
- Per-practice notification sounds and custom reminder wording.
- Editing an already-recorded practice entry in History day detail (eye breaks, Body resets,
  breathing, wind-down); v1 records deletion with a confirm only, while water logs can add, edit
  and delete.
- A tablet or foldable layout beyond scaling.
- iOS and desktop builds.
