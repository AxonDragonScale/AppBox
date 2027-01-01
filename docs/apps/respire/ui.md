---
title: "Respire UI — system and screens"
status: in-progress
summary: "Respire's Windowsill visual contract: five ordinary objects on a warm windowsill, tokens, the small component kit, and what each screen holds including the week-list timetable editor, Now banners, History rows and Data export/import sheets."
read_when: "Deciding how a Respire surface looks or reads before building it."
---

> Context: [Main](../../context.md) > [Respire](./spec.md) > UI

# Respire UI

Behaviour is in [the spec](./spec.md). This doc is the visual contract at a high level — the
system every surface shares, then what each screen holds. Exact sizes, spacing and copy land with
the build; this is the direction, not the pixel list.

Design source: [`apps/respire/design`](../../../apps/respire/design) — a self-contained Elyx
project, with conventions and checks in [`AGENTS.md`](../../../apps/respire/design/AGENTS.md).
It holds `tokens/`, the visible `foundations/design-system.elyx` board, `components/` in six
families (actions, cards, guides, feedback, objects, primitives), composed `blocks/` (settings
sheets, shared pickers, permissions cards and sheet, pause sheet, discard sheet, hours card,
week day editor, rhythm summary, water log and amount sheets, export/import sheets, clear-history
and delete-day sheets), one screen family per file under `screens/` (including
`screens/onboarding/` and the Schedule editor and History day detail sub-page), seven
connection-wired boards under `flows/` (onboarding, today, sessions, navigation, settings,
practiceConfig, notifications), and the bundled OFL faces under `fonts/`. Canonical rendered
previews are in root `respire-previews/` with `gallery.html`; `respire-previews-v1/` is the
archived v1 reference. When the design and the app disagree, the Elyx project is fixed first,
then this doc, then the code.

The current direction is **Windowsill**: five ordinary objects on a warm windowsill; you tend them,
and the room quietly moves from day to dusk. The five practices are a glass on the shelf, a window,
a Body reset routine tile card, a paper lantern, and a dusk lamp. User-visible naming is **Now**
(the page and tab), phases **Day / Night** (two phases only; no Evening, no taper, no fixed 18:00
seam), the **Every day** default day hours with optional per-day custom overrides, and **Body
reset**. There is no per-day Reminders switch, no Rest day and no copy tray. Internal symbol names
kept their earlier IDs (`todayScreen`, `deskRoutine`, `deskBodyCard`, `workRow`, `quietRow` where
still present).

## Variables and components

- **One `colors` token group, with a `Dark` alternative on the `appearance` axis.** Nine roles:
  `ground`, `surface`, `ink`, `inkMuted`, `rule`, `ruleStrong`, `breath`, `breathSoft` and one
  neutral `wash` (dusk card, lantern caps, sills, window arch). The paper lantern adds two object
  tones — `paper` (Surface `#FAF6ED` in light, raised `#2A241D` in dark) and `paperRib` (`#D2CBBF`
  / `#6B6052`) — so its body reads as a raised paper object in dark while light stays unchanged.
  In addition, a theme-aware `scrim`
  overlay token carries its own alpha as 8-digit hex — `#27231D59` (ink at 35%) in light and
  `#171411A6` (ground at 65%) in dark — and a board-only `canvas` background (`#E2D7C6` /
  `#0F0D0A`). `ruleStrong` is the neutral for interactive control outlines and state marks on
  Ground, Surface, Wash and BreathSoft, never an accent; dark `ruleStrong` is `#8C8170`. Light
  values are the context-free defaults; `tokens/colors-dark.elyx` derives the Dark group and is
  registered on the source with `@variants`. `canvas` is never used inside a screen or component.
  Every colour in every screen, component and block resolves through these tokens; a dark screen
  is the same composition with `@with-context(appearance=dark)`, so changing a token changes both
  themes at once. Stock Material surfaces also take the same palette, never a default Material
  container colour.
- **Screens are composed from instances** — shelf cards, glass meter, window glyph, pose tiles,
  lantern, lamp, buttons, banners, permission rows with state tags, the week day rows with their
  phase ribbons, the inline day editor and time fields, the quiet adjust
  control, stepper, choice chips, stepper and time rows, shared `WaterLogRow` entries, sheet
  switch/value rows, reminder preview, settings rows (value, switch, chevron and summary entry),
  back control and sub-page header, history days, the nav bar, sheets and their controls. Editing a master updates every
  screen that uses it. Only layout wrappers, bespoke copy blocks and one-off marks (wind-down step
  rows, onboarding positioning) stay as plain frames.
- **Copy and numbers are per-instance overrides.** Visual states are variants on the component
  (`ShelfCard` surface/wash/breath, `GlassMeter` level, `Lantern` phase, `StepBead` later/current/
  done, `TickBox` empty/checked, `PermissionRow` off/on/blocked,
  `ChoiceChip` unselected/selected, `WeekDayRow` default/custom plus open and flat in-place open
  rows, `WeekPhaseBand` default/custom/early-end/past-midnight/full-day, `TimeField`
  base/next-day, `OptionRow` switch-off/switch-on/value-chevron/switch-locked, `SegmentedChoice`
  1 hour/Tonight/Until I resume as a three-row radio list, `PauseSheet` Tonight/Until I resume,
  `Settings` notifications-off/exact-alarms-off/dark/export/import states, `Banner`
  permission/Do Not Disturb/compact, `Snackbar` status/action, `NavBar` active tab,
  `HydrationCard` base/complete/over, `EyeBand` base/done, `BreathingBand` base/done,
  `WindCard` base/done, `Notification` platform-agnostic practice content plus preview-only
  `systemNotification` shell variants, `HistoryDay` recorded/blank, `Now` notifications/do-not-disturb/paused/
  overlays/late-day/night/complete/over-goal/multi-banner/etc. (complete and over-goal use
  `BreathingBand`'s done state), `BreathingSettingsSheet`
  scheduled/custom, `HoursCard` base/Monday/custom/custom-open/full-day/early-end/edge variants,
  `Schedule` overview/day-edit/custom/edge/discard/dark). Instances override the text they
  carry. Component docs carry the default state; screens carry the real copy.
- **Files are grouped by role.** `tokens/` → `foundations/design-system.elyx` → `components/` →
  `blocks/` → `screens/` → `flows/`. Screens are the 412×915 phone frames; `flows/` wires the
  seven boards (onboarding, Now's states, sessions, the three nav destinations and History day
  detail, the Settings → Schedule loop and Data export/import, Now → practice settings, and the
  notifications) with connections. The object kit lives in `components/objects/` and the shared
  primitives in `components/primitives/`.
- **One shared picker and one shared amount sheet.** `blocks/timePickerSheet.elyx` is the only
  24-hour time picker: draft fields (onboarding Hours, Schedule editor) commit with Cancel / Set,
  while apply-on-tap practice fields (Wind-down time, scheduled Breathing time) are variants with
  the same readout, number-centred steppers and quiet Done; draft pickers show one context title
  per origin (`Every day · starts`, `Every day · ends next day`, `Monday · starts`, `Monday · ends
  next day`, `Saturday · starts`, `Saturday · ends next day`) with no support line or 24-hour
  note. `blocks/waterAmountSheet.elyx` is the only water amount sheet: `Log amount`,
  `Edit log`, `Add water` for a History day and `Edit water` on a History day are variants of one
  big centred amount stepper.

## The idea

Five ordinary objects on a warm windowsill; you tend them, and the room quietly moves from day to
dusk. Rest, not a dashboard being checked.

- **Most of the screen is empty.** One object per practice; each object has its own instrument,
  never a shared progress bar.
- **One accent colour, and it means "breath is moving or this is active".** `breath` marks water
  fill and its meniscus, the active breathing lantern, the current step bead, the primary action
  and the active nav. Everything else is ink on warm paper planes.
- **Flat paper surfaces.** Cards are told apart by 1px rule borders and tonal planes (`surface`,
  `wash`, `breathSoft`) — no gradients, blur, elevation or drop shadows.
- **Built from circles, capsules, arches and soft ellipses.** Glass, window, tiles, lantern, lamp.
  Nothing looks like a medical device.
- **The screen is not the point.** Sessions survive being looked away from: haptics, copy and a
  single quiet instrument carry the meaning without demanding a stare.
- **No red token, no alarm colour.** A missed reminder is neutral ink and words, never red. Errors
  and warnings are ink and plain words too; the only accent remains `breath`.

## Theme

Light and dark, following the system. Two palettes, one accent, nine roles plus the theme-aware
`scrim` and board-only `canvas`.

| Role | Light | Dark |
|---|---|---|
| Ground | `#EFE7DA` warm paper | `#171411` deep umber |
| Surface (cards, sheets) | `#FAF6ED` cream | `#221E19` |
| Ink | `#27231D` | `#F0E8DA` |
| InkMuted | `#635B4F` | `#A89E8C` |
| Rule | `#DCD1BF` | `#39332A` |
| RuleStrong (control outlines, state marks) | `#877C6A` | `#8C8170` |
| Accent — Breath | `#2C655D` | `#83C9B7` |
| BreathSoft (breathing band, water fill, current step bead, next eye bead, On / Granted tag, preview ghost pills) | `#D9E6DD` | `#1A3833` |
| Wash (neutral wash plane: dusk card, lantern caps, sills, window arch, eye-break land) | `#E7DDCC` | `#2A241D` |
| Paper (paper lantern body) | `#FAF6ED` (same as Surface) | `#2A241D` (raised paper) |
| Paper rib (paper lantern ribs) | `#D2CBBF` (old 35% RuleStrong on Surface) | `#6B6052` |
| Scrim (sheet overlays, 8-digit alpha) | `#27231D59` (ink 35%) | `#171411A6` (ground 65%) |
| Canvas (board only) | `#E2D7C6` | `#0F0D0A` |

- **Breath** is used only for water fill and its 2px meniscus, the active breathing lantern, the
  current step bead, the eye-break far point and remaining eye beads, the On / Granted permission
  tag text and outline, the primary action and the active nav/active state. Never as decoration,
  never for a headline.
- **RuleStrong** is the neutral for interactive control outlines (pebbles, tiles, switches, tick
  box, choice pills, quiet buttons, day rows/toggles, time fields) and state marks on
  Surface/Wash/Ground/BreathSoft (empty step rings, eye-break retirement rings, eye-band sill
  beads). It is never an accent.
- **Scrim** is drawn as a full-bleed layer filled with `colors.colors.scrim` at opacity 1 — never
  an `ink` fill with layer opacity, which turns into a light veil in dark mode. In light it is a
  35% ink veil; in dark a 65% ground veil.
- `canvas` is board-only and never appears inside a screen or component.
- One accent, no secondary colours, no red token. Done, skipped and missed are ink at strengths or
  text words, not different hues; errors and warnings are ink and words; state is never colour
  alone.
- Numerals are tabular everywhere a number changes on screen (water total, timers, counts, data
  lines).

## Typography

Three open-source faces, bundled with their OFL licences in `apps/respire/design/fonts/`:
**Fraunces** for display and titles, **DM Sans** for body and UI, **DM Mono** for numbers, timers
and metadata. The foundations board's Typography section shows every specimen with its face, size,
weight and line height.

| Style | Face | Use |
|---|---|---|
| Masthead — 34 / 38 Regular | Fraunces | `Respire`, screen headings, onboarding headings, breathing phase word |
| Practice title — 26 / 30 Medium | Fraunces | Card titles, session titles, onboarding hero line, sheet titles |
| Title — 20 / 26 Medium | Fraunces | Small headings: empty-state title |
| Title · mono — 20 / 26 Medium, tabular | DM Mono | Water-log row amounts and the Wind-down sheet's `TimeRow` |
| Clock — 32 / 36 Light, tabular | DM Mono | Time values in Hours fields and the 24-hour time picker |
| Water total — 40 / 44 Light, tabular | DM Mono | Now's hydration total; big amount sheet value |
| Timer — 52 / 56 Light, tabular | DM Mono | Session countdowns |
| Body — 15 / 22 Regular, SemiBold for strong | DM Sans | Instructions, reminders, row labels, buttons |
| Meta — 13 / 18 Regular or Medium | DM Sans | Phase sill line, secondary labels, compact tile labels, history practice labels |
| Label — 12 / 16 SemiBold caps, +0.06em | DM Sans | Eyebrows, section headings, session caps |
| Micro — 12 / 16 Regular | DM Sans | Reasons, notes, captions, quiet asides |
| Data — 13 / 18 Regular, tabular | DM Mono | Counts, next times, history values, timer folio |

- The Wind-down card title uses **Practice title** (26 / 30 Medium Fraunces), not Title. The
  shared `WaterLogRow` pairs a 13 / 18 DM Mono time in InkMuted with a 20 / 26 Medium DM Mono
  amount in Ink and 13 / 18 SemiBold DM Sans `Edit` / quiet `Delete` actions; the Wind-down
  sheet's `TimeRow` uses the same Title · mono 20 / 26 Medium. Inline `TimeField` values and the
  picker readout use Clock 32 / 36 Light. The foundations board prints all three specimens
  (Title · mono, Clock and Water log row).
- The lantern carries the breathing rhythm; the phase word is in Fraunces, the timer in DM Mono,
  and cycle info is a small DM Mono folio.
- **Typography floor:** no designed text is set below 12. Labels and micro sit at 12 / 16; body is
  15 / 22. Every style scales with the system font size; cards, stacks and text boxes hug or grow
  with their content and never clip. Timers and large totals may scale down only as a whole,
  never truncate; single-line fitted slots (counts, folios, history metrics, file names, the
  header wordmark, stepper values) step down when they would otherwise wrap or truncate, with
  explicit fallback floors (8–12sp; Now quick-adds keep a 12sp floor). At extreme scales the
  fitted floor is the last resort, never a mid-token break. The hydration card's title, total and
  goal each occupy a dedicated single line that auto-fits down rather than wrapping, so every
  value and state keeps the same two-line stats and card shape at larger system type.

## Large type and responsive layout

Everything lays out against the system font scale; no fixed-height text box clips. Thresholds are
evaluated from `LocalDensity.fontScale` and change layout only, never copy.

- **Buttons and actions grow.** `PrimaryButton`, `QuietButton`, `ChoiceChip`, `PebbleButton`,
  `PebbleTile`, `QuietTextAction` and `SessionExit` use `heightIn(min = 48.dp)` plus vertical
  padding instead of a fixed 48dp height, so a wrapped label grows the pill. Row pairs (`Back` /
  `Next step`, `Cancel` / `Set`, `Add` actions) use `IntrinsicSize.Min` with `fillMaxHeight` so
  both buttons share the taller height. `Banner`, `Snackbar`, `EmptyState` and the
  Custom-technique `PhaseActionRow` keep a 48dp-minimum action target that grows with its label;
  the reminder preview's ghost pills sit in a `FlowRow` and wrap as pill units.
- **Stepper values fit, labels stack.** `Stepper` values are single-line and auto-size down (12sp
  floor) inside a `widthIn(min = 96.dp)` column; the water-amount sheet lets the value take the
  remaining width (`valueWidth = null`), and the time picker keeps a 72dp minimum per Hour/Minute.
  `StepperRow` stays label-left/stepper-right below 1.3× and stacks the label above a centred
  stepper at ≥1.3×, with the Rule hairline under both.
- **Water log rows stack below the amount.** `WaterLogRow` shows time + amount on the first line
  (amount auto-fits, 12sp floor) and right-aligned `Edit` / `Delete` actions below from ≥1.3×;
  below 1.3× the actions sit on the same line at the right. Both layouts keep 48dp action
  targets.
- **Sheets pin actions over a weighted scrollable body.** `Sheet` gives its body
  `weight(1f, fill = false)` and a `heightIn(max = 478.dp)` (Breathing 516dp) vertical scroll, so
  the pinned actions (Done / Cancel / Set / primary) stay visible while content scrolls.
  `SheetOverlay` adds `statusBarsPadding()`, `navigationBarsPadding()` and `imePadding()` around
  the 20dp-padded, 372dp-max sheet, so a sheet grows upward at large type and never crosses the
  status bar, nav bar or IME. `TechniqueGrid` switches to one column at ≥1.3×; Breathing's
  duration chips become a 2×2 grid and its scheduled `TIME` / `TECHNIQUE` fields stack full-width
  at ≥1.3×.
- **Rows stack their trailing value/tag when it would crowd the label.** `SettingsRow` value
  rows (value, optional chevron, no custom trailing) move the value and chevron below the label
  at ≥1.4×; switch and summary rows keep their layout and grow in height. `PermissionRow` moves
  its state tag below the label at ≥1.5×; `OptionRowValue` moves its value and chevron below the
  label at ≥1.5× while `OptionRowSwitch` keeps the switch at the right with the label and hint
  wrapping. `TimeField` (day editor) stacks label + `next day` above the time and chevron at
  ≥2.0×. Import-confirm count lines (`Recorded days` / `Water log` / `Practice history` /
  `Settings`) stack label over value at ≥1.4×.
- **Now cards.** Hydration's title, total and goal are single-line fitted columns; quick-adds stay
  in one 4-across row up to 1.15× and become a 2×2 grid above 1.15×, with 12sp-floor single-line
  labels that fall back to wrapping only if a label still overflows. Body reset tiles stay 2×2
  below 1.5× and become a single column of full-width tiles at ≥1.5×. The eye-break bead rail
  draws one bead per scheduled slot and scales bead radius down to `min(5dp, spacing/2)` so dense
  days never overlap. The Breathing band's lantern keeps its aspect ratio and is capped by
  available height and width (`widthIn(max = 240dp * scale).aspectRatio(240f/252f)`), centred in
  its slot.
- **Week rows.** `WeekDayRow` stacks its DM Mono range line below the day name/status/chevron
  above 1.1× and keeps the inline row at 1.0×; the range uses fitted text. `WeekDayEditor`'s
  `Use every day` action fits on one line (10sp floor).
- **Sessions.** `SessionScaffold` measures the exit label and reserves its width plus 16dp on the
  header row; the top-right exit sits on a Ground mask so scrolled content never paints under it.
  It measures the actual header height and derives the stage minimum from the remaining viewport
  (20dp top air, 12dp bottom air), so the stage centres without forcing a false scroll; the
  column still scrolls when larger type outgrows the viewport. Shared `PhaseRow` keeps the
  `· x s` countdown atomic (wrapping as a unit), `SessionTimer` is a single-line 28sp-floor
  auto-fit, and `SessionFolio` is a single-line 10sp-floor auto-fit (`Session remaining · cycle
  1 of 6`, `Breathe remaining · cycle 1 of 6`). The shared Breath timeline (`BreathTimeline.kt`)
  owns the dual-timer snapshot, cycle/phase calculation and `durationLabel` (`2 min` / `10 s`).
  Wind-down's closing tick box is full-strength but non-clickable (checked in Complete, empty in
  Partial); the body-reset bead rail spaces beads and 22dp hairline links by 10dp, centred. While
  a session ViewModel loads, content and bottom actions are withheld (Body reset shows its
  title; Breathing and Wind-down show the bare scaffold with the quiet exit) so no placeholder
  timer or phase flashes. The lantern stage boxes tighten from 252dp to 180dp at ≥1.3× and 160dp
  at ≥1.5×, and the lantern scales proportionally to fit; at ≥1.4× the eye window shortens from
  336dp to 240dp so the countdown stays in the first viewport. The eye-break window's 20 beads
  and stroke scale with its width, and its far point scales with the panel.
