# Repbook (Android): instructions for AI agents

Repbook is a personal workout logger. The owner is not a professional developer, and AI agents build and maintain this codebase. Optimize for code that is **easy for the next agent to read, change and verify**, and for **never losing the user's workout data**.

Read before any change: this file, `docs/PRODUCT_SPEC.md`, `docs/ARCHITECTURE.md`. For UI work also read `docs/DESIGN.md`. For new work, follow `docs/BUILD_PLAN.md`.

## Source of truth

1. `docs/PRODUCT_SPEC.md`: what the app does. Change the spec first, then the code.
2. `docs/ARCHITECTURE.md`: where code goes and how data flows.
3. `docs/DESIGN.md`: how it looks.
4. `reference/web-app/repbook-web.html`: the original web app. When the spec is silent about a behavior, copy what the web app does.
5. `docs/DECISIONS.md`: past technical decisions. Don't reverse one without adding a new entry that explains why.

## Stack

Use the newest **stable** versions. Never use alpha or beta versions unless a decision in `docs/DECISIONS.md` says so.

- Kotlin, with the Kotlin support built into the Android Gradle Plugin (AGP 9+).
- Jetpack Compose with Material 3, using the Compose BOM.
- Navigation 3 (`androidx.navigation3`) with type-safe `@Serializable` keys. If Navigation 3 isn't stable when you start, use type-safe Navigation Compose and record it in DECISIONS.
- No DI framework: `AppContainer` builds everything with plain constructors, and screens use `appViewModel { … }` (see DECISIONS).
- Room for the database, with KSP and exported schemas.
- DataStore (Preferences) for settings.
- kotlinx.serialization for all JSON (programs, backups, navigation keys).
- Coroutines and Flow. State goes to the UI as `StateFlow<UiState>`.
- Testing: JUnit, kotlinx-coroutines-test, Turbine, Room in-memory tests, Compose UI tests.
- Formatting: official Kotlin style (Android Studio → Reformat Code). Android Lint must pass with no new warnings.

All versions live in `gradle/libs.versions.toml`. Never hard-code a version in a build file.

## Architecture rules (summary; details in docs/ARCHITECTURE.md)

- Single `:app` module, organized by feature: `core/model`, `core/data`, `core/database`, `core/designsystem`, `feature/<name>`.
- Keep it simple. The owner wants code a person can read: plain classes and functions, no extra layers (no use-case classes, no mappers for every layer, no interfaces with one implementation). Only split into Gradle modules when the decision log says so.
- Unidirectional data flow: Screen → ViewModel (`StateFlow<UiState>`, plus functions for user actions) → Repository → Room/DataStore/assets.
- Composables are stateless where possible: the screen composable takes `uiState` and lambdas. Every screen has a `@Preview` for light and dark mode.
- No business logic in composables. Parsing, validation and calculations live in plain Kotlin classes with unit tests.
- Weights are stored as `Double` kilograms and reps as `Int`. Format them only in the UI.
- Times are epoch milliseconds (`Long`) everywhere; day colors are hex text ("#ff6b4a"). Format both only in the UI.

## Rules for keeping user data safe

- **Never** use `fallbackToDestructiveMigration`. Every schema change bumps the Room version, adds a `Migration` and a migration test, and commits the exported schema JSON.
- An unfinished workout is stored in the database as it happens, every keystroke included, so it survives the app being killed.
- Importing must never delete or overwrite existing history. Duplicate imports are skipped (see `docs/BACKUP_FORMAT.md`).
- Updating a bundled program changes the program only; logged workouts keep their own copy of names and numbers.

## How to work

1. Make a small plan. For anything bigger than one file, write it as a checklist in your reply first.
2. Update the docs before or with the code: the spec for behavior, ARCHITECTURE for structure, DECISIONS for choices, DESIGN for visuals.
3. Write or update tests next to the change. Domain logic and migrations always get tests.
4. Run the checks (below). Fix everything before you finish. Don't disable or delete a failing test to make it pass.
5. Add a line to `CHANGELOG.md` under **Unreleased**.
6. Commit, following **Git and commits** below.

## Git and commits

Commit your work. The owner relies on git history to see what changed and to undo mistakes.

- **Before the first change:** if the folder isn't a git repository yet, run `git init -b main`, check `.gitignore`, and commit the untouched template as `chore: initial Android Studio project`.
- **When to commit:** after every logical change that builds and passes the checks: each milestone, each feature, each fix. Never leave a session with uncommitted work. Never commit a broken build; fix it first.
- **Message format** ([Conventional Commits](https://www.conventionalcommits.org)), in English, imperative, subject at most 72 characters:
  - `feat: add rest timer notification`
  - `fix: keep workout after app is killed`
  - `docs: describe backup format v2`
  - `test:`, `refactor:`, `chore:` (build, dependencies), `style:` (formatting only)
  - Milestones: `feat(M5): workout screen`
  - Add a body when the reason isn't obvious: what changed and why, and mention any database migration.
- **Size:** one logical change per commit. Formatting-only changes go in their own `style:` commit.
- **Never commit** `local.properties`, keystores (`*.jks`, `*.keystore`), passwords, API keys, `build/` folders or `.idea/` caches. Check `git status` before committing.
- **Don't rewrite history** (no `push --force`, no amending pushed commits) and don't push unless the owner asks. When a remote exists and the owner asks to push, push `main`.
- **Releases** are tagged `vX.Y.Z` (see `/release`).

## License

The project is open source under the **MIT License** (`LICENSE`). Anyone may use, change, share and sell it, as long as they keep the copyright notice. Only add dependencies whose licenses allow that (Apache-2.0, MIT, BSD and similar), and note any new third-party asset, such as a font, in `docs/DECISIONS.md` with its license.

## Commands

```bash
./gradlew lint                   # Android Lint
./gradlew testDebugUnitTest      # unit tests (domain, data, migrations via Robolectric if used)
./gradlew connectedDebugAndroidTest   # UI tests; needs an emulator or phone
./gradlew assembleDebug          # build the APK
```

On Windows use `gradlew.bat`. If Gradle can't find Java, set `JAVA_HOME` to Android Studio's `jbr` folder.

## Style

- Write Kotlin the way the official Android samples (Now in Android) do.
- Name things by what the user sees: `WorkoutScreen`, `RestTimer`, `LoggedSet`.
- Use short KDoc comments on public classes and on anything non-obvious. No commented-out code.
- User-facing text goes in `strings.xml`. The app is English for now. Exercise names come from the program file and may be in any language (the bundled program uses Greek).
- Don't add a library when a few lines of code will do. When you do add one, record it in DECISIONS.

## Things that are easy to get wrong

- Greek text must render correctly. Test with the bundled program.
- An exercise with `optionalSets` shows those sets after the base sets, styled as optional. They **don't** count toward progress.
- The rest timer is based on an end timestamp, not a ticking counter, so it stays right after the app is backgrounded.
- "Last time" looks up the most recent finished workout that logged an exercise with the same name, case-insensitive and trimmed, including a swapped alternative's name.
- Edge-to-edge is mandatory on current Android. Handle insets with `Scaffold` and `WindowInsets` and never draw under the system bars by accident.
