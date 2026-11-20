# Architecture

## Package layout (single `:app` module)

```
<package>/
├── RepbookApp.kt                 @HiltAndroidApp
├── MainActivity.kt               edge-to-edge, theme, RepbookNavHost
├── navigation/                   @Serializable keys, NavDisplay/NavHost, bottom bar
├── core/
│   ├── model/                    pure Kotlin: Program, Day, Exercise, Workout, LoggedSet…
│   ├── programs/                 ProgramJson (serializable DTOs), ProgramValidator, ProgramMapper
│   ├── backup/                   BackupJson (v1 + v2 DTOs), BackupImporter, BackupExporter
│   ├── database/                 RepbookDatabase, entities, DAOs, migrations, converters
│   ├── data/                     ProgramRepository, WorkoutRepository, SettingsRepository
│   ├── timer/                    RestTimer (end-timestamp based), RestNotifier
│   └── designsystem/             RepbookTheme, colors, type, shapes, shared components
└── feature/
    ├── programs/                 Programs list + Program screen + ViewModels
    ├── workout/                  Workout screen, ExerciseCard, SetRow, SwapChips, RestBar
    ├── extras/
    ├── history/
    ├── importprogram/
    └── settings/
```

Each feature folder holds `XxxScreen.kt` (stateless UI plus a `XxxRoute` that connects the ViewModel), `XxxViewModel.kt`, `XxxUiState.kt`, and its previews.

## Data flow

```
Composable ──actions──▶ ViewModel ──▶ Repository ──▶ Room / DataStore / assets
     ▲                     │
     └──── StateFlow<UiState> ◀── Flow from Room
```

- Repositories expose `Flow`s for reads and `suspend` functions for writes.
- ViewModels combine flows into one `UiState` with `stateIn(viewModelScope, WhileSubscribed(5_000), initial)`.
- Workout input is written straight to Room. Debounce typing by about 300 ms in the ViewModel, but always flush on done-toggle, finish and `onStop`.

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
| dayIndex | INTEGER | |
| dayName, dayTitle | TEXT | copied |
| dayColor | INTEGER | ARGB, copied |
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

When a workout starts, rows for every exercise and every set (base + optional) are created, all empty. Finishing deletes sets that are not done and have no value, then exercises with no sets left.

**Rest timer state** (end timestamp and running flag) lives in DataStore, so it survives process death.

## Bundled programs

`app/src/main/assets/programs/index.json` lists the files, in the same format as the web app. On app start, `ProgramRepository.syncBundled()` validates each file. It inserts new ones and replaces the definition when the hash changed. A bundled program that fails validation is logged and skipped, and the build has a unit test that validates every bundled file.

Copy `reference/programs/*.json` into assets during milestone 2.

## JSON

- `ProgramJson`: `@Serializable` DTOs that mirror `docs/PROGRAM_FORMAT.md`, with defaults. Parse with `Json { ignoreUnknownKeys = true; isLenient = false }`.
- `ProgramValidator`: ports the rules and **exact messages** of `validate()` in the web app, so both apps say the same thing. Has unit tests with fixtures in `src/test/resources/programs/`.
- Extras items are JSON arrays `["name", "detail"]`, so use a custom serializer.

## Error handling

- Repositories return `Result`-like sealed types for imports (`ImportResult.Success | Invalid(errors) | NotJson(message)`), never throw to the UI.
- Unexpected errors are logged with `Log` and shown as a snackbar, "Something went wrong. Your data is safe."

## Testing map

| Area | Test type |
| --- | --- |
| ProgramValidator, ProgramMapper, volume and "last time" logic | JVM unit tests |
| BackupImporter v1/v2, duplicate skipping | JVM unit tests with fixture files |
| DAOs, migrations | Room in-memory and `MigrationTestHelper` (instrumented, or Robolectric) |
| ViewModels | JVM tests with fake repositories, Turbine |
| Workout flow end to end | Compose UI test: start day → log 2 sets → swap → finish → appears in history |
