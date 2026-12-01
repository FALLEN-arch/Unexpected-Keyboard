# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

Unexpected-Keyboard is a privacy-focused Android IME (package `juloo.keyboard2`) built around a
custom touch keyboard: swiping a key toward one of its eight corners types an alternate key.
The keyboard itself is deliberately plain Java and drawn on a `Canvas` for latency. The
surrounding screens (launcher, settings, dictionaries) are Kotlin + Jetpack Compose + Material 3.
Compose is not used inside the IME service.

## Build, test, install

Requirements: JDK 17, Android SDK platform 36, and initialized submodules (the native dictionary
library lives in `vendor/cdict`). Python 3 is only needed for the code generators.

```sh
git submodule update --init
./gradlew assembleDebug     # build/outputs/apk/debug/app-debug.apk
./gradlew installDebug      # debug build is juloo.keyboard2.debug, installs next to release
./gradlew test              # JUnit 4 unit tests
```

Run a single test class or method:

```sh
./gradlew test --tests juloo.keyboard2.ComposeKeyTest
./gradlew test --tests 'juloo.keyboard2.KeyValueTest.*'
```

A signed release build (`./gradlew assembleRelease`, R8 + resource shrinking) needs
`RELEASE_KEYSTORE`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and
`RELEASE_KEY_PASSWORD`. `release.Dockerfile` is the reproducible release environment.

There are no instrumentation tests. Keyboard behavior must be verified on a device or emulator
after `installDebug`: enable the IME, select it, and exercise the layout. The custom Canvas view
cannot be meaningfully exercised in JVM unit tests.

Unit tests live in `test/juloo.keyboard2/` (that directory is the test source root, not
`src/test/java`). They build `KeyValue`s with the helpers in `TestUtils.java` (`key()`, `str()`,
`eval()`) and cover parsing, modifier composition, compose sequences, modmaps and layout
splitting.

Build troubleshooting on this machine: the NDK toolchain AGP selects by default has failed for
aarch64. Builds here were run as
`ANDROID_PREFS_ROOT=/tmp/android-home ./gradlew --init-script /tmp/ndk29.gradle assembleDebug test`,
where `/tmp/ndk29.gradle` sets `android.ndkVersion = '29.0.14206865'`. Recreate that file if it
is gone.

## Architecture

Sources live in `srcs/juloo.keyboard2/`, which `build.gradle.kts` maps directly as the main
Java/Kotlin source directory; resources are in `res/`, assets in `assets/`.

### IME pipeline (Java)

- `Keyboard2` (`InputMethodService`) is the entry point. It initializes the global `Config`
  from device-protected preferences, registers a preference listener, inflates
  `res/layout/keyboard.xml` (a `CandidatesView` above a `Keyboard2View`), and owns the
  emoji/clipboard panes that temporarily replace the input view. `onStartInputView` reads
  `EditorInfo`, reloads config, and picks a special layout for numeric/PIN fields. Any
  preference change triggers `refresh_config()`; a theme change re-inflates the views because
  `Theme` is read at inflation time.
- `Keyboard2View` measures and draws rows/keys on a `Canvas` and does hit-testing. It forwards
  touches to `Pointers`, renders labels through `Theme`, and gives tap feedback through
  `VibratorCompat`/`SoundCompat`. Margins and key width computed in `onMeasure` are reused by
  hit-testing, so geometry changes must keep them consistent.
- `Pointers` implements multi-touch gesture recognition: taps, swipes toward the eight key
  positions, long presses, slides, circles, and latched/locked modifiers.
- `KeyboardData` parses layout XML (resource or string) into rows/keys. `LayoutModifier` then
  applies runtime settings (number row, numpad, extra keys, bottom row, wide-screen split) to
  produce the layout actually shown. `KeyValue` models every key kind; `KeyModifier` applies
  Shift/Fn/Compose and accent transforms.
- `KeyEventHandler` converts key up/down into committed text, key events or editor actions, and
  drives autocapitalisation, `CurrentlyTypedWord`, `Suggestions` and clipboard paste.
- `Config` holds all settings. `Config.migrate(prefs)` must run before preferences are read;
  `Config.refresh()` reloads every option and is called on each preference change.
- `DirectBootAwarePreferences` reads/writes preferences in device-protected storage so the
  keyboard works during direct boot, before the first unlock. Never read settings through the
  credential-protected default prefs.
- Dictionaries: `Dictionaries` manages installed `Cdict` files and stores the installed list in
  its own device-protected prefs. `Suggestions` queries the native `Cdict` built from the
  `vendor/cdict` submodule. Keep the download validation path (gzip, SHA-256,
  `Cdict.of_bytes`) intact.

### App screens (Kotlin + Compose)

