# Respire design project (Elyx)

This folder is a self-contained Elyx project: the UI design for Respire, kept beside the app module
it describes. Open the folder in Elyx, or run the `elyx` CLI from here. The visual contract lives
in `docs/apps/respire/ui.md`; behaviour lives in `docs/apps/respire/spec.md` and the Compose code
under `apps/respire/src/main/java/com/axondragonscale/respire/ui/`.

## Layout

```text
tokens/          colours (light + dark, incl. scrim), typography, spacing, shape and component sizes
fonts/           bundled OFL faces — Fraunces, DM Sans, DM Mono — with their licences
foundations/     design-system.elyx: cover, colour, typography, shape/motion, app icon
components/      actions/, cards/, guides/, feedback/, objects/, primitives/ — one family per file
  actions/       AdjustButton (44×44 target), BackButton, Button, QuickAdd, SegmentedChoice
                 (three-row pause radio list), Stepper, Switch, TickBox
  cards/         BreathingBand, ChoiceChip, DeskBodyCard (Body reset tile card), EyeBand,
                 HistoryDay, HydrationCard, OptionRow, PermissionRow, ReminderPreview, SettingsRow,
                 StepperRow, TimeField, TimeRow, WaterLogRow, WeekDayRow, WeekPhaseBand, WindCard
  guides/        NavBar, SessionExit, SessionHeader, SillLine, StepDots, SubPageHeader
  feedback/      Banner, EmptyState, Notification, Sheet, Snackbar
  objects/       the Windowsill kit: ObjectGlyph, GlassMeter, Lantern, Lamp, PoseGlyph, PoseFigure,
                 WindowGlyph
  primitives/    ShelfCard, PebbleButton, PebbleTile, StepBead
blocks/          composed sections: hoursCard (Every day default card + week list + variants),
                 weekDayEditor (inline day editor, Use every day reset), rhythmSummary (What this
                 sets, Day / Night / Wind-down), the five practice settings sheets,
                 timePickerSheet (shared 24-hour picker),
                 waterAmountSheet (shared water amount sheet), hydrationLogSheet, techniquePickerSheet,
                 customTechniqueSheet, permissionsCard (two separate cards), permissionsSheet
                 (two separate cards), pauseSheet, discardSheet, clearHistorySheet, deleteDaySheet,
                 exportDataSheet, importDataSheet
screens/         full 412×915 phone frames: Now (screens/today.elyx), Eye breaks, Breathing, Body
                 reset routine (screens/deskRoutine.elyx), Wind-down, History, History day detail,
                 Settings, Schedule editor; onboarding/ for its steps
flows/           seven boards with navigation connections: onboarding, today, sessions, navigation,
                 settings, practiceConfig and notifications
icons/           SVG line glyphs, pose figures, sliders, sun/moon and lamp/ring marks
```

Imports only go downward: `tokens` → `components` → `blocks` → `screens` → `flows`. A component
never imports a screen. Screens may import another screen only to name a connection target; keep
that graph one-way so connection targets stay easy to follow. `foundations` may import tokens only.

## Naming

User-visible copy uses **Now** for the page and tab, **Day / Night** for the two day phases (no
Evening, no taper, no fixed 18:00 seam), **Every day** for the default day hours (08:00 → 00:00
next day) with optional **Custom** per-day overrides, and **Body reset** for the practice
(routines: Neck and shoulders, Wrists and forearms, Jaw release, Stand and move). There is no
per-day Reminders switch, no Rest day and no copy tray. **Eye breaks** is plural everywhere,
including the session title; **Breathing** names the practice, sheet, History label and Now band
heading — the whole band starts a session (no Begin pill), and the Wind-down step is still the
verb `Breathe`. Internal symbol IDs such as `todayScreen`, `deskRoutine`, `deskBodyCard`,
`workRow` and `quietRow` keep their older names where still present; do not rename them unless a
task asks. Calendar words like "today" and "tonight" stay natural in copy.

