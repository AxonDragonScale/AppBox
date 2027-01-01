# Limitless design project (Elyx)

This folder is a self-contained Elyx project: the UI design for Limitless, kept beside the app
module it describes. Open the folder in Elyx, or run the `elyx` CLI from here. The Compose source
under `apps/limitless/src/main/java/com/axondragonscale/limitless/ui/` is the source of truth for
layout, states and exact copy; `model/HabitColor.kt` and `model/*` hold the domain enums mirrored
here. Tokens are generated from the same MaterialKolor 5.0.1 schemes the app uses at runtime.

## Layout

```text
tokens/        colour scheme (neutral Monochrome light/dark + 18 HabitTheme TonalSpot pairs
               + fixed DevTools dark palette), habit seed colours and heat-map shades,
               Kodchasan type scale (+ DevTools and widget platform-font contexts), shape,
               spacing, widget dimensions/densities
foundations/   design-system.elyx: cover, colour roles, 18 habit seeds, type specimen, shape/spacing
components/    actions/, cards/, feedback/, inputs/ — one Compose component family per file;
               widgets/ — widget record button, habit row, day cell, progress bar and config rows
blocks/        composed screen sections: habit cards' surfaces, stats widgets, history list,
               HabitCalendar, goals/reminders sections, RecordHabitSheet, day summary
screens/       full route states, one file per route (home, habit, editor, habitDay, stats,
               settings, devtools, recordSheet overlays); widgets/ — Today's Progress and
               Single Habit widget states plus both per-widget configuration activities
flows/         navigation overview plus homeStates, habitStates and statsSettingsStates boards;
               widgetStates, widgetConfigStates and widgetInteractions boards
fonts/         the 12 Kodchasan TTF variants copied from apps/limitless/src/main/res/font
icons/         Material-style 24px SVGs, ring arcs, progress arc, GitHub mark and app leaf mark
```

Imports only go downward: `tokens` → `components` → `blocks` → `screens` → `flows`. A component
never imports a screen; a block never imports a screen. `foundations/design-system.elyx` imports
tokens only. Screens import another screen only to name a connection target; the graph stays
one-way (`home` → `settings`/`stats`/`editor`/`habit`/`habitDay`/`recordSheet`, `habit` → `editor`/
`habitDay`/`recordSheet`, `habitDay` → `recordSheet`, `settings` → `devtools`).

## Rules for this project

- **Dynamic theming is token-driven.** `tokens/colors.elyx` holds MaterialKolor's Monochrome
  scheme (`rememberDynamicColorScheme(Color.Black, darkTheme, PaletteStyle.Monochrome)`) as the
  context-free light values. `tokens/colors-dark.elyx` (`@context(appearance="dark")`) is the dark
  Monochrome scheme. There is no invented fixed brand palette; every role name is an M3
  `ColorScheme` role. `canvas` is board-only and is never referenced inside a screen, block or
  component. The one fixed-palette exception is **DevTools**: `DevToolsTheme` from `:core:devtools`
  pins a fixed dark `DevToolsColorScheme` (`background #0E1013`, `surface #171A1F`,
  `surfaceContainerHigh #20242B`, `primary #5FD3A6`, `error #F2B8B5`, `onSurface #E6E9EE`,
  `onSurfaceVariant #98A0AC`, etc.). `tokens/devtools-colors.elyx` mirrors it under
  `@context(devtools="true")` and `screens/devtools.elyx` opts in with `@with-context(devtools="true")`;
  appearance, HabitTheme and dynamic colour never reach that screen.
- **Per-habit HabitTheme is a context axis.** `tokens/habit/<seed>-light.elyx` and
  `<seed>-dark.elyx` hold the 18 MaterialKolor `TonalSpot` schemes seeded from each `HabitColor`
  (`RED`…`BROWN`, lowercase context values). A screen layer opts in with
  `@with-context(habit="red")` (or `blue`, `teal`, `green`, `purple` for the sample states); dark
  rendering uses `elyx render --context appearance=dark`. `habitSeed` is a design-only token in
  each scheme: it resolves to the raw `HabitColor` seed inside a habit context (heat maps, month/
  week cells, chart bars, rings and streak counts in Compose use `HabitColor.color`) and to the
  neutral primary outside one. `HabitColor` seeds also live in `tokens/habit-colors.elyx` with
  pre-mixed 25/50/75/100% heat-map shades (`palette.habitShades`) and the fixed widget accents
  `positive`, `warning`, `onSeedDark`, `onSeedLight`.
