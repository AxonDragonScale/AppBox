# Cardy design project (Elyx)

This folder is a self-contained Elyx project: the UI design for Cardy, kept beside the app module
it describes. Open the folder in Elyx, or run the `elyx` CLI from here. The definitive behaviour
lives in the Compose code under `apps/cardy/src/main/java/com/axondragonscale/cardy/ui/`; the
design mirrors it, one state per route.

## Layout

```text
tokens/    colours, spacing, radii, typography, copy         (no layers)
icons/     24px Material-style SVGs and 46×35 EMV chip art    (no layers)
controls/  smallest reusable layers: buttons, chips, rows, card art, text field
blocks/    composed sections: app bar, bottom bar, tap prompt, vault states, dialog
screens/   full route states, one file per route (home, detail, vault, settings)
flows/     cardy-flow.elyx: the four routes wired with navigation connections
```

Imports follow the same direction (never upward): `tokens`/`icons` → `controls` → `blocks` →
`screens` → `flows`. A block never imports a screen; a control never imports a block. Screens may
import another screen only to name a connection target, as `home.elyx` and `vault.elyx` do.

## Rules for this project

- **Dark only.** `elyx.json` sets `baseAppearance: dark` and `canvasColor: palette.canvas`.
  `tokens/colors.elyx` mirrors `ui/theme/Color.kt` (canvas, surface, action, network, chip groups).
  Do not add an `appearance=light` context.
- **Screens are 393px wide phone frames.** Home, Vault, Settings and the dialog overlays are
  393×852 with 16px side gutters; the app bar and Home bottom bar (80px) include their safe
  areas. `detail.elyx` states use `height: .auto` so the full scroll length renders; in the app
  the top bar stays fixed and the content column scrolls under it.
- **Compose, don't redraw.** Screens and blocks instantiate `controls/` and `blocks/` components;
  edit the component and its instances follow. A reusable visual lives in exactly one place.
- **Variants for visual alternatives, overrides for data.** Network card looks live on
  `PaymentCard` variants; chip art on `emvChip` variants; top-bar actions on `appBar` variants;
  empty/unsupported copy on block variants. A screen switches a nested child with
  `@with-variant(...)` above that child's sub-block. Copy and numbers are per-instance overrides.
- **Nested override paths are per hop.** An override sub-block names a direct child of its
  target; descend through one sub-block per layer (`content { card { panValue { … } } }`).
- **Copy lives in `tokens/strings.elyx`** and mirrors the Compose screens. Keep both in sync when
  app wording changes.
- **Typography is Inter throughout**, the project default font; the app renders its platform font.
  PAN uses `letterSpacing.wide` in both; hex byte rows are Inter here while the app draws them in
  the platform monospace.
- **Docs on the canvas:** each top-level screen state and each exported component base carries a
  short `doc:` saying which state or role it shows (five lines or fewer). Don't add heading text
  layers around a screen. Keep 320px between screens in a row so doc callouts stay clear, and
  300px between canvas items when the right-hand one has a doc.
- **Sample data is consistent:** fresh read = Visa `4111 1111 1111 1111`, expiry `12/27`, AID
  `A0000000031010`; saved card = Mastercard `5500 0000 0000 4444`, expiry `03/26`, AID
  `A0000000041010`. Labels follow `CardReadResult.displayLabel` (`"Network - last4"`). Hex bytes
  and interpretation summaries come from `EmvTagInterpreter`.

## Checks

```bash
elyx diagnostics                          # whole project; resolve every new warning
elyx normalize -w path/to/file.elyx       # format in place
elyx render screens/home.elyx --ref homeNfcDisabled --no-annotations -o /tmp/out.png
```

Renders are for review only: write them to a temp directory, never into this project.