- **History.** History metric rows use fitted single-line label (9sp floor) and value (8sp floor)
  with the label column weighted 1.3; units and ratios use NBSP so they never orphan (`4.55 of
  2.0 L`, `6 min`). Day-detail water rows share `WaterLogRow`.
- **Everywhere:** recurring units (`250 ml`, `2.0 L`, `next day`) and schedule ranges use NBSP in
  the model/formatters so they stay together at line breaks; schedule summary lines in Settings
  and every model-derived range carry it.
- **Deliberate fallbacks.** `Banner` and `Snackbar` keep their action beside the message at every
  scale (at 2.0× it can wrap inside its pill or squeeze the message column rather than stacking
  below). Above 2.0× the stacking rules already apply; long lines wrap inside grown containers,
  sheets/columns scroll, and fitted single-line slots bottom out at their 8–12sp floors rather
  than clipping.

## Shape, surface and layout

- **Shape:** cards 28px radius, inner elements 18px, buttons, chips and pebble tiles fully round
  (pills), circles for beads and halos. Interactive controls (buttons, pebbles, tiles, switches,
  tick box, choice pills, day rows/toggles, time fields) use `ruleStrong` outlines; hairlines and
  decorative card borders use `rule`. Objects are built from circles, capsules, arches, soft
  ellipses and line figures.
- **Flat surfaces:** cards are 28px with a 1px `rule` border and a flat tonal plane — `surface`,
  `wash` for wind-down; the only BreathSoft card is the breathing band, with smaller BreathSoft
  fills on water, the current step bead, the eye-band next bead, the On / Granted permission tag
  and reminder-preview ghost pills. No gradients, blur, elevation or drop shadows. An optional
  subtle inner top lip may suggest paper edge.
- **Spacing:** 4-point scale; 20px side margins on a 412px screen, 372px content, 16px card
  padding, 12px gap between cards.
- **Phone-first:** one column. Portrait is the tuned case; larger screens centre the same column
  with more air, not a second column.
- Three destinations on the top-level nav: **Now**, **History**, **Settings**. Bottom nav sits on
  ground with a hairline top rule, plain labels and a short Breath underline under the active tab.
- Sessions are full-screen and outside the nav: Eye breaks, Breathing, Body reset routine,
  Wind-down. Back or Done leaves one; nothing else is reachable while it runs. Every session keeps
  its `SessionHeader` top-left (reserving the measured exit width plus 16dp, with the quiet exit on
  a Ground mask) and centres its stage in the space between the header and the pinned bottom action
  bar (which keeps **24px of bottom safe area** above the gesture inset); the stage uses an
  auto-height minimum, tightens its lantern/eye panels at ≥1.3×/≥1.4×, and the column scrolls when
  larger type still outgrows the viewport, so nothing clips. History day detail and the Schedule
  editor are full-screen sub-pages outside the nav, with Back to their parent (History or
  Settings).
- The Schedule editor is a full-screen sub-page outside the nav, pushed from Settings' Schedule
  row: a sub-page header with a 48dp back control and the Fraunces title, a scrollable column, and
  a pinned bottom bar with one primary Save. It edits the weekly day timetable and Reminders only;
  Wind-down time and its breathing technique live in the Wind-down widget on Now. Returning from it
  lands on Settings with the Settings tab active.
- Sheets for choices, sub-pages, Data and practice settings (pause-all, permissions, Discard
  changes?, Clear all history?, Export data, Import data, and one settings sheet per Now widget)
  share one full-bleed `colors.scrim` overlay and one bottom sheet area (20px padding, 372dp max,
  inside status/nav/IME insets; body scrolls under a weighted cap with actions pinned). Cards for
  practice instruments on Now.
