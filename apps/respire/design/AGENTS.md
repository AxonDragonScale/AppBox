# Respire design project (Elyx)

This folder is a self-contained Elyx project: the UI design for Respire, kept beside the app module
it describes. Open the folder in Elyx, or run the `elyx` CLI from here. The visual contract lives
in `docs/apps/respire/ui.md`; behaviour lives in `docs/apps/respire/spec.md` and the Compose code
under `apps/respire/src/main/java/com/axondragonscale/respire/ui/`.

## Layout

```text
tokens/          colours (light + dark appearance), typography, spacing, shape and screen sizes
foundations/     design-system.elyx: cover, colour, typography, shape/layout, app icon
components/      actions/, cards/, guides/, feedback/ — one component family per file
blocks/          composed sections: hours card, permissions card, pause sheet, permissions sheet
screens/         full 412×915 phone frames, one screen family per file; onboarding/ for its steps
flows/           onboarding, today, sessions and navigation boards with navigation connections
```

Imports only go downward: `tokens` → `components` → `blocks` → `screens` → `flows`. A component
never imports a screen. Screens may import another screen only to name a connection target; keep
that graph one-way so connection targets stay easy to follow. `foundations` may import tokens only.

## Rules for this project

- **Light and dark come from tokens.** `tokens/colors.elyx` holds the seven app colour roles plus
  the board-only `canvas` colour, and imports the dark derivation in `tokens/colors-dark.elyx`
  (`@context(appearance=dark)`). `canvas` is intentionally a step away from `ground` so the canvas
  and page frames stay distinguishable; it is never used inside a screen or component. Do not put
  raw colours in components or screens. `foundations/design-system.elyx` is the one place that
  prints both palettes and the hex strings for reference.
- **One accent.** `breath` marks the breathing guide, the hydration fill, the active state and the
  primary action. Nothing else takes colour; no red for a missed reminder.
- **Soft by default.** Cards are 20, inner elements 12, buttons 16, pills and circles fully round.
  Screens are 412×915 with a 16px side gutter (380px content); Settings uses `height: .auto` so its
  full scroll is visible.
- **Compose, don’t redraw.** Screens and blocks instantiate `components/`; components instantiate
  smaller components. A reusable visual lives in one source file only. Variants hold visual states
  (active tab, switch on/off, practice progress, breath phase, banner action); instance overrides
  hold copy and numbers.
- **Copy lives on the instance.** Keep sample copy consistent with `docs/apps/respire/ui.md` and
  `spec.md`: what to do now, never what was missed; no scores, streaks, exclamation marks or “just”.
- **Connections live on the action.** A screen button names its destination screen in
  `connections`; flow files only place the screen instances and set `file { draw-connections: .true }`.
  Overlays are states of Today, not separate screens.
- **Docs on the canvas:** each top-level screen, component base and foundation section carries a
  short `doc:` (five lines or fewer) saying which state or role it shows. Don’t add heading text
  layers around a screen; its name and `doc:` are the heading.
- **Leave room between canvas items.** Screens in a flow sit at least 200px apart (the files here use
  208px gutters between 412px screens); keep 300px clear when the right-hand item has a `doc:`.
- **Dark previews:** add `@with-context(appearance=dark)` to a top-level copy or render with
  `elyx render --context appearance=dark`. Do not duplicate every screen just for dark.

## Checks

```bash
elyx diagnostics                            # whole project; resolve every new warning
elyx normalize -w path/to/file.elyx         # format in place
elyx render screens/today.elyx --ref todayScreen --no-annotations -o /tmp/today.png
elyx render flows/onboarding.elyx -o /tmp/onboarding.png
```

Renders are for review only: write them to a temp directory, never into this project.
