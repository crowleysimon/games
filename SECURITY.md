# Security policy

## Supported versions

Fixes are applied to the `main` branch. There are no maintained release branches.

## Reporting a vulnerability

Please report security issues privately through GitHub's
[security advisories](../../security/advisories/new) for this repository rather than
opening a public issue. Include the app version, device and Android version, and steps
to reproduce.

## Scope

Games is completely offline with no accounts, no analytics, no tracking, no crash SDKs,
and zero permissions (`app/src/main/AndroidManifest.xml` declares no `<uses-permission>`
entries, including no `INTERNET`, with `android:allowBackup="false"` and
`android:usesCleartextTraffic="false"`).

Areas worth scrutinising include:

- **Application entry point (`MainActivity`)**: `MainActivity` is the sole exported
  component (`MAIN`/`LAUNCHER` only) with no external `ACTION_VIEW` or `ACTION_SEND`
  intent filters, no `ContentProvider`, no `Service`, and no `BroadcastReceiver`.
- **Local persistence (`GameRepository`, `StatsRepository`, `Game2048Repository`,
  `Stats2048Repository`, `SettingsStore`)**: in-progress boards, stats, and preferences
  are stored in app-private DataStore files using `kotlinx.serialization` JSON payloads
  (`allowBackup="false"` keeps game state off Android backup).
- **Shared appearance preferences (`SettingsStore`)**: reads only local theme and
  hint-bar defaults from the sibling `FamilyPreferencesClient` provider when installed,
  with local override support and **Follow family** reset.