## Windowsill

Five ordinary objects on a warm windowsill; you tend them, and the room quietly moves from day to
dusk. Each practice has its own instrument, never a shared progress bar:

- **Hydration — Glass shelf**: tall glass with real water fill and meniscus, `Hydration` above a
  fixed two-line DM Mono stats column (total over goal) with the quiet adjust control in the
  title slot only so it never narrows the numbers, pebble quick-adds, Water log sheet; no meta or
  excess line over the goal, and every value/state keeps the same card shape. Custom/Edit log use
  the shared `waterAmountSheet`.
- **Eye breaks — Window band**: arched window glyph, count and next time, six sill beads on a
  hairline.
- **Body reset — Routine tile card**: 2×2 pebble tiles with pose glyphs (`Neck and shoulders`,
  `Wrists`, `Jaw`, `Stand and move`); the next routine carries a small Breath dot.
- **Breathing — Lantern band**: the only BreathSoft band, titled `Breathing`; the whole band is
  the tap target that starts the session, like every other widget (the quiet adjust control
  intercepts its own tap for settings); paper lantern on the right, optional state line
  (`Scheduled 15:00`, `Night until 07:00`, or `Done today · 2 min` in the done-today variant; the
  band stays tappable after a session). No Begin button.
- **Wind-down — Lamp dusk card**: Wash card with lamp on a flat halo, header meta/time, three steps
  on a rail; Done variant dims the lamp and checks the beads. In the runner the Dim the lights tick
  box stays hidden until that step is current, is checked in Complete, and is left empty in
  Partial.
- **Each widget header carries one quiet adjust control** (`AdjustButton`, 44×44 target with a
  36px circle — a deliberate, documented step under 48 so the headers stay calm) that opens that
  practice's own settings sheet over Now (`blocks/*SettingsSheet.elyx`). Its ring centre aligns
  to the title cap-height line (the 44px target sits at the header's start and translates −7px),
  consistently across all five widget headers. One widget, one sheet; Settings stays app-level
  only, and the Schedule editor edits the Every day default day hours and per-day custom overrides
  only — wind-down time and its breathing technique live in the Wind-down sheet. Wind-down has no
  fixed phase: with no explicit time it runs 30 min before each day's own end (23:30 for the
  default 08:00–00:00 day); an explicit chosen time applies on days whose Day window includes it,
  and shorter/other days fall back 30 min before their own end so it never lands in Night; the
  sheet's `Use day-end default` clears the override. Changes in a practice sheet apply
  on tap and close with pinned Done; there is no cue above Done and no redundant footnote
  above Done. Only Eye breaks and Body reset keep a quiet support line (`While Day is on.`);
  Wind-down keeps its short day-end note and every technique grid keeps its pattern and
  intended-for hints, while the locked Body reset reason is the inline row hint
  `20 s · last routine on`. The sheet never logs water or starts a session, and the widget
  stays a status and action surface.

## Shared surfaces and pickers

- **One time picker.** `blocks/timePickerSheet.elyx` is the only 24-hour time picker. Draft fields
  in a flow that commits with Cancel / Set (onboarding Hours, Schedule editor) use the base
  Cancel / Set mode; practice sheet fields apply on tap and use the
  `timePickerSheetWindDown` / `timePickerSheetScheduled` variants with a full-width quiet Done.
  Both share the same DM Mono 32 Light readout, Hour and Minute steppers with the value centred in
  a fixed 72px box between − and + targets and a 478px scroll cap. Draft pickers keep one context
  title per origin (`Monday · starts`, `Monday · ends`, `Monday · ends next day`,
  `Saturday · starts`, `Saturday · ends`) with no support line and no 24-hour note; practice
  variants show their quiet support line. Draft pickers are per-origin overlay states showing the
  originating draft's current time, and Cancel / Set return to that origin (never the pristine
  overview). Do not add a second picker component.
