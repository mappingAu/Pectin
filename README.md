# Pectin

An Android browser built with **Kotlin + Jetpack Compose + Material 3 Expressive**.

Real tabs, smart address bar, bookmarks/history, downloads, an embedded EasyList/uBO content
blocker, force-dark, reader mode, per-site settings, ten-language UI, GPC/DNT privacy signals and a
stable WebView lifecycle.

## Status

Pectin 1.1.4 — real WebView browsing core plus the planned P1 feature set. See
[docs/FEATURES.md](docs/FEATURES.md) for the honest, per-feature progress table (it is the source of
truth) and [docs/RELEASE.md](docs/RELEASE.md) for signing and versioning.

**Warning: Part of the code for this project was written by AI (Vibe coding).**

## Screenshots

| New tab | Browsing |
| --- | --- |
| <img src="artifacts/r13-static_a.png" width="280" alt="Pectin new tab page"> | <img src="artifacts/r41-webview-vh-fixed.png" width="280" alt="Pectin browsing a page with a dialog"> |
| **Settings** | **Download notification** |
| <img src="artifacts/r38-privacy-settings.png" width="280" alt="Pectin privacy settings"> | <img src="artifacts/r42-download-notification.png" width="280" alt="Pectin download complete notification"> |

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

Project code: Apache-2.0 (LICENSE to be added). Bundled filter lists retain their
upstream licenses; see `core/adblock/src/main/assets/filters/licenses/`.