- Each Now widget header carries one quiet 44dp adjust control — a 44×44 touch target holding a
  36px Ground circle outlined in RuleStrong with a neutral 18px sliders glyph. The 44dp target is
  a deliberate, documented step below the 48dp guideline so the five headers stay calm; it is
  still comfortably tappable and never the widget's primary action. Its ring centre aligns to the
  title cap-height line (the 44px target sits at the header's start and translates −7px),
  consistently across all five widget headers. It sits in the header row, apart from the widget's
  action (quick-adds, tiles, tapping the breathing band, the wind-down steps), and never turns a widget into a control panel. It
  opens that practice's own settings sheet.
- Status and navigation bars are transparent; icons follow the theme. Nineteen SVG line icons live
  in `icons/`: adjust sliders, back/forward chevrons, clock, the day and moon marks, plus/minus,
  check, lamp, the five object glyphs (glass, window, lantern, lamp, figure) and the four pose
  figures (neck, wrists, jaw, stand). There is no brand-ring SVG: the ring is drawn on the
  foundations app icon.
- **Now is a scrollable column.** The five instruments with their full adjust-control headers run
  past the bottom of the 412×915 frame, so the column scrolls to the Wind-down card. The banner
  area is a vertical stack above the cards in priority order — Notifications off, Paused, Do Not
  Disturb — with 8px gaps; each banner is a calm 64px card, more padded than the old compact row.
  One banner keeps a small Wind-down peek above the nav at default type; two or three push the
  cards down and the column scrolls, so nothing clips or overlaps the nav, snackbar or sheets.
  Larger type pushes lower cards further under the nav.
- **Flow gutters:** every flow board keeps at least 208px horizontal/vertical gutters between
  412×915 screens (620px column pitch; rows use 1123px vertical pitch) and 300px clear wherever a
  right-hand item carries a `doc:`. The seven boards are onboarding, today, sessions, navigation,
  settings, practiceConfig and notifications; connections live on the action frames and flow
  files only place instances and set `draw-connections: .true`.

## Components

The kit is deliberately small; a component exists because two screens share it, and each
practice has its own object instrument rather than a generic card.

| Component | What it is |
|---|---|
| `ShelfCard` | The shared flat card shell: Surface, 1px Rule border, 28px corners, 16px padding. Variants `Wash` (dusk) and `Breath` (breathing band). No shadow |
| `ObjectGlyph` | Object kit in small neutral form — variants `Glass`, `Window`, `Lantern`, `Lamp`, `Figure`; used in history rows and notification headers |
| `GlassMeter` | The 60×88 glass with a 2px RuleStrong rim, actual water fill in BreathSoft and a 2px Breath meniscus. Variants Empty, Half, `Logged` (1.7 L), Full. Only the glass shows a real amount |
| `Lantern` | The paper lantern built from folded ellipse layers with `paper` and `paperRib` tones (light stays Surface with the old subtle ribs; dark raises to `#2A241D` with `#6B6052` ribs so it reads as paper on dark ground); the only object that breathes. Its size follows phase progress continuously: inhale grows minimum → maximum, hold stays at maximum, exhale shrinks maximum → minimum. `Inhale`/peak is 216×172 (the Hold size too), `Exhale` is 144×116 minimum; base 180×144 is a neutral mid sample outside sessions. It keeps a 240:252 aspect ratio capped by available width/height (`widthIn(max = 240dp * scale)`), so it scales proportionally and stays centred in tighter stage boxes. Reduced motion snaps Inhale/Hold to maximum and Exhale to minimum. `lanternBand` is the static 64×68 lantern for the Now band |
| `Lamp` | The dusk lamp on a flat neutral halo disc. `lampObject` (72px halo) for the Now wash card, `lampFigure` (140px halo) for the session, `Dim` variants where halo drops to Wash and the lamp to InkMuted (neutral crossfade) |
| `WindowGlyph` | The 44×52 arched window glyph with horizon and a tiny far Ink point, used on the eye-break band and sessions |
| `PoseGlyph`, `PoseFigure` | Tiny 26px and large 184px line-art pose figures with a static movement arc, variants Neck, Wrists, Jaw, Stand |
| `PebbleButton` | 48px-minimum 79px-min-width pill chip in Ground with 1px RuleStrong border and DM Mono label; grows with wrapped text. `Muted` variant for Custom |
| `PebbleTile` | 48px-minimum Body reset tile in Ground with a RuleStrong outline: pose glyph + label; variants per routine; grows with wrapped labels. Short tile labels: `Neck and shoulders`, `Wrists`, `Jaw`, `Stand and move`. Optional Breath `nextDot` marks the next routine. The whole tile is the tap target |
| `StepBead` | 18px state marker: later (empty RuleStrong ring), current (BreathSoft fill, 2px Breath ring + 6px dot), done (Breath fill + Ground check). Shape, check and words also change, never colour alone |
| `TickBox` | 48px touch target around a 26px 8px-radius RuleStrong outlined box for the dim-lights step; `Checked` variant fills Breath with a Ground check |
| `AdjustButton` | The quiet adjust affordance in each Now widget header: a 44×44 touch target (deliberate deviation below 48dp so headers stay calm) with a 36px Ground circle outlined in RuleStrong and an 18px InkMuted sliders glyph. Opens that practice's settings sheet; spoken label names the practice |
| `HydrationCard` | Now's glass shelf: glass on the left; on the right `Hydration` above a fixed two-line DM Mono stats column (`1.4 L` over `of 2.0 L`), with the quiet adjust control in the top-right title slot only so it never narrows the numbers (no title chevron); four pebble quick-adds below (250 / 500 / 750 ml and Custom) in one row up to 1.15× and a 2×2 grid above 1.15× (12sp-floor single-line labels); glass and stats open the Water log sheet. Each line is single-line and auto-fits at larger type, keeping one card shape for zero, partial, goal and over-goal. `Complete` shows 2.0 L; `Over` shows 2.3 L of 2.0 L beside the full glass with no excess line, warning, cap or colour |
| `EyeBand` | Now's low window band: 44×52 window glyph, `Eye breaks`, `3 of 6 · next 14:20` (counts follow the day's slots), quiet adjust control at right, and one sill bead per scheduled slot on a hairline — nominal 10px beads whose radius scales down to `min(5dp, spacing/2)` on dense days so they never overlap; taken beads filled RuleStrong, the next in BreathSoft with a Breath ring and dot, ahead beads hollow RuleStrong rings. A fully done day reads `Done for today` with every bead filled |
| `DeskBodyCard` | Now's Body reset tile card (internal name): header `Body reset` over `Next 15:00 · Wrists and forearms` beside the quiet adjust control, then a 2×2 grid of four `PebbleTile`s (`Neck and shoulders`, `Wrists`, `Jaw`, `Stand and move`) below 1.5×, becoming a single full-width column at ≥1.5×; the next routine's tile carries a small Breath dot |
| `BreathingBand` | Now's only BreathSoft band: header with `Breathing` and the quiet adjust control that intercepts its own tap for settings; the whole band is the tap target that starts the Breathing session, like every other Now widget. Left: `2 min · 4-7-8` (and an optional state line — `Scheduled 15:00`, `Night until 07:00`, or `Done today · 2 min` in the `Done` variant) and support `Inhale 4 · hold 7 · exhale 8`; right: the compact paper lantern. There is no Begin button; the band stays tappable after a recorded session |
| `WindCard` | Now's wash dusk card: 76px lamp object on its Surface halo, header with practice-size `Wind-down` over a `23:30` meta line and the quiet adjust control top-right, three steps on a vertical rail with step beads — `Breathe`, `Neck and shoulders`, `Dim the lights`. `Done` variant dims the lamp to InkMuted on Wash, checks all beads, and reads `Done for tonight` in the header meta; no extra row word or `Tick when done` |
| `Stepper` | A 48px-minimum value stepper: outlined − and + 48px targets around a centred DM Mono value column with a 96dp minimum (`widthIn(min = 96.dp)`) whose value is single-line, tabular and auto-fits down (12sp floor) so values such as 2,000 ml and 120 min never clip; the water-amount sheet lets the value take the remaining width. Variants `Min` / `Max` fade the unavailable target to 38% while keeping its 48px footprint; the time picker sets the minimum to 72dp for Hour and Minute |
| `StepperRow` | Labelled stepper row inside a practice sheet: label left, `Stepper` right, Rule hairline under, 48px minimum height; at ≥1.3× the label stacks above a centred stepper |
| `ChoiceChip` | Pickable 48px-minimum chip for techniques and durations in practice sheets. Unselected on Ground with RuleStrong outline; `Selected` variant is Breath-filled with a Ground SemiBold label |
| `OptionRow` | Control row inside practice sheets: label and optional hint left, trailing switch off/on or DM Mono value and chevron right, Rule hairline, 48px minimum height. `SwitchLocked` shows an on switch at 38% opacity that cannot be turned off (last Body reset routine), with the reason in words in the row hint `20 s · last routine on`. Switch rows keep the switch right while label/hint wrap; `OptionRowValue` stacks its value and chevron below the label at ≥1.5× |
| `TimeRow` | 24-hour time field inside the Wind-down sheet: full-width 48px-minimum Ground pill with RuleStrong outline, Ink `Time` label, clock cue, auto-fitting DM Mono 20 Medium time `23:30` (12sp floor, 132dp max) and chevron; opens the shared time picker |
| `TimeField` | Full-width 56px-minimum time field inside the inline day editor: Day starts / Day ends label at left with an optional `next day` qualifier beneath, auto-fitting DM Mono 32 Light tabular time (20sp floor) and quiet chevron at right, Surface outlined in RuleStrong; opens the shared 24-hour picker. At ≥2.0× the label block stacks above the time and chevron. `NextDay` variant for end at or before start |
| `WeekDayRow` | One row in the weekly timetable: 48px-minimum Ground row with RuleStrong outline, short day name, inline DM Mono `08:00–00:00 · next day` times, a `Default` or `Custom` status word, a chevron, and the 24-hour `WeekPhaseBand` underneath. Above 1.1× the range line stacks below the name/status/chevron row and fits on one line. Inherited days read InkMuted times + `Default`; custom-override days read Ink times + SemiBold `Custom` with the custom band. `Open` adds Breath border, Wash plane, SemiBold Breath day name with 2px underline and turned chevron. The flat `InPlaceOpen` / `InPlaceCustomOpen` variants drop their own fill, border and radius so the open row and its inline editor share one seamless Wash tile inside the week card |
| `WeekPhaseBand` | Calm 24-hour phase ribbon with two phases only: day window in Ink, Night as the Rule track. Midnight at the left edge, next midnight at the right; variants default 08:00–00:00 next day, custom 10:00–02:00 next day (wraps to the left edge), early end 08:00–21:00, past midnight 08:00–01:00 next day, full day 08:00–08:00 no Night track. No Evening segment |
| `SillLine` | Now's hairline sill and plain phase line in DM Sans with a small neutral day glyph — no pill. Night swaps the glyph for a moon |
| `NavBar` | The three-tab bottom nav — Now, History, Settings; variants `Active=Now`, `History`, `Settings` (internal variant names `navBarHistory`, `navBarSettings`) |
| `QuickAdd` | Four pebble quick-adds for water: `250 ml`, `500 ml`, `750 ml` and quiet `Custom`; each min 79px wide and auto-growing so large type wraps to another line instead of clipping or squashing |
| `SessionHeader` | Shared top-left block of every session: caps eyebrow, Fraunces practice title, muted support line. No close control; the exit sits top-right as `SessionExit` |
| `SessionExit` | Shared quiet top-right session exit: 48px text target, InkMuted label, no fill, no confirm dialog. Labels: `Not now` (Eye breaks), `Cancel` (Breathing, Body reset), `Not tonight` (Wind-down). Cancels without recording; hidden on result states |
| `SubPageHeader` | Header of full-screen sub-pages outside the nav: 48px `BackButton` at the left, Fraunces masthead title and one muted support line beside it (the Schedule editor hides its support line) |
| `BackButton` | 48×48 transparent back target with a 20px Ink chevron pointing left; the screen names its destination |
| `Snackbar` | Quiet status pill: flat Surface, 1px Rule border, 18px corners, 48px minimum height that grows with wrapped text, one short ink line. `Action` variant puts a 48px-minimum Breath text action (`Undo`) on the right for the day's water log, growing with its label; no icon, no motion |
| `StepDots` | Three onboarding dots; active dot is a 20×8 Breath pill and the other two are 8px RuleStrong dots |
| `HistoryDay` | One row in the history card: recorded variant has an Ink 15 SemiBold date header and a quiet 20px chevron, then labeled lines — 20×20 neutral object glyph, muted practice label (`Water`, `Eye breaks`, `Body resets`, `Breathing`, `Wind-down`), right-aligned Ink DM Mono 13 value (`1.9 of 2.0 L`, `5 of 6`, `3 of 4`, `6 min`, `Done`), 6px between lines and 16px vertical padding. Only recorded lines render; blank variant is only a muted date and `Nothing recorded`, with no chevron, glyphs or zeroes |
| `SettingsRow`, `Switch`, `SegmentedChoice` | The standard settings vocabulary. `SettingsRow` variants by trailing chevron / value / switch on / switch off, plus `summarySettingsRow` for Schedule (label, day-group lines in DM Mono, chevron). At default type every row including the two Sound/Vibration switch rows shares a 55dp minimum content height + 1dp rule (56dp total), switch centered with no extra switch padding; rows use `heightIn` and grow with type. Value rows with a value (and optional chevron) stack the value/chevron below the label at ≥1.4×. `Switch` off track uses RuleStrong, on track Breath. `SegmentedChoice` is not a mode toggle: it is a three-row radio list — 52px-minimum rows separated by Rule hairlines, each with a 22px radio ring (1.5px outline), a 10px dot, the choice name and its quiet DM Mono end-time meta (`until 16:00`, `until 08:00`; `Until I resume` has no meta). The selected row carries a Breath ring and filled dot plus SemiBold label; unselected rows keep an empty RuleStrong ring and regular Ink, with no pill outline or fill, so state reads by shape and weight as well as colour |
| `Banner` | One reason and one fix on Now: a calm Surface card with a 64px minimum height (18px radius, Rule border, generous 16px horizontal padding, 8px vertical padding) that grows with wrapped copy, with title, quieter reason line and one 48px-minimum Breath text action that grows with its label. Base is the Notifications-off reason with `Turn on`; `bannerSettings` names system Do Not Disturb with `Open settings`; `bannerCompact` hides the reason line for a title-only state. Banners stack on Now in priority order with 8px gaps, never red |
| `PermissionRow` | One permission as a need: name, a plain state tag (`Off`, `On`, `Not granted`, `Granted`), a state-aware reason in the app's own words, and an optional hint. Off notifications: "Lets reminders appear on screen. Without it, reminders are scheduled but none appear."; On: "Reminders can appear on screen."; alarms Not granted: "Delivers reminders on time. Without it, reminders may arrive a few minutes late."; Granted: "Reminders arrive on time." Views `Off` (Ground tag with Rule outline), `On` (BreathSoft tag with Breath text and outline) and `Blocked` (still Off, hint shown in Ink). At ≥1.5× the state tag stacks below the label. Shared by onboarding and the permissions sheet; Settings keeps its one-line state in `SettingsRow` |
| `Sheet` | 28px flat Surface with 1px Rule border, 20px padding, a 32×4 handle and a Fraunces title; body is a weighted scrollable column capped at 478dp (Breathing 516dp), with optional actions pinned below it. Used by all bottom sheets and overlays sit inside status/nav/IME insets |
| `EmptyState` | One Fraunces 20 line and one muted explanation on Ground, with an optional 48px-minimum quiet action that grows with its label. No illustration |
| `WaterLogRow` | One logged glass shared by the Water log sheet and History day detail: time then auto-fitting amount in DM Mono (`09:20` 13 / 18 InkMuted, `500 ml` 20 / 26 Medium Ink, 12sp floor), with 48×48 `Edit` (Ink) and quiet `Delete` (InkMuted) actions separated by an 8px gap. At ≥1.3× the actions stack below the amount, right-aligned |
| `Notification` | Platform-agnostic Android RemoteViews content: reminder line, optional Eye breaks second line, and 48px actions inside a wrapping row — no app-name/time eyebrow, icon or outer card shape, because the system notification shell owns those. Variants Eye breaks (Done / Snooze / Skip), Eye breaks second line, hydration, Breathing, Body reset and Wind-down; hydration uses quick-add amounts 250 ml and 500 ml plus Snooze and Skip — no separate Done. `systemNotification` and its variants are clearly labelled preview-only wrappers that simulate the system shell (Surface card, glyph, `RESPIRE · NOW`, time) for flows and previews |
| `ReminderPreview` | Static sample of the whole system-rendered Eye breaks notification (simulated Android shell: Surface card, Window glyph, `RESPIRE · NOW`, `14:20`), reminder line and quiet non-interactive ghost pills `Done · Snooze · Skip` (BreathSoft tonal fill, hairline Rule). `SecondLine` variant adds "Then sit back to arm's length from the screen." |

Retired with Windowsill: the generic `PracticeCard` and its progress bar, `PaceBar`, the 280px
`BreathGuide` circle, `ModePill`, the old practice step card, the retired same/different toggle,
the retired day-chip week strip and the retired routine-step guide. `WindDownCard`
(the old Schedule editor wind-down time control) is retired now that wind-down time and its
breathing technique live in the Wind-down settings sheet on Now; the old `settingsCustomWindDown`
variant is retired with the Settings wind-down row. The duplicated `practiceTimePicker`,
`waterEntrySheet` and `hydrationCustomSheet` blocks were consolidated into
`blocks/timePickerSheet.elyx` and `blocks/waterAmountSheet.elyx`; old `scheduleWindDownScreen`
and the old "Wind-down time" row claim are gone. Also retired: the copy tray and `DayToggle`, the
per-day Reminders switch and Rest word, the Evening phase and taper, the Schedule saved pill, the
Unsaved changes cue, the `Begin` button on Breathing, Body reset Complete state and the eye-break
tap-anywhere note. There is no shared `SessionFrame` or
`WindDownFlow` wrapper component: sessions are full-screen screens composed from `SessionHeader`
plus their own instrument; `windDownScreen` is the one wind-down sequence.

