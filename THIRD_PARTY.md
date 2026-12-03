# Third-party software

This project depends on the following open-source software. Licences are as declared
in each library's published metadata. Full licence texts are distributed with the
libraries and mirrored against [`gradle/libs.versions.toml`](gradle/libs.versions.toml).
There are **no bundled third-party data assets** and **no crash or analytics SDKs**.

## Apache License 2.0

- `family-ui` — shared keypad-first Compose components, theme, icons, and contracts
  (<https://github.com/crowleysimon/family-ui>)
- AndroidX: `core-ktx`, `activity-compose`, `lifecycle-runtime-ktx`,
  `lifecycle-runtime-compose`, `lifecycle-viewmodel-ktx`, `lifecycle-viewmodel-compose`,
  Compose UI / Graphics / Material 3 (via `compose-bom`, plus debug/test tooling
  `ui-tooling`, `ui-tooling-preview`, `ui-test-manifest`, `ui-test-junit4`), DataStore
  (`datastore`, `datastore-preferences`), `androidx.hilt`
  (`hilt-lifecycle-viewmodel-compose`), `profileinstaller`, `benchmark-macro-junit4`,
  and AndroidX Test (`androidx.test:core`, `androidx.test.ext:junit`)
- Dagger / Hilt (<https://github.com/google/dagger>) — `hilt-android`, `hilt-compiler`,
  and `hilt-android-testing`
- Kotlin (`kotlin-stdlib`), `kotlinx-serialization-json`, and `kotlinx-coroutines-test`
  (test only) (<https://github.com/Kotlin>)

## MIT License

- Robolectric (<https://github.com/robolectric/robolectric>) — test only

## Eclipse Public License 1.0

- JUnit 4 (<https://github.com/junit-team/junit4>) — test only
