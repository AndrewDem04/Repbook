# Build plan

Work top to bottom. A milestone is done when every box is ticked, `./gradlew lint testDebugUnitTest assembleDebug` passes, and the change is committed. Tick the boxes in this file as you go, and add a CHANGELOG line per milestone.

Boxes marked **(on phone)** need a real phone or emulator; they can't be checked from the build alone.

## M0. Project setup
- [x] Git repository with `main` branch. The untouched template is committed first as `chore: initial Android Studio project`.
- [x] `LICENSE` (MIT) stays at the project root. `README.md` with a short description, a screenshot, how to build, and the license.
- [x] Confirm the project was created from Android Studio's Empty Activity (Compose) template. Keep its versions; don't downgrade.
- [x] Add to `libs.versions.toml` (latest stable of each): KSP, Room, DataStore, kotlinx.serialization, Navigation 3, lifecycle-viewmodel-compose, material-icons-extended, coroutines-test, Turbine. (No Hilt: see DECISIONS.)
- [x] ~~Spotless with ktlint~~ Dropped for simplicity (see DECISIONS). Android Studio's Reformat Code applies the official style.
- [x] `minSdk = 26`. Enable `buildConfig`. Set `versionCode = 1`, `versionName = "1.0.0"`.
- [x] Packages from ARCHITECTURE created, with `RepbookApp` (+ `AppContainer`) and `MainActivity` (edge-to-edge).
- [x] `.github/workflows/android.yml`: on push, run lint, unit tests and assembleDebug.
- [x] A `.gitignore` that excludes build output, `local.properties`, `.idea/` caches and keystores.

## M1. Domain and program JSON
- [x] Models in `core/model`.
- [x] Serializable program model and `ProgramValidator` with the web app's rules and messages.
- [x] Unit tests: the bundled program parses (3 days, 25/26/26 base sets); the template parses; each error message is triggered by a fixture.
- [x] `reference/program.schema.json` and `docs/PROGRAM_FORMAT.md` agree with the code.

## M2. Database and repositories
- [x] Entities, DAOs and `RepbookDatabase` (version 1, `exportSchema = true`, schemas in `app/schemas/`).
- [x] Copy `reference/programs/*.json` to `assets/programs/` with `index.json`. `syncBundled()` with hash check.
- [x] `WorkoutRepository`: start day (creates all rows), update set, toggle done (fills from hints), choose alternative, finish (cleanup rules), discard, active workout flow, history flow, last-time lookup, delete workout.
- [x] `SettingsRepository` (DataStore): keep screen on, theme, rest timer state.
- [x] Tests: repository tests on an in-memory database; finish and cleanup; last-time lookup with alternatives; a single ACTIVE workout.

## M3. Design system
- [x] `RepbookTheme` (light/dark), bundled fonts, color tokens from DESIGN.md including `muted`, `chip`, `ok`, `danger` through a `CompositionLocal`.
- [x] The components listed in DESIGN.md, each with light and dark previews.

## M4. Programs, Program and Extras screens
- [x] Navigation with bottom bar and back stack per tab.
- [x] Programs list, Resume card, Program screen, day cards with the last date, Extras screen.
- [x] Starting a day while one is active shows the dialog.
- [x] Previews and a UI test: fresh install shows the bundled program. (Test written; **run it on a phone** with `./gradlew connectedDebugAndroidTest`.)

## M5. Workout screen
- [x] Band with progress, group headings, exercise cards, set rows, hints, tick-to-fill.
- [x] Swap chips and "Using X instead"; "Last time" follows the swap.
- [x] Rest bar: end-timestamp timer, +15 s, Skip, green finished state, one vibration, a notification when backgrounded (asks for `POST_NOTIFICATIONS` on Android 13+ the first time, and works without it).
- [x] Keep screen on (setting).
- [x] Finish and discard with inline confirmation and the "nothing logged" message.
- [ ] **(on phone)** Survives process death: test with "Don't keep activities" and `adb shell am kill`. Every change is saved to the database immediately, so it should; this still needs checking on a phone.
- [x] UI test: start Day 1 → log 2 sets → swap exercise 2 → finish → History shows it. (Test written; **run it on a phone**.)

## M6. History
- [x] Cards newest first, volume, set count and duration; expand to see sets; delete with confirmation; empty state; "Workout saved" banner.
- [x] Unit tests for the volume and duration calculations.

## M7. Add and share programs
- [x] File picker (`OpenDocument`, JSON/text), paste field, Load an example, the 500 KB limit, validation messages, opens the new program.
- [x] Share program: share sheet with a `.json` file via `FileProvider`, and Copy JSON.
- [x] Delete imported program with inline confirmation.

## M8. Backup
- [x] Import backup v1 (web app) and v2, from a file or paste. Maps web `programId: "builtin"` to `aesthetic-3-day`. Skips duplicates by `importKey`. Shows the summary.
- [x] Export backup v2 (share sheet, Save to file with `CreateDocument`, Copy).
- [x] Tests with a v1 fixture made from the web app's format, including a second import that skips everything.

## M9. Polish and first release
- [x] Settings screen complete (theme, keep screen on, about).
- [x] Adaptive app icon with a monochrome layer.
- [x] Accessibility: content descriptions, 48dp targets, TalkBack reads set rows sensibly ("Set 2, 14 kilograms, 10 reps, done").
- [x] Release build with R8 on. Signing documented in `docs/RELEASE.md` (create a keystore, keep it out of git, back it up).
- [ ] **(on phone)** `versionName` 1.0.0 in CHANGELOG. Install on the owner's phone, try a full workout, then run `/release 1.0.0`.
