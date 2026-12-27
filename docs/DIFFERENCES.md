# Differences and unverified deltas

**Status:** Phase 0 planning document; a provisional preview draft exists, but no clone delta is resolved  
**Research date:** 2026-12-26 UTC  
**Related:** [FEATURES.md](FEATURES.md) decisions and [PARITY.md](PARITY.md) checklist

Every target control/feature must have a `KEEP`, `ADAPT`, `BUILD`, or `REMOVE` decision in FEATURES.md. A removal/adaptation is a deliberate difference, not a claim of parity. No difference is marked resolved without a clone/reference pair or a test.

## Engine and platform differences

| Target behaviour | Opensung Notes base / platform reality | Decision | Required proof before done |
|---|---|---|---|
| Samsung infinite/individual page structure | Opensung Notes is the stated infinite-canvas engine base; Samsung documents both Individual pages and Infinite scrolling | **ADAPT** | Audited document/page model, reference page sorter, and screenshot pair |
| Samsung `.sdocx` file compatibility | No Samsung code, format implementation, or decompiled asset was inspected | **REMOVE / NOT CLAIMED** | Explicit interoperability test if compatibility is ever requested; no current claim |
| Samsung Galaxy AI / Note Assist / math solver | Vendor model, Samsung account, network, and service are unavailable under project constraints | **REMOVE** | Document the omission; do not add disabled vendor buttons |
| AI-generated covers/transcript/PDF translation | Requires Galaxy AI/vendor service and account; PDF translation also has persistence limits | **REMOVE** | Document omission; manual cover and local export remain separate features |
| Samsung account/cloud/OneNote sync and collaboration | Vendor accounts and backend are outside the offline-first/no-vendor-SDK requirement | **REMOVE** | Document omission; local file import/export remains |
| Samsung Reminder, Air Command, Edge panel, DeX, Secure Folder | Samsung system/vendor integrations are not available | **REMOVE** | Document omission; standard Android input/intents only where independently supported |
| Samsung account recovery / cloud lock recovery | Vendor account services are unavailable | **REMOVE** | Local Android Keystore/biometric lock is only an ADAPT proposal until tested |
| Samsung app updates | Requires store/vendor update mechanism | **REMOVE** | No in-app vendor update action |
| Samsung widgets | No sufficient inventory or vendor integration | **REMOVE** | No widget claim until separately researched/approved |

## Reference and visual differences

| Area | Current research finding | Difference / status |
|---|---|---|
| Target version | Official Galaxy Store lead is 4.4.49.68 (2026.11.15); archived listing shows 4.4.46.23; Play has no visible numeric version | **UNVERIFIED — human must choose target** |
| Device / One UI | Sources identify different devices and One UI generations; current store device/One UI unknown | **UNVERIFIED — no common target metrics** |
| Candidate screenshot provenance | Local `CAND-*` artifacts have not been mapped to the official numbered store screenshots | **UNVERIFIED — no current visual baseline** |
| Main list variant | CAND-LIST shows Folders; All notes is described in other sources | **UNVERIFIED — not assumed identical** |
| Editor chrome | Sources show different toolbar arrangements and phone/PC variants | **UNVERIFIED — no complete current order** |
| Raster measurements | CAND-LIST is 1080×1920 and CAND-EDITOR is 1440×3040; density metadata absent | dp/sp/radii **ASSUMPTION** at most; no approved measurements |
| Colours | Samples come from JPEG/PNG/compressed third-party and support images | **ASSUMPTION / not tokens** |
| Reference images | Some third-party images contain red/blue annotation outlines | Outlines are not Samsung controls and are excluded |
| OS and keyboard chrome | Status bar, Android navigation, and keyboard icons appear in references | Excluded from app control counts and chrome cloning |
| Current menus/settings | Documentation names items but not their complete current order | **UNVERIFIED / PARTIAL** |
| Empty/loading/error/locked/permission states | No reachable reference states | **UNVERIFIED / BLOCKED** |
| Third-party table and toolbar drag mentions | No official/second-source confirmation in this pass | **BLOCKED / not built** |
| One UI 9.5 redesign report | Unofficial beta/leak report only | **BLOCKED / not in stable baseline** |

## Every removed target capability

These removals apply only to the new clone scope, as requested by the user. Existing Opensung Notes functionality is preserved.

The following are named so that later UI work cannot accidentally reproduce them as disabled controls:

- Note Assist Auto format, Summarize, Spelling/grammar, Translate, and related Galaxy AI actions.
- AI-generated Note Covers and transcript previews.
- Math solver and AI PDF translation.
- Transcript Assist/voice transcription through Galaxy AI.
- Samsung Cloud, Samsung account, Microsoft OneNote, and real-time shared-note collaboration.
- Samsung account/Smart Switch imports.
- Samsung Reminder and Home-screen/Add-to actions tied to Samsung services.
- Samsung Account recovery, Secure Folder, and store update actions.
- Samsung system integrations: Air Command, Edge panel, DeX, Screen-off memo, and Samsung widgets.

Each removal is based on the missing capability named above; none is hidden behind a fake or disabled Samsung control.

## Adapter decisions that still need verification

| Adapter | Proposed platform substitute | Verification still required |
|---|---|---|
| PDF import/annotation | Android PDF renderer plus audited ink overlay | Original text remains non-editable; orientation, rendering, and file-picker behaviour |
| Voice attachment | Standard Android microphone recorder | Real recording/playback lifecycle and permissions; no transcription promise |
| Lock/unlock | Android Keystore and biometric APIs | Security review, unlock failure states, backup/recovery behaviour, tests |
| Export/share | Android SAF and Sharesheet plus local exporters | Actual formats, file naming, destination UI, and engine export audit |
| Text/stylus input | Existing engine after audit plus Android input | Keyboard, stylus, touch, undo/redo, and canvas behaviour |
| Search/sort/folders/local lock | Local Compose/Android data and security APIs | Complete current menu/reference states and functional tests |

## Unmeasured / unverified differences register

- [ ] Exact app version and device/One UI baseline.
- [ ] All notes versus Folders layout and every current menu item/order.
- [ ] Control bounds, gaps, radii, touch targets, dp/sp sizes, and light/dark values.
- [ ] Current toolbar position/order and which icons belong to Notes versus the keyboard.
- [ ] Empty, loading, error, locked, read-only, permission-denied, and process-death states.
- [ ] Table insertion, toolbar dragging, landscape behaviour, and handwritten-link actions.
- [ ] Clone/reference screenshot pairs for every surface.
- [ ] Measured visual deltas, tests, golden files, and performance traces.

**Resolution rule:** no row above can be closed from memory or from an uninspected screenshot. It needs a cited reference, an approved target, implementation, and the relevant clone/reference pair or functional test.
