# Repbook for Android

A simple workout logger for your phone. Pick a training day, log weight and reps for every set, swap an exercise when the machine is taken, rest between sets with a timer, and see what you lifted last time. Works offline and never loses a workout, even if the app is closed halfway through.

It is the Android version of the Repbook web app. It reads the same program files and imports the web app's backups.

![Workout screen](reference/screenshots/03-workout-light.png)

*(Screenshot of the web app, which the Android app copies.)*

## Build and run

1. Open this folder in **Android Studio** (latest stable).
2. Wait for Gradle sync, choose a phone or emulator, press **Run**.

From a terminal:

```bash
./gradlew assembleDebug        # build the app
./gradlew testDebugUnitTest    # unit tests, no phone needed
./gradlew lint                 # Android Lint
./gradlew connectedDebugAndroidTest   # UI tests, needs a phone or emulator
```

Release builds and signing: see [`docs/RELEASE.md`](docs/RELEASE.md).

## How the code is organized

- `app/src/main/java/com/andreas/repbook/`
  - `core/` — the model, the database, repositories, program and backup files, the rest timer, and the design system
  - `feature/` — one folder per screen: Programs, Workout, History, Add program, Backup, Settings
  - `navigation/` — the bottom bar and which screen is shown
- `docs/` — what the app does (`PRODUCT_SPEC.md`), how the code is built (`ARCHITECTURE.md`), how it looks (`DESIGN.md`) and why (`DECISIONS.md`)
- `reference/` — the original web app and its screenshots, the program format and the bundled program

## Programs

Programs are JSON files. See [`docs/PROGRAM_FORMAT.md`](docs/PROGRAM_FORMAT.md) and the example in [`reference/programs/template.json`](reference/programs/template.json). In the app: **Settings → Add a program**.

## License

MIT, see [`LICENSE`](LICENSE). The bundled fonts (Manrope, JetBrains Mono) are under the SIL Open Font License 1.1.