- **One water amount sheet.** `blocks/waterAmountSheet.elyx` is the only amount entry for water:
  base `Log amount` from Now's shelf, plus `Edit log`, `Add water` (History add) and `Edit water`
  (History edit) variants. All use the same big centred DM Mono amount between − / + 48px
  steppers, a primary that names the action (Log 300 ml / Save change / Add water / Save) and
  quiet Cancel. Base and Edit log carry title, amount and actions only, with no range/step note
  and no subtitle; the History variants keep their one contextual date line (`For Thu 12.`,
  `Thu 12 at 11:05.`). Do not add a parallel amount sheet.
- **Water log sheet and one water log row.** `components/cards/waterLogRow.elyx` is the one logged
  glass row, shared by `blocks/hydrationLogSheet.elyx` and History day detail: time (13 DM Mono
  InkMuted) then amount (20/26 Medium DM Mono Ink), with 48×48 `Edit` and quiet `Delete` actions
  separated by an 8px gap. The sheet carries the base four-log list (quiet support `1.4 L of 2.0 L
  · four logs.`) and an empty variant whose list gives way to one plain line `No water logged yet.`
  with no explanation and no zeroes; its title is `Water log`, Done is pinned, and no note sits
  above Done.
- **Permissions are one component family in two separate cards.** `PermissionRow` (off/on/blocked)
  is shared by onboarding and the permissions sheet, with state-aware reasons: Notifications Off
  "Lets reminders appear on screen. Without it, reminders are scheduled but none appear." and On
  "Reminders can appear on screen."; Alarms and reminders Not granted "Delivers reminders on time.
  Without it, reminders may arrive a few minutes late." and Granted "Reminders arrive on time."
  Never show "Without it" copy beside an On/Granted tag. `blocks/permissionsCard.elyx` lays out
  `notifCard` and `alarmsCard` as two separate flat cards (the Alarms card carries its
  special-access note when not granted) with `footerNote` below both; `blocks/permissionsSheet.elyx`
  wraps the same two cards with a primary `allow` and quiet `done`. Variants keep their names: card base plus
  `permissionsCardNotificationsOn`, `permissionsCardReady`, `permissionsCardBlocked`; sheet base
  plus `NotificationsOn`, `Blocked`, `NotificationsOff`, `Ready`. Now wires both-off,
  notifications-on, blocked and ready; Settings wires ready, notifications-off and
  notifications-on. Every Settings permission row opens the sheet in every state.
- **Weekly timetable is one shared card.** `blocks/hoursCard.elyx` is the shared rhythm card: a
  prominent **Every day** default card (Wash tile: `Every day`, `Default`, `Day starts` / `Day
  ends` fields, `next day` qualifier when needed, quiet `Applies to every day without a custom
  time.` line), then seven day rows (`WeekDayRow` default/custom, `WeekPhaseBand` with Day and
  Night only) and `blocks/rhythmSummary.elyx` for `What this sets` (Day, Night, Wind-down; no
  Evening). Inherited rows read muted times with `Default`; custom days read Ink times with
  SemiBold `Custom` and the custom band. Tapping a day expands that same Wash tile in place
  (`weekDayRowInPlaceOpen` / `weekDayRowInPlaceCustomOpen` with Breath border, SemiBold Breath day
  name and 2px underline, turned chevron), with no repeated day title inside the editor and the
  default card stepping aside while a day is open. The editor (`blocks/weekDayEditor.elyx`) shows
  `Using default` or SemiBold `Custom time`, stacked Day starts / Day ends fields, and a quiet
  `Use every day` reset on a custom day; changing a field on an inherited day makes it custom.
  There is no Reminders switch, no Rest word, no copy tray and no `DayToggle`. Only one day is open
  at a time, and tapping the open row collapses it. Notes carry the quiet pointer `Wind-down 23:30
  · change on Now.` in onboarding and `Wind-down is set on Now.` in the Schedule editor. Removed
  layers: `remindersRow`, `copyTray`, `copyAction`, `restTag`, `stateTag` now reads
  `Default`/`Custom`; `hoursCard` has no `headerHint`; onboarding Hours has no subtitle; the time
  picker hides its `support` layer in draft mode and has no `body.note` line under the steppers.
  Onboarding Hours and the Schedule editor both use it. Settings→About adds Developer and GitHub
  rows; there is no Schedule saved pill or Unsaved changes cue anywhere.