- **Habit context is applied at the top level.** `@with-context(habit=…)` goes on the top-level
  screen layer, not a nested layer. `homeRecordSheet` uses the RED habit context for its sheet, so
  its underlying Home list picks up the tint under the 80% scrim; the standalone
  `screens/recordSheet.elyx` overlays show every sheet state on a clean scrim. `habitNoGoals` is
  BLUE, `habitNoActivity` GREEN, `habitDay*` TEAL, `editorCreate` PURPLE, all other habit screens RED.
- **Fonts are Kodchasan everywhere, except DevTools and home-screen widgets.**
  `tokens/typography.elyx` contains the 12 `use "fonts/…"` statements and the M3 type scale
  (display, headline, title, body, label tokens plus micro/nano/pico for heat-map labels). Text
  always uses `typo.fontFamily.main` and size/style/line-height tokens; never raw font sizes,
  style names or colours. DevTools and the widgets are the typography exceptions: `DevToolsTheme`
  pins `typography = Typography()` (Roboto on Android) via `tokens/devtools-typography.elyx`
  under `devtools="true"`; home-screen widgets use the platform system face (Roboto on Android)
  via `tokens/widget-typography.elyx` under `widget="true"`, applied with
  `@with-context(widget="true")` on every widget screen/top-level widget board instance. Their
  config activities are app Compose UI and stay Kodchasan. Roboto is not bundled in `fonts/`, so
  renders fall back to the system sans face.
- **Home-screen widgets.** `screens/widgets/todayProgressWidget.elyx` and
  `screens/widgets/singleHabitWidget.elyx` are launcher items at 2×2 (180×180), 4×2 (380×180)
  and 4×4 (380×380), resizable, with `widget.size.*` / `widget.radius.*` tokens from
  `tokens/widget.elyx`. Every size, including 2×2, is interactive: Today rows open the habit and
  carry a trailing record action (record actions open RecordHabitSheet in the `*OpenSheet`
  variants; Quick record is the default in config), overflow `+N more` and the header open Stats;
  Single Habit name/body opens Habit, day cells open HabitDay, the record action follows the
  record-behaviour setting, and the header action/tap targets match. The surface is the neutral
  Monochrome `surfaceContainer` with habit-colour accents (`palette.habitColors.*`, shades from
  `palette.habitColors` opacity or `palette.habitShades.*`), never a HabitTheme context. Widgets
  always show real habit names. Single Habit covers 2×2, 4×2 (+ current streak), 4×4 (+ Daily
  Goal card when present), no-goal, loading and missing/deleted fallback; Today covers partial,
  all-done, empty, loading, overflow and record-sheet variants. Config activities live in
  `screens/widgets/*WidgetConfig.elyx` as 412×915 Compose-style screens (habit picker, record
  behaviour `Quick record` / `Open record sheet`, Cancel/Save) and use the normal app font.
  `flows/widgetStates.elyx`, `flows/widgetConfigStates.elyx` and
  `flows/widgetInteractions.elyx` place variants with 720px board steps; the interaction board
  draws widget actions → Habit / HabitDay / Home / Stats / RecordHabitSheet and the launcher →
  config → Save widget flow. Dark key states are also pinned on the state boards with
  `@with-context(appearance="dark", widget="true")`; any state can also be rendered with
  `--context appearance=dark`.
- **Light and dark come from tokens.** Do not put raw colours (hex/rgb/rgba) in components,
  blocks, screens, foundations or flows. Use `colors.scheme.*`, `palette.habitColors.*`,
  `palette.habitShades.*`, `palette.accents.*`; use `opacity(token, 0.2)` or a fill map
  `{color: token, opacity: …}` for Compose `copy(alpha=…)`. Only tokens files and SVG assets
  contain literal colours. Dark previews use `elyx render --context appearance=dark` rather than
  duplicated dark screens.
