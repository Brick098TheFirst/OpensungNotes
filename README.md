<div align="center">

<img src="docs/app_icon.png" width="128" height="128" alt="Opensung Notes app icon" />

# Opensung Notes

**Notebook, infinite canvas, e-reader, and sketchbook in one Android app.**

<p>
<a href="https://github.com/Brick098TheFirst/OpensungNotes/releases/latest"><img src="https://img.shields.io/github/v/release/Brick098TheFirst/OpensungNotes?style=flat-square&label=release&color=blue" alt="Release" /></a>
<a href="https://github.com/Brick098TheFirst/OpensungNotes/releases"><img src="https://img.shields.io/github/downloads/Brick098TheFirst/OpensungNotes/total?style=flat-square&label=downloads&color=2ea44f" alt="Downloads" /></a>
<img src="https://img.shields.io/badge/Android-8.0%2B-3ddc84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
<a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-orange?style=flat-square" alt="License: MIT" /></a>
</p>

</div>

Opensung Notes started as a fork of [xnotes](https://github.com/shardulvs/xnotes-android) and has grown into its own notes and infinite-canvas project. It remains compatible with xnotes, although some Opensung Notes-specific data may not survive when a file is saved in xnotes. See [ADDITIONS.md](ADDITIONS.md) for compatibility notes.

## Features

- **Handwriting and drawing:** pens, highlighters, shapes, tables, images, audio recordings, and animated GIFs.
- **Infinite canvas:** colourful tabs, split view, page modes, templates, document links, custom toolbars, selection tools, erasers, colour tools, margins, and background presets.
- **Documents and files:** read and annotate PDFs, import images and many document formats into notes, and export notes and settings.
- **Writing and maths:** handwriting-to-text and handwriting-to-math, math training, and equation detection. Availability depends on the build flavour and the recognition model or LLM provider you choose.
- **Sync:** Filen and Nextcloud sync, sync logs and notifications, and reading-position sync.
- **Local-first use:** notes and canvases stay on your device; optional sync and LLM services are used only when you configure them.

See the [full feature list](ADDITIONS.md) for all additions and compatibility details.

## Install

- [Google Play](https://play.google.com/store/apps/details?id=com.neddy.nnotes)
- [F-Droid](https://f-droid.org/packages/com.neddy.nnotes)
- [GitHub releases](https://github.com/Brick098TheFirst/OpensungNotes/releases/latest)

The GitHub version can update itself from inside the app. You can also use [Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Brick098TheFirst/OpensungNotes).

## Build from source

Requires **JDK 17**.

```sh
git clone https://github.com/Brick098TheFirst/OpensungNotes.git
cd OpensungNotes
JAVA_HOME=/path/to/jdk-17 ./gradlew assembleGithubDebug
```

The project provides three build flavours:

| Flavour | Release task | Differences |
| --- | --- | --- |
| `github` | `assembleGithubRelease` | Built-in updater; ONNX Runtime is downloaded with the math add-on. |
| `play` | `bundlePlayRelease` | No updater; ONNX Runtime is bundled. |
| `fdroid` | `assembleFdroidRelease` | No updater and no handwriting or math recognition. |

## Acknowledgements

- **Mr Smiley Face** — creator of Opensung Notes.
- **AI-assisted development** — AI tools were used during development.
- **Testing** — the project owner tested the app.
- **xnotes** — [@shardulvs](https://github.com/shardulvs) for creating the original app and providing its foundation.
- **Icon and repository contributions** — [@failure-404](https://github.com/failure-404) for earlier app-icon artwork and repository and idea contributions.
- **Opensung Notes contributors** — for testing, ideas, translations, and improvements.

## AI usage and disclaimer

AI tools were used during development. AI-assisted changes should be reviewed and tested before release.

Opensung Notes is an independent project and is not affiliated with, endorsed by, or sponsored by Samsung.

## Privacy and support

Opensung Notes stores notes locally. Optional cloud sync and user-configured LLM features involve the services you choose. See [PRIVACY.md](PRIVACY.md) for data-handling details and [SUPPORT.md](SUPPORT.md) for help and issue reporting.

## License

Opensung Notes is released under the [MIT License](LICENSE).