- **Notification content is platform-agnostic.** `components/feedback/notification.elyx`
  `practiceNotification` (and its five practice variants plus the Eye breaks second line) is the
  Android RemoteViews content only: reminder line(s) and the 48px action row. It has no card fill,
  border, corner radius, app-name/time eyebrow or glyph header, because the system owns the
  notification container, app identity/small icon, clock and expand affordance. `systemNotification`
  and its variants are clearly labelled preview-only wrappers that simulate the Android shell for
  `flows/notifications.elyx` and the gallery; keep the content clean inside them. Onboarding's
  `ReminderPreview` is likewise a static picture of the whole system notification.
- **Sessions centre their stage and share one exit model.** Every session screen keeps
  `SessionHeader` top-left, wraps its instrument in a `stage` frame (`min-height` fills the space
  to the pinned bar, stack `justify-content: center`, auto height) so the stage is centred between
  header and bottom bar and scrolls at 1.3× type instead of clipping, and carries a quiet
  top-right `SessionExit`: `Not now` (Eye breaks), `Cancel` (Breathing, Body reset), `Not tonight`
  (Wind-down), which cancels without recording. Bottom actions progress, finish and record
  (`Done`, `End session`, `Next step`, `Skip this step`). Result screens (Breathing Complete /
  Ended, Wind-down Complete / Partial) hide the top-right exit and leave via `Done`. System Back
  mirrors cancel on active screens and Done on result screens; no confirm dialogs. Eye breaks
  finishes at 20s or via Done (no tap-anywhere note). Breathing shows a true phase countdown
  (`Inhale · 4 s`, Coherent one decimal) separate from the big session timer, with folio
  `Session remaining · cycle N of 6` (no repeated time); the lantern grows min→max on inhale,
  stays max on hold, shrinks max→min on exhale, and reduced motion snaps Inhale/Hold to max and
  Exhale to min. Body reset has no Complete state: the last step records once and exits straight
  to Now; Cancel leaves without recording. Wind-down's `Not tonight` uses the same `SessionExit`.
- **Data export and import live in sheets too.** `blocks/exportDataSheet.elyx` and
  `blocks/importDataSheet.elyx` carry the info, transient, confirm, success-return and error states;
  Settings wires them, with outcome connections on the transient states and picker-cancel
  connections back to Settings. Pills (`Export saved`, `Data imported`) sit beside `DATA` in the
  fixed-height header row.
- **Scrims are tokens.** Draw an overlay scrim as a full-bleed frame filled with
  `colors.colors.scrim` at opacity 1; never use an ink fill with layer opacity (it turns into a
  light veil in dark mode). Never fade a card to communicate Night or pause — use copy and
  state lines at full contrast.

- **Settings and Schedule surfaces.** Settings rows are all the same 56px height (55px content +
  1px rule), including the Sound and Vibration switch rows — keep the switch centered with no
  extra padding or min-height. Schedule summary row shows default + custom override lines and no
  Reminders-days line; there is no Schedule saved pill beside `SCHEDULE`. About card rows:
  Version `1.0.0`, Developer `Ronak Harkhani` (non-clickable), GitHub `AxonDragonScale` with quiet
  chevron opening `https://github.com/AxonDragonScale`; privacy note below. Debug builds show a
  `DEV TOOLS` section with one `Dev Tools` row after About/privacy; the design has no debug entry.
  The Schedule editor has no `Unsaved changes` cue above Save; Back with unsaved edits still opens
  the per-draft discard sheet.

