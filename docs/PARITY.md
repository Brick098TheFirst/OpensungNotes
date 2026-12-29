# Parity checklist

**Phase:** Phase 0 — checklist prepared from research; provisional preview draft exists, but no item is approved or done  
**Date of research:** 2026-12-26 UTC  
**Rule:** an item is not done until its cited control exists in the clone, its states/gestures are tested, and a clone/reference screenshot pair is attached.  
**Current screenshot status for every item:** `Reference: cited below; Clone: NOT CAPTURED; Pair date: —`.

Material component names are intentionally **UNASSIGNED** until Phase 1 theme approval. No measured delta, golden, test, light/dark, phone/tablet, or performance claim is made.

## `LIST` — main notes list / Folders variant

Reference: **CAND-LIST** (Folders) plus S03/S05/S07/S08 for behaviour. The All notes variant is not assumed identical.

- [ ] `LIST > top bar > menu icon`, glyph 46×44 px (dp **ASSUMPTION** at 3 px/dp), gap/target **UNVERIFIED**, selected style **UNVERIFIED**, tap opens drawer, long-press **UNVERIFIED**. Source: CAND-LIST; S03; S05. Material: UNASSIGNED.
- [ ] `LIST > top bar > PDF/import icon`, glyph 44×54 px (dp **ASSUMPTION**), gap/target **UNVERIFIED**, selected style **UNVERIFIED**, tap/long-press mapping **UNVERIFIED**. Source: CAND-LIST; S08; S10. Material: UNASSIGNED.
- [ ] `LIST > top bar > Search icon`, glyph 52×52 px (dp **ASSUMPTION**), gap/target **UNVERIFIED**, selected style **UNVERIFIED**, tap opens search, long-press **UNVERIFIED**. Source: CAND-LIST; S03; S07. Material: UNASSIGNED.
- [ ] `LIST > top bar > More options`, dot column 8×46 px (target **UNVERIFIED**), selected style **UNVERIFIED**, tap opens menu, long-press **UNVERIFIED**. Source: CAND-LIST; S03; S05. Material: UNASSIGNED.
- [ ] `LIST > folder section > folder card` (4 visible instances), bounds/radius **ASSUMPTION**, gap **UNVERIFIED**, selected style **UNVERIFIED**, tap/long-press **UNVERIFIED**. Source: CAND-LIST; S05; S08. Material: UNASSIGNED.
- [ ] `LIST > sort row > sort field`, glyph row y=1544…1609, exact box/gap **UNVERIFIED**, current value `Title`, selected style **UNVERIFIED**, tap opens sort choices, long-press **UNVERIFIED**. Source: CAND-LIST; S05; S08. Material: UNASSIGNED.
- [ ] `LIST > sort row > direction arrow`, glyph cluster x=982…1006, target **UNVERIFIED**, down state visible/opposite **UNVERIFIED**, tap direction toggle **UNVERIFIED**. Source: CAND-LIST; S08. Material: UNASSIGNED.
- [ ] `LIST > note grid > note card` (3 visible instances), bounds/radius **ASSUMPTION**, gap **UNVERIFIED**, selected style **UNVERIFIED**, tap opens note, long-press enters selection. Source: CAND-LIST; S03; S05; S08. Material: UNASSIGNED.
- [ ] `LIST > bottom right > Create note FAB`, circle/radius **ASSUMPTION**, sampled accent `#F46A4E` (research sample only), gap **UNVERIFIED**, tap creates note, long-press Import PDF **UNVERIFIED for this icon**. Source: CAND-LIST; S01/S02/S03; S10. Material: UNASSIGNED.
- [ ] `LIST > static elements > title, count, breadcrumb, card content`, metrics in RESEARCH.md, no independent tap behaviour claimed. Source: CAND-LIST; S03; S05. Material: UNASSIGNED.
- [ ] `LIST > OS chrome exclusion > status/navigation bars`, not app controls and not to be cloned as app chrome. Source: CAND-LIST visual inspection. Material: N/A.

