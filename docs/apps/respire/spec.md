---
title: "Respire — feature and behaviour spec"
status: in-progress
summary: "Behavioural spec for Respire: recurring maintenance habits for a person at a desk — hydration, eye breaks, breathing, desk-body resets, wind-down — prompted and lightly logged, never scored."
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
3. **Never lie about state.** The home screen shows the real mode, the real next reminder, and the
   real reason a reminder cannot fire (notifications off, exact alarms not granted, Do Not Disturb).
4. **The best practice runs with the phone down.** Sessions are paced by haptics and a guide you can
   look away from; the app never asks you to keep watching it.
5. **Nothing leaves the device.** No network permission is needed for anything in v1.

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
| **Prompted** | 20-20-20, Desk body | done / skipped / missed |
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
  Due --> Dropped: mode changed or day rolled over
  Done --> [*]
  Skipped --> [*]
  Missed --> [*]
  Dropped --> [*]
```

- At most **one reminder is live at a time**. A second practice that comes due while one is unanswered
  waits for its next slot — reminders never stack into a burst.
- A missed reminder is never replayed. Reopening the app after a dead battery shows the history, not
  a backlog of notifications.
- **Snooze** is one fixed duration per practice (eye breaks 5 min, hydration 15 min, desk body
  10 min). Snoozing is unlimited; the third consecutive snooze of the same reminder records it as
  missed and moves on.
- **Skip** is a first-class answer, not a failure: it records the reminder as skipped and schedule
  continues.

## Modes and quiet hours

Everything the app does is gated by which mode the clock is in.

| Mode | Default window | Fires |
|---|---|---|
| **Work** | Mon–Fri 09:00–18:00 | Interval practices — 20-20-20, desk body — plus hydration pacing |
| **Evening** | Every day 18:00–22:00 | Hydration pacing, the wind-down sequence, breathing if chosen |
| **Quiet hours** | Every day 22:00–08:00 | Nothing, at all |

- Every window is editable (start, end, days), and a window may be empty (e.g. no work mode on
  weekends means the intervals simply do not run).
- Windows do not have to tile perfectly; **quiet hours always win** when they overlap anything.
- A mode change drops pending reminders from the mode just left; nothing carries over.
- **Pause all reminders** is always one tap away on the home screen: 1 hour, until tomorrow, or
  paused until turned back on. A pause is always visible — the home screen names it and when it ends.
- Home always shows the current mode and the next reminder, so the app is never silently doing
  nothing.
- Reminders respect system Do Not Disturb and are never exempted from it.

## Hydration

- The daily goal is the one number in the app: default 2,000 ml, editable 1,000–5,000 ml, in 50 ml
  steps.
- The goal is paced across the day's active window rather than delivered as an end-of-day reminder:
  the app knows how much remains and how much of the window is left, and prompts when you are behind
  pace. On pace means silence.
- Prompts stop once the goal is met, and resume at the start of the next day.
- Logging, from the notification or the home screen:
  - Quick-add amounts, default 250 / 500 / 750 ml, editable, plus a custom amount from 50 to 2,000 ml.
  - The most recent log can be undone from the snackbar, and any log today can be edited or deleted
    from today's list.
- Going over the goal shows the excess plainly. There is no warning and no cap.
- The day boundary is local midnight. Anything logged before midnight belongs to that day, including
  a late-night glass — history is a record, not a target to protect.
- Changing the goal applies from today forward. Past days keep what they recorded.
- A day with no logs shows nothing rather than zeroes.

## 20-20-20 eye breaks

- While work mode is active, one reminder every 20 minutes (editable 15–40):
  - Main line: "Look at something 20 feet away for 20 seconds."
  - A second line, on by default and switchable off: "Then sit back to arm's length from the screen."
- The 20 seconds is a real countdown, not a suggestion: tapping Done on the notification opens the
  countdown; a tap anywhere ends it early and still records the break as done, because the point is
  the break.
- Schedule is anchored to the clock, not to when you answered: reminders land on the same 20-minute
  marks all day, so a slow answer never stretches the rhythm.
- Answered, snoozed, skipped or missed per the standard lifecycle. Skipping a break is never
  commented on.
- Hydration and eye breaks share the pacing window but never collide: hydration yields to the eye
  break for its slot.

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

- The intended-effect column is a one-line hint shown when picking. The app makes no medical claim
  and never prescribes a technique for a condition.
- A session runs for a chosen duration — 1, 2, 3 or 5 minutes — and shows the technique's name, the
  current phase and the time remaining. Cycle counts are computed, never typed.
- **Pacing**: a haptic tick at each phase change, on by default. An optional soft tone is off by
  default. Both continue with the screen off.
- The visual guide grows and shrinks with the phase; with reduced motion on, it steps at each phase
  boundary instead of animating continuously.
- Starting a session takes one tap from the home screen or from a reminder. Sessions can also be
  scheduled at a fixed time — default off, one optional slot.
- Ending early records the elapsed time and keeps it.
- An interruption (a call, leaving the app, the screen locking while not haptic-paced) pauses the
  session and offers resume or stop; a paused session is held for five minutes, then dropped.

## Desk body

- One reset per hour of work mode (editable 30–120 minutes), rotating through the routines so the
  same one does not land twice in a row.
- Each routine is 30–60 seconds of two or three steps, auto-advancing with the same haptic tick as
  breathing:

| Routine | Default length |
|---|---|
| **Stand and move** | 60 s — stand, walk a few steps, roll the shoulders |
| **Neck and shoulders** | 30 s — slow side tilt, shoulder drops |
| **Wrists and forearms** | 30 s — wrist rolls, finger stretch |
| **Jaw release** | 20 s — unclench, drop the jaw, hold |

- Manual only: prompted, then a tap. Nothing in the app claims to detect whether you actually stood
  up.
- A routine can be done without the reminder — the home screen lists all four.
- Any routine can be switched off; the rotation then uses the rest.
- Snooze is 10 minutes, and the hourly anchor resets to the slot, not to the answer.

## Wind-down

- One sequence, once a day, in evening mode, at a chosen time (default 21:30, editable).
- Steps, in a fixed order, each skippable:
  1. **Breathe** — the technique chosen for wind-down, default 4-7-8, 2 minutes.
  2. **Neck and shoulders** — the desk routine, 30 seconds.
  3. **Dim the lights** — a single line of instruction and a tap to tick: turn on the phone's warm
     light or bedtime mode and lower the room lights. The app cannot check this and does not pretend
     to.
- The sequence runs as one flow with a next step between them, so it is one interruption instead of
  three.
- It is recorded as done when every non-skipped step is done; a partly finished wind-down is recorded
  with the steps that were completed.
- A missed wind-down is not offered again that night, but the sequence stays manually available from
  the home screen until quiet hours end.
- While a wind-down is pending or running, interval reminders are suppressed — the whole point is
  fewer interruptions, not a different set of them.
- Crucially: the wind-down is **not** a curfew. It may state the evening's intended light and screen
  behaviour, but the app never locks the phone, blocks an app, or complains when you ignore it.

## Onboarding and permissions

- First run is three full-screen steps and two result states, and none of them is required to use
  the app. Each step asks one thing and has a quiet way out in the top-right corner — `Skip` on
  the first two, `Not now` on the permissions step; either one ends onboarding at once, leaving
  anything unanswered at its default (a `Skip` on the hours step keeps 09:00–22:00). Headings are
  one word (`Hours`, `Permissions`, `Ready`); the welcome screen opens with the wordmark instead.
  1. **The offer** — the app's own breathing guide, and two promises: nothing is scored, nothing
     leaves the phone. **Continue**.
  2. **Your hours** — the one thing the app cannot guess: when the day runs. Both ends are picked
     directly — **Day starts**, **Day ends**, default 09:00–22:00, each opening the time picker.
     Everything else follows from them: reminders run from day start to day end, quiet hours from
     the day's end until an hour before it starts, and wind-down 30 minutes before the end. The
     step states that result in one line, and **Continue** writes the day to settings.
  3. **Permissions** — both permissions are asked for **up front**, each explained in the app's
     own words: its name, its state, and one line of what it does and what is lost without it.
     **Notifications** — "Reminders arrive as notifications. Without it, none appear." — and
     **Alarms and reminders** — "Fires on time; without it, a few minutes late." The card carries
     state only; the one primary button names the single action it takes. **Allow notifications**
     asks for the notification permission; once that is granted the same step comes back as
     **Permissions · notifications on** with **Allow alarms and reminders**, which opens the
     system's Alarms & reminders screen. When both are granted the step is **Ready** with
     **Start**. A refusal leaves the same card showing the real states; once the system stops
     showing the notification dialog, **Allow notifications** opens the app's notification settings
     instead. **Not now** ends onboarding at any point, and the home screen's banner carries the
     reason afterwards. Onboarding is never shown again.
- **One window for the week.** Onboarding asks for one day window and applies it every day. The
  schedule model is three windows — Work, Evening, Quiet hours — each with its own start, end and
  days (Work is Mon–Fri by default), so a different week on Saturday and Sunday is not something
  onboarding can promise; a per-weekday timetable is deferred past v1.
- In Settings terms the picked day fills the windows around the fixed 18:00 seam between work and
  evening: work runs from day start to 18:00 on weekdays, the evening window from 18:00 to day
  end every day (a day ending before 18:00 leaves no evening window), quiet hours from day end
  until an hour before day start, and wind-down 30 minutes before day end. A day whose end is at or
  before its start runs past midnight; a window left with no time in it gets no days and does not
  run, and a day of exactly 24 hours has no quiet hours. The default 09:00–22:00 therefore gives
  Work `Mon–Fri 09:00–18:00`, Evening `Every day 18:00–22:00`, Quiet hours `Every day 22:00–08:00`,
  Wind-down `21:30` — the same defaults Settings shows.
- After onboarding the same names, states and reasons live in a permissions sheet, reachable from
  Settings and from the home screen's banner; its primary button asks for whichever permission is
  still missing.
- While reminders cannot be delivered, the home screen carries one banner under the mode pill that
  names the reason and the fix:
  - notifications off — "Reminders can't appear yet" / "Notifications are off." with **Turn on**;
  - Do Not Disturb on — "Do Not Disturb is on" / "Reminders stay silent until it ends." with
    **Open settings**.
- A banner states the reason and one action. It is never red and never a count of missed reminders.

## Reminders and delivery

- Reminders need notifications. Without the notification permission granted, schedules still compute
  and the home screen shows what is next, with one banner explaining that reminders cannot appear.
- **Exact delivery** uses the Alarms & reminders special access. When it is granted, a reminder fires
  within a minute of its scheduled time. When it is not, the app falls back to inexact delivery,
  which Doze may delay by several minutes, and says so once in Settings in those words rather than
  presenting a broken toggle.
- The access can be revoked at any time. The app re-checks it on every resume, and a revoked grant
  means the fallback is used from the next reminder on.
- After a reboot, an app update, or the system killing the process, every active practice re-arms
  itself from its stored state; a reminder whose slot passed while the app was dead is missed, not
  replayed.
- A reminder's actions are available from the notification without opening the app. Each practice's
  notification carries, at minimum: Done, Snooze, and Skip (hydration: quick-add amounts).
- Notification copy states what to do, not what you failed to do. Never a count of missed reminders.
- A reminder that is tapped after its slot expired still opens the practice and records it at the
  time it was actually done.

## History

- One simple history view: per day, water total against goal, eye breaks done out of those due, desk
  resets done out of those due, breathing minutes, wind-down completion.
- Days with nothing recorded are blank, not zeros and not red.
- **No streak counter**, no "don't break the chain", no percentage score across practices. The history
  is there to see your own pattern, not to grade you.
- Entries can be corrected, including for past days — a forgotten glass is a data entry error, not a
  moral one.
- History never leaves the device. Clearing it in Settings asks once, then deletes everything,
  schedules included.

## Settings

- **Schedule**: work window, evening window, quiet hours, each with days; wind-down time.
- **Hydration**: daily goal, quick-add amounts.
- **Eye breaks**: interval, second line on/off.
- **Breathing**: haptic pacing, tone, default duration, optional scheduled slot and its technique.
- **Desk body**: interval, which routines are in rotation.
- **Reminders**: sound and vibration on/off, and the plain-language state of the notification
  permission and the Alarms & reminders access.
- **Data**: clear history.
- **About**: version; one line stating the app collects nothing and makes no medical claims.

## Edge cases

| Case | Behaviour |
|---|---|
| Two practices come due at once | One reminder only; the other waits for its next slot |
| Reminder ignored while the phone was in a pocket | Missed, never replayed |
| Snoozed three times in a row | Recorded as missed; schedule moves on |
| Water logged past the goal | Shown plainly, no warning, no cap |
| Day rolls over with a reminder pending | It is dropped; the new day starts clean |
| Goal changed mid-day | Remaining amount recomputes for today; past days keep their record |
| Window edited while a reminder is live | The live reminder is dropped and the schedule is rebuilt |
| Quiet hours overlap the work window | Quiet hours win; nothing fires |
| Travelling across time zones | Schedules are rebuilt from local time; no duplicate or skipped day-long gaps |
| Daylight-saving gap or repeat | A reminder in the skipped hour moves to the next valid time; a repeated hour fires once |
| Reboot or app update | Every practice re-arms from stored state |
| Exact-alarm access revoked | Inexact delivery from the next reminder; Settings states the fallback |
| Do Not Disturb on | The system suppresses delivery; home shows that it is on rather than claiming failure |
| Notifications off | The banner on home names it; schedules still compute and Settings shows the same row |
| Onboarding finished with nothing granted | The app opens to Today with the banner; both permissions stay one tap away |
| Both permissions granted in onboarding | The step is **Ready** with **Start**; Today opens with no banner |
| One permission granted in onboarding | The same card shows that row `On` and the button names the missing permission only |
| Notification permission refused twice in onboarding | **Allow notifications** opens the app's notification settings instead of a dialog the system will never show again |
| Day times changed | Settings shows the matching work, evening, quiet and wind-down windows; the line under the two times moves with them |
| Day end at or before day start | The day runs past midnight; a day of exactly 24 hours has no quiet hours |
| Breathing interrupted by a call | Session pauses; resume or stop is offered for five minutes |
| Breathing session left running with the screen off | Haptic pacing continues; the session still ends on time |
| Session ended early | Elapsed time is recorded and kept |
| Wind-down started manually after its time | Runs normally and records against today |
| Wind-down skipped entirely | No follow-up that night; available manually until quiet hours |
| Reminder tapped after its slot | Opens the practice and logs it at the actual time |
| History cleared | Everything is deleted, including armed reminders; nothing reappears |

## Accessibility

- Every reminder action is reachable from the notification with a screen reader, and phase changes
  are announced in a breathing session.
- A breathing session is fully usable without looking: haptics, plus an optional tone, carry the
  phase.
- Phase and state are never conveyed by colour or motion alone.
- With reduced motion on, the breathing guide steps at phase boundaries instead of animating.
- Text scales with the system font size; the phase label and remaining time never clip.
- Every core action — log water, start a breathing session, tick a desk routine — is reachable
  one-handed on a phone in portrait.

## Deferred past v1

- Export and import of history.
- Widgets and Quick Settings tiles (log water, start a breath, pause everything).
- Caffeine cutoff and morning-light nudges.
- Alternate-nostril and humming breathing — both need spoken cues to be worth doing.
- Voice-guided sessions and recorded audio.
- Per-practice notification sounds and custom reminder wording.
- Different hours per day of the week — the schedule is a window with a days set, not a
  per-weekday timetable, so Saturday and Sunday cannot carry their own times yet.
- A tablet or foldable layout beyond scaling.
- iOS and desktop builds.
