# Pectin

A built-from-scratch Android browser shell: **Kotlin + Jetpack Compose + Material 3
Expressive**, no WebView-based UI chrome, no "demo that loads a page".

Pectin aims to be a browser a normal person can use as their daily driver: real tabs,
a smart address bar, bookmarks/history, downloads, a real content blocker, force-dark,
a full settings surface, and a stable WebView lifecycle.

## Status

Early development. See [docs/FEATURES.md](docs/FEATURES.md) for the honest, per-feature
progress table (it is the source of truth).

- **Round 1**: build skeleton, Material 3 Expressive shell, architecture/decision docs, filter
  asset pipeline.
- **Round 2**: expressive new-tab redesign — Google Sans Flex (OFL), radial-gradient quick-dial
  orbs, `LargeFlexibleTopAppBar`, `ButtonGroup`, `HorizontalFloatingToolbar`, `MaterialShapes`
  backdrop, responsive compact app bar; verified on a physical Android 17 device.
- **Round 3**: Quick dial now defaults off with a DataStore-backed opt-in, the launcher icon is a
  letter-free gradient mark, and the new tab gains ambient/press/spring motion. `:core:data` now
  owns settings.
- **Round 4**: real WebView browsing core — per-tab WebViews, editable address bar with URL/search
  classification, tabs sheet (new/switch/close), Compose error pages, session restore, deep links,
  rotation-safe WebViews. Verified on a physical Android 17 device.
- **Round 5**: bookmarks and history on SQLite (hand-written DAO), one-tap bookmark with editable title,
  Netscape HTML import/export, day-grouped history with search/delete/range picker.
- **Round 6**: surface-colored loading background (no white flash in dark), bottom toolbar floats over the
  page by default with a reserved-space fallback, address progress shortened inside the capsule, and a
  Settings shell where Quick dial can be enabled (home page is empty when off).
- **Round 7**: built-in download service — WebView DownloadListener, Content-Disposition names, RFC 5987,
  foreground notification, pause/resume with HTTP Range, MediaStore `Download/Pectin`, data URLs and an
  in-app Downloads screen. Blob downloads and long-press menus remain.
- **Round 8**: WebView now reports the real system color scheme (`prefers-color-scheme: dark: true` in
  dark mode) by using a theme-matched context; both the system splash and Pectin's own loading page
  render the new nine-lobe icon.
- **Round 9**: the reduced WebView UA (`Android 10; K`) is rewritten to the real Android release and
  device model (`Android 17; 23117RK66C`) while keeping the Chromium/Pectin tokens.
- **Round 10**: Material You dynamic color enabled by default; one nine-lobe drawable for launcher, system
  splash, Pectin splash and the new-tab mark; configurable page/tab restore; one-tap Close all; progress
  track on the address capsule's outer edge; morphing NTP backdrop.
- **Round 12**: Settings/Bookmarks/History/Downloads are now real Activities, so predictive back is the
  native AOSP cross-activity animation (no custom overlay). The in-app nine-lobe mark uses the runtime
  Material You colors; launcher/system splash stay drawable because resources load before Compose.
- **Round 13**: direct custom user-agent editing, editable Quick dial with automatic favicons, centered
  shortcut labels, and a fully static NTP with no entrance/press/backdrop animations or scroll scrim.
  Launcher/system-splash colors remain resource-bound; in-app brand mark follows dynamic color.
- **Round 14**: UI localization for English, Chinese, Hindi, Spanish, French, Arabic, Bengali, Portuguese,
  Russian and Urdu (with per-app locale config), direct custom UA editing, editable Quick dial with
  favicons, centered shortcut labels, and a fully static new-tab page without entrance/press/scroll
  animations or scrim.
- **1.1.0**: GPC/DNT privacy signals (default on); version cap removed.
- **1.0.0**: final release — P0 browsing core + P1 feature set, signed `org.pectin.wvbrowser`.
- **Round 36**: camera/mic site and Android runtime permission flow.
- **Round 35**: P1 per-site adblock override; P1 feature list complete.
- **Round 34**: P1 tab groups with multi-select, named colored groups and persistence.
- **Round 33**: bookmark folder move and delete management.
- **Round 32**: P1 bookmark folders with folder filter and add-to-folder.
- **Round 31**: P1 sync interface placeholder and Settings Sync page.
- **Round 30**: P1 per-site desktop override persisted by host.
- **Round 29**: P1 quick gesture — swipe the bottom toolbar to switch tabs.
- **Round 28**: P1 top tab bar with select/close and a Settings toggle.
- **Round 27**: P1 reader mode with extracted article text.
- **Round 26**: P1 share-link and print/save-PDF actions in More.
- **Round 25**: P1 start — in-page find and desktop-site mode.
- **Round 24**: JS alert/confirm/prompt Compose dialogs with queue/results.
- **Round 23**: WebChromeClient file chooser and fullscreen custom-view handling.
- **Round 21**: AOSP `ListItem` settings with search, More cards that bump/shift on press, and swapped
  New tab/Bookmarks colors.
- **Round 20**: reverted the bottom-toolbar experiment, restored a standard ButtonGroup for NTP quick
  actions (bump/width morph), added error-code captions and a persistent favicon disk cache.
- **Round 19**: AOSP Settings row/switch details, selected short secondary labels restored, saturated
  on-color icon circles, and an M3 Expressive two-column More sheet.
- **Round 18**: unified AOSP grouped Settings visuals with documentation-style subtitles removed,
  downloads saved directly to `Download/`, and UA applied before session restore/on Apply.
- **Round 17**: AOSP-style settings home with separate sub-Activities, default UA shown in Advanced,
  a More menu in the bottom toolbar, and an Appearance → Force dark option.
- **Round 16**: embedded EasyList/uBlock host + cosmetic filtering through
  `shouldInterceptRequest` and an injected style element; Settings toggle defaults on. Scoped `$` options,
  path regexes and scriptlets are intentionally not evaluated yet to avoid over-blocking.
- **Round 15**: signed release build, package `org.pectin.wvbrowser`, version 0.12.0. PKCS12 keystore,
  RSA 4096, 20,000-day validity. See [docs/RELEASE.md](docs/RELEASE.md).
- **Release 0.13.0**: package `org.pectin.wvbrowser`, signed with the 20,000-day PKCS12 key.
- Next: WebChromeClient callbacks, blob/long-press downloads, force-dark and P1; blocker engine started in Round 16.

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
:app                  app shell, Compose UI, navigation, manual DI
:core:designsystem    MaterialExpressiveTheme, Google Sans Flex, motion, shared components
:core:adblock         filter asset manifest (+ engine in later rounds)
:core:browser         WebView engine, tabs, URL classifier, error pages
:core:data            DataStore settings/session (+ Room in later rounds)
```

Target module graph (see `docs/ARCHITECTURE.md`) adds `:core:browser`,
`:core:data`, `:core:common` as features land.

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