**List screenshot pair:** Reference CAND-LIST / Clone **NOT CAPTURED** / date **—**  
**List states:** nothing selected / one / many / empty / long list / loading / error — **UNVERIFIED / NOT CAPTURED**.

## `EDITOR` — main editing surface

Reference: CAND-PEN, CAND-EDITOR, S03/S04/S06/S07/S08. Current toolbar order is **UNVERIFIED**.

- [ ] `EDITOR > top bar > Back`, glyph x=94…125/y=217…271 in CAND-EDITOR (dp **ASSUMPTION** at 4 px/dp), target **UNVERIFIED**, tap saves/returns in documented mobile flow, long-press **UNVERIFIED**. Source: CAND-EDITOR; S03; S06. Material: UNASSIGNED.
- [ ] `EDITOR > top bar > Title`, glyph cluster x=197…400, sp **UNVERIFIED**, populated/placeholder states visible in references, tap edits title. Source: CAND-PEN; CAND-EDITOR; S03. Material: UNASSIGNED.
- [ ] `EDITOR > top bar > Page sorter`, glyph x=985…1046, target **UNVERIFIED**, tap opens page organization, long-press **UNVERIFIED**. Source: CAND-PEN; CAND-EDITOR; S06; S07. Material: UNASSIGNED.
- [ ] `EDITOR > top bar > Insert/paperclip`, glyph x=1160…1221, target **UNVERIFIED**, tap opens insertion choices, permission states **UNVERIFIED**. Source: CAND-PEN; CAND-EDITOR; S03; S06; S08. Material: UNASSIGNED.
- [ ] `EDITOR > top bar > More options`, dot column x=1322…1333, target **UNVERIFIED**, tap opens overflow, complete items/order **UNVERIFIED**. Source: CAND-PEN; CAND-EDITOR; S03/S05/S06/S07. Material: UNASSIGNED.
- [ ] `EDITOR > canvas > text/ink input and pinch gesture`, frame metrics **UNVERIFIED**, tap types/selects as applicable, drag writes/draws, pinch zooms with device-dependent limits. Source: S03; S04; S06. Material: UNASSIGNED.
- [ ] `EDITOR > bottom tools > Keyboard`, support crop only, target **UNVERIFIED**, tap opens keyboard, placement variant **UNVERIFIED**. Source: SUP-SEL; SUP-ERASE; S04; S06. Material: UNASSIGNED.
- [ ] `EDITOR > bottom tools > Pen`, support/CAND-PEN visible, selected ring state visible, tap selects pen/opens options, long-press **UNVERIFIED**. Source: SUP-SEL; SUP-ERASE; CAND-PEN; S04; S06. Material: UNASSIGNED.
- [ ] `EDITOR > bottom tools > Highlighter`, target **UNVERIFIED**, tap selects highlighter, selected state **UNVERIFIED**. Source: SUP-SEL; SUP-ERASE; S04; S06; S08. Material: UNASSIGNED.
- [ ] `EDITOR > bottom tools > Eraser`, target **UNVERIFIED**, tap opens eraser/activates erasing, S Pen hold temporarily erases. Source: SUP-ERASE; S04; S06; S07. Material: UNASSIGNED.
- [ ] `EDITOR > bottom tools > Selection`, target **UNVERIFIED**, double-tap opens selection choices in S04, Lasso/Rectangle states visible. Source: SUP-SEL; S04; S06; S08; S16. Material: UNASSIGNED.
- [ ] `EDITOR > bottom tools > Note Assist`, target **UNVERIFIED**, tap opens vendor AI features; implementation decision is REMOVE in FEATURES.md. Source: SUP-SEL; S03; S11. Material: UNASSIGNED / not built.
- [ ] `EDITOR > bottom tools > Undo`, target **UNVERIFIED**, enabled/disabled variants visible, tap undoes history. Source: SUP-SEL; CAND-EDITOR; S06; S08. Material: UNASSIGNED.
- [ ] `EDITOR > bottom tools > Redo`, target **UNVERIFIED**, grey/disabled state visible, tap redoes history. Source: SUP-SEL; CAND-EDITOR; S06; S08. Material: UNASSIGNED.
- [ ] `EDITOR > open panel > Close X`, target **UNVERIFIED**, visible in selection/eraser/pen panels, tap result **UNVERIFIED**. Source: SUP-SEL; SUP-ERASE; CAND-PEN. Material: UNASSIGNED.
- [ ] `EDITOR > pen panel > pen type thumbnails`, target/radius **UNVERIFIED**, tap selects type, selected state **UNVERIFIED**. Source: CAND-PEN; S06; S07. Material: UNASSIGNED.
- [ ] `EDITOR > pen panel > favorite star`, target **UNVERIFIED**, tap favorites pen style, selected state **UNVERIFIED**. Source: CAND-PEN; S07. Material: UNASSIGNED.
- [ ] `EDITOR > pen panel > size minus / slider / plus`, target/range **UNVERIFIED**, visible controls, exact decrement/increment/limits **UNVERIFIED**. Source: CAND-PEN; S06. Material: UNASSIGNED.
- [ ] `EDITOR > pen panel > colour swatches`, target/radius **UNVERIFIED**, tap selects colour, selected ring visible, custom mixer **UNVERIFIED**. Source: CAND-PEN; S04; S06. Material: UNASSIGNED.
- [ ] `EDITOR > formatting row > checklist`, CAND-EDITOR x=252…315/y=1779…1842, dp **ASSUMPTION** only, exact tap behaviour **UNVERIFIED**. Source: CAND-EDITOR; S06/S07. Material: UNASSIGNED.
- [ ] `EDITOR > formatting row > list/style`, CAND-EDITOR x=432…491/y=1783…1834, dp **ASSUMPTION** only, exact behaviour **UNVERIFIED**. Source: CAND-EDITOR; S06/S09. Material: UNASSIGNED.
- [ ] `EDITOR > formatting row > text-style T`, CAND-EDITOR x=616…669/y=1787…1840, dp **ASSUMPTION** only, exact behaviour **UNVERIFIED**. Source: CAND-EDITOR; S09. Material: UNASSIGNED.
- [ ] `EDITOR > formatting row > text-box`, CAND-EDITOR x=801…844/y=1781…1824, dp **ASSUMPTION** only, exact mapping **UNVERIFIED**. Source: CAND-EDITOR; S06. Material: UNASSIGNED.
- [ ] `EDITOR > formatting row > font-size 16 selector`, CAND-EDITOR x=953…1050/y=1791…1834, current value `16` visible, menu/order **UNVERIFIED**. Source: CAND-EDITOR; S09. Material: UNASSIGNED.
- [ ] `EDITOR > static page elements > page indicator and panel dots`, not counted as buttons; behaviour **UNVERIFIED**. Source: SUP-SEL; SUP-ERASE; CAND-PEN. Material: N/A.
- [ ] `EDITOR > keyboard-owned icons`, emoji/clipboard/settings/overflow in CAND-EDITOR are not assumed to be Notes controls. Source: CAND-EDITOR visual inspection. Material: N/A.

