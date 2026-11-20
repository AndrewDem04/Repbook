# Build plan

Work top to bottom. A milestone is done when every box is ticked, `./gradlew spotlessApply lint testDebugUnitTest assembleDebug` passes, and the change is committed. Tick the boxes in this file as you go, and add a CHANGELOG line per milestone.

## M0. Project setup
- [ ] Git repository with `main` branch. The untouched template is committed first as `chore: initial Android Studio project`.
- [ ] `LICENSE` (MIT) stays at the project root. `README.md` with a short description, a screenshot, how to build, and the license.
- [ ] Confirm the project was created from Android Studio's Empty Activity (Compose) template. Keep its versions; don't downgrade.
- [ ] Add to `libs.versions.toml` (latest stable of each): Hilt + KSP, Room, DataStore, kotlinx.serialization, Navigation 3, lifecycle-viewmodel-compose, material-icons-extended (or a few vector icons), coroutines-test, Turbine.
- [ ] Spotless with ktlint. `./gradlew spotlessApply` formats the project.
- [ ] `minSdk = 26`. Enable `buildConfig`. Set `versionCode = 1`, `versionName = "1.0.0"`.
- [ ] Packages from ARCHITECTURE created, with `RepbookApp` (Hilt) and `MainActivity` (edge-to-edge).
- [ ] `.github/workflows/android.yml`: on push, run spotless check, lint, unit tests and assembleDebug.
- [ ] A `.gitignore` that excludes build output, `local.properties`, `.idea/` caches and keystores.

## M1. Domain and program JSON
- [ ] Models in `core/model`.
- [ ] `ProgramJson` DTOs and `ProgramValidator` with the web app's rules and messages.
- [ ] Unit tests: the bundled program parses (3 days, 25/26/26 base sets); the template parses; each error message is triggered by a fixture.
- [ ] `reference/program.schema.json` and `docs/PROGRAM_FORMAT.md` agree with the code.

## M2. Database and repositories
- [ ] Entities, DAOs and `RepbookDatabase` (version 1, `exportSchema = true`, schemas in `app/schemas/`).
- [ ] Copy `reference/programs/*.json` to `assets/programs/` with `index.json`. `syncBundled()` with hash check.
- [ ] `WorkoutRepository`: start day (creates all rows), update set, toggle done (fills from hints), choose alternative, finish (cleanup rules), discard, active workout flow, history flow, last-time lookup, delete workout.
- [ ] `SettingsRepository` (DataStore): keep screen on, theme, rest timer state.
- [ ] Tests: DAO tests in memory; repository finish and cleanup; last-time lookup with alternatives; a single ACTIVE workout.

## M3. Design system
- [ ] `RepbookTheme` (light/dark), bundled fonts, color tokens from DESIGN.md including `muted`, `chip`, `ok`, `danger` through a `CompositionLocal`.
- [ ] The components listed in DESIGN.md, each with light and dark previews.

## M4. Programs, Program and Extras screens
- [ ] Navigation with bottom bar and back stack per tab.
- [ ] Programs list, Resume card, Program screen, day cards with the last date, Extras screen.
- [ ] Starting a day while one is active shows the dialog.
- [ ] Previews and a UI test: fresh install shows the bundled program.

## M5. Workout screen
- [ ] Band with progress, group headings, exercise cards, set rows, hints, tick-to-fill.
- [ ] Swap chips and "Using X instead"; "Last time" follows the swap.
- [ ] Rest bar: end-timestamp timer, +15 s, Skip, green finished state, one vibration, a notification when backgrounded (ask for `POST_NOTIFICATIONS` on Android 13+ the first time, and work without it).
- [ ] Keep screen on (setting).
- [ ] Finish and discard with inline confirmation and the "nothing logged" message.
- [ ] Survives process death: test with "Don't keep activities" and `adb shell am kill`.
- [ ] UI test: start Day 1 → log 2 sets → swap exercise 2 → finish → History shows it.

## M6. History
- [ ] Cards newest first, volume, set count and duration; expand to see sets; delete with confirmation; empty state; "Workout saved" banner.
- [ ] Unit tests for the volume and duration calculations.

## M7. Add and share programs
- [ ] File picker (`OpenDocument`, JSON/text), paste field, Load an example, the 500 KB limit, validation messages, opens the new program.
- [ ] Share program: share sheet with a `.json` file via `FileProvider`, and Copy JSON.
- [ ] Delete imported program with inline confirmation.

## M8. Backup
- [ ] Import backup v1 (web app) and v2, from a file or paste. Maps web `programId: "builtin"` to `aesthetic-3-day`. Skips duplicates by `importKey`. Shows the summary.
- [ ] Export backup v2 (share sheet, Save to file with `CreateDocument`, Copy).
- [ ] Tests with a v1 fixture made from the web app's format, including a second import that skips everything.

## M9. Polish and first release
- [ ] Settings screen complete (theme, keep screen on, about).
- [ ] Adaptive app icon with a monochrome layer.
- [ ] Accessibility: content descriptions, 48dp targets, TalkBack reads set rows sensibly ("Set 2, 14 kilograms, 10 reps, done").
- [ ] Release build with R8 on. `proguard-rules` for kotlinx.serialization if needed. Document signing in `docs/RELEASE.md` (create a keystore, keep it out of git, back it up).
- [ ] `versionName` 1.0.0 in CHANGELOG. Install on the owner's phone.
