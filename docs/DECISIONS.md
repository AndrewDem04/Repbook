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
