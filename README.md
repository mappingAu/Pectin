# Pectin

**A lightweight Android browser built on the system WebView, with a Material 3
Expressive interface designed for everyday users.**

Pectin is not a Chromium fork and does not bundle a browser engine. It uses the WebView already
installed on the device, adds a real tabbed browsing layer, and keeps the app itself small and
focused.

**Warning: Part of the code for this project was written by AI (Vibe coding).**

## Why Pectin

### A WebView browser

Pectin is built around Android's WebView:

- real tabs, with each tab owning its own WebView
- address bar with URL/search classification
- bookmarks, history, downloads and session restore
- embedded EasyList/uBO filtering, done locally
- find in page, desktop site, reader mode, print/PDF and share
- per-site settings and a clear site-data reset path

Because the rendering engine is the system WebView, Pectin stays a normal app: no root, no
privileged APIs, no custom Chromium build. Security and engine updates arrive with the system
WebView.

### Material 3 Expressive design

The entire browser chrome is Jetpack Compose with **Material 3 Expressive**:

- `MaterialExpressiveTheme` and expressive motion
- dynamic Material You color
- expressive typography and shape
- floating toolbar, shape-shifting shortcuts, and spring-based transitions
- AOSP-style grouped settings built from Material 3 list components

The result is a browser that feels native to a modern Android device rather than a skinned
WebView shell.

### Built for C-end users: light, small, low-power

Pectin is aimed at people who want a fast daily browser without a heavy installation:

- **Lightweight**: no bundled Chromium, no separate rendering process shipped in the APK
- **Small footprint**: the release APK is roughly 13 MB, including bundled filter lists
- **Low background cost**: no analytics, no background sync, and the download foreground service
  runs only while a download is active
- **Local filtering**: ad blocking is evaluated on-device against bundled lists
- **Practical features**: dark pages, reader mode, tab groups, gestures, privacy signals and a
  ten-language UI are included without turning the app into a platform

## Status

Current release: **1.2.2**. See [docs/FEATURES.md](docs/FEATURES.md) for the per-feature
source of truth and [docs/RELEASE.md](docs/RELEASE.md) for signing and versioning.

## Screenshots

| New tab | Settings |
| --- | --- |
| <img src="artifacts/r13-static_a.png" width="280" alt="Pectin new tab page"> | <img src="artifacts/r38-privacy-settings.png" width="280" alt="Pectin privacy settings"> |

Captured on a physical Android 17 device.

## Build

```bash
export ANDROID_HOME=$HOME/Android/Sdk
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Requirements:

- A full JDK 17+ (JRE-only fails: tested with Fedora `java-25-openjdk-devel`)
- Android SDK with platform 37.2 (`compileSdk = 37`, `compileSdkMinor = 2`) and build-tools 37
- Gradle 9.9.4 (the wrapper downloads it)
- Network access for the first dependency resolution. `settings.gradle.kts` lists
  Aliyun mirrors first for China networks, with Google Maven / Maven Central as
  fallbacks.

## Modules

```
:app                  app shell, Compose UI, Activities, manual DI
:core:designsystem    MaterialExpressiveTheme, Google Sans Flex, shared components
:core:adblock         EasyList/uBO filter parser, assets and manifest
:core:browser         WebView engine, tabs, URL classifier, reader, error pages
:core:data            DataStore settings/session, SQLite bookmarks/history, sync interface
```

See `docs/ARCHITECTURE.md` for the full module graph and data flow.

## Docs

| Doc | What it covers |
| --- | --- |
| [ARCHITECTURE.md](docs/ARCHITECTURE.md) | module graph, data flow, WebView lifecycle |
| [DECISIONS.md](docs/DECISIONS.md) | ADRs: filter engine, force dark, tab memory, downloads, settings, incognito |
| [FEATURES.md](docs/FEATURES.md) | P0/P1/P2 matrix with acceptance checks |
| [ACTIVITIES.md](docs/ACTIVITIES.md) | Activity inventory and result contracts |
| [TESTPLAN.md](docs/TESTPLAN.md) | manual test checklist + performance budgets |

## Fonts

Pectin's Compose UI uses Google Sans Flex under the SIL Open Font License. The generated
instances (`opsz=48` for display, `opsz=14` for text) are produced by
`scripts/fetch-fonts.sh`, which requires Python `fonttools`
(`python3 -m pip install --user fonttools`). Web page content is never
forced into this font. See [docs/THIRD_PARTY.md](docs/THIRD_PARTY.md) and the bundled OFL at
`core/designsystem/src/main/assets/fonts/OFL-GoogleSansFlex.txt`.

## Filter assets

```bash
./scripts/fetch-filters.sh           # download + verify against committed manifest
./scripts/fetch-filters.sh --update  # intentionally refresh (review diff first)
./scripts/fetch-filters.sh --verify  # offline integrity check
```

Assets live in `core/adblock/src/main/assets/filters/`, with sha256 manifest, provenance,
and upstream license headers. Rule text is used as a data asset only; Pectin does not
link upstream GPL source code.

## License

Project code: Apache-2.0. Bundled filter lists retain their
upstream licenses; see `core/adblock/src/main/assets/filters/licenses/`.
