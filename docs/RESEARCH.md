# Samsung Notes research inventory

**Status:** Phase 0 research draft — not approved for UI implementation or parity claims  
**Research date:** 2026-12-26 UTC  
**Implementation checkpoint:** A separate provisional preview draft was started after the user’s “just start” instruction; it remains unapproved and has not had a full Android/Gradle build.
**Provisional target:** Samsung Notes **4.4.49.68 (2026.11.15)**, Galaxy Store listing [S01](https://galaxystore.samsung.com/detail/com.samsung.android.app.notes)  
**Evidence register:** [SOURCES.md](SOURCES.md)  
**Product spec:** [FEATURES.md](FEATURES.md)

## Open questions and recorded decisions for the human

1. **Which exact target should be cloned?** Should the baseline remain Galaxy Store 4.4.49.68, or should I use a newer Play/Galaxy Store build? What device and One UI version should the reference recording use?
2. Optional stronger evidence: original-resolution screenshots or a screen recording of **All notes**, **Folders**, and the **editor** on the same device/build would help if the provisional result is poor. The current evidence mixes a current store image with older support/review images; implementation need not wait for this recording.
3. Optional evidence: capture the complete **drawer**, **list overflow**, **editor overflow**, **insert**, and **settings** menus in order. The sources name items but do not prove the current complete order.
4. Optional evidence: capture **empty list**, **empty folder**, **long list**, **locked note/unlock**, **read-only PDF**, **loading**, **error**, and **permission denied** states. None was reachable in this research environment; these states remain UNVERIFIED.
5. Optional evidence: device density/resolution or original Android screenshots would allow dp/sp/radius measurements to be verified. The inspected images do not carry density metadata.
6. **Recorded scope decision:** vendor-only Samsung AI, account, cloud, and collaboration features are **not in the new clone scope**. Existing Opensung Notes functionality remains intact; this decision does not remove any existing application capability.
7. The official store listings contain multiple screenshot sets, but the local `CAND-*` files have not been mapped to those numbered images. Please supply clearer same-version images or permission to inspect them; no controls have been inferred from uninspected images.
8. A third-party 2026 guide mentions tables, and an unofficial One UI 9.5 report mentions a newer card grid/cover/transcript design. Both are **unverified for the provisional target** and are not controls in this inventory.
9. Optional evidence: capture the eraser modes and favourite-pen panel on the target device. Their behavioural cross-checks currently rely on Samsung-originated documentation, candidate images, or a search-only snippet; independent corroboration is incomplete.

## Coverage proof

- **25 surfaces and states discovered** in the table below.
- **24/25 have at least one cited control or documented feature.** Three are documented-only (`SEARCH`, `FOLDER-EDIT`, `LOCK`); `STATES` has no cited control inventory. Secondary surfaces remain partial.
- **2 primary surfaces have detailed visible-control inventories:** `LIST` and `EDITOR`. Secondary surfaces are explicitly partial unless their rows say otherwise.
- **Research checkpoint:** 0 surfaces approved for cloning, 0 clone/reference screenshot pairs, and 0 approved theme tokens. A provisional home/editor preview draft now exists, but it is not a completed or verified surface. Three pure layout tests are present and passed in a temporary JVM run; no Android/Gradle build has run.
- The inventory is **not represented as exhaustive**. A whole-app enumeration requires walking the installed app on a device. The counts describe this research pass, not a claim of complete Samsung Notes coverage.

## Measurement method and sampled evidence

Measurements below were made from the downloaded research rasters with ImageMagick/raw RGB inspection, not by estimating from the rendered page. A bounding box is inclusive pixel coordinates. The source images do not include Android density metadata.

**Candidate caveat:** `CAND-*` denotes a local image-search artifact, not a verified Galaxy Store numbered screenshot. Exact original URL, store slot, app version, device, and One UI mapping remain **UNVERIFIED**. The measurements describe the pixels in the local artifact only.

| Reference | Raster | Conversion used in this document | What is verified |
|---|---:|---|---|
| **CAND-LIST** local candidate list/folder image | 1080×1920 px | **ASSUMPTION:** 3 px/dp ⇒ 360×640 dp logical raster | Pixel bounding boxes, positions, sampled colours, and visible control identities. Exact store slot/version/device mapping and dp/sp/radii remain **UNVERIFIED**. |
| **CAND-EDITOR** local candidate full-screen editor | 1440×3040 px | **ASSUMPTION:** 4 px/dp ⇒ 360×760 dp logical raster | Pixel geometry and dark/light samples only. It is not an S13 archived image; exact version/device mapping is **UNVERIFIED**. |
| **SUP-SEL / SUP-ERASE / SUP-TEMPLATE / SUP-SHARE / SUP-ABOUT / SUP-FOLDERS** | 420×325 px cropped support images | No dp conversion claimed | Visible panel controls and states. Cropping prevents reliable full-screen dp/radius derivation. |
| **CAND-FOLDERS / CAND-PEN** | 180×320 px thumbnails | No dp conversion claimed | Visible labels/control silhouettes only. Any enlarged crop is interpolation, not original-resolution evidence; counts/text require original captures. |

### CAND-LIST raster measurements

| Element | Measured raster geometry | ASSUMPTION conversion / derivation |
|---|---|---|
| Centred title (`Folders` in CAND-LIST) | dark glyph bbox x=380…702, y=392…468; 323×77 px | At 3 px/dp: 107.7×25.7 dp. sp is **UNVERIFIED**; cap-height estimate is not a font metric. |
| Count subtitle (`6 Folders, 24 notes`) | dark glyph bbox x=354…725, y=513…551; 372×39 px | At 3 px/dp: 124×13 dp; sp **UNVERIFIED**. |
| Menu glyph | x=73…118, y=806…849; 46×44 px | At 3 px/dp: 15.3×14.7 dp glyph. Touch target **UNVERIFIED**. |
| PDF/import glyph | x=740…783, y=801…854; 44×54 px | At 3 px/dp: 14.7×18 dp glyph. Touch target **UNVERIFIED**. |
| Search glyph | x=848…899, y=803…854; 52×52 px | At 3 px/dp: 17.3×17.3 dp glyph. Touch target **UNVERIFIED**. |
| Overflow dots | x=980…987, y=805…850; 8×46 px overall dot column | At 3 px/dp: 2.7×15.3 dp dot column; the 48 dp target is **not measured**. |
| Breadcrumb folder glyph / `Folders` text | leading folder/chevron cluster x=74…129, y=996…1043; text x=210…334, y=1006…1034 | At 3 px/dp: cluster 18.7×16 dp; text 41.7×9.7 dp. Whether the whole breadcrumb is tappable is **UNVERIFIED**. |
| Sort row | dark glyphs span x=69…1006, y=1544…1609; `Title` and direction arrow are separate clusters | At 3 px/dp: row glyph height 22 dp maximum; exact control boxes **UNVERIFIED**. |
| Bottom Android navigation | glyphs at y=1825…1870 | **OS chrome, excluded** from the app control inventory. |

### CAND-EDITOR raster measurements (secondary candidate, version mapping unverified)

| Element | Measured raster geometry | ASSUMPTION conversion / derivation |
|---|---|---|
| Top-bar controls | back x=94…125/y=217…271; title x=197…400/y=217…288; page x=985…1046/y=217…274; insert x=1160…1221/y=213…274; overflow x=1322…1333/y=217…270 | At 4 px/dp, page/insert glyphs are about 15.5 dp wide; touch targets **UNVERIFIED**. |
| Canvas text | x=69…273, y=571…618 | Canvas content only; no app bar metric inferred. |
| Formatting/tool row | bright glyph bands y=1779…1842; pen x=62…118; checklist x=252…315; style x=432…491; text-style x=616…669; text-box x=801…844; size x=953…1050; undo x=1157…1208/y=1785…1836; redo x=1338…1387/y=1787…1836 | At 4 px/dp, glyph height about 16 dp. This row also contains keyboard UI; ownership of every icon is **UNVERIFIED**. |
| Keyboard row | glyphs y=1921…1995 | Treated as keyboard chrome, not automatically as Notes chrome. |

### Sampled colours (research samples, not approved theme tokens)

| Reference / location | Sampled hex | Meaning / limitation |
|---|---|---|
| CAND-LIST background | `#FCFCFC` | Dominant raster background; not necessarily the device's exact M3 surface role. |
| CAND-LIST primary dark text | `#010101` / `#000000` | Dark title/icon pixels; antialiasing produces nearby values. |
| CAND-LIST secondary-looking grey | `#626262` (915 pixels) | Sampled grey pixels; exact semantic role **ASSUMPTION**. |
| CAND-LIST create FAB icon | `#F46A4E` (241 pixels) | Sampled icon colour; not an approved theme token. |
| CAND-LIST folder tabs | `#FCBE06`, `#A4BDFD`, `#FB7E7E` | Yellow, blue, and red folder-tab samples. Grey tab sample not reliably isolated. |
| CAND-EDITOR canvas | `#010101` | Dark canvas sample. |
| CAND-EDITOR formatting toolbar | `#252525` | Toolbar background sample. |
| CAND-EDITOR keyboard area | `#222222` | Keyboard background sample; not necessarily Notes-owned. |
| CAND-EDITOR text | `#FFFFFF` | Light glyph sample. |
| SUP-SEL accent | approximately `#F26549` | Selected radio/toggle accent; JPEG sample, not a token. |

## Primary surface: `LIST` — main notes list / folder-list variant

**Reference:** CAND-LIST is explicitly a **Folders** screen. S03/S07/S08 describe All notes and list/grid variants. The two variants are not assumed to have identical contents.

**Visible inventory count:** 9 control types, 14 visible interactive instances in CAND-LIST (4 folder cards and 3 note cards are instances of repeated controls), plus 4 static element groups. The list continues below the captured area, so instance counts are not totals.

| ID | FEATURE / WHERE / CONTROL / ORDER | BEHAVIOUR | STATES | METRICS | SOURCE | CONFIDENCE |
|---|---|---|---|---|---|---|
| L-01 | **Main list menu**; main list > top bar > upper left > icon button; first item on the left | Opens the navigation menu/drawer. | Enabled; pressed/selected state **UNVERIFIED** | CAND-LIST glyph 46×44 px; dp **ASSUMPTION** at 3 px/dp = 15.3×14.7 dp; target **UNVERIFIED** | CAND-LIST; S03 drawer/Settings path; S05 drawer paths | Visible verified; drawer behaviour documented |
| L-02 | **PDF import**; main list > top bar > right cluster > icon button; before Search and overflow | PDF import path is documented. Whether this exact current icon uses tap or long-press is **UNVERIFIED**. | Enabled; unavailable state **UNVERIFIED** | CAND-LIST glyph 44×54 px; dp **ASSUMPTION** = 14.7×18 dp | CAND-LIST; S08 PDF-icon review; S10 Import PDF | Visible verified; current gesture unverified |
| L-03 | **Search**; main list > top bar > right cluster > icon button; between PDF and overflow | Opens search and accepts note words. Search-results screen was not reached. | Enabled; empty/no-results state **UNVERIFIED** | CAND-LIST glyph 52×52 px; dp **ASSUMPTION** = 17.3×17.3 dp | CAND-LIST; S03 Search function; S07 search description | Visible verified; search behaviour documented; results surface unverified |
| L-04 | **More options**; main list > top bar > far right > icon button; last item on the right | Opens More options. Documented items include Edit, View, and Settings; complete current menu/order is **UNVERIFIED**. | Enabled; menu open/closed states not captured | CAND-LIST dot column 8×46 px; target **UNVERIFIED** | CAND-LIST; S03 More options/Edit/View; S05 More options | Visible verified; menu inventory partial |
| L-05 | **Folder cards**; main list > folder section > horizontal card row > card button; four visible cards: Trip, Screen off memo, Shopping, Recipe | Each card shows a count, coloured tab, and title. Tap-to-open and long-press actions on this current card are **UNVERIFIED**. | Four visible cards; selected/pressed state **UNVERIFIED** | Card bounds/radius **ASSUMPTION** only; labels measured in raster around y=1194…1266; no verified dp radius | CAND-LIST; S05 folder structure; S08 folders review | Visible verified; current gestures unverified |
| L-06 | **Sort field**; main list > above note grid > right-aligned sort control > button; before direction arrow | Opens sort choices. Documented choices: Title, Date created, Date modified. | Current value `Title`; other values documented; selected menu state **UNVERIFIED** | CAND-LIST sort glyphs y=1544…1609; exact box **UNVERIFIED** | CAND-LIST; S05 Sort; S08 sorting review | Visible and choices cross-checked |
| L-07 | **Sort direction**; main list > sort row > far right > icon button; after sort field and separator | Toggles ascending/descending order in the older review; current arrow behaviour **UNVERIFIED**. | Visible down arrow; opposite state **UNVERIFIED** | CAND-LIST direction glyph cluster x=982…1006, y=1556…1577; target **UNVERIFIED** | CAND-LIST; S08 sorting review | Visible verified; current gesture single-source/old |
| L-08 | **Note cards**; main list > note grid > card button; three visible instances in CAND-LIST | Tap/select opens a note in documented flows. Long-press selects one or multiple notes. | Nothing selected / one / many are documented; visual selected card state **UNVERIFIED** | Card bounds/radius **ASSUMPTION** only; previews visible from y=1616 downward | CAND-LIST; S03 organize notes; S05 move notes; S08 long-press review | Visible and gestures cross-checked; current card geometry unverified |
| L-09 | **Create note FAB**; main list > bottom right > floating icon button; last app control before OS navigation | Tap creates a note. Long-press Create note → Import PDF is documented in the PDF guide; mapping to this new-looking FAB is **UNVERIFIED**. | Enabled; long-press popup not captured | Circular FAB and radius **ASSUMPTION** only; sampled accent `#F46A4E` | CAND-LIST; S01/S02/S03 Create note; S10 long-press Import PDF | Visible and basic behaviour verified; current long-press mapping unverified |

### Static list elements (not counted as controls)

| Element | Evidence / behaviour | Metrics / confidence |
|---|---|---|
| Centred title and count subtitle | CAND-LIST shows `Folders` and `6 Folders, 24 notes`; S03 shows an `All notes` variant with three previews | CAND-LIST title/subtitle pixel boxes above; current All notes text metrics **UNVERIFIED** |
| Folder breadcrumb | CAND-LIST shows folder icon, chevron, and `Folders`; S05 documents folder navigation | Tappable area and exact destination **UNVERIFIED**; glyph/text pixel boxes above |
| Folder card count/tab/title and note preview | Repeated content inside L-05/L-08, not separate buttons | Sampled tab colours above; card radii **ASSUMPTION** |
| Status bar and Android navigation buttons | Visible in research images | **Excluded OS chrome; do not rebuild as app controls** |

## Primary surface: `EDITOR` — note editor chrome and canvas

**Reference:** CAND-PEN (Recipe/pen panel), S03 create-note images, S04 handwriting/selection/eraser images, S06 PC tool list, and CAND-EDITOR for secondary raster geometry. The editor's exact current toolbar order is **UNVERIFIED** because sources show different arrangements.

**Inventory count:** 26 control/gesture types below, including state-dependent panel and formatting controls. This is a cited inventory, not a claim that all 26 appear simultaneously on every phone.

| ID | FEATURE / WHERE / CONTROL / ORDER | BEHAVIOUR | STATES | METRICS | SOURCE | CONFIDENCE |
|---|---|---|---|---|---|---|
| E-01 | **Back**; editor > top bar > far left > icon button; first item | Saves automatically and returns to the list in the documented mobile flow. | Enabled; unsaved-edit state is auto-save, not a manual Save button in cited mobile docs | CAND-EDITOR glyph x=94…125, y=217…271; dp **ASSUMPTION** at 4 px/dp; target **UNVERIFIED** | CAND-EDITOR; S03 Create note step 8; S06 Back | Visible verified; mobile auto-save documented; independent/current-version check pending |
| E-02 | **Title**; editor > top bar > next to Back > text field; between Back and page action | Enters the note title; CAND-PEN shows `Recipe`, CAND-EDITOR shows a title value. | Empty `Title` placeholder and populated states visible in different references | CAND-EDITOR title glyph cluster x=197…400; font sp **UNVERIFIED** | CAND-EDITOR; CAND-PEN; S03 Title step | Visible verified; title editing documented; independent/current-version check pending |
| E-03 | **Page sorter**; editor > top bar > right cluster > icon button; before Insert | Opens page organization/sorting. Add/edit/reorder/copy/cut/delete/share/bookmark capabilities are documented, but the current panel is not fully inventoried. | Enabled in editor; read-only PDF variants **UNVERIFIED** | CAND-EDITOR glyph x=985…1046; CAND-PEN visible; dp **ASSUMPTION** only | CAND-EDITOR; CAND-PEN; S06 Page sorter; S07 Sort pages | Visible verified; behaviour documented; independent/current-version check pending |
| E-04 | **Insert / attachments**; editor > top bar > right cluster > paperclip icon; between page and overflow | Opens insertion choices. Documented choices include Image, PDF, voice recording, audio, drawing/PENUP, text box, and Sticky notes; complete current order **UNVERIFIED**. | Enabled; permission states **UNVERIFIED** | CAND-EDITOR glyph x=1160…1221; CAND-PEN visible; dp **ASSUMPTION** only | CAND-EDITOR; CAND-PEN; S03 Insert/Image; S06 Attach; S08 paperclip | Visible and basic behaviour verified |
| E-05 | **Editor More options**; editor > top bar > far right > icon button; last item | Opens editor overflow. Documented items include Page template/Note style, Sort pages, Share, Save as file, Lock, Add to, Edit cover, Duplicate, Favorite, Secure Folder, Delete, and Math solver; order **UNVERIFIED**. | Enabled; read-only/locked variants **UNVERIFIED** | CAND-EDITOR dot column x=1322…1333; target **UNVERIFIED** | CAND-EDITOR; CAND-PEN; S03/S05/S06/S07 | Visible verified; menu incomplete |
| E-06 | **Canvas / ink and text input**; editor > central canvas > gesture surface; below top bar | Supports typing, handwriting/drawing, and pinch zoom in cited flows. Exact finger versus stylus behaviour and zoom limits are device-dependent. | Empty / typing / handwriting / zoomed states not fully captured | Canvas fills reference area; no dp frame measurement verified | S03 Create note; S04 pinch zoom; S06 text/pen modes | Behaviour documented; current frame unverified |
| E-07 | **Keyboard toggle**; editor > bottom tool strip > left-side icon in support images > icon button | Opens the on-screen keyboard; handwriting keyboard is a separate Samsung Keyboard feature. | Visible in SUP-SEL/SUP-ERASE; current persistent placement **UNVERIFIED** | Support crop only; dp **UNVERIFIED** | SUP-SEL; SUP-ERASE; S04 keyboard instructions; S06 Text mode | Visible verified; behaviour documented; placement variant |
| E-08 | **Pen mode**; editor > bottom tool strip > icon button; after keyboard in SUP images | Selects handwriting/pen tool and opens pen options in cited flows. | Selected state visible (blue ring in support images); unselected state visible | Support crop; CAND-PEN pen panel; dp **UNVERIFIED** | SUP-SEL; SUP-ERASE; CAND-PEN; S04; S06; S08 | Visible verified; behaviour documented; current-version check pending |
| E-09 | **Highlighter**; editor > bottom tool strip > icon button; next to Pen | Selects highlighter; size/opacity/colour options are documented. | Selected/unselected variants not fully captured | Support crop; dp **UNVERIFIED** | SUP-SEL; SUP-ERASE; S04; S06; S08 | Visible and behaviour cross-checked |
| E-10 | **Eraser**; editor > bottom tool strip > icon button; next to Highlighter | Opens eraser options or activates erasing; S Pen button hold is a temporary eraser gesture. | Stroke/area/highlighter-only states documented; selected ring visible | SUP-ERASE crop; dp **UNVERIFIED** | SUP-ERASE; S04; S06; S07; S08 | Visible verified; general erasing documented; independent cross-check for every eraser mode is missing |
| E-11 | **Selection mode**; editor > bottom tool strip > lasso icon; next to Eraser | Double-tap the icon in S04 to choose selection mode; Lasso or Rectangle then selects handwriting. | Lasso selected / Rectangle unselected visible in SUP-SEL; partial-object toggle independent | SUP-SEL crop; dp **UNVERIFIED** | SUP-SEL; S04; S06; S08; S16 | Visible and behaviour cross-checked |
| E-12 | **Note Assist**; editor > bottom tool strip in SUP images / upper-right canvas area in CAND-PEN > star/sparkle icons; placement variant | Opens Auto format, Summarize, Spelling/grammar, Translate, and related documented AI actions. Requires vendor/account/network capabilities. | Visible in both reference arrangements; availability/loading/error states **UNVERIFIED** | Support crop and CAND-PEN upper-right icons; dp **UNVERIFIED** | SUP-SEL; CAND-PEN; S03 Galaxy AI; S11 Note Assist | Visible and feature documented; placement/current behaviour UNVERIFIED; implementation removed/adapted per FEATURES |
| E-13 | **Undo**; editor > tool strip > curved left arrow; after Note Assist in SUP images | Undoes recent writing/drawing in documented editor tool lists. | Enabled/disabled states visible in different references; exact history boundary **UNVERIFIED** | Support crop; CAND-EDITOR x=1157…1208/y=1785…1836; dp **ASSUMPTION** only | SUP-SEL; CAND-EDITOR; S06 Undo/Redo; S08 | Visible and feature cross-checked |
| E-14 | **Redo**; editor > tool strip > curved right arrow; after Undo | Redoes undone writing/drawing. | Grey/disabled redo visible in SUP-SEL; enabled state not captured | Support crop; CAND-EDITOR redo x=1338…1387/y=1787…1836, grey/disabled-looking; dp **ASSUMPTION** only | SUP-SEL; CAND-EDITOR; S06; S08 | Visible and state evidence; behaviour cross-checked |
| E-15 | **Close panel**; open tool panel > upper right > X icon; last item in panel header | Visible close affordance; exact tap result is not separately documented. | Visible in selection, eraser, and pen panels | Support crops / CAND-PEN; dp **UNVERIFIED** | SUP-SEL; SUP-ERASE; CAND-PEN | Visible verified; tap behaviour **UNVERIFIED** |
| E-16 | **Pen type thumbnails**; open pen panel > horizontal tool chooser > thumbnail buttons; first row | Selects a pen style. | Five pen-style silhouettes are visible in the 180×320 CAND-PEN thumbnail; exact styles, order, and selected state require an original capture | CAND-PEN panel; dp/radius **UNVERIFIED** | CAND-PEN; S06 pen type; S07 pen selector; S18 pen types | Visible verified; pen types documented; independent/current-version check pending |
| E-17 | **Favorite pen style**; open pen panel > upper right area > star icon; before Close | S07 says the star adds favorite pen styles for easier access. | Visible star; selected/favorite state **UNVERIFIED** | CAND-PEN; dp **UNVERIFIED** | CAND-PEN; S07 pen selector; S18 favourite pen; S19 search-only snippet | Visible verified; behaviour Samsung/search-only; full independent cross-check missing |
| E-18 | **Pen size decrease**; open pen panel > slider row > left minus icon; first item | Visible minus affordance; exact decrement and limits **UNVERIFIED**. | Visible; disabled limit state **UNVERIFIED** | CAND-PEN; dp **UNVERIFIED** | CAND-PEN; S06 pen size | Visible verified; behaviour assumption not adopted |
| E-19 | **Pen size slider**; open pen panel > middle slider row > slider; between minus and plus | Adjusts pen size in documented pen options; exact range **UNVERIFIED**. | Visible blue track/knob; numeric value/range is not readable in the 180×320 CAND-PEN thumbnail and remains **UNVERIFIED** | CAND-PEN; dp **UNVERIFIED** | CAND-PEN; S06 pen size | Visible verified; general size adjustment documented; exact slider behaviour/range UNVERIFIED |
| E-20 | **Pen size increase**; open pen panel > slider row > right plus icon; last item | Visible plus affordance; exact increment and limits **UNVERIFIED**. | Visible; disabled limit state **UNVERIFIED** | CAND-PEN; dp **UNVERIFIED** | CAND-PEN; S06 pen size | Visible verified; behaviour assumption not adopted |
| E-21 | **Ink colour swatches**; open pen panel > bottom colour row > swatch buttons; below slider | Selects ink colour; selected swatch ring is visible. | Multiple colours; selected state visible; custom colour mixer not fully inventoried | CAND-PEN; sampled accent colours not reused as tokens; dp **UNVERIFIED** | CAND-PEN; S04 pen colours; S06 colours; S18 brush colours | Visible verified; colour selection documented; independent/current-version check pending |
| E-22 | **Checklist toggle**; editor formatting row > second visible icon after Pen; CAND-EDITOR x=252…315, y=1779…1842 | Visible checklist glyph; exact tap behaviour and current menu are **UNVERIFIED**. | Enabled icon visible; checked/unchecked content state not captured | 64×64 px glyph box; at **ASSUMPTION** 4 px/dp ≈16×16 dp; target **UNVERIFIED** | CAND-EDITOR; S06 text/list tools; S07 list formatting | Visible verified; icon-to-behaviour mapping unverified |
| E-23 | **List/style control**; editor formatting row > third visible icon; CAND-EDITOR x=432…491, y=1783…1834 | Visible list-and-`A` glyph; exact list/style action is **UNVERIFIED**. | Enabled icon visible; submenu/state not captured | 60×52 px bright glyph box; dp **ASSUMPTION** only | CAND-EDITOR; S06 text tools; S09 formatting review | Visible verified; behaviour documented generally, exact mapping unverified |
| E-24 | **Text-style control**; editor formatting row > fourth visible `T` glyph; CAND-EDITOR x=616…669, y=1787…1840 | Visible `T` with underline; exact style action is **UNVERIFIED**. | Enabled icon visible; selected state not captured | 54×54 px bright glyph box; dp **ASSUMPTION** only | CAND-EDITOR; S09 formatting review | Visible verified; exact behaviour unverified |
| E-25 | **Text-box control**; editor formatting row > fifth visible icon; CAND-EDITOR x=801…844, y=1781…1824 | Visible text-box glyph; text insertion is documented, but this exact icon mapping is **UNVERIFIED**. | Enabled icon visible; menu/state not captured | 44×44 px bright glyph box; dp **ASSUMPTION** only | CAND-EDITOR; S06 text mode | Visible verified; behaviour documented generally |
| E-26 | **Font-size selector**; editor formatting row > `16` value and dropdown arrow; CAND-EDITOR x=953…1050, y=1791…1834 | Visible current value `16`; size choices are documented in review material, but the current menu/order is **UNVERIFIED**. | Value `16` visible; other values/menu states not captured | Bright glyph clusters x=953…968 and x=986…1050; dp **ASSUMPTION** only | CAND-EDITOR; S09 font-size review | Visible value verified; current behaviour unverified |

### Editor static/page elements

- `1/1` page indicator is visible in SUP-SEL/SUP-ERASE; it is **not a button** in this inventory.
- Pen-panel page dots are a **page indicator**, not separately verified pager controls.
- The keyboard's emoji, clipboard, settings, and overflow icons in CAND-EDITOR are **keyboard chrome**, not automatically Samsung Notes controls.
- Image resize handles and the image pop-up menu are documented by S03; their exact current geometry is **UNVERIFIED** and belongs to the insertion/content surface, not the persistent chrome count.

## Secondary surface inventory and coverage

“Controls found” means controls/features found in this research pass. A numeric count is **not** a completeness claim when the row is marked partial.

| ID | Surface | Controls/features found (count) | Evidence and inventory status |
|---|---|---|---|
| `DRAWER` | Navigation drawer/menu | 8 documented rows: All notes, Shared notes, Trash, Folders, Favorites, Manage folders, Settings, Shared notebooks | S03/S05/S07; current complete order and visual states **UNVERIFIED** |
| `SEARCH` | Search results | Search input and note results are documented; **2 feature types, complete screen controls UNVERIFIED** | S03/S07; no results screen reached |
| `SORT-VIEW` | Sort/view menu | 6 documented choices/actions: Title, Date created, Date modified, ascending/descending, grid/list view, Pin favorites to top | S03/S05/S07/S08; current menu/order **UNVERIFIED** |
| `SELECT-LIST` | List selection action bar | 9 documented actions: Move, Share, Delete, Lock, Add to favorites, Save as file, Duplicate note, Move to Secure Folder, More options | S03/S05/S08; current action bar and order **UNVERIFIED** |
| `FOLDERS` | Manage folders | 5 visible control types: Back, Edit, expand/collapse chevron, folder row, reorder handle; root row and count are 2 static groups | CAND-FOLDERS and SUP-FOLDERS; exact edit/reorder gestures **UNVERIFIED** |
| `FOLDER-EDIT` | Create/edit folder dialog | Name field, colour choice, Add, Create subfolder, Rename, Delete/Move to Trash are documented; complete dialog **UNVERIFIED** | S05/S08; documented-only; complete visual inventory UNVERIFIED |
| `EDITOR-OVERFLOW` | Editor overflow menu | 12 documented items/groups: Note style/Page template, Sort pages, Share, Save as file, Lock, Add to, Edit cover, Duplicate, Favorite, Secure Folder, Delete, Math solver | S03/S05/S06/S07; complete order **UNVERIFIED** |
| `INSERT` | Insert/attachment menu | 8 documented groups: Image, PDF, Voice recording, Audio file, Drawing/PENUP, Text box, Sticky notes, Table (single-source/weak) | S03/S06/S07/S08; Table and complete order **UNVERIFIED** |
| `PEN` | Pen/highlighter panel | 8 visible/documented control groups: type thumbnails, favorite star, close, minus, slider, plus, colour swatches, colour mixer | CAND-PEN/S04/S06/S07; current metrics and mixer states **UNVERIFIED** |
| `ERASER` | Eraser panel | 7 visible/documented controls: close, Stroke eraser radio, Area eraser radio, size slider, Erase highlighter only switch, Erase all handwriting, bottom tool strip | SUP-ERASE/S04/S06; current dp **UNVERIFIED** |
| `SELECTION` | Selection panel | 8 visible/documented controls: close, Lasso radio, Rectangle radio, Include partially selected objects switch, bottom tool strip, page indicator (static), move/resize gestures | SUP-SEL/S04/S06/S16; current dp **UNVERIFIED** |
| `TEMPLATE` | Page template picker | 4 visible/documented groups: template grid, Add custom template, Downloaded section, Apply to all pages (documented in review) | SUP-TEMPLATE/S05/S08; full template catalogue and current controls **UNVERIFIED** |
| `PAGES` | Page sorter | 8 documented controls/groups: add, copy, cut, delete, share, bookmark, multi-select Edit, long-press drag reorder | S06/S07/S08; current page-sorter screen **UNVERIFIED** |
| `COVER` | Note cover editor | 7 documented groups: Pattern, Illustration, Text, Summary, stickers, colours/styles, Back/save | S03 Note Covers; S15 reports newer related UI but is not used as stable evidence |
| `AI` | Note Assist panel | 10 documented groups: Auto format, Headers and bullets, Meeting notes, Summarize, Standard/Detailed, Spelling/grammar, Translate, Copy, Replace, Add to | S03/S11; vendor-dependent and current panel **UNVERIFIED** |
| `SHARE` | Share/save-as-file sheet | 8 documented/visible groups: Samsung Notes file, PDF, Word, PowerPoint, Image, Text, destination/Add/Done, Rename/Save | SUP-SHARE/S03/S05/S10; current sheet **UNVERIFIED** |
| `SETTINGS` | Settings | 10 documented row/group entries: Default note style, Sync with Samsung Cloud/Sync using, Import notes, Note unlock methods/Change password, Action icons, Handwriting language, Toolbar add-ons/Customize toolbar/Reset/Neat shapes, About, Sync to Microsoft OneNote, Lock Note | S03/S04/S05/S07/S11; **complete settings rows/order UNVERIFIED** |
| `ABOUT` | About/update | 3 visible/documented controls: Back, information/about content, Update | SUP-ABOUT/S03; visible version 4.4.28.29 is older evidence |
| `LOCK` | Lock/unlock and locked note | 4 documented groups: lock action, password/biometric setup, unlock prompt, locked preview; complete dialog **UNVERIFIED** | S03/S08; documented-only; complete visual inventory UNVERIFIED |
| `SHARED` | Shared notes/collaboration | 5 documented groups: Shared notebooks, create, invite/collaborate, shared note editing, live collaboration | S07/S08; vendor/account dependency and current UI **UNVERIFIED** |
| `TRASH` | Trash | 4 documented groups: Trash destination, select deleted notes, Restore, 30-day countdown/permanent deletion information | S05/S08; current screen **UNVERIFIED** |
| `TEXT` | Text formatting toolbar | 10 documented control types: checklist, list/style, text style, text box, font size, bold, italic, underline, font colour, numbered/bulleted lists | CAND-EDITOR plus S06/S09; exact current icons/order **UNVERIFIED** |
| `STATES` | Empty/loading/error/locked/permission states | No complete control inventory reachable; required states are listed below | **UNVERIFIED — optional device recording would help** |

### CAND-FOLDERS visible row inventory (thumbnail-limited)

The 180×320 candidate shows the following rows in order. Labels are visible-text reads; row counts and the red selection outline require an original-resolution capture and are **not** treated as verified metrics. The red outline is an annotation, not a Samsung control.

| Order | Visible row / element | Visible state / control evidence |
|---:|---|---|
| 1 | Root `Folders` row with folder icon and count | Static root row in this inventory; count text not reliably transcribed from thumbnail |
| 2 | `Trip` with expanded chevron, folder icon, count, reorder handle | Expanded state visible; reorder behaviour **UNVERIFIED** |
| 3 | `Diary` with folder icon, count, reorder handle | Highlighted/outlined row; annotation excluded |
| 4 | `Personal` with expanded chevron, coloured folder, count, reorder handle | Expanded state visible |
| 5 | `Screen off memo` with expanded chevron, folder icon, count, reorder handle | Expanded state visible |
| 6 | `Shopping` with collapsed chevron, coloured folder, count, reorder handle | Collapsed state visible |
| 7 | `Museum` with collapsed chevron, coloured folder, count, reorder handle | Collapsed state visible |
| 8 | `Images` with expanded chevron, folder icon, count, reorder handle | Expanded state visible |
| 9 | `Animal` with collapsed chevron, folder icon, count, reorder handle | Collapsed state visible |

## Gesture and state inventory

| Gesture/state | Documented result | Source / confidence |
|---|---|---|
| Tap note | Open the note for viewing/editing | S03/S06; current list card gesture partly unverified |
| Long-press note | Enter one/many-note selection | S05/S08; verified in older flows |
| Multi-select | Move, Share, Delete and additional actions | S03/S05/S08; current bar unverified |
| Pinch | Zoom in/out; supported amount varies by device | S03/S04; verified documentation, limits unverified |
| Hold S Pen button | Temporarily activate eraser; release restores previous tool | S04/S07; verified documentation |
| Double-tap Selection icon | Choose selection mode | S04; verified documentation, current placement variant |
| Drag selected handwriting / corner | Move or resize selection | S04/S06; verified documentation |
| Long-press Create note | Import PDF popup | S10; current FAB mapping unverified |
| Long-press page and drag | Reorder pages | S07/S08; current page sorter unverified |
| Drag toolbar | Reposition toolbar | Third-party SammyGuru result only; **UNVERIFIED / not adopted** |
| Hover handwritten phone number/email | Call/open mail action | S07 only; **single-source / current behaviour UNVERIFIED** |
| Edge swipe, two-finger rotate, hover on every screen, stylus button on every screen | Not exhaustively reachable | **UNVERIFIED** |
| Empty list / empty folder | Required state not captured | **UNVERIFIED** |
| Long list / pagination / performance | Required state not captured | **UNVERIFIED** |
| Locked note / wrong or missing unlock method | Required state not captured | **UNVERIFIED** |
| Read-only imported PDF | Existing PDF text is not editable; drawing/annotation is supported | S03/S10; verified documentation |
| Unsaved edit | Mobile docs describe automatic save on Back | S03/S06; process-death/unsaved state **UNVERIFIED** |
| Permission denied (camera/microphone/files) | Optional permissions are described by store listing; denied UI not captured | S01/S02; **UNVERIFIED** |
| Loading / error / no search results / sync failure | Required states not captured | **UNVERIFIED** |

## Explicit non-inventory / rejected evidence

- No APK was downloaded, decompiled, or used for assets/code.
- No Opensung Notes screen file was opened for inspiration. A separate provisional preview UI draft was started after the user’s instruction; no `design/` code or approved theme layer was written.
- The One UI 9.5 article [S15] is not treated as stable evidence. Its reported Today/This month sections, two-column card grid, transcript cards, and simplified editor remain open questions.
- The third-party table-insertion mention is retained only as an unverified discovery in `INSERT`; it is not a built or approved control.
- OS status/navigation bars, keyboard-specific icons, and device mockup furniture are excluded from app control counts.

**Recommended human review:** review this inventory and [FEATURES.md](FEATURES.md), then answer the open questions or optionally supply same-device screenshots/recording if stronger evidence is needed. Research approval remains required before design-token adoption or any parity claim; the provisional preview draft does not authorize Phase 1 parity work and need not wait for a recording.