**Editor screenshot pair:** Reference CAND-PEN + CAND-EDITOR / Clone **NOT CAPTURED** / date **—**  
**Editor states:** empty / typing / handwriting / selection / erasing / zoom / locked / read-only PDF / loading / error — **UNVERIFIED / NOT CAPTURED**.

## Secondary surface checklists

Every row remains unchecked. Counts refer to the discovered inventory, not a completeness claim.

### `DRAWER`

- [ ] All notes row — source S03/S05; current order/metrics **UNVERIFIED**; clone pair **NOT CAPTURED**.
- [ ] Shared notes row — source S05/S07; vendor decision REMOVE; clone pair **NOT CAPTURED**.
- [ ] Trash row — source S05/S08; clone pair **NOT CAPTURED**.
- [ ] Folders row — source S05/S08; clone pair **NOT CAPTURED**.
- [ ] Favorites row — source S05/S08; clone pair **NOT CAPTURED**.
- [ ] Manage folders row — source S05; clone pair **NOT CAPTURED**.
- [ ] Settings row — source S03; clone pair **NOT CAPTURED**.
- [ ] Shared notebooks row — source S07; vendor decision REMOVE; clone pair **NOT CAPTURED**.

### `SEARCH`

- [ ] Search input — source S03/S07; current screen **UNVERIFIED**; clone pair **NOT CAPTURED**.
- [ ] Note results / no-results state — source S03/S07; current screen **UNVERIFIED**; clone pair **NOT CAPTURED**.

