# Sources and evidence register

**Research date:** 2026-12-26 (UTC)  
**Phase:** Phase 0 — research and inventory only  
**Target app:** Samsung Notes for Android, package `com.samsung.android.app.notes`

## Target version and screenshot provenance

The primary version lead is **Samsung Notes 4.4.49.68 (2026.11.15)**, published on the official Galaxy Store listing [S01]. The listing exposed eight screenshot URLs and the app description. No APK was downloaded or decompiled, and no Samsung icon, font, sound, drawable, or code was copied.

This is a provisional version lead, not an agreed clone baseline:

- The Galaxy Store page is newer than the archived Galaxy Store snapshot [S13], which reports **4.4.46.23 (2026.11.12)**.
- The Google Play page [S02] reported an update date of 2025-09-22 when fetched and contains a different, larger screenshot set. Region, cache, and rollout can affect what is visible.
- A third-party APK mirror [S14] says that a more recent upload may be available. It was used only as a version cross-check, not as a UI authority.
- The One UI version and device for the current store screenshots are **UNVERIFIED**. Support images identify Galaxy S25 Ultra, Galaxy S22 Ultra, Galaxy S24 Ultra, A16, Note20, Note10, or Galaxy Book in different places; they must not be treated as one device.
- A reported One UI 9.5 redesign [S15] is a beta/leak report, not an official stable-version reference. It is recorded as an open question, not used to add controls.

### Candidate-image warning

The `CAND-*` images in this research are local image-search artifacts. **Their exact original URL, Galaxy Store screenshot slot, app version, device, and One UI mapping were not conclusively established.** They are useful for visible-control and raster evidence only. They are not represented as the canonical `_1..8` Galaxy Store set.

The official Galaxy Store image base observed in S01 was:

`https://img.samsungapps.com/productNew/000009391423/ENG/ScreenShot_20261115224228300_1080_1920_320_`

Append `1.png` through `8.png` for the eight listed images. These URLs were not successfully downloaded and inventoried in this pass; do not assume that a local `CAND-*` file corresponds to any particular suffix.

## Source register

All URLs were looked at on 2026-12-26 unless a publication/capture date is shown separately. “Used for” is deliberately narrower than “mentioned anywhere on the page.”

