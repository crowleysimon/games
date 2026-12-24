<div align="center">

# Games

Offline Sudoku and 2048 shelf built for compact Android keypad phones.

[![CI](https://github.com/crowleysimon/games/actions/workflows/ci.yml/badge.svg)](https://github.com/crowleysimon/games/actions/workflows/ci.yml)
![Android 14+](https://img.shields.io/badge/Android-14%2B-3DDC84?logo=android&logoColor=white)
![Kotlin · Jetpack Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

</div>

<p align="center"><img src="docs/screenshots/shelf-light.png" width="210" alt="Games shelf showing Sudoku and 2048 in light theme" />&nbsp;&nbsp;<img src="docs/screenshots/sudoku-dark.png" width="210" alt="9x9 Sudoku board in dark theme" />&nbsp;&nbsp;<img src="docs/screenshots/2048-dark.png" width="210" alt="4x4 2048 board in dark theme" /></p>

Games puts clean, offline solo puzzles on compact Android keypad phones (such as the Doov R77 Pro and Qin F25) without ads, accounts, or clutter. One app hosts solo games behind a shared `GameInfo` hub so adding a game is a subpackage and registry entry rather than a separate install. Touch still works whenever you want it, while every board, menu, and dialog is 100% usable with the physical keypad alone.

## Highlights

| Game | Status | Shape |
|---|---|---|
| **Sudoku** | Playable | 9×9 classic, four difficulties (Easy–Expert) |
| **2048** | Playable | 4×4 slide-and-merge, undo, best score |

- **Games hub** — numbered launch screen with an **In progress** badge for saved games (`OK` opens the game, `Call` starts a new game, `*` opens Settings, `#` opens Stats).
- **Sudoku** — unique-solution generator (Easy, Medium, Hard, Expert), wrap-around D-pad cell selection, digit entry `1`–`9` (`0` clears), pencil-mark notes (`OK` or `#`) with automatic peer cleanup, undo of up to 512 recent actual changes, hint (`Call`), conflict highlighting, monotonic lifecycle-paused timer, auto-save/resume, and per-difficulty stats.
- **2048** — standard 4×4 board with D-pad sliding, full undo stack (`#` or More), win banner with keep-playing option, game-over restart, auto-save/resume, and stats (best score, games played, wins, best tile).
- **Shared settings** — hint-bar style (Default / Compact / Off) and theme (System / Light / Dark), following shared Panel preferences unless overridden locally (with **Follow family** reset), plus Sudoku default difficulty and timer visibility.

## Keypad controls

| Context | Key | Action |
|---|---|---|
| Hub | `D-pad` / `OK` / `1`–`9` | Move between games / open selected game |
| Hub | `Call` / `*` / `#` | Start new game / open Settings / open selected game's Stats |
| Sudoku menu | `1`–`9` / `OK` / `Call` | Activate row (Continue, New game, Stats, Settings) / New game |
| Sudoku board | `D-pad` / `1`–`9` / `0` | Move cell (wraps) / place digit or toggle candidate / clear cell |
| Sudoku board | `OK` or `#` / `Call` / `*` | Toggle notes mode / Hint / More menu (Undo, Erase, Restart, New game, Settings) |
| 2048 board | `D-pad` / `#` / `*` | Slide board / Undo / More menu |
| 2048 board | `OK` / `Call` | Keep playing after 2048 or new game after game over / New game (confirmed) |
| Settings & menus | `◀▶` / `OK` / `Back` | Adjust focused setting / activate row / pause & return up one screen |

Lists wrap at both ends. Every action has an on-screen equivalent in the pinned hint bar.

Sudoku stores at most 512 compact undo deltas per game (including notes masks), not full boards. That history and the notes-mode toggle both survive process restoration. No-op edits do not consume history. The elapsed timer uses a monotonic source, persists accumulated active play only, and excludes time away from the board.

## Privacy & permissions

- **Completely offline — zero permissions.** `app/src/main/AndroidManifest.xml` declares no `<uses-permission>` entries at all (no `INTERNET` permission) and sets `android:usesCleartextTraffic="false"`. Nothing leaves the device.
- **No accounts, no analytics, no tracking, and no crash SDKs.** No Sentry or telemetry libraries are included.
- **Local storage only (`allowBackup="false"`).** In-progress games, stats, and preferences live only in app-private DataStore files (`allowBackup="false"` in `app/src/main/AndroidManifest.xml` opts out of Android cloud backup).
- **Shared sibling preferences.** `SettingsStore` observes only local appearance defaults from the sibling Panel preferences provider when installed.

## Building from source

Requires JDK 21 and Android SDK (`minSdk` 34, `compileSdk` 37.1, `targetSdk` 37).

Clone [`crowleysimon/family-ui`](https://github.com/crowleysimon/family-ui) next to this repository (`../family-ui`), or pass `-PfamilyUiDir=/path/to/family-ui` / set `FAMILY_UI_DIR`:

```sh
git clone https://github.com/crowleysimon/family-ui.git
git clone https://github.com/crowleysimon/games.git
cd games
```

Create a gitignored `local.properties` with `sdk.dir=/path/to/Android/Sdk` if `ANDROID_HOME` is not set. To enable release APK signing, copy `keystore.properties.example` to `keystore.properties` (gitignored) and point it at your keystore; without `keystore.properties`, release builds fall back to the debug signing config.

Run Android Lint and Robolectric unit tests as **separate** Gradle invocations (co-running K2 FIR lint analysis with test sources can intermittently crash):

```sh
./gradlew :app:lintDebug --console=plain
./gradlew :app:testDebugUnitTest --console=plain
./gradlew :app:assembleDebug --console=plain
./gradlew :benchmark:assemble --console=plain
```

Baseline and startup profiles are stored under `app/src/main/generated/baselineProfiles/` and exercised via `:benchmark`.

## Project layout

```text
app/src/main/java/com/crowleysimon/games/
├── GamesApplication.kt     Hilt application entry point
├── MainActivity.kt         Single activity, edge-to-edge setup, hardware key routing
├── di/                     Hilt modules (DataStore, Clock, Game bindings)
├── games/                  GameId, GameInfo, and Hilt set registration
├── settings/               DataStore settings store and shared FamilyPreferences bridge
├── game2048/               2048 engine, DataStore saves/stats, DI, and UI screens
├── sudoku/                 Pure Sudoku engine (rules, solver, generator, hints), DataStore saves/stats, and UI screens
└── ui/                     GamesRoot, Navigator/AppController, hub, settings, stats, and theme
benchmark/                  Macrobenchmark and baseline profile generator
```

## Part of the keypad suite

Built for compact Android keypad phones (such as the Doov R77 Pro and Qin F25) — touch still works when you want it, but every screen is designed to be 100% usable with the physical keypad alone. All twelve apps share [`family-ui`](https://github.com/crowleysimon/family-ui):

- [Browser](https://github.com/crowleysimon/browser) — WebView browser with host ad-blocking & reader mode
- [Clock](https://github.com/crowleysimon/clock) — Alarms, timers, and stopwatch
- [Contacts](https://github.com/crowleysimon/contacts) — System address book with T9 search
- [Files](https://github.com/crowleysimon/files) — Local file manager and document picker
- [Gallery](https://github.com/crowleysimon/gallery) — Local photo and video gallery
- [Games](https://github.com/crowleysimon/games) — Offline keypad games shelf (Sudoku, 2048)
- [Launcher](https://github.com/crowleysimon/launcher) — 9-slot home screen launcher
- [Notes](https://github.com/crowleysimon/notes) — Voice-first local notes and checklists
- [Panel](https://github.com/crowleysimon/panel) — Notification & quick-settings panel
- [Podcasts](https://github.com/crowleysimon/podcasts) — Offline-capable podcast player
- [RSS](https://github.com/crowleysimon/rss) — Local RSS/Atom feed reader
- [Weather](https://github.com/crowleysimon/weather) — Local-first forecasts and radar

## License

Licensed under the [Apache License 2.0](LICENSE).

- [CONTRIBUTING.md](CONTRIBUTING.md)
- [SECURITY.md](SECURITY.md)
- [THIRD_PARTY.md](THIRD_PARTY.md)