### `SORT-VIEW`

- [ ] Title, Date created, Date modified choices — source S05/S08; current menu **UNVERIFIED**; clone pair **NOT CAPTURED**.
- [ ] Ascending/descending control — source S08; current behaviour **UNVERIFIED**; clone pair **NOT CAPTURED**.
- [ ] Grid/list view choice — source S03/S08; current menu **UNVERIFIED**; clone pair **NOT CAPTURED**.
- [ ] Pin favorites to top — source S05/S08; current menu **UNVERIFIED**; clone pair **NOT CAPTURED**.

### `SELECT-LIST`

- [ ] Move, Share, Delete — source S03/S05/S08; current bar **UNVERIFIED**; clone pair **NOT CAPTURED**.
- [ ] Lock, Add to favorites, Save as file, Duplicate note, Move to Secure Folder, More options — source S03/S05/S08; current bar/order **UNVERIFIED**; clone pair **NOT CAPTURED**. Vendor-specific Secure Folder/account behaviour is REMOVE.

### `FOLDERS`

- [ ] Back and Edit — CAND-FOLDERS/SUP-FOLDERS; exact behaviour **UNVERIFIED**; clone pair **NOT CAPTURED**.
- [ ] Expand/collapse chevron — CAND-FOLDERS/SUP-FOLDERS; exact behaviour **UNVERIFIED**; clone pair **NOT CAPTURED**.
- [ ] Folder row and root/count — CAND-FOLDERS/SUP-FOLDERS; tap/long-press **UNVERIFIED**; clone pair **NOT CAPTURED**.
- [ ] Reorder handle — CAND-FOLDERS; behaviour **UNVERIFIED / BLOCKED**; clone pair **NOT CAPTURED**.

### `FOLDER-EDIT`

- [ ] Name, colour, Add, Create subfolder, Rename, Delete/Move to Trash — source S05/S08; complete dialog **UNVERIFIED**; clone pair **NOT CAPTURED**.

### `EDITOR-OVERFLOW`

- [ ] Note style/Page template, Sort pages, Share, Save as file, Lock, Add to, Edit cover, Duplicate, Favorite, Secure Folder, Delete, Math solver — source S03/S05/S06/S07; complete order **UNVERIFIED**; clone pair **NOT CAPTURED**. Vendor-only items follow FEATURES.md decisions.
- [x] Math solver — per-note "Turn on Math solver" in the note More menu; handwritten equations ending with `=` are read on device by the bundled tiny digit model with geometry/template and ML Kit candidates (larger formula models stay optional downloads) and the answer appears after the `=` as blue ink matching the writer's hand (not Galaxy AI; see FEATURES.md F-AI-02).

### `INSERT`

- [ ] Image, PDF, Voice recording, Audio file, Drawing/PENUP, Text box, Sticky notes, Table — source S03/S06/S07/S08; complete order **UNVERIFIED**; Table **BLOCKED**; clone pair **NOT CAPTURED**.

### `PEN`

- [ ] Type thumbnails, favorite star, Close, minus, slider, plus, colour swatches, colour mixer — source CAND-PEN/S04/S06/S07; metrics/mixer **UNVERIFIED**; clone pair **NOT CAPTURED**.

### `ERASER`

- [ ] Close, Stroke eraser, Area eraser, size slider, Erase highlighter only, Erase all handwriting, bottom tool strip — source SUP-ERASE/S04/S06; metrics **UNVERIFIED**; clone pair **NOT CAPTURED**.

