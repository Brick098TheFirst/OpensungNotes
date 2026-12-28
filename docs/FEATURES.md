# Discovered feature set and build decisions

**Phase:** Phase 0 product spec — research remains unapproved; a provisional preview draft is not approval  
**Research date:** 2026-12-26 UTC  
**Implementation checkpoint:** The user authorized starting implementation; the draft preview does not mark any feature complete or parity-verified.
**Detailed evidence:** [RESEARCH.md](RESEARCH.md)  
**Sources:** [SOURCES.md](SOURCES.md)

## Decision rules and status

**Recorded user scope:** vendor-only Samsung AI, account, cloud, and collaboration features are excluded from the new clone scope. `REMOVE` below applies only to that new scope; existing Opensung Notes functionality is preserved and is not being removed.

Each row has exactly one decision:

- **KEEP** — the supplied Opensung Notes base is documented to contain the engine capability and the target research agrees. Engine-only; this does **not** mean keeping Opensung Notes chrome. An engine audit is still required before a slice.
- **ADAPT** — the target idea is retained, but the implementation must use a documented Android/local substitute or a platform limit requires a difference. No substitute is claimed to work until its slice is verified.
- **BUILD** — new UI or local logic is required. `NOT STARTED` means awaiting Phase 0 approval; experimental preview code does not change that status. `BLOCKED` means the reference is insufficient and the control must not be built yet.
- **REMOVE** — the feature depends on a missing Samsung/vendor capability or conflicts with the offline-first/no-vendor-SDK constraint. The missing capability is named; it is not hidden behind a disabled button.

No row below is a completion claim. There are no approved clone screenshots or goldens. Three pure layout tests have been added and passed a temporary JVM run; no full Android/Gradle test result exists.

## Engine decisions (engine only, not chrome)

