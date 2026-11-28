# Decisions

Newest at the bottom. Add an entry whenever you choose or change a library, a pattern or a data format. Format: date, decision, why, what it replaces.

## 2026-11-20: Native Android app in Kotlin + Jetpack Compose
**Why:** the owner wants an Android Studio project. Compose with Material 3 is Google's current recommended UI toolkit.
**Replaces:** the web app (kept in `reference/` as the behavior reference).

## 2026-11-20: Start from Android Studio's own project template
**Why:** the wizard sets current Gradle, AGP, Kotlin and Compose versions that are known to work together. Agents should not hand-pick versions.

## 2026-11-20: Single `:app` module, packages by feature
**Why:** easier for AI agents to navigate and change. Split into modules only if build times or size make it worth it, and record that here.

## 2026-11-20: Room for workouts, programs stored as JSON documents
**Why:** workouts need queries ("last time", future charts), so they are normalized. Programs are only ever read whole and imported or exported as JSON, so they stay JSON.

## 2026-11-20: Hilt for dependency injection
**Why:** the most documented option for Android, with official guidance, so agents produce consistent code.

## 2026-11-20: Navigation 3 with type-safe keys
**Why:** current Jetpack recommendation for Compose apps; back stack is plain state. Fall back to type-safe Navigation Compose if Navigation 3 is not stable at build time.

## 2026-11-20: Never destructive migrations
**Why:** the app holds the owner's training history. Every schema change needs a migration and a test.

## 2026-11-20: Same validation messages as the web app
**Why:** program files are shared between friends who may use either app.

## 2026-11-20: Fonts bundled, dynamic color off
**Why:** works offline; day colors are part of the program and must look the same everywhere.

## 2026-11-20: Plain constructors instead of Hilt (replaces the Hilt decision above)
**Why:** the owner asked for code that is easy to read and not over-engineered. The app has four long-lived objects, so one `AppContainer` class that builds them with plain constructors is shorter and has no generated code or annotations to learn. ViewModels get their dependencies through `appViewModel { … }` (`navigation/AppViewModel.kt`). Switch to Hilt only if the object graph grows a lot.
**Replaces:** Hilt for dependency injection.

## 2026-11-20: No Spotless/ktlint for now
**Why:** fewer build plugins to keep updated. Code follows the official Kotlin style (`kotlin.code.style=official`), and Android Studio's *Reformat Code* applies it. Checks are Android Lint, unit tests and the build.
**Replaces:** Spotless with ktlint.

## 2026-11-20: Navigation 3 is stable, used with one back stack per tab
Navigation 3 1.2.2 is stable, so it is used as planned. `navigation/Navigator.kt` holds the selected tab and one `NavBackStack` per tab; screens only call its functions.

## 2026-11-20: compileSdk 37.1
**Why:** the latest Compose libraries (BOM 2026.11.01) require compiling against API 37.1. `targetSdk` stays 37.

## 2026-11-20: Times as Long epoch ms, colors as hex text
**Why:** simpler than converting to `kotlin.time.Instant` and ARGB integers and back. Times are only turned into text in the UI (`core/util/Format.kt`). Day colors stay "#ff6b4a" everywhere, exactly like the program and backup JSON.
**Replaces:** `Instant` in the domain and `dayColor` as INTEGER.

## 2026-11-20: Workout input is saved on every keystroke, without debounce
**Why:** Room writes of one row are fast, and saving immediately is the simplest way to never lose input. Writes go through one `Mutex` in `WorkoutViewModel`, so they are stored in typing order. Because nothing is buffered, nothing needs flushing in `onStop`.

## 2026-11-20: Bundled fonts
Manrope and JetBrains Mono, as variable fonts from Google Fonts (`res/font`). Both are under the SIL Open Font License 1.1, which allows bundling and selling.

## 2026-11-20: Rest timer notification via AlarmManager
**Why:** a notification at the end of the rest while the app is in the background, without a foreground service. Uses an exact alarm when the system allows it (`SCHEDULE_EXACT_ALARM`), otherwise an inexact one that may arrive a little late. The on-screen timer always shows the right time because it is calculated from the stored end timestamp.

## 2026-11-21: Package name `com.andreas.repbook`
**Why:** `com.example.*` is a template placeholder. The application ID can never change after the app is installed with data on a phone, so it was set to a name the owner owns before the first release.

## 2026-11-21: UI Automator in UI tests
**Why:** the workout UI test starts the rest timer, which asks for the notification permission. Granting it from the test (`grantRuntimePermission`, `pm grant`) is refused on OnePlus/Oppo/Xiaomi phones unless a developer setting is changed. The test taps "Allow" on the system dialog with UI Automator instead, like a user would, which works on every phone. Test-only dependency (`androidTestImplementation`), Apache-2.0.

## 2026-11-21: R8 optimizes the whole app
**Why:** the Android Studio template limited R8 to libraries (`packageScope = androidx/kotlin/kotlinx`). That release build crashed on start with an `IllegalAccessError` inside kotlinx.coroutines. With the scope removed, R8 optimizes everything; the libraries' own keep rules (kotlinx.serialization, Room) are enough, and the APK is smaller (2.0 MB). Checked on a phone: programs, extras, a workout, History, backup screens and restoring after the app is killed.

## 2026-11-21: Release signing key
`~/keys/repbook.jks` (PKCS12, RSA 4096, alias `repbook`), created for 1.0.0. Its path and password are in `keystore.properties` (git-ignored). The owner keeps backups; without this key the app can't be updated in place.

## 2026-11-28: Ticked extras are stored as finished workouts
Ticking a row on an Extra screen (e.g. a stretch) logs it in History. It is stored in the existing tables, with no schema change: one FINISHED `workout` row per extra per day with `dayIndex = -1 - extraIndex`, and each ticked row as a `logged_exercise` with one done `logged_set` (no weight or reps).
**Why:** no migration, and History, delete and backup/import work unchanged. The "last done" dates and the per-program workout count skip negative day indexes.
