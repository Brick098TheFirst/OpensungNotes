# Material 3 theme research and token register

**Status:** Phase 0 — no theme approved and no `design/` code written; provisional preview tokens remain assumptions  
**Research date:** 2026-12-26 UTC  
**Reason:** Phase 1 is blocked until the human reviews and agrees with [RESEARCH.md](RESEARCH.md) and [FEATURES.md](FEATURES.md).

## Token register

The project brief requires one immutable appearance record per light/dark theme with `bg`, `panel`, `paper`, `paperBorder`, `accent`, `accentWash`, `border`, `text`, `textDim`, `surface`, `surfaceHi`, `menuBg`, `danger`, `disabledAlpha`, and `isDark`, exposed through a `CompositionLocal` and used to derive M3 colour roles.

No value below is approved for implementation. Research samples are recorded so that Phase 1 can measure them again against an identified device/build rather than seeding a palette from taste.

| Token | Light value | Dark value | Evidence / status |
|---|---|---|---|
| `bg` | **UNVERIFIED** | **UNVERIFIED** | CAND-LIST dominant background sample `#FCFCFC` is research evidence only, not an approved token. |
| `panel` | **UNVERIFIED** | CAND-EDITOR toolbar sample `#252525`; keyboard sample `#222222` is not necessarily Notes-owned | Current panel ownership and exact role **UNVERIFIED**. |
| `paper` | **UNVERIFIED** | CAND-EDITOR canvas sample `#010101` | Canvas sample only; page/template colours require a current reference. |
| `paperBorder` | **UNVERIFIED** | **UNVERIFIED** | No reliable border sample/derivation. |
| `accent` | CAND-LIST FAB sample `#F46A4E`; SUP-SEL selected accent approximately `#F26549` | CAND-EDITOR cursor blue `#4197FE` is not established as an app accent | **ASSUMPTION / not a token.** Different sources and states must not be blended. |
| `accentWash` | **UNVERIFIED** | **UNVERIFIED** | No measured wash colour. |
| `border` | **UNVERIFIED** | **UNVERIFIED** | Hairline/divider colour not reliably isolated. |
| `text` | CAND-LIST dark samples `#010101` / `#000000` | CAND-EDITOR light glyph sample `#FFFFFF` | Research samples only; M3 role mapping not approved. |
| `textDim` | CAND-LIST secondary-looking sample `#626262` | **UNVERIFIED** | Exact semantic role **ASSUMPTION**. |
| `surface` | **UNVERIFIED** | **UNVERIFIED** | No approved surface role. |
| `surfaceHi` | **UNVERIFIED** | **UNVERIFIED** | No approved elevated/floating surface role. |
| `menuBg` | **UNVERIFIED** | **UNVERIFIED** | Menus were not fully captured. |
| `danger` | **UNVERIFIED** | **UNVERIFIED** | Delete/danger colours were not measured. |
| `disabledAlpha` | **UNVERIFIED** | Grey/disabled redo is visible in SUP-SEL, but alpha is not derivable | **UNVERIFIED**. |
| `isDark` | `false` for the light research variant | `true` for the dark research variant | Structural flag only; not a colour token. |

## Geometry register

The brief's implementation constraints are a 4 dp grid, spacing scale 8/12/16/24, flat surfaces with hairline dividers, and elevation reserved for genuinely floating sheets/menus/panels. These are **project constraints**, not measurements of Samsung Notes.

| Measurement | Value | Evidence / status |
|---|---|---|
| List title glyph | 323×77 px in CAND-LIST | At **ASSUMPTION** 3 px/dp: 107.7×25.7 dp; actual dp/sp **UNVERIFIED**. |
| List menu glyph | 46×44 px in CAND-LIST | At **ASSUMPTION** 3 px/dp: 15.3×14.7 dp; touch target **UNVERIFIED**. |
| Editor page/insert glyphs | Approximately 62 px wide in CAND-EDITOR | At **ASSUMPTION** 4 px/dp: about 15.5 dp; touch target **UNVERIFIED**. |
| Surface corner radii | **UNVERIFIED** | Cards, FAB, sheets, menus, and panels need original-resolution references and corner fitting. |
| Control radii / touch targets | **UNVERIFIED** | Glyph bounds do not prove touch-target bounds. |
| Spacing / gaps | **UNVERIFIED** | Pixel positions are recorded in RESEARCH.md; no silent dp conversion is accepted. |

