# Changelog

All notable changes to Repbook for Android. Newest first. Agents: add a line under **Unreleased** for every change, and move them under a version heading in `/release`.

## Unreleased

- Rows on an Extra screen (such as stretches) can be ticked off. Each day's ticks are logged as one entry in History.

## 1.0.0 (2026-11-21)

- Fixed: the release build crashed on start. R8 now optimizes the whole app instead of only the libraries.
- Fixed: a warning that the program JSON reader for extras was less visible than the type it reads.
- Package name and application ID changed from `com.example.repbook` to `com.andreas.repbook` (before the first release, so no installed data is affected).
- UI tests run on a real phone: the test taps "Allow" on the notification permission dialog (UI Automator, test only), because some phones refuse to grant it from a test.
- Checked on a phone that an unfinished workout survives the app being killed.
- Fixed: a new workout could open scrolled to the bottom, where the previous workout was left.
- M0: project setup on the Android Studio template, latest stable libraries, CI workflow, README.
- M1: program model and validator with the same rules and messages as the web app.
- M2: Room database, repositories, bundled program sync, settings in DataStore.
- M3: design system: colors, bundled Manrope and JetBrains Mono fonts, shared components.
- M4: Programs, Program and Extra screens, bottom bar with a back stack per tab.
- M5: Workout screen with hints, tick-to-fill, swaps, "last time", rest timer with notification.
- M6: History with volume, duration, expandable sets and delete.
- M7: Add a program from a file or pasted JSON; share and delete programs.
- M8: Backup export (version 2) and import of web app (version 1) and Android backups.
- M9: Settings screen, adaptive app icon, accessibility labels, release signing setup.

- Project kit created: spec, architecture, design, build plan and reference web app.
- MIT License and commit rules added.