## Rules for this project

- **Light and dark come from tokens.** `tokens/colors.elyx` holds the nine app colour roles —
  `ground`, `surface`, `ink`, `inkMuted`, `rule`, `ruleStrong`, `breath`, `breathSoft`, `wash` —
  plus the paper lantern's two object tones (`paper`: Surface `#FAF6ED` in light, raised `#2A241D`
  in dark; `paperRib`: `#D2CBBF` light, `#6B6052` dark), the theme-aware overlay `scrim` (ink at
  35% in light as `#27231D59`, ground at 65% in dark as `#171411A6`) and the board-only `canvas`
  colour, and imports the dark derivation in `tokens/colors-dark.elyx`
  (`@context(appearance=dark)`). Draw a scrim as a full-bleed layer with
  `fill: colors.colors.scrim` at opacity 1. `canvas` is never used inside a screen or component. Do
  not put raw colours in components or screens. `foundations/design-system.elyx` is the one place
  that prints both palettes, the scrim row, the contrast table and the hex strings for reference.
  `ruleStrong` is the neutral for state marks and interactive control outlines on Ground, Surface,
  Wash and BreathSoft (dark `#8C8170`); it is never an accent.
- **One accent, no red.** `breath` marks water fill and meniscus, the active breathing lantern, the
  current step bead, the eye-break far point and remaining beads, the On / Granted permission tag
  text and outline, the primary action and the active nav/active state. Nothing else takes colour;
  no red token, no red for a missed reminder or error — errors and warnings are ink and words.
- **Flat paper surfaces.** Cards are 28px with a 1px Rule border, inner elements 18px, interactive
  controls outlined in RuleStrong, buttons and chips fully round pills. 20px side margins, 16px
  card padding, 12px gap between cards. No gradients, blur, elevation or drop shadows — use tonal
  planes (`surface`, `wash`, `breathSoft`) and borders.
- **Type.** Fraunces for mastheads (34/38 Regular), practice titles (26/30 Medium) and titles
  (20/26 Medium); DM Sans for body/UI (15/22; SemiBold for strong, labels 12/16 SemiBold caps
  +0.06em, meta 13/18, micro 12/16); DM Mono for numbers, timers, totals and data (clock 32/36
  Light, timer 52/56 Light, water total 40/44 Light, data 13/18; tabular figures). The faces live
  in `fonts/`; keep the files there when editing.
- **Motion.** Damped settle 240–280ms `cubic-bezier(0.22, 0, 0, 1)`; no bounce, spring or
  celebration. Cards rise 4dp and fade on entry. The breathing lantern is the only continuous
  motion (swells on inhale, holds, settles on exhale; reduced motion snaps between the three fixed
  sizes in `Lantern`); eye beads retire one per second; pose changes crossfade; the lamp dims by a
  neutral crossfade. Haptics at phase/step boundaries and one soft confirm at completion.
- **Compose, don’t redraw.** Screens and blocks instantiate `components/`; components instantiate
  smaller components. A reusable visual lives in one source file only. Variants hold visual states
  (active tab, switch on/off, breath phase, card done states, banner action); instance overrides
  hold copy and numbers. No screen-local copy of a shared mark.
- **Large type.** The Elyx frames and previews here are drawn at 1.0× system font size. The
  Compose app adds the responsive rules at larger scales — stacked crowded rows, 2×2 quick-adds
  and single-column Body reset tiles, wrapped technique grids, pinned sheet actions over a
  weighted scrollable body, fitted single-line numbers/folios, and tightened lantern/eye panels
  in sessions — documented in `docs/apps/respire/ui.md` § Large type and responsive layout. Keep
  previews at the 1.0× geometry; do not add separate large-type frames to this project.