| ID | Engine capability | Target evidence | Decision | Scope / reason |
|---|---|---|---|---|
| ENG-01 | Canvas, stroke model, and stylus/touch input | Handwriting/drawing and pinch input in [S04](https://www.samsung.com/us/support/answer/ANS10003634/) and [S06](https://www.samsung.com/us/support/answer/ANS10001469/) | **KEEP** | The brief explicitly identifies the Opensung Notes ink engine as the base to keep. Prediction/recognition is not included in this KEEP decision. |
| ENG-02 | History and undo/redo | Editor undo/redo in [S06](https://www.samsung.com/us/support/answer/ANS10001469/) and [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/) | **KEEP** | Engine history only; new Samsung-style toolbar chrome is separate. |
| ENG-03 | Serialization and document model | Native notes and imported documents in [S01](https://galaxystore.samsung.com/detail/com.samsung.android.app.notes) and [S10](https://www.samsung.com/us/support/answer/ANS10002404/) | **ADAPT** | Retain the engine after audit, but do not claim Samsung `.sdocx` compatibility or copy Samsung code/format implementation. |
| ENG-04 | Document import/render | PDF import and annotation in [S10](https://www.samsung.com/us/support/answer/ANS10002404/) | **ADAPT** | Use the existing renderer after audit plus Android PDF rendering where needed; original PDF text remains non-editable as documented. |
| ENG-05 | Export pipeline | PDF/Word/PowerPoint/image/text export in [S03](https://www.samsung.com/us/support/answer/ANS10001384/) and [S10](https://www.samsung.com/us/support/answer/ANS10002404/) | **ADAPT** | Retain local export logic after audit; Android SAF/Sharesheet replaces Samsung cloud/vendor delivery. |
| ENG-06 | Settings storage and local file handling | Local settings/import/export in [S03](https://www.samsung.com/us/support/answer/ANS10001384/) and [S05](https://www.samsung.com/us/support/answer/ANS10004548/) | **KEEP** | Local engine storage/file handling only; vendor sync rows are removed separately. |

## Product feature spec

All `BUILD` rows are **NOT STARTED in the approved scope — awaiting Phase 0 approval**, unless marked `BLOCKED`. The provisional preview may exercise a subset of local actions, but it does not complete a row. All `ADAPT` rows require slice-level verification of the named substitute.

| ID | Discovered feature and location | How found / source | Decision | Implementation boundary and current status |
|---|---|---|---|---|
| F-LIST-01 | Main list shell, centred title/count, cards, and create FAB | CAND-LIST; [S01](https://galaxystore.samsung.com/detail/com.samsung.android.app.notes); [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/) | **BUILD** | NOT STARTED. Build only after the All notes/Folders reference is confirmed. |
| F-LIST-02 | Drawer destinations: All notes, Shared notes, Trash, Folders, Favorites, Manage folders, Settings, Shared notebooks | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S05](https://www.samsung.com/us/support/answer/ANS10004548/); [S07](https://insights.samsung.com/2025/03/27/10-tips-for-increased-productivity-with-samsung-notes/) | **BUILD** | NOT STARTED for local destinations; vendor destinations have separate REMOVE rows. Complete order is BLOCKED pending menu capture. |
| F-LIST-03 | Search notes by title/subject/content | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S07](https://insights.samsung.com/2025/03/27/10-tips-for-increased-productivity-with-samsung-notes/) | **BUILD** | NOT STARTED. Search-results and no-results visuals are BLOCKED. |
| F-LIST-04 | Sort by Title, Date created, Date modified, and direction | [S05](https://www.samsung.com/us/support/answer/ANS10004548/); [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/) | **BUILD** | NOT STARTED. Current menu presentation is BLOCKED pending capture. |
| F-LIST-05 | Grid and linear list views | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/) | **BUILD** | NOT STARTED. Only the grid variant is visible in CAND-LIST; list metrics are UNVERIFIED. |
| F-LIST-06 | Favorites and Pin favorites to top | [S05](https://www.samsung.com/us/support/answer/ANS10004548/); [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/) | **BUILD** | NOT STARTED. Current star placement/order is UNVERIFIED. |
| F-LIST-07 | One/many note selection with Move, Share, and Delete | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S05](https://www.samsung.com/us/support/answer/ANS10004548/); [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/) | **BUILD** | NOT STARTED. Selection action bar visuals are BLOCKED. |
| F-LIST-08 | Duplicate note | [S05](https://www.samsung.com/us/support/answer/ANS10004548/) | **BUILD** | NOT STARTED; current overflow placement is UNVERIFIED. |
| F-FOLDER-01 | Folders/subfolders, colours, create, rename, and delete | CAND-FOLDERS; [S05](https://www.samsung.com/us/support/answer/ANS10004548/); [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/) | **BUILD** | NOT STARTED. Create/edit dialog visuals are BLOCKED. |
| F-FOLDER-02 | Folder reorder handle shown in Manage folders | CAND-FOLDERS | **BUILD** | **BLOCKED — do not build.** The icon is visible, but manual reorder behaviour is not established; sort-by-field is separately cited. |
| F-EDITOR-01 | Editor Back, title, and automatic save on Back | CAND-PEN; CAND-EDITOR; [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S06](https://www.samsung.com/us/support/answer/ANS10001469/) | **BUILD** | NOT STARTED. Process-death/unsaved behaviour remains UNVERIFIED. |
| F-EDITOR-02 | Page sorter and page reorder | [S06](https://www.samsung.com/us/support/answer/ANS10001469/); [S07](https://insights.samsung.com/2025/03/27/10-tips-for-increased-productivity-with-samsung-notes/); [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/) | **BUILD** | NOT STARTED. Current page-sorter screen is BLOCKED pending capture. |
| F-INSERT-01 | Insert image from Gallery/files/camera | CAND-PEN; [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/) | **BUILD** | NOT STARTED. Use Android photo/file pickers; permission-denied UI is BLOCKED. |
| F-INSERT-02 | Import PDF and annotate without editing original PDF text | [S10](https://www.samsung.com/us/support/answer/ANS10002404/); [S05](https://www.samsung.com/us/support/answer/ANS10004548/) | **ADAPT** | Use Android PDF rendering plus the audited ink overlay. No Samsung renderer/code; file-picker and orientation behaviour need verification. |
| F-INSERT-03 | Voice recording attached to a note | [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/); [S12](https://www.samsung.com/us/support/answer/ANS10000942/) | **ADAPT** | Standard Android microphone recording is the only proposed substitute; synchronized playback and vendor transcription are not promised. |
| F-INSERT-04 | Text box and sticky note objects | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S06](https://www.samsung.com/us/support/answer/ANS10001469/) | **BUILD** | NOT STARTED. Current sticky-note gestures/metrics are UNVERIFIED. |
| F-INSERT-05 | Table insertion | Third-party 2026 guide found during research; not official/stable evidence | **BUILD** | **BLOCKED — do not build.** A clearer official screenshot/document is required. |
| F-OVERFLOW-01 | Editor overflow actions for local note operations | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S05](https://www.samsung.com/us/support/answer/ANS10004548/); [S06](https://www.samsung.com/us/support/answer/ANS10001469/); [S07](https://insights.samsung.com/2025/03/27/10-tips-for-increased-productivity-with-samsung-notes/) | **BUILD** | NOT STARTED. Complete menu order and read-only/locked states are BLOCKED. |
| F-PEN-01 | Pen and highlighter tools with type, size, opacity, and colour | CAND-PEN; [S04](https://www.samsung.com/us/support/answer/ANS10003634/); [S06](https://www.samsung.com/us/support/answer/ANS10001469/); [S07](https://insights.samsung.com/2025/03/27/10-tips-for-increased-productivity-with-samsung-notes/) | **ADAPT** | Reuse the audited ink engine; build Material chrome with original Material Symbols. Samsung pen assets and exact vendor behaviour are not copied. |
| F-PEN-02 | Favorite pen styles | CAND-PEN; [S07](https://insights.samsung.com/2025/03/27/10-tips-for-increased-productivity-with-samsung-notes/); [S18](https://www.samsung.com/in/support/mobile-devices/how-to-use-samsung-notes/); S19 search-only snippet | **BUILD** | **BLOCKED pending a fetched independent source and current panel capture.** Persistence and current selected state are UNVERIFIED. |
| F-ERASE-01 | Stroke eraser, area eraser, highlighter-only erasing, and erase all | SUP-ERASE; [S04](https://www.samsung.com/us/support/answer/ANS10003634/); [S06](https://www.samsung.com/us/support/answer/ANS10001469/); [S18](https://www.samsung.com/in/support/mobile-devices/how-to-use-samsung-notes/) | **ADAPT** | Reuse/audit ink engine; verify stroke versus area semantics and size slider locally. **Independent behavioural cross-check is missing.** No Samsung eraser assets. |
| F-SELECT-01 | Lasso and Rectangle selection with partial-object toggle | SUP-SEL; [S04](https://www.samsung.com/us/support/answer/ANS10003634/); [S16](https://www.sammobile.com/news/samsung-notes-update-adds-new-feature-to-selection-tool/) | **BUILD** | NOT STARTED. Geometry and toggle logic are local; current metrics are UNVERIFIED. |
| F-SELECT-02 | Move, resize, cut, copy, delete, and change style of selected ink | [S04](https://www.samsung.com/us/support/answer/ANS10003634/); [S06](https://www.samsung.com/us/support/answer/ANS10001469/) | **BUILD** | NOT STARTED. Selection action menu visuals are BLOCKED. |
| F-SELECT-03 | Convert to text, align handwriting, and move forward/backward | [S04](https://www.samsung.com/us/support/answer/ANS10003634/) | **ADAPT** | Recognition/alignment depends on the audited local engine. If no genuine local capability exists, omit rather than call a vendor service. |
| F-TEXT-01 | Text formatting: checklist, lists, text style/box, size, bold, italic, underline, and colour | CAND-EDITOR; [S06](https://www.samsung.com/us/support/answer/ANS10001469/); [S09](https://www.makeuseof.com/why-use-samsung-notes-app/) | **BUILD** | NOT STARTED. Exact current icon order is BLOCKED; keyboard-owned icons are not assumed to be Notes controls. |
| F-TEXT-02 | Handwriting-to-text conversion | [S04](https://www.samsung.com/us/support/answer/ANS10003634/); [S11](https://www.samsung.com/us/support/answer/ANS10000941/) | **ADAPT** | No Samsung recognizer or licensed model is available by assumption. Use only a verified local engine capability; otherwise omit and record the difference. |
| F-TEXT-03 | Clean up, align, straighten, and neat shapes | [S04](https://www.samsung.com/us/support/answer/ANS10003634/); [S06](https://www.samsung.com/us/support/answer/ANS10001469/); [S07](https://insights.samsung.com/2025/03/27/10-tips-for-increased-productivity-with-samsung-notes/) | **ADAPT** | Local geometry/engine only; no vendor shape model is assumed. Current settings and behaviour are UNVERIFIED. |
| F-TEXT-04 | Easy writing pad, handwriting help, and handwriting language | [S04](https://www.samsung.com/us/support/answer/ANS10003634/); [S06](https://www.samsung.com/us/support/answer/ANS10001469/); [S11](https://www.samsung.com/us/support/answer/ANS10000941/) | **ADAPT** | Android keyboard/input capabilities may replace the UI; Samsung recognition languages and guidance are not promised without a local model. |
| F-PAGE-01 | Individual pages versus infinite scrolling canvas | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S05](https://www.samsung.com/us/support/answer/ANS10004548/) | **ADAPT** | Keep the canvas engine but implement the cited page model; infinite canvas alone is not structural parity. |
| F-PAGE-02 | Default note style, template, background colour, and custom templates | [S05](https://www.samsung.com/us/support/answer/ANS10004548/); SUP-TEMPLATE | **BUILD** | NOT STARTED. Full template catalogue and Apply-to-all-pages UI are BLOCKED. |
| F-PAGE-03 | Landscape/orientation behaviour | [S03](https://www.samsung.com/us/support/answer/ANS10001384/) says no permanent landscape; newer third-party reports disagree | **ADAPT** | **BLOCKED — do not build.** Confirm target One UI/device behaviour before implementing rotation or landscape pages. |
| F-COVER-01 | Manual Note Covers: Pattern, Illustration, Text, Summary, stickers, colours/styles | [S03](https://www.samsung.com/us/support/answer/ANS10001384/) | **BUILD** | NOT STARTED. Current cover editor is BLOCKED pending capture. |
| F-COVER-02 | AI-generated Note Covers | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S11](https://www.samsung.com/us/support/answer/ANS10000941/) | **REMOVE** | Galaxy AI, Samsung account, internet, and vendor model are missing under the offline/no-vendor-SDK constraints. Manual covers remain F-COVER-01. |
| F-AI-01 | Note Assist Auto format, Summarize, Spelling/grammar, and Translate | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S11](https://www.samsung.com/us/support/answer/ANS10000941/) | **REMOVE** | Requires Galaxy AI/vendor account/network and a vendor model; no genuine local substitute was researched. |
| F-AI-02 | Math solver | [S03](https://www.samsung.com/us/support/answer/ANS10001384/) | **ADD (local, bundled OCR)** | Per-note **Turn on Math solver** in the note More menu, matching Samsung Notes. Write an equation with the S Pen ending with `=`; the bundled TexTeller 3.0 (Apache-2.0, ~318 MB) and pix2text-mfr (MIT, ~120 MB) handwritten-maths OCR models, with ONNX Runtime in the GitHub/Play APK, read the ink on device, the solver evaluates it locally, and the answer is written after the `=` in blue ink that copies the writer's strokes where possible and matches their size, slant and pen width otherwise. Per-symbol ML Kit Digital Ink and a geometry/template reader are fallbacks. Supports arithmetic, powers, roots, trig/log functions, π/e and constant definitions (`m = 7.8`). No Galaxy AI/Samsung account/network; F-Droid keeps the fallback reader without the model. |
| F-AI-03 | Transcript Assist and voice transcription | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S12](https://www.samsung.com/us/support/answer/ANS10000942/) | **REMOVE** | Galaxy AI/vendor service and often a separate Voice Recorder app are required. |
| F-AI-04 | PDF translation and translated-overlay persistence | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S10](https://www.samsung.com/us/support/answer/ANS10002404/) | **REMOVE** | Galaxy AI/vendor service is missing; the source also documents persistence limitations. |
| F-SHARE-01 | Share/export as Samsung Notes, PDF, Word, PowerPoint, image, or text | SUP-SHARE; [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S05](https://www.samsung.com/us/support/answer/ANS10004548/); [S10](https://www.samsung.com/us/support/answer/ANS10002404/) | **ADAPT** | Use Android Sharesheet/SAF and local exporters after engine audit. Samsung file format compatibility is not claimed. |
| F-SHARE-02 | Add to Home screen or Reminder | [S03](https://www.samsung.com/us/support/answer/ANS10001384/) | **REMOVE** | Samsung Reminder/account integration is missing. No unresearched Android shortcut substitute is claimed. |
| F-LOCK-01 | Lock a note with password/biometric unlock and hidden preview | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/) | **ADAPT** | Android Keystore/biometric APIs are the proposed local substitute; Samsung account recovery and sync are not reproduced. Security behaviour is UNVERIFIED until implemented/tested. |
| F-SETTINGS-01 | Local settings rows for note style, import, handwriting language, toolbar customization, and About | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S04](https://www.samsung.com/us/support/answer/ANS10003634/); [S05](https://www.samsung.com/us/support/answer/ANS10004548/) | **BUILD** | NOT STARTED. Every row/order must be captured before building; vendor rows are separate. |
| F-SETTINGS-02 | Sync with Samsung Cloud, OneNote, or Samsung account | [S03](https://www.samsung.com/us/support/answer/ANS10001384/); [S07](https://insights.samsung.com/2025/03/27/10-tips-for-increased-productivity-with-samsung-notes/) | **REMOVE** | Vendor accounts/cloud/SDK and telemetry-free offline-first constraint; no substitute sync service is claimed. |
| F-SETTINGS-03 | Import from Samsung account or Smart Switch | [S01](https://galaxystore.samsung.com/detail/com.samsung.android.app.notes); [S03](https://www.samsung.com/us/support/answer/ANS10001384/) | **REMOVE** | Samsung account/Smart Switch vendor integration is missing. Local file import remains F-INSERT-02/F-SETTINGS-01. |
| F-ABOUT-01 | About Samsung Notes and visible version | SUP-ABOUT; [S03](https://www.samsung.com/us/support/answer/ANS10001384/) | **BUILD** | NOT STARTED. Show this clone's actual version; do not copy the older 4.4.28.29 reference value. |
| F-ABOUT-02 | In-app update check | [S03](https://www.samsung.com/us/support/answer/ANS10001384/) | **REMOVE** | Requires the relevant store/vendor update service; no hidden update button will be shipped. |
| F-TRASH-01 | Trash, restore, and deletion countdown/retention | [S05](https://www.samsung.com/us/support/answer/ANS10004548/); [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/) | **BUILD** | NOT STARTED. The older 30-day claim is not accepted as current without verification; retention is BLOCKED. |
| F-SHARED-01 | Shared notebooks and real-time collaboration | [S07](https://insights.samsung.com/2025/03/27/10-tips-for-increased-productivity-with-samsung-notes/); [S08](https://www.androidpolice.com/samsung-notes-tips-tricks/) | **REMOVE** | Requires Samsung accounts and a real-time vendor service; no local collaboration backend was requested or researched. |
| F-SYSTEM-01 | Screen-off memo, Air Command, Edge panel, DeX, and Samsung pop-up/window integration | [S09](https://www.makeuseof.com/why-use-samsung-notes-app/); [S12](https://www.samsung.com/us/support/answer/ANS10000942/); [S17](https://content.etilize.com/User-Manual/1082835099.pdf) | **REMOVE** | Samsung system/vendor integration is missing. Standard Android stylus input remains ENG-01; no Samsung shell is imitated. |
| F-SYSTEM-02 | Samsung note widgets/home-screen integration | No qualifying screenshot/video/official documentation in this pass; recorded only to prevent an unsupported claim | **REMOVE** | Not an adopted or counted feature. No control is inferred; a separate Android AppWidget substitute would require new research and approval. |
| F-SYSTEM-03 | Action icons for calls, email, equations, and websites | [S03](https://www.samsung.com/us/support/answer/ANS10001384/) | **ADAPT** | Standard Android intents can be used only for locally recognized content; equation action remains vendor-dependent and is not promised. |
| F-NEW-01 | Reported One UI 9.5 Today/This month grid, transcript cards, and simplified editor | [S15](https://www.androidheadlines.com/2026/11/one-ui-9-5-samsung-notes-redesign.html) | **BUILD** | **BLOCKED — not in the stable baseline.** Confirm an official newer target before adding these controls. |

## Coverage proof by surface

The counts below are the same inventory counts used in [RESEARCH.md](RESEARCH.md). “Documented” means a feature is cited but its complete current screen is not verified.

| Surface ID | Control/feature inventory count | Coverage status |
|---|---:|---|
| `LIST` | 9 control types; 14 visible instances; 4 static element groups | Primary detailed inventory; current All notes variant still needs confirmation |
| `DRAWER` | 8 documented rows | Partial; complete order UNVERIFIED |
| `SEARCH` | 2 feature types; complete screen UNVERIFIED | Named only |
| `SORT-VIEW` | 6 documented choices/actions | Partial; current menu UNVERIFIED |
| `SELECT-LIST` | 9 documented actions | Partial; current action bar UNVERIFIED |
| `FOLDERS` | 5 visible control types + 2 static element groups | Visible inventory; gestures partly UNVERIFIED |
| `FOLDER-EDIT` | 6 documented groups; complete dialog UNVERIFIED | Documented-only; complete visual inventory UNVERIFIED |
| `EDITOR` | 26 control/gesture types | Primary detailed inventory; simultaneous/current order UNVERIFIED |
| `EDITOR-OVERFLOW` | 12 documented items/groups | Partial; complete order UNVERIFIED |
| `INSERT` | 8 documented groups | Partial; Table is BLOCKED |
| `PEN` | 8 visible/documented control groups | Partial; metrics/mixer UNVERIFIED |
| `ERASER` | 7 visible/documented controls | Visible panel inventory; dp UNVERIFIED |
| `SELECTION` | 8 control/gesture/element types | Visible panel inventory; dp UNVERIFIED |
| `TEMPLATE` | 4 visible/documented groups | Partial; catalogue UNVERIFIED |
| `PAGES` | 8 documented controls/groups | Partial; current screen UNVERIFIED |
| `COVER` | 7 documented groups | Partial; current editor UNVERIFIED |
| `AI` | 10 documented groups | Feature discovery only; vendor features REMOVE |
| `SHARE` | 8 documented/visible groups | Partial; current sheet UNVERIFIED |
| `SETTINGS` | 10 documented row/group entries | Partial; complete rows/order UNVERIFIED |
| `ABOUT` | 3 visible/documented controls | Visible inventory; older version label |
| `LOCK` | 4 documented groups; complete dialog UNVERIFIED | Documented-only; complete visual inventory UNVERIFIED |
| `SHARED` | 5 documented groups | Feature discovery only; vendor feature REMOVE |
| `TRASH` | 4 documented groups | Partial; current retention/screen UNVERIFIED |
| `TEXT` | 10 documented control types | Partial; exact current order UNVERIFIED |
| `STATES` | Complete inventory UNVERIFIED | Named only; optional device recording would help |

**Totals:** 25 surface entries; 24 with at least one cited control/feature; 1 without a cited control/feature (`STATES`). Three are documented-only (`SEARCH`, `FOLDER-EDIT`, `LOCK`); `STATES` has no cited control inventory. Secondary surfaces remain partial. Two primary surfaces have detailed inventories (`LIST`, `EDITOR`). No surface is marked done.

## Unverified discoveries that must not silently become controls

| Discovery | Source | Decision | Reason not built now |
|---|---|---|---|
| Table insertion | Third-party 2026 guide; no official confirmation in this pass | **BUILD** | BLOCKED pending a clear official screenshot/document. |
| Toolbar drag/reposition | SammyGuru 2026 article | **BUILD** | Single-source, current behaviour unverified; no control added. |
| Stroke/area/highlighter-only/erase-all behaviour | S04/S06/S17/S18 are Samsung-originated or manual-mirror evidence | **ADAPT** | **BLOCKED pending independent behavioural verification and a target-device capture.** |
| Favourite-pen star behaviour | CAND-PEN/S07/S18 plus S19 search-only snippet | **BUILD** | **BLOCKED pending a fetched independent source and current panel capture.** |
| Handwritten phone/email hover actions | Samsung Business Insights [S07](https://insights.samsung.com/2025/03/27/10-tips-for-increased-productivity-with-samsung-notes/) | **ADAPT** | Single-source and Android intent/recognition behaviour needs verification. |
| One UI 9.5 redesign elements | Android Headlines [S15](https://www.androidheadlines.com/2026/11/one-ui-9-5-samsung-notes-redesign.html) | **BUILD** | BLOCKED: unofficial beta/leak report, not the provisional stable target. |
| Empty, loading, error, locked, read-only, and permission-denied screens | Project requirements plus feature documentation | **BUILD** | BLOCKED for reference-based cloning: no reachable reference states; optional screenshots/recording would help. |

## Human review and Phase 1 parity approval

Please review the counts and gaps above and choose the target build/device when ready. Screenshots or a recording are optional stronger evidence, not a prerequisite for the already-started provisional draft. Until research agreement is recorded:

- no `design/` tokens or shared chrome are approved;
- no Opensung Notes screen was opened for inspiration;
- the provisional preview draft is not represented as a completed feature or parity verification;
- all screenshot-pair fields in [PARITY.md](PARITY.md) remain unchecked.