## Type scale register

The system sans may be used only if Phase 1 research confirms it; otherwise one OFL font must be bundled with its licence. No Samsung font or extracted font is permitted.

| Proposed M3 role | Measured size/weight | Status |
|---|---|---|
| Bar title | **UNVERIFIED** | CAND-LIST/CAND-EDITOR glyph heights are not font metrics. |
| Section title | **UNVERIFIED** | Needs same-device reference. |
| List title | **UNVERIFIED** | Needs note-card reference. |
| Body | **UNVERIFIED** | Needs text-editor reference and font metadata. |
| Secondary | **UNVERIFIED** | `#626262` is only a colour sample. |
| Caption | **UNVERIFIED** | Needs count/page-indicator reference. |

## Component mapping table

Every mapping requires a reference screenshot beside it in a later Phase 1/2 slice. No mapping is approved yet.

| Target pattern | Research reference | Proposed M3 component | Metrics to preserve | Status |
|---|---|---|---|---|
| Top/app bars | CAND-LIST; CAND-EDITOR; S03 | **UNASSIGNED** | Bar height, icon order, title alignment, target size | **UNVERIFIED** |
| Note/folder rows and cards | CAND-LIST; CAND-FOLDERS | **UNASSIGNED** | Card bounds, gaps, preview, selected state | **UNVERIFIED** |
| Chips / sort and view controls | CAND-LIST; S05/S08 | **UNASSIGNED** | Value, direction, selected state | **UNVERIFIED** |
| Floating create button | CAND-LIST | **UNASSIGNED** | Diameter, icon, accent, position | **ASSUMPTION only** |
| Sheets / panels / dialogs | SUP-SEL; SUP-ERASE; SUP-TEMPLATE; SUP-SHARE | **UNASSIGNED** | Header, close, rows, toggles, sliders, radii | **UNVERIFIED** |
| Menus / overflow | S03/S05/S06/S07 | **UNASSIGNED** | Complete item order and states | **UNVERIFIED** |
| Toggles / radios / sliders | SUP-SEL; SUP-ERASE; CAND-PEN | **UNASSIGNED** | Labels, selected states, ranges | **UNVERIFIED** |
| Search | S03/S07 | **UNASSIGNED** | Input/results/empty states | **UNVERIFIED** |
| Tooltips / contextual actions | S03/S04 | **UNASSIGNED** | Trigger and content | **UNVERIFIED** |

Each future mapping row must include the reference screenshot ID and a clone screenshot pair before it can be marked done.

## Motion and haptics register

No duration or haptic pattern is derived from observation in this research pass. M3 defaults may be evaluated in Phase 1, but the target-specific values remain **UNVERIFIED**:

| Surface class | Duration | Haptics | Evidence |
|---|---|---|---|
| List navigation / selection | **UNVERIFIED** | **UNVERIFIED** | No device recording |
| Editor tool selection | **UNVERIFIED** | **UNVERIFIED** | No device recording |
| Sheets / menus / dialogs | **UNVERIFIED** | **UNVERIFIED** | No device recording |
| Pen input / erasing / selection drag | **UNVERIFIED** | **UNVERIFIED** | No device recording or performance trace |

## Font and asset decision

- **Chosen font:** none yet. The system sans is acceptable only after the human confirms the reference typography; otherwise bundle an OFL font and its licence.
- **Icons:** Material Symbols only in any later implementation. No Samsung icons or drawables are bundled.
- **Reference images:** screenshots are cited as research evidence in SOURCES.md and are not theme assets.
- **Literal gate:** not added yet. Phase 1 task 4 will add the `design/` layer and the grep/lint gate after research approval.