- **Screens are 412px phone frames** (16px side gutter, 380px content, 348px inside 16px card
  padding). Fixed-length screens are 412×915: Home, Habit History (base `habitScreen`), Habit
  No goals/No activity, HabitDay, Settings and RecordSheet overlays. Long scroll states use
  `height: .auto` and say so in their `doc:`: Stats, Habit Stats tab, Editor, the Habit Calendar
  full variants (`habitCalendar`/`habitCalendarLoading` use `.auto`; the base Habit screen stays
  915) and DevTools. Bottom app bars are 56px plus a 1px `onBackground` 20% divider; top-aligned
  AppBar is a component variant (`appBarTop`). Draw real tap target slots (48px icon buttons, 32px
  compact slots, 40px text actions) as in Compose.
- **Compose, don’t redraw.** Screens and blocks instantiate `components/` and `blocks/`; components
  instantiate smaller components. A reusable visual lives in one source file only. Variants hold
  visual/state alternatives from the Compose previews (heat map/month/week, AppBar top/bottom,
  picker chip tones, switch on/off, segmented views, record sheet states, chart empty states,
  settings rows, etc.); copy and numbers are instance overrides. Spacing defaults to
  `spacing.gap.*` and radii to `metrics.radius.*`.
- **Sample data is fixed to a reference date.** The design freezes “today” to **Thursday 26
  February 2026** so heat maps, the week strip, the February 2026 calendar and monthly trends all
  agree. Preview counts follow the Compose preview formulas (e.g. Home's 180-day `sampleCounts`;
  GlobalActivityHeatMap's distinct-habits max-5 pattern). Home uses the Home preview habits
  (Meditation RED Heat Map, Exercise BLUE Month, Reading GREEN Week empty); Habit uses the Habit
  preview (Meditation RED, 3 times today, Daily 1 / Weekly 4 / Monthly 20 goals, History records
  formatted from the History preview timestamps in Asia/Kolkata); Stats uses the Stats preview
  (Today 2/4, This Week 42 vs 39, five consistency rows, empty activity, Weekly Rhythm, monthly
  trend); Habit stats widgets use their preview datasets (including HabitConsistencyRanking's
  six-row Full List preview variant); RecordHabitSheet's date+time preview uses
  `LocalDate(2025, 6, 29)` and its edit preview shows the record timestamp Jun 26, 2025 at 6:40 AM;
  Settings shows `Limitless v1.0` and package `com.axondragonscale.limitless`.
- **Copy lives literally in the layers** matching the Compose strings, `strings.xml` (only
  `app_name`) and `doc:` notes. Keep it in sync when app wording changes.
- **Docs on the canvas:** each top-level screen, component base and foundation section carries a
  short `doc:` (five lines or fewer) saying which state or role it shows. Don’t add heading text
  layers around a screen; its name and `doc:` are the heading.
- **Connections live on the action.** `flows/navigation.elyx` places the seven routes and record
  sheet overlays with `file { draw-connections: .true }`; connections are declared on the AppBar
  buttons, habit cards, Home's month/week day grids (`→ HabitDay`), the habit edit action, the
  Habit calendar grid (tap `→ HabitDay`, long-press `→ RecordSheet` time), HabitDay's record rows
  (`→ RecordSheet` edit), and the Settings Dev Tools row. State boards place variant instances
  without connections. Flows use 620px column/row steps (208px gutters) to keep canvas labels and
  doc callouts clear.
- **Overlays are states.** `RecordHabitSheet` is a block with default, time, date+time, future
  error, edit and delete-confirm variants; `screens/recordSheet.elyx` places them on the 80% scrim
  with the habit context, and Home/HabitDay show the sheet over their own screen (Home
  `homeRecordSheet`, HabitDay `habitDayEditSheet`). The Settings import confirmation is a state of
  Settings with a 32% scrim. The Settings `settingsRelease` variant shows the row hidden when
  `BuildConfig.DEV_TOOLS` is false.

## Known omissions and assumptions

- The Android 12+ Material You override (`dynamicLightColorScheme`/`dynamicDarkColorScheme` when
  Dynamic Theme is on) is not drawn as a separate palette: the project models the neutral
  MaterialKolor Monochrome base plus HabitTheme TonalSpot schemes. The Settings switch is shown as
  a preference state.
- `DevTools` is debug-only and mirrors the app-specific `LimitlessDevTools` header, App Info
  (Version 1.0 (1), Package) and Test Data (Seed Sample Data, Clear All Habits) on the
  `DevToolsSurface`-style list. The shared built-in App Actions, Diagnostics/host rows from
  `:core:devtools` are omitted. Its fixed dark `DevToolsColorScheme` palette (background `#0E1013`,
  surface `#171A1F`, surfaceContainerHigh `#20242B`, primary `#5FD3A6`, error `#F2B8B5`,
  onSurface `#E6E9EE`, onSurfaceVariant `#98A0AC`, etc.) and default M3 `Typography()` (Roboto,
  not Kodchasan) are a deliberate exception to the dynamic-token/Kodchasan rules, modelled by
  `tokens/devtools-colors.elyx` and `tokens/devtools-typography.elyx` under the `devtools="true"`
  context; appearance and HabitTheme never affect it. Roboto is not bundled, so renders fall back
  to system sans.
- `HabitDay.kt`'s preview records are timestamped 2025-02-12 in Asia/Kolkata while the preview
  `date` is 2026-02-12. The design uses the 2026 date consistently across the HabitDay rows,
  summary and edit sheet (Feb 12, 2026) rather than showing the preview's mixed years.
- `DailyHistoryChart` exists in the code but is commented out in `HabitStats.kt`; it is omitted
  from the Habit Stats screen (its preview states are not included).
- Backup export/import result messages are Android `Toast`s in Settings; only the Import Data
  confirmation dialog is drawn. External GitHub/Source links are shown as rows without connection
  targets.
- Scroll positions are chosen to show the interesting state: heat maps show the visible trailing
  19-week slice; MonthlyTrendChart shows the 8 trailing visible months of the 12-month chart;
  Habit History shows the 915px viewport clipped at the tab scroll area (all five records and the
  load-more spinner are visible in `blocks/historyList.elyx`), while Habit Calendar is rendered at
  full scroll height to show all rows.
- `TimeOfDayChart`, `WeeklyPatternChart`, `MonthlyTrendChart`, `TodayProgress` rings and streak
  cards are static layer drawings for the preview values, not data-bound charts (Elyx layers are
  fixed drawings; a data-driven chart would be a code component).
- Widget sample data is likewise frozen to Thu 26 Feb 2026: Today's Progress mirrors the Stats
  TodayProgress Partial preview (2 / 5: Meditation TEAL, Exercise ORANGE, Reading PURPLE pending;
  Journaling BLUE, Cold Shower SKY completed; All Done uses 4 / 4), and Single Habit shows
  Meditation RED 3 times today, current streak 14 days, 7-day counts 1/2/3/1/4/2/3 (red
  25/50/75/25/100/50/75%) and Daily Goal 3 / 1; its no-goal state uses Reading GREEN 0 today,
  0-day streak and an empty 7-day strip. Widgets are static layer designs; Glance/RemoteViews
  behaviour (quick-record updates, overflow truncation, live loading) is represented by states.

## Checks

```bash
elyx diagnostics                                  # whole project; resolve every new warning
elyx normalize -w path/to/file.elyx               # format in place
elyx render screens/home.elyx --ref homeScreen --no-annotations -o /tmp/home.png
elyx render screens/home.elyx --ref homeScreen --context appearance=dark --no-annotations -o /tmp/home-dark.png
elyx render screens/habit.elyx --ref habitCalendar --no-annotations -o /tmp/habit-calendar.png
elyx render flows/navigation.elyx --no-annotations -o /tmp/navigation.png
```

Renders are for review only: write them to a temp directory, never into this project.
