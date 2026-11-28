# Architecture

## Package layout (single `:app` module)

```
com.andreas.repbook/
├── RepbookApp.kt                 Application: creates AppContainer, syncs bundled programs
├── AppContainer.kt               builds the database, repositories and services (plain constructors)
├── MainActivity.kt               edge-to-edge, theme, RepbookNavigation
├── navigation/
│   ├── Destinations.kt           @Serializable keys for every screen
│   ├── Navigator.kt              selected tab + one back stack per tab; all navigation actions
│   ├── RepbookNavigation.kt      NavDisplay per tab + bottom bar
│   └── AppViewModel.kt           theme + "workout in progress"; appViewModel { } helper
├── core/
│   ├── model/                    pure Kotlin: Program, Day, Exercise, Workout, LoggedSet, WorkoutMath
│   ├── programs/                 ProgramValidator (port of the web app's validate()), ProgramParser
│   ├── backup/                   BackupJson (v1 + v2 formats), BackupService (import + export)
│   ├── database/                 RepbookDatabase, Entities, DAOs, Mappers (rows → model)
│   ├── data/                     ProgramRepository, WorkoutRepository, SettingsRepository
│   ├── timer/                    RestTimer (end-timestamp based), RestAlarm (background notification)
│   ├── designsystem/             RepbookTheme, colors, fonts, shared components, PreviewData
│   └── util/                     Format/Parse (numbers, dates), Files (pick, save, share, copy)
└── feature/
    ├── programs/                 Programs list + Program screen
    ├── workout/                  WorkoutScreen, ExerciseCard, SetRow, RestBar
    ├── extras/                   Extra screen
    ├── history/
    ├── importprogram/            Add program
    ├── backup/                   Back up my data + Import backup
    └── settings/
```

Each feature holds `XxxScreen.kt` (a stateless `XxxScreen` plus a `XxxRoute` that connects the ViewModel, with light/dark previews) and `XxxViewModel.kt` (the ViewModel and its `XxxUiState`). Very small screens keep their ViewModel in the screen file.

**Getting dependencies:** there is no DI framework. `AppContainer` creates everything once. A screen creates its ViewModel with `appViewModel { container -> XxxViewModel(container.someRepository) }`. Tests build repositories directly on an in-memory database.

## Data flow

```
Composable ──actions──▶ ViewModel ──▶ Repository ──▶ Room / DataStore / assets
     ▲                     │
     └──── StateFlow<UiState> ◀── Flow from Room
```

- Repositories expose `Flow`s for reads and `suspend` functions for writes.
- ViewModels combine flows into one `UiState` with `stateIn(viewModelScope, WhileSubscribed(5_000), initial)`.
- Workout input is written straight to Room on every keystroke, in order (one `Mutex` in `WorkoutViewModel`). Nothing is buffered, so nothing needs flushing.
- Text fields keep what the user typed and only take a new value from the database when it really changed from elsewhere (`rememberSyncedTextFieldState`), so "12." isn't turned into "12" while typing.

## Database (Room)

Programs are documents, so they're stored as validated JSON. Workouts are normalized so they can be queried and charted later.

**`program`**
| Column | Type | Notes |
| --- | --- | --- |
| id | TEXT PK | bundled: file id (`aesthetic-3-day`); imported: UUID |
| source | TEXT | `BUNDLED` or `IMPORTED` |
| name | TEXT | denormalized, for lists |
| definitionJson | TEXT | normalized program JSON (after validation) |
| bundledHash | TEXT? | hash of the bundled file, so changes are re-seeded |
| createdAt | INTEGER | |

**`workout`**
| Column | Type | Notes |
| --- | --- | --- |
| id | INTEGER PK auto | |
| programId | TEXT | not a foreign key, because history outlives deleted programs |
| programName | TEXT | copied when the workout starts |
| dayIndex | INTEGER | the program day; negative for ticks on an extra: `-1 - extraIndex` (see DECISIONS) |
| dayName, dayTitle | TEXT | copied; dayTitle is the day subtitle, or its title when there is none (as in the web app) |
| dayColor | TEXT | hex such as `#ff6b4a`, copied |
| status | TEXT | `ACTIVE` or `FINISHED`. At most one ACTIVE row (enforced in the repository) |
| startedAt | INTEGER | epoch ms |
| finishedAt | INTEGER? | |
| importKey | TEXT? UNIQUE | `"${startedAt}-${dayIndex}"` for imported workouts; skips duplicates |

**`logged_exercise`**
| Column | Type | Notes |
| --- | --- | --- |
| id | INTEGER PK auto | |
| workoutId | INTEGER FK → workout ON DELETE CASCADE | indexed |
| position | INTEGER | order in the day |
| plannedName | TEXT | name from the program |
| performedName | TEXT | plannedName or the chosen alternative |
| performedKey | TEXT | `performedName.trim().lowercase()`, indexed, for "last time" |
| localName | TEXT? | blank when an alternative was used |
| targetSets, optionalSets | INTEGER | copied |
| targetReps | TEXT | copied |
| restSeconds | INTEGER | copied |

**`logged_set`**
| Column | Type | Notes |
| --- | --- | --- |
| id | INTEGER PK auto | |
| exerciseId | INTEGER FK → logged_exercise ON DELETE CASCADE | indexed |
| setIndex | INTEGER | 0-based |
| isOptional | INTEGER | |
| weightKg | REAL? | |
| reps | INTEGER? | |
| done | INTEGER | |
| completedAt | INTEGER? | |

Group, note and alternatives are not copied: the workout screen reads them from the program (matched by position and planned name), and works without them if the program was deleted.

When a workout starts, rows for every exercise and every set (base + optional) are created, all empty. Finishing deletes sets that are not done and have no value, then exercises with no sets left.

**Rest timer state** (end timestamp and running flag) lives in DataStore, so it survives process death.

## Bundled programs

`app/src/main/assets/programs/index.json` lists the files, in the same format as the web app. On app start, `ProgramRepository.syncBundled()` validates each file. It inserts new ones and replaces the definition when the hash changed. A bundled program that fails validation is logged and skipped, and the build has a unit test that validates every bundled file.

Copy `reference/programs/*.json` into assets during milestone 2.

## JSON

- The model classes in `core/model/Program.kt` are `@Serializable` and match `docs/PROGRAM_FORMAT.md` exactly, so the same classes are used for files, storage and sharing.
- `ProgramValidator`: ports the rules and **exact messages** of `validate()` in the web app, so both apps say the same thing. It reads a loose `JsonElement` (like JavaScript would) and returns a clean `Program`. Unit tests use fixtures in `src/test/resources/programs/`.
- Extras items are JSON arrays `["name", "detail"]`, read with a small custom serializer.

## Error handling

- Repositories return `Result`-like sealed types for imports (`ImportResult.Success | Invalid(errors) | NotJson(message)`), never throw to the UI.
- Unexpected errors are logged with `Log` and shown as a snackbar, "Something went wrong. Your data is safe."

## Testing map

| Area | Test type |
| --- | --- |
| ProgramValidator, ProgramMapper, volume and "last time" logic | JVM unit tests |
| BackupImporter v1/v2, duplicate skipping | JVM unit tests with fixture files |
| Repositories, DAOs, backup | Room in-memory database under Robolectric (JVM, no phone needed) |
| Migrations | `MigrationTestHelper` once there is a version 2 |
| ViewModels | JVM tests with real repositories on an in-memory database, Turbine |
| Workout flow end to end | Compose UI test: start day → log 2 sets → swap → finish → appears in history |