| ID | Source and date | What it showed | Used for | Confidence / limitation |
|---|---|---|---|---|
| **S01** | [Samsung Galaxy Store — Samsung Notes](https://galaxystore.samsung.com/detail/com.samsung.android.app.notes), official listing; version dated 2026-11-15 | Version 4.4.49.68, eight screenshot URLs, and description of creating notes, locking, handwriting, drawing, photos, voice, pens, highlighters, and erasers | Provisional target version and official store description | **Official store / current version lead.** No `CAND-*` image is assigned to a store suffix. Device, One UI, and density are not stated. |
| **S02** | [Google Play — Samsung Notes](https://play.google.com/store/apps/details?id=com.samsung.android.app.notes&hl=en_US&gl=US), official listing; fetched page said updated 2025-09-22 | 24 screenshot URLs and developer description: `+` at bottom right, More Options at upper right, lock setup, handwriting, photos, voice, pen, and eraser | Store cross-check for list/editor entry points and feature existence | **Official store, older/different listing.** No numeric version was visible; not used to override S01. |
| **S03** | [Samsung support — Use Samsung Notes features and settings](https://www.samsung.com/us/support/answer/ANS10001384/), accessed 2026-12-26; no single app version stated | All notes/create-note images; search, edit/multi-select, sort/view, lock, save formats, import, settings, Note Assist, covers, transcript, sticky memo, and math solver instructions | Main list behaviour; editor insertion/share/settings behaviour; discovered secondary surfaces | **Official support.** Several images are older Galaxy S22 and Galaxy S24 examples; version-specific chrome is not assumed. |
| **S04** | [Samsung support — Use Samsung Notes handwriting functions with your S Pen](https://www.samsung.com/us/support/answer/ANS10003634/), accessed 2026-12-26 | Galaxy S25 Ultra images and instructions for handwriting, pinch zoom, cleanup, conversion, eraser modes, selection, cut/copy/delete/style, move/resize, and language | Main editor tool inventory, selection/eraser panels, gestures, and states | **Official support / screenshot evidence.** One UI and app version are not stated; the images are cropped references. |
| **S05** | [Samsung support — Organize notes and PDFs in Samsung Notes](https://www.samsung.com/us/support/answer/ANS10004548/), accessed 2026-12-26; search metadata showed 2025-01-10 | Manage folders, folder creation/subfolders/rename/delete, note selection and move, sort fields, page styles/templates, PDF import/export, favorites, and trash-related actions | Folder/list secondary surfaces; editor page template and PDF surfaces | **Official support.** Galaxy S22/A16 examples and version warnings mean controls may be greyed out or renamed. |
| **S06** | [Samsung support — Use Samsung Notes on your Samsung PC](https://www.samsung.com/us/support/answer/ANS10001469/), accessed 2026-12-26 | Galaxy Book editor tools: reading mode, page sorter, image/PDF/attach, text, pen, highlighter, eraser, selection, undo/redo, straighten, convert, style, easy writing pad, neat shapes, and lock canvas | Additional editor-tool cross-check and discovery of platform-specific variants | **Official support, same vendor and Windows/Galaxy Book context.** Not independent of Samsung and not a phone screenshot baseline. |
| **S07** | [Samsung Business Insights — 10 tips for increased productivity with Samsung Notes](https://insights.samsung.com/2025/03/27/10-tips-for-increased-productivity-with-samsung-notes/), published 2025-03-27 | Long-form article covering the bottom tools, favourite pens, templates, handwriting conversion, PDF/image/voice insertion, page sorting, export formats, grid/list/sort/favorites, and shared notebooks | Additional long-form cross-check for list and editor behaviour | **Samsung-owned publication, Galaxy S25/Z Fold6 context.** It is not an independent publisher or a screenshot of S01. |
| **S08** | [Android Police — 9 useful Samsung Notes tips and tricks](https://www.androidpolice.com/samsung-notes-tips-tricks/), updated 2023-11-11 | Independent review with screenshots for favourites/pinning/sorting/folders, pen/highlighter/eraser/selector, PDF, voice, sharing, trash, lock, view changes, and collaboration | Independent list/editor cross-check; secondary feature discovery | **Independent long-form review, old version.** Used for behaviour cross-checks only, never as the current visual authority. |
| **S09** | [MakeUseOf — I Use Samsung Notes Daily](https://www.makeuseof.com/why-use-samsung-notes-app/), published 2024-05-22 | Independent review with folder/sidebar, handwriting conversion, formatting, windowing, and export images | Independent list/editor cross-check and discovery of windowed/platform variants | **Independent long-form review, old version.** Some images are mockups; not used for current metrics. |
| **S10** | [Samsung support — Import and export PDFs with Samsung Notes](https://www.samsung.com/us/support/answer/ANS10002404/), accessed 2026-12-26 | Long-press Create note → Import PDF, Insert → PDF, file picker, annotation, Save as file → PDF, destination/Add/Done/Rename/Save, and Share | PDF insertion/export surfaces and their states | **Official support.** PDF editing limitations and One UI 8.5 behavior are version-specific. |
| **S11** | [Samsung support — Use Note Assist with Galaxy AI](https://www.samsung.com/us/support/answer/ANS10000941/), accessed 2026-12-26 | Handwriting conversion/cleanup, Auto format, Summarize, spelling, Translate, Note Covers; requirements include supported device, account, internet, and 200–4,000 characters | Discovered AI surfaces and explicit vendor-dependency decisions | **Official support.** Vendor service is not available as a local/offline capability in this rebuild. |
| **S12** | [Samsung support — Use Voice Recorder with Galaxy AI](https://www.samsung.com/us/support/answer/ANS10000942/), accessed 2026-12-26 | Voice recording, Transcript Assist, Add to Samsung Notes, and sharing transcripts | Voice/transcript surface discovery and dependency analysis | **Official support, but Voice Recorder is a separate app.** Do not treat its entire UI as Samsung Notes chrome. |
| **S13** | [Archived Galaxy Store snapshot](https://archive.ph/zHCog), captured 2026-11-22 20:13 UTC; version shown 4.4.46.23 (2026-11-12) | Eight archived store screenshot links and the older version number | Version-conflict evidence only | **Archived third-party capture of an official listing.** The linked screenshots were not fully inventoried; no candidate image is assigned to this snapshot. |
| **S14** | [APKMirror — Samsung Notes 4.4.49.68](https://www.apkmirror.com/apk/samsung-electronics-co-ltd/samsung-notes/samsung-notes-4-4-49-68-release/), accessed 2026-12-26 | Version description, 16 mirrored Play screenshots, and notice that a more recent upload may exist | Version cross-check only | **Third-party mirror.** No APK was inspected; screenshots are not canonical. |
| **S15** | [Android Headlines — early One UI 9.5 Samsung Notes redesign](https://www.androidheadlines.com/2026/11/one-ui-9-5-samsung-notes-redesign.html), published 2026-11-09 | Report of a beta redesign: centred All notes, Today/This month sections, two-column cards, covers, transcript previews, and simpler editor | Open question about a possible newer target; not a source for built controls | **Unofficial beta/leak report.** Samsung had not announced it in the article; excluded from the stable baseline. |
| **S16** | [SamMobile — selection-tool update](https://www.sammobile.com/news/samsung-notes-update-adds-new-feature-to-selection-tool/), published 2022-12-02 | Independent description of Lasso, Rectangle, and the “Include partially selected objects” toggle and its full-versus-partial selection behaviour | Second independent source for the selection-toggle behaviour | **Independent but old (4.4.01.2 era).** Behaviour is cross-checked with S04; current visual metrics remain unverified. |
| **S17** | [Samsung user manual PDF mirror](https://content.etilize.com/User-Manual/1082835099.pdf), accessed through search and page fetch | Search extract describes Samsung Notes editor tools and eraser modes, including “Erase highlighter only” | Weak corroboration for eraser/editor vocabulary | **Third-party host of a Samsung manual; relevant pages were not fully retrievable.** Not independent content and not sole evidence. |
| **S18** | [Samsung India — How to use Notes in Galaxy devices](https://www.samsung.com/in/support/mobile-devices/how-to-use-samsung-notes/), page says last update 2024-09-25 | Create/save, pen type/colour, favourite-pen Add/Delete/select, easy writing pad, neat shapes, brush, eraser, undo/redo, attachments, sharing, off-screen memo, and deletion; Note9/Note10 examples | Additional official documentation for favourite pens and note actions | **Official Samsung, same vendor; older device examples.** Not independent and not current phone-visual evidence. |
| **S19** | [GuidingTech — Top 15 Samsung Notes tips and tricks](https://www.guidingtech.com/samsung-notes-app-tips-tricks-to-use/), search result dated 2022-02-07 | Search snippet describes favourite pens, the star in the pen panel, double-tapping selection mode for Lasso/Rectangle, and colour/size/style actions | Independent corroboration lead for favourite pens and selection gestures | **Search-only; full-page fetch failed.** Not used as sole evidence or current visual evidence; needs a fetched article or screenshot before approval. |

## Screenshot IDs used in `RESEARCH.md`

| ID | Local artifact / reference | What it is safe to use for |
|---|---|---|
| **CAND-LIST** | `image-search/samsung-notes-all-notes-screen-samsung-g-3.png`, 1080×1920 raster | Candidate list/folder visual inventory and raster measurements. It shows Folders, not proof that All notes and Folders are identical. Exact store slot/version/device mapping is **UNVERIFIED**. |
| **CAND-FOLDERS** | `image-search/samsung-notes-4-4-49-68-all-notes-editor-2.png` (180×320; identical bytes to `image-search/samsung-notes-galaxy-store-2026-screensh-4.png`) | Candidate Manage folders visible controls; behaviour requires S05 cross-check. The filename/result label is not official version proof. Low-resolution thumbnail; upscaling is not new evidence. |
| **CAND-PEN** | `image-search/samsung-notes-galaxy-store-2026-screensh-3.png` (180×320; identical bytes to `image-search/samsung-notes-4-4-49-68-all-notes-editor-4.png`) | Candidate Recipe editor and floating pen panel. Exact store slot/version/device mapping is **UNVERIFIED**. Low-resolution thumbnail; upscaling is not new evidence. |
| **CAND-EDITOR** | `image-search/samsung-notes-galaxy-store-2026-screensh-2.jpg`, 1440×3040 raster | Candidate full-screen dark editor geometry and colour samples. It is not an S13 archived image and is not the current visual baseline. |
| **Thumbnail duplicates** | CAND-FOLDERS: `...editor-2.png` = `image-search/samsung-notes-galaxy-store-2026-screensh-4.png` (SHA-256 `e947314d80a1862c687195aa5c9eabe70549eb6bd804b949b8cc87cbb7b85366`). CAND-PEN: `...screensh-3.png` = `image-search/samsung-notes-4-4-49-68-all-notes-editor-4.png` (SHA-256 `8cdf5a42489c3ef4680305c2ea63fb462a0b8d2e0f9bf459275a7431a71df320`). | Duplicate artifacts counted once in the inventory; no additional evidence or version claim. |
| **SUP-ALL** | S03 All notes/create-note support images | Older All notes/list behaviour cross-check; exact local artifact not registered. |
| **SUP-SEL** | `image-search/galaxy-s25-ultra-handwriting-selection-m-1.jpg`; S04 | Selection panel: Lasso, Rectangle, Include partially selected objects, close, and bottom tools. |
| **SUP-ERASE** | `image-search/galaxy-s25-ultra-handwriting-eraser-sett-1.jpg`; S04 | Eraser panel: Stroke eraser, Area eraser, Erase highlighter only, Erase all handwriting, close, and bottom tools. |
| **SUP-TEMPLATE** | `image-search/page-template-screen-in-samsung-notes-1.jpg`; S05 | Template grid; only visible template choices are inventoried, not an assumed complete catalogue. |
| **SUP-SHARE** | `image-search/share-icon-highlighted-in-the-samsung-no-1.jpg`; S03 | Editor overflow/share action and older share-sheet controls. |
| **SUP-ABOUT** | `image-search/samsung-notes-version-information-settin-1.jpg`; S03 | About screen and Update action; its visible version 4.4.28.29 is an older example, not the target version. |
| **SUP-FOLDERS** | `image-search/manage-folders-screen-in-samsung-notes-o-1.jpg`; S05 | Manage-folders rows and Edit action; older visual reference. |
| **OFFICIAL-STORE-SETS** | S01/S02/S13/S14 listing screenshot URLs | Version/listing evidence only until each image is retrieved and mapped. No control is inferred from an uninspected image. |

## Cross-check matrix for the two primary surfaces

“Second source” includes same-vendor documentation where noted; it does not always mean an independent publisher. Gaps remain explicit.

| Fact | Primary source | Second source | Independent-source status / note |
|---|---|---|---|
| Create note is available from the main list at bottom right | S01/S02 store descriptions and CAND-LIST candidate FAB | S03 Create a note; S18 create-note guide | S08 independent review; exact CAND-LIST version mapping UNVERIFIED |
| Main list supports search, sorting, view changes, and multi-select | S03 features/settings | S05 organize guide; S07 long-form article | S08 independent review |
| Folders and folder management exist | S05 organize guide | CAND-LIST/CAND-FOLDERS candidates | S08/S09 independent reviews |
| Editor has back/title and page/insert/overflow actions | CAND-PEN/CAND-EDITOR candidates | S03 Create a note; S06 PC guide; S18 editor guide | S08 editor screenshots; current phone order UNVERIFIED |
| Pen, highlighter, eraser, selection, undo, and redo are editor tools | S04 handwriting guide; CAND-EDITOR candidate | S06 PC guide; S18 Galaxy guide | S08 long-form review |
| Selection offers Lasso and Rectangle | S04 SUP-SEL | S06 PC guide | S16 and S19 independent corroboration; S19 is search-only |
| Include partially selected objects changes full versus partial object selection | S04 SUP-SEL and instructions | — | S16 independent article; current visual placement UNVERIFIED |
| Eraser offers stroke, area, highlighter-only, and erase-all modes | S04 SUP-ERASE and instructions | S06/S17/S18 Samsung-originated documentation | **Independent behavioural cross-check still missing**; S08 shows erasers but does not establish every mode |
| Favourite pen star stores a pen style | CAND-PEN candidate; S07 article; S18 favourite-pen guide | S19 independent search-only snippet; full article not fetched | **Full independent source still needed**; current behaviour UNVERIFIED |
| Notes can be exported as PDF, Word, PowerPoint, image, and text | S03 Save your notes / Share | S05/S10 PDF guide; S18 sharing guide | S08 independent review; S07 same-vendor long-form article; exact current format list UNVERIFIED |

## Evidence rules applied

1. A screenshot proves visible presence, not necessarily tap behaviour. Behaviour is marked `UNVERIFIED` when no source describes it.
2. A documentation instruction proves a documented path, not that the path exists in every version or on every device.
3. Pixel measurements are recorded separately from dp/sp conversions. No density metadata was available in the inspected images.
4. No control is added from model memory. Uninspected store screenshots and unreachable states remain gaps.
5. Same-vendor guides are recorded as additional documentation, not mislabeled as independent publishers.
6. Search-only corroboration is labeled as such and cannot by itself approve a control or behaviour.
7. Reference screenshots are research evidence only. They are not app icons, fonts, drawables, or other reusable Samsung assets.