### `SELECTION`

- [ ] Close, Lasso, Rectangle, Include partially selected objects, bottom tool strip, page indicator (static), move/resize gestures — source SUP-SEL/S04/S06/S16; metrics **UNVERIFIED**; clone pair **NOT CAPTURED**.

### `TEMPLATE`

- [ ] Template grid, Add custom template, Downloaded section, Apply to all pages — source SUP-TEMPLATE/S05/S08; catalogue/current controls **UNVERIFIED**; clone pair **NOT CAPTURED**.

### `PAGES`

- [ ] Add, copy, cut, delete, share, bookmark, multi-select Edit, long-press drag reorder — source S06/S07/S08; current screen **UNVERIFIED**; clone pair **NOT CAPTURED**.

### `COVER`

- [ ] Pattern, Illustration, Text, Summary, stickers, colours/styles, Back/save — source S03; current editor **UNVERIFIED**; AI generation is REMOVE; clone pair **NOT CAPTURED**.

### `AI`

- [ ] Auto format, Headers and bullets, Meeting notes, Summarize, Standard/Detailed, Spelling/grammar, Translate, Copy, Replace, Add to — source S03/S11; vendor features **REMOVE**; clone pair **NOT CAPTURED**.

### `SHARE`

- [ ] Samsung Notes file, PDF, Word, PowerPoint, Image, Text, destination/Add/Done, Rename/Save — source SUP-SHARE/S03/S05/S10; current sheet **UNVERIFIED**; clone pair **NOT CAPTURED**.

### `SETTINGS`

- [ ] Default note style; Sync with Samsung Cloud/Sync using; Import notes; Note unlock methods/Change password; Action icons; Handwriting language; Toolbar add-ons/Customize toolbar/Reset/Neat shapes; About; Sync to Microsoft OneNote; Lock Note — source S03/S04/S05/S07/S11; complete rows/order **UNVERIFIED**; vendor rows **REMOVE**; clone pair **NOT CAPTURED**.

### `ABOUT`

- [ ] Back, about content/version, Update — source SUP-ABOUT/S03; current screen **UNVERIFIED**; update check **REMOVE**; clone pair **NOT CAPTURED**.

### `LOCK`

- [ ] Lock action, password/biometric setup, unlock prompt, locked preview — source S03/S08; complete dialog **UNVERIFIED**; local adaptation **UNVERIFIED**; clone pair **NOT CAPTURED**.

### `SHARED`

- [ ] Shared notebooks, create, invite/collaborate, shared editing, live collaboration — source S07/S08; vendor feature **REMOVE**; clone pair **NOT CAPTURED**.

### `TRASH`

- [ ] Trash destination, select deleted notes, Restore, retention/countdown — source S05/S08; current screen/retention **UNVERIFIED**; clone pair **NOT CAPTURED**.

### `TEXT`

- [ ] Checklist, list/style, text style, text box, font size, bold, italic, underline, font colour, numbered/bulleted lists — source CAND-EDITOR/S06/S09; exact current order **UNVERIFIED**; clone pair **NOT CAPTURED**.

### `STATES`

- [ ] Empty list/folder, long list, locked note, read-only PDF, unsaved edit/process death, permission denied, loading, error, no search results, sync failure — **UNVERIFIED**; clone pair **NOT CAPTURED**.

## Completion and performance evidence

- Measured position/size deltas: **UNVERIFIED — no clone**.
- Type-size deltas: **UNVERIFIED — no clone**.
- Light/dark and phone/tablet screenshot pairs: **NOT CAPTURED**.
- JVM/Paparazzi/Roborazzi/instrumentation tests: **NOT RUN for the Android app**. Three pure layout tests are present and passed a temporary JVM run; this is not an Android/Gradle result.
- 120 Hz pen input and frame-time measurements: **UNVERIFIED**.
- `PARITY.md` fully ticked: **NO — Phase 0 stop condition**.