## Foundations board

`foundations/design-system.elyx` is the visible reference board, rendered into the canonical
previews: the cover; **Colour** with a light panel and a dark panel on dark ground (so the dark
tokens are seen on their real plane), every role row including the `scrim` row and board-only
`canvas` note, a paper-tone note for the lantern's `paper`/`paperRib`, and the **Contrast pairs ·
WCAG AA** table with measured light/dark ratios against Ground, Surface, Wash and BreathSoft; **Typography** with specimens for Masthead, Practice title,
Title, Title · mono (TimeRow / water amount), Clock, Body, Body strong, Label, Timer, Water total,
Data, Water log row, Meta and Micro (face, size/line height, weight and tabular note); **Shape,
surface and motion** with radii, tonal planes, the 4-point
spacing ladder and motion/reduced-motion rules; and the **App icon** with the 512 master, adaptive
light/dark foregrounds and monochrome ring. Icons are the SVG line glyphs in `icons/`.

## Screens

### Onboarding

The same 412×915 frame as every other screen: three steps (**Welcome**, **Hours**,
**Permissions**) and the permission result states on that same third step (**Permissions ·
notifications on**, **Ready**, and the refused-twice **Permissions · blocked** state), plus the
Hours sub-states (default overview with the Every day card 08:00–00:00 next day, inherited Monday
open, custom Saturday 10:00–02:00 next day overview and open editor, full 24-hour day edge overview
and edit, per-origin picker overlays for the default card and each open draft, and dark previews of
Hours and Permissions). Dots stay three, centred above one
primary button; the way out sits in the top-right corner — `Skip` on the first two steps, `Not now`
on the permissions states. Each step asks one thing; nothing is required to finish, and onboarding
is never shown again.

- **The heading is the header.** Step 1's heading is the wordmark `Respire` (Fraunces masthead, 34
  Regular), exactly as Now, History and Settings open; the other steps put a one-word heading in
  that same slot — `Hours`, `Permissions` (all permission states), `Ready`. No eyebrow, no subtitle
  stack beyond one quiet supporting line.
- **One clear carrier per step** — the paper lantern on step 1, the week card with its `What this
  sets` summary on step 2, a sample reminder and the two permission cards on step 3. Everything
  else is space.
- **The primary button names its action.** It never says "continue" for a decision it is not
  making: `Continue` moves through the offer and Hours; `Allow notifications`, then `Allow alarms
  and reminders`, then `Start`; `Open notification settings` when the notification dialog will not
  show again.
- **Exits are explicit.** `Skip` on Welcome or Hours and `Not now` on the Permissions states end
  onboarding at Now with the notifications-off banner; only Ready's `Start` opens clean Now.
  Onboarding is never shown again.

1. **Welcome** — wordmark `Respire`, `Skip` at top-right. Under it one Fraunces title line, "Small
   things, remembered.", and one muted promise line, "Nothing is scored. Nothing leaves the
   phone." The paper lantern (Hold, session size) stands on a soft Wash sill between that block
   and the dots. Button **Continue**.