`SettingsActivity`, `LauncherActivity` and `dict.DictionariesActivity` are thin
`ComponentActivity` wrappers. Their fully-qualified names are referenced by
`AndroidManifest.xml` and must not change.

- `ui/theme/Theme.kt` — `Keyboard2Theme`: dynamic Material You on API 31+, branded light/dark
  fallback otherwise.
- `ui/components/` — `AppScaffold`, setting row composables and dialogs.
- `ui/settings/SettingsScreen.kt` — root settings and page navigation (a `rememberSaveable`
  page name plus `BackHandler`; there is no navigation library).
- `ui/settings/SettingsCatalog.kt` — declarative list of list/slider settings whose defaults and
  bounds must mirror `Config`.
- `ui/settings/SettingsRepository.kt` — wraps the device-protected prefs and exposes a
  `StateFlow<Map<String, Any?>>` updated by a preference listener. Writes go straight to the
  same store the IME listens to, so keyboard settings apply live.
- `ui/settings/SettingsBackup.kt` — typed JSON export/import/reset guarded by an explicit key
  allowlist.
- `ui/settings/{LayoutsScreen,ExtraKeysScreen,ThemeScreen}.kt`, `ui/launcher/LauncherScreen.kt`,
  `ui/dictionaries/`.

Keyboard themes are `R.style` styles exposing `R.styleable.keyboard` attributes (`colorKeyboard`,
`colorKey`, `colorKeyAction`, `colorLabel`, border and navigation-bar attributes). `Theme` reads
them at inflation; the Compose color scheme is separate. `Config.getThemeId()` maps the `theme`
preference to these styles and is also used by `ThemeScreen` to render previews.

### Manifest / rendering constraints

- The application is `android:hardwareAccelerated="false"`; only the three Compose activities
  override it to `true`. The IME service must stay software-rendered.
- Activities are `directBootAware="true"` and preferences are device-protected. If that storage
  is unavailable, Settings closes instead of crashing.

## Adding or changing a setting

A preference is only complete when all of these agree:

1. `Config` — declare the field, read it in `refresh()`, and use the same default and bounds as
   the UI.
2. `SettingsCatalog` + `SettingsScreen` — add the row using the existing `SwitchRow`,
   `ListSettingRow`, `IntSliderRow`, `FloatSliderRow` or `NavRow` components, and include it in
   the section/search matching.
3. `res/values/strings.xml` and, for list settings, `res/values/arrays.xml`.
4. `SettingsBackup.settingsKeys` — if the preference should survive export/import/reset.
5. `res/xml/settings.xml` no longer exists; do not reintroduce the legacy `PreferenceActivity`
   XML.

## Generated files and data sources

Generated files are checked in, and CI (`.github/workflows/check-generated.yml` plus the
`git diff` check in `make-apk.yml`) fails when they are stale. `./gradlew test` depends on the
generation tasks, so run the tests and commit whatever they modify.

| Source | Task | Output |
| --- | --- | --- |
| `srcs/layouts/*.xml` | `genLayoutsList` | `res/values/layouts.xml` (do not edit) |
| `srcs/layouts/*.xml` | `checkKeyboardLayouts` | `check_layout.output` |
| `srcs/compose/*.json`, `srcs/compose/compose/` | `compileComposeSequences` | `srcs/juloo.keyboard2/ComposeKeyData.java` |
| `gen_method_xml.py`, `res/values/dictionaries.xml` | `genMethodXml` | `res/xml/method.xml` |
| `gen_emoji.py` | `genEmojis` (manual) | `res/raw/emojis.txt` |
| `srcs/special_font/*.svg` | `buildKeyboardFont` (manual, needs `fontforge`) | `assets/special_font.ttf` |

- A layout file must define a `name` attribute or `gen_layouts.py` skips it.
- `res/xml/method.xml` defines IME subtypes, languages and per-locale extra keys: add a locale
  to `LOCALES` in `gen_method_xml.py` and regenerate.
- User-facing layout syntax is documented in `doc/Custom-layouts.md`; possible key/swipe names
  are listed in `doc/Possible-key-values.md`.

## Reproducibility constraints

The app is distributed through F-Droid and Play with reproducible builds:

- Pin every dependency to an exact version; do not use `+` or other dynamic versions.
- Keep `material-icons-core`; `material-icons-extended` is deliberately not used.
- Release builds disable PNG crunching and native build IDs; do not re-enable them.
- Keep compileSdk/targetSdk 36, minSdk 24 and the JDK 17 toolchain.

## Strings and translations

English strings live in `res/values/strings.xml`. Translations are managed through
[Weblate](https://hosted.weblate.org/engage/unexpected-keyboard/); in
`res/values-<lang>/strings.xml`, commented-out `<string>` lines mark entries that are not
translated yet. New English strings are fine to add without touching other locales.