- **Copy lives on the instance.** Keep sample copy consistent with `docs/apps/respire/ui.md` and
  `spec.md`: what to do now, never what was missed; no scores, streaks, exclamation marks, “just”
  or medical claims. Lantern size is phase, never progress; only the glass shows a real amount.
  Permission state tags are `On` / `Granted` / `Off` / `Not granted`; the compact Now banner
  action is intentionally `Turn on` while onboarding/sheet buttons name the permission (`Allow
  notifications`, `Allow alarms and reminders`). Settings switch rows read label + state by thumb/track only.
- **Connections live on the action.** A screen button names its destination screen in
  `connections`; flow files only place the screen instances and set `file { draw-connections: .true }`.
  Tapping the open day row collapses it back to its week overview where a collapsed sample exists
  (default-day edit and full-day edge edit in onboarding; inherited day edit and custom Saturday
  draft in the Schedule editor). Pickers are contextual: they open over the draft that invoked
  them and return to that exact draft, so default, custom and edge contexts never borrow each
  other's sample. There are no copy trays.
  Overlays are states of the screen they cover (Now's pause, permissions and practice settings
  sheets, the Schedule editor's discard sheet, History day detail's add/edit/delete sheets,
  Settings' permission/clear/export/import sheets), not separate screens. Outcome-dependent
  transitions without a button (the transient exporting and reading states) and picker-cancel
  returns are connections on those source layers too. Every actionable row/button has a real
  destination or is intentionally inert (e.g. Back faded on the first body reset step).
- **Sub-pages outside the nav.** Sessions, the Schedule editor and History day detail are
  full-screen pages outside the tab bar. Sessions center their stage between the top-left header
  and the pinned bottom action bar (12px top air, 24px bottom safe area), keeping an auto-height
  min-height stage and scroll fallback at larger type. The Schedule editor opens from Settings'
  Schedule row, uses `SubPageHeader` at the top and a pinned Save bar at the bottom with no
  unsaved cue; Back with unsaved edits opens its per-draft discard sheet, and Back or Save
  returns to Settings with the Settings tab active. History day detail uses
  `SubPageHeader` back to History.
- **Docs on the canvas:** each top-level screen, component base and foundation section carries a
  short `doc:` (five lines or fewer) saying which state or role it shows. Don’t add heading text
  layers around a screen; its name and `doc:` are the heading.
- **Leave room between canvas items.** Flow boards keep at least 208px gutters between 412×915
  screens (620px column pitch; rows use 1123px pitch, giving 208px between 915-tall frames); keep
  300px clear when the right-hand item has a `doc:`. There are seven flow boards: onboarding,
  today, sessions, navigation, settings, practiceConfig and notifications. Place rows sensibly by
  group and keep all states for a board on that board.
- **Dark previews:** add `@with-context(appearance=dark)` to a top-level copy or render with
  `elyx render --context appearance=dark`. Do not duplicate every screen just for dark; dark
  previews are top-level in screen files (a flow board cannot apply context to nested copies).
- **Previews:** canonical rendered PNGs live in root `respire-previews/` (grouped numbered names +
  `gallery.html`), generated from this source at 1×. `respire-previews-v1/` is the archived v1
  before/after reference; old intermediate preview folders are not kept.

## Checks

```bash
elyx diagnostics                            # whole project; resolve every new warning
elyx normalize -w path/to/file.elyx         # format in place
elyx render screens/today.elyx --ref todayScreen --no-annotations -o /tmp/now.png
elyx render flows/onboarding.elyx -o /tmp/onboarding.png
```

Renders are for review only: write them to a temp directory, never into this project. Canonical
preview renders live only in root `respire-previews/`. Fonts: the desktop CLI picks up the three
families from the system font book; `fonts/` is the canonical copy and the font include for the
app. Install `fonts/*.ttf` locally (Font Book on macOS) before rendering on a fresh machine.