2. **Hours** — heading `Hours`, `Skip` at top-right, no supporting subtitle.
   The content column scrolls between the pinned heading/exit and a pinned footer holding the
   dots and Continue; the footer sits on a Ground plane with a 1px Rule top hairline (matching the
   Schedule editor's pinned Save bar), so the week card and summary never cut under the dots or
   clip at larger type. The step is one shared weekly rhythm card: a prominent **Every day**
   default card at top, then seven day rows — no same/different segmented control, no day-chip
   strip, no Reminders switch, no Rest word and no copy tray. The screen has states inside the one
   step:
   - **Default overview** (`hoursScreen`): the flat shelf card headed `Week` starts with the
     prominent **Every day** default card on a Wash tile: title `Every day`, muted `Default`
     badge, `Day starts` `08:00` and `Day ends` `00:00` over the `next day` qualifier, and the
     quiet line "Applies to every day without a custom time." Below it seven day rows Mon–Sun are
     48px-minimum Ground tiles with RuleStrong outline: short day name, inline DM Mono `08:00–00:00
     · next day` in InkMuted, a muted `Default` word, a chevron, and a 6px 24-hour phase ribbon
     (day window in Ink 08:00–00:00, Night 00:00–08:00 as the Rule track; no Evening). The card's
     bottom note reads "Night 00:00–07:00" and "Wind-down 23:30 · change on Now." Below it the flat
     `What this sets` summary card (`RhythmSummary`) has one Every day phase bar and the rows
     `Day` `Every day 08:00–00:00 next day`, `Night` `Every day 00:00–07:00`, `Wind-down` `Every
     day 23:30` with the sub-line `30 min before each day's end.`
   - **Inherited day edit** (`hoursDayEditScreen`): tapping a day expands that same tile in place —
     the Wash plane, Breath border, flat open row (`weekDayRowInPlaceOpen`: SemiBold Breath day
     name with a 2px underline and a turned chevron), and the `WeekDayEditor` content directly
     below share one seamless tile with no separate inner card and no repeated day title. The
     default card steps aside while a day is open. The editor shows the muted state line `Using
     default`, stacked full-width `Day starts` `08:00` and `Day ends` `00:00` over `next day`
     56px time fields (Surface outlined in RuleStrong, DM Mono 32 Light time + chevron), and the
     note "Night 00:00–07:00" plus "Wind-down 23:30 · change on Now." Changing a field makes the
     day custom. Tapping the open row again collapses back to the overview.
   - **Custom Saturday** (`hoursCustomScreen`): the sample override is Saturday `10:00–02:00 next
     day`. The Every day default stays 08:00–00:00; Saturday's row reads `10:00–02:00 · next day`
     in Ink with a SemiBold `Custom` word and the wrapped custom phase band (10:00–24:00 on the
     right, 00:00–02:00 at the left edge), while the other six days stay muted `Default`. The
     summary shows bars for `Mon–Fri, Sun` and `Sat`, Day `Mon–Fri, Sun 08:00–00:00 next day` /
     `Sat 10:00–02:00 next day`, Night `Mon–Thu 00:00–07:00` / `Fri 00:00–09:00` / `Sat
     02:00–07:00` / `Sun 00:00–07:00`, and Wind-down `Mon–Fri, Sun 23:30` / `Sat 01:30`.
   - **Custom Saturday open** (`hoursCustomEditScreen`): Saturday's expanded tile shows `Custom
     time` in SemiBold Ink and the quiet right-aligned `Use every day` reset action, `Day starts`
     `10:00` and `Day ends` `02:00` over `next day`, and the note "Runs past midnight · Night
     02:00–07:00" plus "Wind-down 01:30 · change on Now." `Use every day` returns the day to the
     default and clears the override; collapsing returns to the custom overview.
   - **Edge times**: an end at or before the start runs past midnight and states `next day` in the
     field and every row; the default 00:00 end and Saturday's 02:00 override both show it. Equal
     start and end times are a full 24-hour day (`hoursFullDayScreen` / `hoursFullDayEditScreen`):
     default `08:00–08:00 next day`, every row says `08:00–08:00 · next day`, the full-day band
     fills the ribbon with no Night track, the note reads "Full 24-hour day · no night hours" plus
     "Wind-down 07:30 · change on Now.", and the summary reads `None · 24-hour day`. No red, no
     error icon and no blocking dialog.
   - **Shared 24-hour picker**: one overlay state per originating field, with one context title and
     no support line or 24-hour note. Over the default overview the default fields open `Every
     day · starts` (08:00) and `Every day · ends next day` (00:00); over Monday's edit they open
     `Monday · starts` (08:00) and `Monday · ends next day` (00:00); over custom Saturday they
     open `Saturday · starts` (10:00) and `Saturday · ends next day` (02:00); the full-day edit
     opens `Monday · starts` / `Monday · ends next day` at 08:00. It shows the centred DM Mono 32
     Light readout, Hour (0–23) and Minute (00–55 by 5) stepper rows with the value centred in a
     72dp-minimum box between − and +, quiet `Cancel` and primary `Set`; both return to the
     originating draft, never a different one, and the picker covers the dots and Continue.
   - Button **Continue** writes the default day hours and any per-day overrides to settings;
     **Skip** leaves the default week (08:00–00:00 next day every day). Wind-down time and its
     breathing technique are not part of onboarding; they start at the defaults (30 min before
     each day's end — 23:30 for the default day — and 4-7-8) and are edited in the Wind-down
     widget on Now.
3. **Permissions** — heading `Permissions`, `Not now` at top-right. Under it the muted line "Each is
   optional. Together they decide whether reminders appear and arrive on time." A
   `ReminderPreview` card follows under the caption "A reminder looks like this." — Window glyph,
   `RESPIRE · NOW`, `14:20`, "Look at something 20 feet away for 20 seconds." and quiet
   non-interactive ghost pills `Done` / `Snooze` / `Skip`. Then **two separate flat cards**, one per
   permission, with their own state tags and one consequence line each:
   - **Notifications card** — `Off` — "Lets reminders appear on screen. Without it, reminders are
     scheduled but none appear."; once granted it reads `On` with "Reminders can appear on screen."
   - **Alarms and reminders card** — `Not granted` — "Delivers reminders on time. Without it,
     reminders may arrive a few minutes late."; once granted it reads `Granted` with "Reminders
     arrive on time." The quieter special-access note sits *inside the alarms card*: "Android
     grants alarms and reminders as special access, in its own settings screen." and disappears
     once granted.

   One shared footer sits below both cards: "Without both, every practice still works by hand.
   Allow either later from Now or Settings." Below the cards a quiet line states "No internet
   permission. Nothing leaves the phone." No per-row buttons: the cards are the state, the button
   is the action. Button **Allow notifications** asks for exactly the permission it names.
4. **Permissions · notifications on** — after the system dialog is allowed: same heading, intro,
   preview and cards, but the Notifications tag is `On` (a BreathSoft pill with Breath text and
   outline), its reason reads "Reminders can appear on screen.", and the button becomes **Allow
   alarms and reminders**, which opens Android's Alarms & reminders special access screen. The
   alarms Not granted reason, special-access note and footer stay.
5. **Permissions · blocked** — after the notification request is refused twice: the same heading,
   intro, preview and cards, with the Notifications card still `Off` and Ink hint "Android won't
   show the request again. Allow notifications in the app's settings." The button becomes **Open
   notification settings**; allowing it there advances to the next missing ask, or Ready when both
   are granted.
6. **Ready** — both tags `On` and `Granted`, heading `Ready`, intro "Reminders and alarms are on.",
   the same preview and cards in the same place, reasons "Reminders can appear on screen." and
   "Reminders arrive on time.", no exit, and **Start**. The special-access note is gone from the
   alarms card and the footer reads "You can change either later in Settings." A
   refusal leaves the step on the same cards with the real states showing; **Not now** ends
   onboarding at any point, and the banner on Now carries the reason from then on. Onboarding is
   never shown again.

Dark previews of Hours and Permissions sit beside the light screens in the design project
(`hoursDarkScreen`, `permissionsDarkScreen`), and both follow the same token roles. Copy carries
no exclamation and no "just"; nothing on these screens is a streak, a score or a count of what was
missed.

### Permissions handling

- **Now's banner stack** sits between the sill and the hydration shelf while reminders cannot be
  delivered or while paused. Banners stack vertically in priority order — **Notifications off**,
  then **Paused**, then **Do Not Disturb** — with an 8px gap; up to three can be true at once.
  Each is the calm 64px `Banner` card (18px Surface, 1px Rule border, 16px side padding, 48px text
  action, title + quieter reason) and never red. The compact banner verb is intentionally `Turn
  on`; onboarding and the sheet use `Allow notifications` / `Allow alarms and reminders` because
  those buttons name the exact permission they ask for. `Turn on` opens the permissions sheet;
  `Open settings` opens the system screen in question.
  - Notifications off: `Reminders can't appear yet` / `Notifications are off.` — **Turn on**
  - Paused: `Paused until 16:00` (or `…tomorrow 08:00` / `…you resume`) / `Every practice still
    works by hand.` — **Resume**. The banner and sill carry the pause end; only Eye breaks
    (`3 of 6 · paused`), Body reset (`Paused · Wrists and forearms`) and Wind-down
    (`23:30 · paused`) swap their next cue, while Hydration and Breathing stay clean and manual
    actions still work.
  - Do Not Disturb on: `Do Not Disturb is on` / `Reminders stay silent until it ends.` — **Open
    settings**
- **Permissions sheet** — a bottom sheet over Now or Settings, over the theme-aware scrim. Title
  `Permissions`, the same **two separate cards** as onboarding (`notifCard`, `alarmsCard`, the
  special-access note inside the alarms card when not granted) and the works-by-hand footer below
  both, one primary action for whichever permission is missing (opening the matching system
  settings screen when the system will not show a dialog again), and a quiet **Done**. Same rule
  as onboarding: no per-row buttons or switches; one action asks for one permission. States:
  both off (`Allow notifications`); notifications on, alarms missing (`Allow alarms and
  reminders`, Notifications reason "Reminders can appear on screen."); notifications off but
  alarms granted (Alarms reason "Reminders arrive on time.", special-access note hidden, footer
  says "Every practice still works by hand. Allow notifications here or in the app's settings.",
  action `Allow notifications`); notifications blocked (`Open notification settings`, hint
  shown); both on (`On` / `Granted`, reasons "Reminders can appear on screen." / "Reminders
  arrive on time.", no primary ask, footer "Reminders and alarms are on. You can change either
  later in Settings.").
- The rows and their copy are the same in onboarding and the sheet; Settings keeps the one-line
  state per permission in its Reminders card, and every state of that row opens the permissions
  sheet. Now's banner stack is the only place the reason appears unprompted. Onboarding asks both
  up front; the sheet stays the place to fix them afterwards. Both Now and Settings wire the
  relevant sheet states (both-off `permissionsSheet`, notifications-on, blocked and ready on Now;
  all-on, notifications-off and alarms-off on Settings), and Done always lands on the state the
  sheet just represented: Now with notifications still off from the both-off and blocked sheets,
  clean Now when notifications are on, and the matching Settings state (notifications off, exact
  alarms off, or both on) from Settings. The primary asks are wired too: `Allow notifications` and
  `Allow alarms and reminders` advance to the next sheet state (ready), so no visible action is a
  dead end.

### Now

One scrollable column on warm ground at 412×915, 20px side margins (372px content):

1. **Header (~84px):** `Respire` in Fraunces 34 Regular on the left, the one quiet header action
   `Pause` (48px target; reads `Resume` while paused, and tapping Resume resumes immediately) on
   the right. Below a 1px hairline sill with a small neutral day glyph (a moon during Night) and
   the plain DM Sans phase line `Day · next 14:20` — no pill.
2. **Optional banner stack** above the hydration card, in the scrollable column: priority order
   **Notifications off → Paused → Do Not Disturb**, 8px gaps, each a calm 64px `Banner` card
   (title, reason, one 48px action; never red). One banner keeps a small Wind-down peek above the
   nav at default type; two or three push the cards down and the column scrolls, so nothing clips
   or overlaps the pinned nav, snackbar or sheets. `Paused` states name when the pause ends
   (`Paused until 16:00`, `Paused until tomorrow 08:00`, `Paused until you resume`) with
   `Resume`. The banner and sill carry the pause end; only Eye breaks (`3 of 6 · paused`), Body
   reset (`Paused · Wrists and forearms`) and Wind-down (`23:30 · paused`) swap their next cue for
   a short paused line while Hydration and Breathing stay clean, and every manual action stays
   available at full contrast. Multi-banner states exist for Notifications off + Do Not Disturb, Notifications off +
   Paused, Paused + Do Not Disturb, all three at once, Night with Notifications off + Do Not
   Disturb, and a dark all-three preview. On those stacked paused states, both the header
   `Resume` and the banner `Resume` clear only the pause and land on the remaining banner state:
   Notifications off, Do Not Disturb, Notifications off + Do Not Disturb, or clean Now when
   paused alone.
3. **Hydration — Glass shelf.** Full-width airy shelf card: tall 60×88 glass on the left with
   actual water fill in BreathSoft and a 2px Breath meniscus; on the right `Hydration` with no
   title chevron, then `1.4 L` in DM Mono over `of 2.0 L` on two fixed lines. The quiet adjust
   control sits in the card's top-right title slot (over the title line only, not the number
   column) and the stats keep the full width beside the glass; every line is single-line, no-wrap
   and auto-fits at larger system type so the card shape stays identical for zero, partial, goal,
   over-goal and Night states. There is no meta or excess line; below, four pebble quick-adds
   (`250 ml`, `500 ml`, `750 ml`, `Custom`) in one row up to 1.15× and a 2×2 grid above 1.15×.
   Glass and stats open the **Water log** sheet (`Water
   log` title, quiet support `1.4 L of 2.0 L · four logs.`, four shared `WaterLogRow` entries —
   time then amount in DM Mono, 48×48 `Edit` and quiet `Delete` actions with an 8px gap — `Done`,
   no note line above Done); the log's empty state gives way to one plain line `No water logged
   yet.` with no explanation and no zeroes. Quick adds log in place and show the quiet `Snackbar`
   (`Water logged` with 48px `Undo`); `Custom` opens the shared amount sheet (`Log amount`,
   300 ml centred between − and +, `Log 300 ml`, `Cancel`, no range/step note or subtitle);
   editing a log opens the same sheet as `Edit log` (`Save change`, no subtitle); deleting shows
   `400 ml log deleted` with `Undo`. No modal celebration.
4. **Eye breaks — Window band.** Low wide card: arched window glyph with horizon and far point on
   the left; `Eye breaks`, `3 of 6 · next 14:20` and the quiet adjust control at right; six
   RuleStrong/Breath sill beads on a hairline (taken filled, next ring + dot, ahead hollow rings).
   No progress bar. The whole band opens the Eye breaks session.
5. **Body reset — Routine tile card.** Header `Body reset` over `Next 15:00 · Wrists and
   forearms` beside the quiet adjust control at top-right; a 2×2 grid of four 48px-minimum pebble
   tiles below 1.5× (one full-width column at ≥1.5×), each with its tiny pose glyph and label:
   `Neck and shoulders`, `Wrists`, `Jaw`, `Stand and move`. The next routine's tile carries a
   small Breath dot. Tapping a tile starts that routine.
6. **Breathing — Lantern band.** The only BreathSoft band on Now: header `Breathing` with the
   quiet adjust control at top-right (the adjust control intercepts its own tap for settings);
   the whole band is the tap target that starts the Breathing session, like every other Now widget,
   with no separate Begin button. Below, `2 min · 4-7-8` (plus a state line: `Scheduled 15:00`
   when the scheduled session is on, `Night until 07:00` in Night, or `Done today · 2 min` after a
   session recorded today) and support `Inhale 4 · hold 7 · exhale 8` on the left, and the static
   paper lantern on the right. Tapping the band stays available after a done-today session; the
   session lantern is the one that breathes.
7. **Wind-down — Lamp dusk card.** `wash` panel: lamp object on a flat neutral halo disc at left;
   header practice-size `Wind-down` over the `23:30` meta line and the quiet adjust control at the
   top-right; three steps on a vertical rail with step beads — `Breathe`, `Neck and shoulders`,
   `Dim the lights` (no `Tick when done` note). No progress meter. The whole card opens the
   wind-down runner; `Done` state dims the lamp, checks all three beads, and reads `Done for
   tonight` in the header meta with no extra row word.
8. **Bottom nav** on Ground with a hairline top rule, plain text labels `Now`, `History`,
   `Settings`, and a short Breath underline under the active tab.

Variants of Now also show **late Day** (`Day · next 23:30` on the sill; Wind-down leads with
its lit lamp at 23:30 while Day is still on, the day's practices read `Back tomorrow 08:20` /
`Back tomorrow 09:00`, no fading), **Night** (`Night · until 07:00` with a moon glyph on the sill
and no extra note line under it; cards stay at full contrast with state lines: Wind-down done for
tonight leading, Hydration plain 1.4 L of 2.0 L with no Night note, Breathing `Night until 07:00`,
Eye breaks `Back at 08:20`, Body reset `Back at 09:00`; nothing fires), **Complete** (`Day · done
for today`, Wind-down done, Hydration 2.0 L of 2.0 L with full glass, Breathing `Done today · 2
min` with the band still tappable, Eye breaks `Back tomorrow 08:20` with all six beads filled,
Body reset `Back tomorrow 09:00`), **Over goal** (2.3 L of 2.0 L beside the full glass on the
same two fixed lines, no excess line or warning, same done-today states so the sill stays
factual), **Breathing scheduled** (`Scheduled 15:00`), **Paused** for 1 hour,
tonight, or until Resume (banner and sill carry the pause; only Eye breaks, Body reset and
Wind-down swap their next cue for a short paused line; manual actions still work), the **Pause
sheet** with `1 hour` / `Tonight` / `Until I resume` selected in a three-row radio list (22px
ring, 10px dot, hairline dividers; meta `until 16:00` / `until 08:00`, none on `Until I resume`;
the selected row carries the filled dot and SemiBold label; no support paragraph sits above the
list) while the primary CTA names the choice: `Pause until 16:00`, `Pause for tonight`, `Pause
until I resume`; quiet Cancel returns without changing anything), the **Permissions sheet** in all
four states over the scrim (two separate cards), the **Water log** / empty / Edit log / Log
amount sheets, and the five **practice settings sheets** and their pickers over the shared
scrim. All five widget headers keep their adjust control in every state — paused, banner, Night,
done, late Day, complete and over goal. A stopped/paused delivery state or a missing permission
appears as one banner in the stack above the cards, never buried in Settings. Everything you would
actually do in a day is on this one screen; nothing requires a second tap just to see where you
stand. Configuration lives one tap away on each widget, not in Settings.

### Practice settings sheets — one per Now widget

Each practice's configuration is a bottom sheet over Now, opened only from that widget's adjust
control (spoken label `Adjust hydration`, `Adjust eye breaks`, `Adjust body reset`, `Adjust
breathing`, `Adjust wind-down`). One widget, one sheet; the sheet is an overlay state of Now, not
a destination. Sheets sit over the full-bleed `colors.scrim` token at opacity 1. The sheet uses
the shared `Sheet` surface (handle, Fraunces practice title, 20px padding), controls
from the standard vocabulary, roomy control groups with more spacing, and a full-width quiet
`Done` pinned at the bottom. Only Eye breaks and Body reset keep a quiet support line ("While Day
is on."); Hydration, Breathing, Wind-down and the Custom technique editor carry no support line.
Practice sheets are simplified: there is **no** cue above Done and no redundant footnote above
Done — no "three pebbles" caps label or long hydration note, no eye first-line note, no default
Body reset at-least-one note, no interval range hints and no switch hints. The locked Body reset
reason is the inline row hint `20 s · last routine on`; only Wind-down's short day-end note and
every technique grid's pattern/intended-for hints remain. The body scrolls under a weighted 478dp
cap (the Breathing sheet uses 516dp) with Done pinned beneath it, so Done stays reachable as type
grows. Every change applies on tap and persists at once; Done, Back or
the scrim closes with changes kept — no Save, no discard dialog. The sheet never logs water or
starts a session. All five sheets show light by default and derive from the same tokens in dark;
the design project includes `todayWindSheetDark` (the Wind-down sheet over Now in dark appearance)
beside the light sheets.

1. **Hydration** — title `Hydration`, no support line. A `StepperRow` `Daily goal` `2.0 L` (50 ml
   steps between 1.0 and 5.0 L), then generous air, then three `StepperRow`s — `First quick add`
   `250 ml`, `Second quick add` `500 ml`, `Third quick add` `750 ml` — with no caps label and no
   footnote above Done. Stepper values sit centred in a DM Mono column with a 96dp minimum,
   auto-fitting on one line (12sp floor); at ≥1.3× each row stacks its label above the centred
   stepper. Max variant shows goal 5.0 L and third quick add 2,000 ml with the + targets faded
   at 38% while keeping their 48px footprint. `Done`.
2. **Eye breaks** — title `Eye breaks`, support "While Day is on." `StepperRow` `Reminder
   interval` `20 min` (no hint). An `OptionRow` switch-on `Second line` with the sentence "Then
   sit back to arm's length from the screen." A caps `REMINDER PREVIEW` label over the live
   `ReminderPreview` (both lines when on; first line alone when off, with a second-off variant
   showing the switch off and preview simplified). No first-line reminder note above Done. `Done`.
3. **Body reset** — title `Body reset`, support "While Day is on." `StepperRow` `Reminder
   interval` `60 min` (no hint). A caps `ROUTINES IN ROTATION` label over four switch-on
   `OptionRow`s: `Stand and move` ("60 s · stand, walk a few steps, roll the shoulders"), `Neck
   and shoulders` ("30 s · slow side tilt, shoulder drops"), `Wrists and forearms` ("30 s · wrist
   rolls, finger stretch") and `Jaw release` ("20 s · unclench, drop the jaw, hold"). The default
   sheet has no footnote above Done. In the locked variant (interval 30 min, three routines off),
   `Jaw release` stays on with its switch locked at 38% and its row hint reads `20 s · last
   routine on`; the support stays `While Day is on.` `Done`.
4. **Breathing** — title `Breathing`, no support line. Caps `DEFAULT TECHNIQUE` over a 2×3
   `ChoiceChip` grid — `Box`, `4-7-8` selected, `Coherent`, `Extended exhale`, `Physiological
   sigh`, `Custom` — with the pattern line "Inhale 4 · hold 7 · exhale 8" and the one-line hint
   `Intended for wind-down.` under it. Caps `DEFAULT DURATION` over four chips — `1 min`, `2 min`
   selected, `3 min`, `5 min`. Switch rows carry labels only: `Haptic pacing` on, `Soft tone` off,
   `Scheduled session` off. When `Scheduled session` is on, the compact pair of fields appears
   under the switch: caps `TIME` with `15:00` (opens the shared time picker in apply-on-tap mode)
   and caps `TECHNIQUE` with `Box` (opens the scheduled technique picker); no hint line is added.
   The scheduled sheet stays under the 686px cap with Done pinned. Choosing `Custom` selects the
   Custom chip, restates the custom pattern (`Inhale 4 · hold 4 · exhale 6` in the sample) and
   changes the hint to `Intended for anything else.`; the Custom chip opens the shared Custom
   technique editor (`Phase 1 · Inhale` etc., Add phase / Remove phase 4, up to four phases of
   1–20 s, restated pattern, `Intended for anything else.`, no support line, changes apply on tap,
   `Done`). `Done`.
5. **Wind-down** — title `Wind-down`, no support line. A `TimeRow` `Time` `23:30` opening the
   shared time picker in apply-on-tap mode (`Wind-down time`, 23:30, quiet `Done`) with the short
   note "30 min before each day's end." When an explicit clock time is set (sample `22:30`), the
   note reads "On shorter days, 30 min before day end." and a quiet `Use day-end default` action
   appears to return to the derived rule. Caps `BREATHING TECHNIQUE` over the same six
   `ChoiceChip`s with `4-7-8` selected, its pattern line "Inhale 4 · hold 7 · exhale 8" and hint
   `Intended for wind-down.`; the Custom chip opens the same Custom technique editor (with
   `Intended for anything else.` once Custom is chosen) with Done returning to the Wind-down
   sheet. `Done`.

The shared scheduled technique picker (`Scheduled technique`, support "Used for the daily session
at 15:00.", six chips with `Box` selected, restated pattern `Inhale 4 · hold 4 · exhale 4 · hold
4`, one-line hint `Intended for a steady reset between tasks.`, `Done`) and the shared Custom
technique editor (restated pattern and `Intended for anything else.`) are separate variants of
the same sheet vocabulary, all over the shared scrim. The picker shows the hint for the selected
technique only, so the sheet stays compact (about 430px). The hint copy by technique: Box
`Intended for a steady reset between tasks.`; 4-7-8 `Intended for wind-down.`; Coherent `Intended
for stress, about 5.5 breaths a minute.`; Extended exhale `Intended for a short reset.`;
Physiological sigh `Intended for the fastest acute reset.`; Custom `Intended for anything else.`.
The done state of a widget, a banner or a paused state never removes or disables the adjust
control; Night keeps cards fully legible and the sheet still opens and saves, because settings
are not reminders.

### The shared time picker and water amount sheet

- **Time picker** — `blocks/timePickerSheet.elyx` is the one 24-hour picker, used in draft mode
  by onboarding Hours and the Schedule editor (quiet Cancel and primary Set) and in apply-on-tap
  mode by Wind-down time and Scheduled Breathing time (quiet full-width Done). Draft pickers show
  one context title per origin — `Every day · starts`, `Every day · ends next day`, `Monday ·
  starts`, `Monday · ends next day`, `Saturday · starts`, `Saturday · ends next day` — with no
  support line and no 24-hour note; 00:00 and 02:00 ends are first-class with the `ends next day`
  title. The practice variants keep their quiet support lines (`When the wind-down sequence
  starts.` / `When the daily breathing reminder arrives.`). It shows a centred DM Mono 32 Light readout, Hour (0–23) and Minute (00–55 by 5)
  stepper rows with the value centred in a 72dp-minimum box between − and + 48px targets, and
  no cue above Done; at ≥1.3× each row's label stacks above the stepper. Its 478dp scroll cap
  keeps the actions pinned. There is no second picker component.
- **Water amount sheet** — `blocks/waterAmountSheet.elyx` is the one amount entry: base `Log
  amount` from Now's shelf (title `Log amount`, no subtitle, no range/step note), `Edit log`
  (title only, no subtitle), `Add water` for a History day (support "For Thu 12.") and `Edit
  water` (support "Thu 12 at 11:05."). The History variants keep their contextual date line. The
  big DM Mono amount (`300 ml`, `250 ml`, `650 ml`) is centred between − and + 48px steppers; the
  primary names the action (`Log 300 ml`, `Save change`, `Add water`, `Save`) and Cancel is
  quiet. No parallel amount sheet.
- **Water log** — `blocks/hydrationLogSheet.elyx` is the `Water log` sheet (support `1.4 L of 2.0
  L · four logs.`, four shared `WaterLogRow` entries — time then amount in DM Mono, 48×48 `Edit`
  and quiet `Delete` actions separated by 8px — `Done`, no note line above Done) with an empty
  variant whose list gives way to one plain line `No water logged yet.` and no support line.

### Sessions — Eye breaks, Breathing, Body reset routine, Wind-down

All sessions sit full-screen outside the nav and share the `SessionHeader` top-left block and one
exit model: a quiet top-right `SessionExit` cancels and leaves to Now without recording (`Not now`
for Eye breaks, `Cancel` for Breathing and Body reset, `Not tonight` for Wind-down); bottom actions
progress, finish and record (`Done`, `End session`, `Next step`, `Skip this step`). Result screens
(Breathing Complete / Ended, Wind-down Complete / Partial) have no top-right exit and leave via
`Done`. System Back mirrors cancel on active screens and Done on result screens; there are no
confirm dialogs. Each practice has its own instrument instead of the old shared circle, keeps the
header top-left and centres its stage in the space between the header and a pinned action bar
(12px top air, 24px bottom safe area); the stage uses an auto-height minimum, tightens its
lantern/eye panels at ≥1.3×/≥1.4×, and the column scrolls when larger type still outgrows the
viewport, so nothing clips.

1. **Top-left block**: the session's caps eyebrow (`20 · 20 · 20`, `BREATHING`, `BODY RESET`,
   `23:30`), the Fraunces practice title (26 Medium) directly under it, then one supporting line
   (15 / 22, muted) — the breathing pattern, the eye instruction, the routine instruction. There is
   **no close control** in the header; the shared `SessionExit` sits top-right as quiet text.
2. **The instrument** differs by practice:

- **Eye breaks — the window.** A 336dp-tall window panel (240dp at ≥1.4× so the countdown stays
  in view) with a horizon line (2px InkMuted), a flat Wash ground plane and one tiny far Breath
  point. Twenty 6px beads sit along the sill at the bottom and retire one per second: remaining
  beads are filled Breath dots and retired beads are hollow RuleStrong rings; the bead row and
  its stroke scale to fit the panel width. Below: `Look away` in Fraunces, the countdown `0:12`
  in DM Mono 52 Light tabular (single-line auto-fit, 28sp floor), and a single quiet `Done`
  button. The session finishes on its own at 20 seconds
  or when `Done` is tapped; there is no tap-anywhere shortcut and no early-finish note. Quiet
  `Not now` top-right cancels without recording. The
  optional second line appears under the instruction when enabled (`eyeBreakSecondLine`). No
  breathing circle and no progress percentage.
- **Breathing — the lantern.** The large paper lantern sits centred above a short hairline sill.
  Its size follows phase progress continuously — inhale grows minimum → maximum, hold stays at
  maximum, exhale shrinks maximum → minimum — the only continuous motion in the app. Below: the
  phase word (`Inhale`, `Hold`, `Exhale`, `Paused`, `Complete`, `Ended`) in Fraunces with a true
  phase countdown in small DM Mono (`Inhale · 4 s` counting to 0, `Hold · 7 s`, `Exhale · 8 s`;
  Coherent 5.5 s phases show one decimal), the big DM Mono 52 Light session timer (`2:00` at
  start, `1:56` at Hold, `1:49` at Exhale), and the folio `Session remaining · cycle 1 of 6` —
  naming the big timer without repeating its value. Quiet `End session` opens `Ended` with folio
  `1:12 recorded` and Done to Now. `Paused` rests the lantern at Hold, hides the phase countdown,
  dims the session clock to InkMuted (`1:45`), reads `Held for 5 minutes.`, and pins a primary
  `Resume` over `End session`; Resume returns to the Hold phase at the same remaining time
  (`breathingPausedResumed`: Hold · 7 s, 1:45, folio Session remaining · cycle 1 of 6);
  `Complete` rests at Hold, hides the timer, reads `Complete` / `2 min · 6 cycles recorded`, and
  offers one quiet `Done`. A soft confirm haptic marks completion. `Paced by haptics. Screen off
  is fine.` sits above the bar.
- **Body reset routine — the pose figure.** A large 184px line-art pose figure with its static
  movement arc; two or three step beads below it (done = check, current = Breath ring and dot,
  later = empty ring) linked by hairlines show position, with the step word `Step 2 of 2`; the
  countdown `0:15` is DM Mono 52 Light tabular. Back and Next step are quiet/primary in the bar
  (Back is faded and inert on the first step; the last step's primary reads `Done`). Finishing the
  last step — by timer or by `Done` — records the routine once and exits straight to Now; there is
  no completion screen, empty rail or second confirmation. Quiet `Cancel` top-right on every step
  cancels without recording. Pose changes crossfade; the same haptic
  tick paces steps. Routines and steps:
  - `Wrists and forearms` — 2 steps: `Roll both wrists slowly.` → `Stretch each finger back for
    four seconds.`
  - `Neck and shoulders` — 2 steps: `Slow side tilt to one side.` → `Drop your shoulders.`
  - `Jaw release` — 3 steps: `Unclench your jaw.` → `Drop your jaw slightly.` → `Hold, then let
    go.`
  - `Stand and move` — 3 steps: `Stand up.` → `Walk a few steps.` → `Roll your shoulders.`
  Steps auto-advance on the timer with the same haptic tick; Next/Back repeat the move by hand.
  There is no Complete state; the session exits automatically to Now after the last step and
  never double-logs.
- **Wind-down — the runner.** Full-screen sequence with the same `SessionHeader` (`23:30` caps,
  title `Wind-down`, support `Three steps. Skip any of them.`), a steps card with status words
  (`Done`, `Now`, `Later` while running; `Done` / `Skipped` on the closing states) and the Dim the
  lights row's 48px tick box aligned right — hidden during Breathe and Neck and shoulders, shown
  when Dim the lights is current, checked in Complete and left empty in Partial. On closing
  states the tick box is drawn at full strength (not faded) and is no longer clickable. Then the
  current step's stage; Breathe's lantern stage box tightens from 252dp to 180dp at ≥1.3× and
  160dp at ≥1.5× and the lantern scales proportionally, so the timer and `Breathe remaining ·
  cycle 1 of 6` folio stay visible without scrolling at 1.3× and 1.5×. A quiet `Not tonight` sits top-right on
  running states and leaves to Now without finishing (`Done` is the only exit on complete
  states). Steps in order:
  1. **Breathe** — `4-7-8 · 2 min`, the inflating lantern stage with phase countdown
     `Inhale · 4 s`, breathe timer `1:41` and folio `Breathe remaining · cycle 2 of 6`; bar offers
     `Skip this step` over primary `Start Neck and shoulders`.
  2. **Neck and shoulders** — `30 s · body reset routine`, the neck pose figure with instruction
     `Slow side tilt, shoulders drop.`, timer `0:15`, folio `Step 1 of 2 · 30 s`; bar offers `Skip
     this step` over `Continue to Dim the lights`.
  3. **Dim the lights** — the `Dim the lights` row with its tick box (no extra `Tick when done`
     note), the lit lamp and instruction "Turn on the phone's warm light or bedtime mode and lower
     the room lights." plus "Then tick Dim the lights above."; bar offers `Skip this step` over
     primary `Done`.
  - **Complete** — all three rows `Done` (the lights row shows its `Done` status word once
    checked), tick box checked, dim lamp, header support `That's all for tonight.`, line
    `Recorded for tonight.`, and one quiet `Done` to Now. No celebration.
  - **Partial** — steps done stay done, the skipped step reads `Skipped` with its box left empty,
    support `Recorded for tonight.`, dim lamp, and one quiet `Done`; the steps that were done are
    kept. Walking away (Not tonight) records nothing.

### History

- A pinned header with `History` and the quiet line "Your days, not a score." over a scrollable
  flat Surface card of day rows, newest first, divided by 1px hairlines, with the pinned History
  nav below. **Recorded rows** are redesigned for readability (`HistoryDay`): a date header in Ink
  15 SemiBold with a quiet 20px chevron that opens day detail, then labeled lines — a tiny neutral
  object glyph, the muted practice label, and a right-aligned Ink DM Mono 13 value (`1.9 of 2.0 L`,
  `5 of 6`, `3 of 4`, `6 min`, `Done`). Lines are generously spaced (16px vertical padding, 12px
  from header to metrics, 6px between lines) and **only recorded practices render** — a day
  without wind-down stops at Breathing. Glyphs are neutral InkMuted, never an accent or a score.
  The count convention is `done of due` for eye breaks and Body resets, `L of goal` for water,
  plain minutes for breathing, and `Done` for wind-down.
- **Blank days** stay genuinely blank: just the muted date and `Nothing recorded` — no glyphs, no
  lines, no chevron, no zeroes, no colour for a bad day. The empty state (nothing recorded at all)
  shows one plain left-aligned line, one explanation and a quiet `Go to Now` action, vertically
  balanced in the content area with the pinned History nav; no illustration and no zeroes.
- Every recorded row opens **History day detail** (`screens/historyDay.elyx`) — a full-screen
  sub-page outside the nav with a `SubPageHeader` back control to History, a date title (sample
  `Thu 12`), support "What was recorded that day.", and a scrollable column. Water section: `WATER`
  label with `1.9 of 2.0 L`, a card of shared `WaterLogRow`s (time then amount in DM Mono, 48×48
  `Edit` and quiet `Delete` actions with 8px gap — identical to the Water log sheet), then `Add
  water`. Editing or adding opens the shared `waterAmountSheet` (big centred
  amount stepper, 50–2,000 ml in 50 ml steps, contextual date support for the day, quiet Cancel
  and Add water / Save) over the scrim; deleting
  a glass asks `Delete this glass?` (primary `Delete glass`, quiet `Keep it`). Editing or adding
  uses the shared amount sheet with contextual support for that day; the other recorded rows have
  matching day-detail variants (Wed 11 1.2 L / 3 of 6 / 2 of 4 / 4 min; Tue 10 2.1 L / 6 of 6 / 4 of
  4 / 8 min / wind-down Done; Mon 09 1.6 L / 4 of 6 / 2 of 4 / 6 min / wind-down Done; Fri 06 1.8
  L / 5 of 6 / 3 of 4 / 5 min; Thu 05 1.5 L / 4 of 6 / 2 of 4 / 4 min / wind-down Done), each with
  its own date title and record copy. A
  dark History preview sits beside (`historyDarkScreen`). Practices section:
  `PRACTICES` card with `Eye breaks` (`5 of 6 done`), `Body resets` (`3 of 4 done`), `Breathing`
  (`6 min`) and `Wind-down` (`Done`), each with quiet `Delete` and a confirm sheet `Delete this
  entry?`; editing a practice record is deferred past v1 (see spec). `Delete day` opens
  `Delete Thu 12?` with primary `Delete day` and quiet `Keep it`, returning to History after
  deletion.
- **Water-only correction is the v1 scope**: water logs can be added, edited and deleted on any
  day (shared amount sheet and confirms); practice records can be deleted with a confirm only;
  per-practice editing is deliberately deferred. There is no streak, no percentage, no aggregate
  score.
- History day detail has no nav bar; it returns to History. History itself keeps the pinned nav
  with History active (Now and Settings tabs wired; labels read Now / History / Settings).

### Settings

Settings is app-level only. There is no PRACTICES section and no Wind-down time row; each
practice's goal, intervals, routines, defaults and wind-down time live in its Now widget's
settings sheet. The 412×915 page scrolls under a pinned nav.

- Title `Settings`, then a caps `SCHEDULE` header row with only the label — no saved pill and no
  reserved notice space.
- SCHEDULE is one flat card with one full-width actionable row carrying a 20px chevron in
  InkMuted: the **Schedule** summary entry row — label `Schedule`, then the weekly default and
  overrides in DM Mono (`Every day 08:00–00:00 next day` for the default week; with an override,
  `Every day 08:00–00:00 next day` / `Sat 10:00–02:00 next day`). There is no Reminders-days line.
  It opens the Schedule editor, the one place to edit default hours and per-day overrides.
- The derived Day and Night windows are not repeated on Settings; they live in the editor's
  `What this sets` card and follow every saved timetable. After Save, Settings simply returns
  with the updated Schedule row — no `Schedule saved` pill or notice.
- REMINDERS: sound and vibration switches on, then plain-language permission rows —
  `Notifications` with DM Mono value `On` / `Off` and a chevron, and `Alarms and reminders` with
  `Granted` / `Not granted` and a chevron (plus the quiet fallback note "Reminders may arrive a
  few minutes late." when not granted). Every state of these rows opens the permissions sheet,
  which carries the matching variant and copy; the rows are never dead toggles. At default type
  every Settings row, including the Sound and Vibration switch rows, shares the same 56dp height
  (55dp content + 1dp rule) with the 44×24 switch vertically centered and no extra switch-row
  padding or min-height; rows use `heightIn` and grow with type, and value rows stack their
  value/chevron below the label at ≥1.4×.
- DATA: a single header row (24dp minimum, growing with the pill) holds caps `DATA` and, after a
  completed action, the compact pill `Export saved` or `Data imported` (no layout shift). The card holds
  three actionable rows: **Export data** (opens the Export data sheet), **Import data** (opens the
  Import data sheet) and **Clear history** (opens the quiet confirm sheet `Clear all history?` —
  "This deletes every recorded day, including water, breaks, breathing and wind-down. Scheduled
  reminders are cleared too. This can't be undone." primary `Clear history`, quiet `Keep it`).
  - **Export data sheets** (`blocks/exportDataSheet.elyx`): base info sheet (title `Export data`,
    support, `What's included` card listing Water log / Practice history / Settings, `FILE` card
    `respire-backup-2027-01-01.json` with "Version 1 backup, named for today. You can rename it
    in the picker.", privacy note, primary `Choose where to save`, quiet `Cancel`); empty-data
    variant (support "No records yet. The backup includes your settings.", Water log and Practice
    history read `No entries yet.`, Settings included, same actions); transient exporting sheet
    (`Saving your backup.`, file card `Version 1 backup.`, "Writing the file where you chose.",
    no actions); failed sheet (`Couldn't save the backup`, "The backup file wasn't saved. Your
    data on this phone is unchanged.", "Android didn't finish writing the file. Try another
    location, or check that the storage is available.", primary `Try another location`, quiet
    `Done`); and the returning Settings state with the `Export saved` pill beside DATA.
  - **Import data sheets** (`blocks/importDataSheet.elyx`): overview sheet (title `Import data`,
    support, `What importing does` card — Replaces everything / Rebuilds reminders / Stays on this
    phone — note that Android's file picker opens next and nothing changes until confirmed,
    primary `Choose file`, quiet `Cancel`); transient reading sheet (`Reading the backup.`,
    chosen file name, "Checking the file before anything changes.", no actions); valid confirm
    sheet (`Replace all data?`, file name, `Exported 28 Dec 2026 · Respire 1.0.0`, counts
    Recorded days / Water log / Practice history / Settings, consequence and schedule rebuild,
    "Nothing changes until you tap Replace data.", primary `Replace data`, quiet `Keep it`);
    empty-backup confirm variant (`None` / `No entries` / `No entries` / `Included`, note that
    records are replaced with none and settings restored); wrong-file sheet (`Not a Respire
    backup`, "This file wasn't exported from Respire.", "Choose a backup file saved with Export
    data. Other files can't be imported.", "Nothing on this phone has changed.", primary `Choose
    another file`, quiet `Done`); damaged sheet (`Backup couldn't be read`, "This backup file is
    incomplete or damaged.", "It can't be opened safely, so none of it was imported.", unchanged
    line, `Choose another file` / `Done`); newer-version sheet (`Backup needs a newer Respire`,
    "This backup was made by a newer version of Respire.", "Update Respire, then try importing
    this file again.", unchanged line, `Choose another file` / `Done`); save-failed sheet
    (`Couldn't import data`, "Android didn't finish saving the backup's data.", "Try again, or
    choose another file.", unchanged line, primary `Try again`, quiet `Done`); and the returning
    Settings state with the `Data imported` pill beside DATA and the Schedule row reflecting the
    backup's timetable. Dark previews exist for the export sheet, import overview and replace
    confirm.
- ABOUT: one flat card with four rows — `Version` with DM Mono value `1.0.0` (non-clickable),
  `Developer` with value `Ronak Harkhani` (non-clickable), `GitHub` with value `AxonDragonScale`
  and a quiet chevron (opens `https://github.com/AxonDragonScale` in the system browser), and
  below the card the quiet note "Nothing leaves the phone. No account, no telemetry and no medical
  claims." (Export and import use the phone's own system pickers; nothing leaves the device unless
  the person chooses a backup file.)
- **Dev Tools (debug builds)**: debug builds show a `DEV TOOLS` section with one `Dev Tools` row
  after About and the privacy note, opening the shared devtools screen (log viewer, storage
  viewer); release builds omit it and the design shows no debug entry.
- Each section is a caps label over a flat Surface card of `SettingsRow`s; values sit in DM Mono;
  the last row in a card drops its hairline. Variants show notifications off (`Off` with chevron
  to the permissions sheet), exact alarms off (`Not granted` with chevron and fallback note), the
  permissions sheet overlay in all-on / notifications-off / alarms-off states, the clear-history
  confirm overlay, the export and import sheet/outcome states, the `Export saved` / `Data
  imported` pills, and dark appearance (including export/import dark sheets). Overlays hide the nav
  and use the shared scrim.
- The permission and delivery state is shown as words, not a toggle that silently does nothing.

### Schedule editor

A full-screen sub-page outside the nav, opened from Settings' Schedule row; Back or Save returns
to Settings with the Settings tab still active. It edits the default day hours and per-day custom
overrides only — no Reminders switch, no Rest day and no copy tray; wind-down time and its
breathing technique live in the Wind-down settings sheet on Now. Nothing is saved until the pinned
**Save**. There is no `Unsaved changes` cue above Save in any draft state.

1. **Header** (`SubPageHeader`): a 48×48 `BackButton` at the left and the Fraunces masthead
   `Schedule`; the support line is hidden (no subtitle). Back with no edits returns to Settings at
   once; Back (or system back) with unsaved edits opens the `DiscardSheet` overlay on the
   theme-aware scrim: title `Discard changes?`, body "Your edits to this week aren't saved.",
   primary `Keep editing` (returns to the specific draft that opened it), quiet `Discard changes`
   (leaves to Settings without saving). No silent loss; the Save bar is hidden while the discard
   sheet is up.
2. **Scrollable column** (20px margins, 12px gap, scrolls between header and Save bar):
   - **Weekly timetable card** — the onboarding `HoursCard` in its post-onboarding role, without
     StepDots or Skip: the prominent Every day default card (`08:00` → `00:00` next day) and the
     seven day rows with `Default` / `Custom` status and 24-hour phase bands (no same/different
     toggle, no day-chip strip, no `Tap a day to edit` cue). Tapping a day expands that same tile
     in place with no separate inner card and no repeated day title: flat open row (Breath border
     on the tile, Wash plane, SemiBold Breath day name with 2px underline, turned chevron), state
     line `Using default` or SemiBold `Custom time`, the two stacked 56dp-minimum time fields
     (`Day starts`, `Day ends` with `next day` under the end when needed; label stacks above the
     time at ≥2.0×; opening the shared 24-hour picker in draft mode with Cancel / Set), the quiet
     `Use every day` reset action on a custom
     day, and the derived note with the Now wind-down pointer ("Wind-down is set on Now.").
     Changing a field on an inherited day makes it custom; `Use every day` returns it to the
     default. The default card steps aside while a day editor is open. Tapping the open row again
     collapses it back to the overview. The custom-Saturday draft shows `10:00–02:00 next day` with
     the wrapped band and "Runs past midnight · Night 02:00–07:00"; edge states are full-day
     `08:00–08:00 next day` with "Full 24-hour day · no night hours", early end `08:00–21:00`
     with Night `21:00–07:00`, and the default 00:00 / custom 02:00 ends all state `next day`.
     The per-origin picker overlays show one context title (`Every day · starts`, `Every day ·
     ends next day`, `Monday · starts`, `Monday · ends next day`, `Saturday · starts`, `Saturday ·
     ends next day`), no support line and no 24-hour note, show that draft's current time, and
     return to it on Cancel or Set.
   - **What this sets** (`RhythmSummary`): phase bars and Day and Night per matching day group,
     recomputed live; its Wind-down row is hidden in the editor (wind-down is configured on Now),
     while the per-day note still names the resulting wind-down time when set there.
3. **Pinned Save bar**: a 1px Rule hairline over Ground and one full-width primary `Save` button
   (372 wide, 48dp minimum height that grows with wrapped text, 24px bottom safe area) with no cue
   above it. Save commits the default hours and any
   per-day overrides, drops any live reminder and rebuilds the schedule; pause state and Night
   still gate delivery. Save with no changes (pristine states) returns to Settings at once without
   rewriting or dropping a reminder. On success Settings returns with the updated Schedule row and
   no saved pill or notice. If the write fails, the editor stays open on the draft with a quiet
   error line in ink and words.
   - Per-draft discard overlays exist for the custom Saturday draft, full-day draft and early-end
     draft; each `Keep editing` returns to that exact draft, and `Discard changes` leaves to
     Settings.

States in `screens/schedule.elyx`: landed default-week overview (pristine Save returns to
Settings, no unsaved cue), pristine inherited Monday day edit (`scheduleDayEditScreen`), custom
Saturday overview and open editor (`scheduleCustomScreen`, `scheduleCustomEditScreen`), full-day
and early-end edge drafts (`scheduleFullDayScreen`, `scheduleEarlyEndScreen`), per-origin picker
overlays (`scheduleDefaultStartPickerScreen` / `scheduleDefaultEndPickerScreen`, day, custom and
full-day/early-end pickers), per-draft discard overlays (`scheduleDiscardCustomScreen`,
`scheduleDiscardFullDayScreen`, `scheduleDiscardEarlyEndScreen`), and a dark preview
(`scheduleDarkScreen`). The editor composes `HoursCard` (which carries `WeekDayRow`,
`WeekPhaseBand`, `WeekDayEditor`, `TimeField`, `ShelfCard` and `Button`), `RhythmSummary`,
`TimePickerSheet`, `DiscardSheet`, `Button`, and `SubPageHeader`/`BackButton`. It does not import
`DayToggle` or `Snackbar`.

### The notification

- **Android contract:** the system owns the notification container — its Surface card shape, app
  identity/small icon, clock and expand affordance. Respire's RemoteViews content
  (`components/feedback/notification.elyx` `practiceNotification`) supplies only the reminder
  line, an optional second Eye breaks line, and the 48px action row in a wrapping column; it
  carries no app-name/time eyebrow, per-practice glyph header or outer card shape, so nothing
  doubles up or clips inside the real system notification. `systemNotification` and its variants
  are clearly labelled preview-only wrappers that simulate the system shell (Surface card, glyph,
  `RESPIRE · NOW`, time) for `flows/notifications.elyx` and the gallery; they are not the app's
  notification layout. Onboarding's `ReminderPreview` is likewise a static picture of the whole
  system notification, not RemoteViews content.
- Five content variants plus the Eye breaks second-line option: Eye breaks (`14:20`, "Look at
  something 20 feet away for 20 seconds."), Eye breaks second line (adds "Then sit back to arm's
  length from the screen."), hydration (glass, `15:00`, "Time for a glass of water."), Breathing
  (lantern, `16:00`, "Breathe for 2 minutes."), Body reset (figure, `15:00`, "Neck and shoulders,
  30 seconds.") and Wind-down (lamp, `23:30`, "Breathe, ease your neck and shoulders, then dim the
  lights."). The preview shell supplies the per-practice glyph and time in its system header; the
  reminder line says what to do and is not copied from a Now card.
- Actions per variant: Eye breaks, Breathing, Body reset and Wind-down show `Done`, outlined
  `Snooze`, quiet `Skip`. Hydration shows quick-add amounts `250 ml` (primary) and `500 ml`
  (outlined) followed by outlined `Snooze` and quiet `Skip` — quick-adds replace `Done`, because
  logging a glass is the answer. Never a count of missed reminders.
- Flow destinations: Eye breaks Done / tap → its session countdown (base or second line);
  Breathing Done / tap → Breathing session; Body reset Done / tap → Neck and shoulders routine;
  Wind-down Done / tap → Wind-down runner; hydration quick-adds → Now logged with Undo snackbar;
  Snooze and Skip for every variant return to Now. The flow board keeps at least 208px screen
  gutters.

### Flows

Seven boards in `flows/`, each with `draw-connections: .true` and connections defined on actions
(plus outcome connections on transient export/import states and picker-cancel returns):

- `onboarding.elyx` — rows of Welcome → Hours → Permissions states → Ready → clean Now; the Hours
  default overview, inherited Monday open, custom Saturday overview and open editor, full-day edge
  overview/edit, the default and per-origin pickers, open-row collapse connections, and Now after
  an onboarding exit.
- `today.elyx` — base Now, notifications off and Do Not Disturb single banners, the three paused
  results, the three pause-sheet selections (radio list), the four permissions-sheet states
  (two cards), late Day, Night, complete, over goal, scheduled breathing, logged, log deleted,
  Water log/empty/edit and Log amount, and the five multi-banner stacks (Notifications off +
  Do Not Disturb, Notifications off + Paused, Paused + Do Not Disturb, all three, Night with
  Notifications off + Do Not Disturb). Dark and dark triple-banner previews are top-level in
  `screens/today.elyx`.
- `sessions.elyx` — Eye breaks base and second line (`Not now` top-right); Breathing
  Inhale/Hold/Exhale/Paused/Resumed (Hold 7 s, session 1:45) with `Cancel` top-right while active,
  then Complete/Ended early with only Done; Body reset routines Wrists step 1/2, Neck step 1/2,
  Jaw steps 1/2/3, Stand steps 1/2/3 with `Cancel` top-right and the last step exiting to Now (no
  Complete screen); Wind-down Breathe/Neck/Lights with `Not tonight` top-right, then
  Complete/Partial with only Done.
- `navigation.elyx` — Now, History, Settings; History empty; History day detail for each recorded
  row (Thu 12, Wed 11, Tue 10, Mon 09, Fri 06, Thu 05) and its add/edit water, delete
  glass/practice/day overlays; Schedule editor. Tab labels read Now / History / Settings.
- `settings.elyx` — Settings, notifications-off/exact-alarms-off Settings, three settings
  permissions sheets, clear-history confirm, Export data states and Import data states; Schedule
  overview, inherited day edit, custom Saturday overview/open, early-end and full-day drafts,
  default/day/custom/full-day pickers, and per-draft discard overlays. Dark Settings, Schedule and
  export/import sheets stay top-level previews in the screen files.
- `practiceConfig.elyx` — Now, the Hydration/Eye/Body reset/Breathing/Wind-down sheets and bound
  states (max, second line off, locked, scheduled, custom), time pickers, technique pickers,
  Custom technique three and four phases, and Wind-down custom.
- `notifications.elyx` — the five reminder preview shells + Eye breaks second line + dark preview,
  each wrapping the platform-agnostic notification content in the labelled simulated system shell
  and wired to Now, Now logged, Eye breaks sessions, Breathing, Body reset Neck routine and
  Wind-down.

Flow boards keep at least 208px gutters (620px column pitch) and 300px clear beside right-hand
items with docs; every board is rendered into the canonical `respire-previews/` gallery.

## Copy

- Say what to do now, never what you failed to do. "Look at something 20 feet away for 20 seconds",
  not "You missed your eye break."
- Short, plain, no exclamation marks, no "just", no "don't forget".
- The app never claims a medical benefit. Hints describe the technique ("about 5.5 breaths a minute"),
  not a diagnosis or a promise.
- A reminder names the practice; a session names the phase.
- Where the app can't know something — whether you dimmed the lights, whether you actually stood
  up — the copy says so rather than pretending.
- No gamification: no percentage scores, no "fill to 100%" achievement. Lantern size is phase, not
  progress; only the glass shows a real amount.
- Errors and warnings are ink and words, never red.

## Motion and haptics

- **Settle:** damped 240–280ms with `cubic-bezier(0.22, 0, 0, 1)`. No bounce, spring, overshoot or
  celebration. Cards rise 4dp and fade on entry.
- **The breathing lantern is the only continuous motion:** its size follows phase progress
  continuously — inhale grows from minimum to maximum, hold stays at maximum, exhale shrinks from
  maximum to minimum, matched to the phase timing. Eye beads retire one per second; Body reset
  pose changes crossfade and the last step exits straight to Now; the lamp dims by a neutral
  crossfade from Surface to Wash / Ink to InkMuted; water rises 240ms on log.
- **Haptics:** one tick at each breathing phase boundary and Body reset step boundary, the same
  tick that paces routines; one soft confirm at completion. The optional tone follows the same
  timing.
- **Reduced motion:** the lantern snaps at phase boundaries instead of swelling — Inhale and Hold
  use maximum size, Exhale uses minimum; pose changes crossfade over 100ms; beads still retire
  stepwise; no other continuous animation.
- No confetti, no streak animation, no reward loop. Screen transitions are quiet.

## Accessibility

- Phase and state are conveyed by text, shape, and haptics, never by colour or motion alone: step
  words (`Done`, `Now`, `Skipped`), bead shapes (filled check / ring and dot / empty RuleStrong
  ring), and phase labels.
- A session is fully usable with the screen off or without looking.
- Touch targets are at least 48dp: buttons, pebble chips, tiles, tick box, header actions,
  notification actions, exit text, and every stepper ±, switch, choice chip, day row, time field
  and Done in the sheets. The one deliberate exception is each Now widget's quiet adjust control:
  a 44dp target around a 36px circle, kept smaller so the five headers stay calm; it is still
  comfortably tappable and is never the widget's primary action.
- Text scales with system size; layout stacks grow and cards never clip; the phase label and timer
  never truncate (tabular figures keep numbers steady). Practice sheets and pickers scroll when
  type grows instead of clipping, with Done pinned; QuickAdd pebbles wrap instead of squashing;
  week rows grow and the phase ribbon stays legible at larger type.
- Each widget's adjust control carries a spoken label naming its practice (`Adjust hydration`,
  `Adjust eye breaks`, `Adjust body reset`, `Adjust breathing`, `Adjust wind-down`); a sheet
  announces its title when it opens, and every stepper, switch, choice chip and time field carries
  its row label, current value and range or step. Selected chips use a heavier label and a
  restated pattern or note, never fill alone; steppers and switches are not colour-coded. The
  pause choices are a radio list (accessible radio group): selection is carried by the filled
  Breath dot and ring plus SemiBold label, not colour alone, and the end-time meta (`until 16:00`,
  `until 08:00`) stays in DM Mono. Locked or unavailable targets stay in place with the reason in
  words.
- The open week day tile is conveyed by its Breath border, Wash plane, flat in-place open row
  (SemiBold underlined day name and turned chevron), the inline editor content growing inside the
  same tile, and the `Default` / `Custom` status words. Time fields and the `Use every day` reset
  action are 48dp with spoken labels; changing a day to custom and back is announced by the state
  line and note, never colour alone.
- The Breathing band is one accessible button that starts a session (content description like
  `Breathing, 2 min, 4-7-8. Start session`) with the quiet adjust control as its own separate
  action, matching the other Now widgets; there is no Begin pill. Each session's top-right exit
  is a 48dp text action with a spoken label (`Not now`, `Cancel`, `Not tonight`) that cancels
  without recording; system Back mirrors it on active screens and Done on result screens. Body
  reset's last step exits automatically after recording once, so focus returns to Now rather than
  a completion screen.
- Every action that exists in the app also exists in the notification with a screen reader; notification RemoteViews content exposes the reminder line and action labels while the system supplies the container and header semantics.
- **Contrast verified in both palettes (see foundations board):** body/secondary/action text meets
  WCAG AA on every plane it appears on — light ink 11.61–14.48:1, muted 4.97–6.20:1, breath
  4.99–6.23:1; dark ink 10.41–15.08:1, muted 4.79–6.93:1, breath 6.64–9.61:1; primary button
  labels 6.23:1 light (cream #FAF6ED on Breath #2C655D) and 9.61:1 dark. Rule borders are decorative and never the only cue for
  meaning; `ruleStrong` control outlines and state marks clear 3:1 against Ground, Surface, Wash
  and BreathSoft in both palettes (light 3.05–3.80:1; dark 3.31–4.80:1).
- State is never colour alone; dark mode derives every plane from `appearance=dark`; no raw hex in
  screens or components.

## Cross-cutting states

| State | How it reads |
|---|---|
| Night | Sill swaps the day glyph for a moon and reads `Night · until 07:00`; no extra note line under the sill; cards stay at full contrast with state lines (`Back at 08:20`, `Back at 09:00`, `Night until 07:00`) while Hydration stays plain with no Night note, and Wind-down (done for tonight) leads; nothing fires |
| Late Day | The sill reads `Day · next 23:30`; Wind-down leads the column at 23:30 while Day is still on; daytime practices state `Back tomorrow 08:20` / `Back tomorrow 09:00` in words; same windowsill cards stay in place |
| Paused | A 64px banner naming when it ends (`Paused until 16:00` / `Paused until tomorrow 08:00` / `Paused until you resume`) in the banner stack, header action reads `Resume` and resumes immediately, the sill line names the pause, only Eye breaks (`3 of 6 · paused`), Body reset (`Paused · Wrists and forearms`) and Wind-down (`23:30 · paused`) swap their next cue for a short paused line while Hydration and Breathing stay clean, and every manual action still works at full contrast; the pause sheet shows the three choices as a radio list with end-time meta and no support paragraph, the primary naming the choice (`Pause until 16:00` / `Pause for tonight` / `Pause until I resume`). Resume from a stacked paused state clears only the pause: Paused + Notifications off → Notifications off, Paused + Do Not Disturb → Do Not Disturb, all three → Notifications off + Do Not Disturb, paused alone → clean Now |
| Paused | A 64px banner naming when it ends (`Paused until 16:00` / `Paused until tomorrow 08:00` / `Paused until you resume`) in the banner stack, header action reads `Resume` and resumes immediately, the sill line names the pause, only Eye breaks (`3 of 6 · paused`), Body reset (`Paused · Wrists and forearms`) and Wind-down (`23:30 · paused`) swap their next cue for a short paused line while Hydration and Breathing stay clean, and every manual action still works at full contrast; the pause sheet shows the three choices as a radio list with end-time meta and no support paragraph, the primary naming the choice (`Pause until 16:00` / `Pause for tonight` / `Pause until I resume`). Resume from a stacked paused state clears only the pause: Paused + Notifications off → Notifications off, Paused + Do Not Disturb → Do Not Disturb, all three → Notifications off + Do Not Disturb, paused alone → clean Now |
| Notifications off | The 64px `Banner` on Now in the stack with **Turn on**; the same row in the permissions sheet and Settings, where the row reads `Off` with a chevron to the permissions sheet/system screen |
| Exact alarms not granted | The permission row and Settings say it in plain words — "Reminders may arrive a few minutes late"; the app keeps working, inexactly |
| Do Not Disturb on | The 64px `Banner` in the stack names it as the reason reminders are silent — the app's own state is not blamed — with `Open settings` |
| Multiple banners | Notifications off → Paused → Do Not Disturb stack vertically with 8px gaps above the cards inside the scrolling column; two or three push cards down and nothing clips or overlaps the nav, snackbar or sheets |
| Permission just granted | The banner disappears on return; there is no "you're all set" celebration |
| Both permissions granted in onboarding | The step returns as **Ready** with both cards `On` / `Granted`, reasons "Reminders can appear on screen." / "Reminders arrive on time.", intro "Reminders and alarms are on.", footer naming Settings, and **Start**; Now opens with no banner |
| Notification permission refused twice | The Notifications card stays `Off` with the settings hint and the button becomes **Open notification settings**; no red, no scolding |
| Custom day override | The Every day default card stays at 08:00–00:00 next day; an overridden day shows Ink times and `Custom` with its own phase band, while other days stay muted `Default`; the summary groups default days and the override with a bar each, honest about Night and wind-down around it |
| Day past midnight / full 24-hour day / early end | End field says `next day`; the note reads `Runs past midnight · Night 02:00–07:00`, `Full 24-hour day · no night hours` or `Night 21:00–07:00` with its wind-down time; derived times stay visible, never red |
| Schedule saved | Settings returns with the updated Schedule row and no saved pill or notice; the `SCHEDULE` header contains only its label |
| Save with no changes | Settings returns at once; nothing is rewritten and no live reminder drops |
| Practice settings opened | The widget's quiet adjust control opens its one bottom sheet over Now on the shared scrim token; changes apply on tap, Done or Back closes with them kept; no Save or discard dialog and no cue above Done |
| Practice settings while paused, banner showing, Night or a done widget | The adjust control stays in the widget header and its sheet opens and saves; the sheet is configuration, not a reminder, so pause and Night gates still govern delivery only |
| Wind-down time or technique changed | The Wind-down sheet's time field or selected technique chip shows the new value (derived 23:30 with `Use day-end default` hidden, or explicit 22:30 with the reset shown); the widget's header time and the schedule's per-day note follow the chosen time, with days whose hours don't include it falling back to 30 min before their end |
| Back with unsaved edits | The `Discard changes?` sheet sits over the shared scrim on the editor: `Keep editing` returns to that draft, `Discard changes` leaves without saving; Save bar hidden |
| Schedule editor on dark | Same composition from `appearance=dark` tokens; back chevron, day rows, time fields, summary, pinned Save bar and scrim follow the palette |
| Export data | Info sheet explains included data and the dated file; Android save picker; transient Saving sheet; `Export saved` pill beside DATA or `Couldn't save the backup` sheet (never claims saved on failure); empty data still exports settings |
| Import data | Overview sheet explains replace/rebuild/local; Android file picker; transient Reading sheet; valid confirm (or empty confirm) then `Replace data`; `Data imported` pill beside DATA and Schedule row reflects backup; wrong/damaged/newer/save-failed sheets all say "Nothing on this phone has changed." with no red |
| Nothing recorded yet | Empty states say what will appear here and offer the one action to start; History's quiet `Go to Now` returns to the sill |
