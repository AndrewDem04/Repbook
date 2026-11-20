# Repbook for Android: start here

This kit lets Claude Code build Repbook as a native Android app (Kotlin + Jetpack Compose). It is written so that AI can build the app now and keep updating it later.

## What's inside

| Path | What it is |
| --- | --- |
| `CLAUDE.md` | Permanent instructions Claude Code reads every session: stack, architecture, rules |
| `docs/PRODUCT_SPEC.md` | What the app does, screen by screen, with acceptance checks |
| `docs/ARCHITECTURE.md` | Packages, data model, database, data flow |
| `docs/DESIGN.md` | Colors, fonts, spacing and screen layouts |
| `docs/BUILD_PLAN.md` | Milestones in order, with checkboxes Claude Code ticks off |
| `docs/PROGRAM_FORMAT.md` | The program JSON format (same as the web app) |
| `docs/BACKUP_FORMAT.md` | Backup file format, so your web-app history moves over |
| `docs/DECISIONS.md` | Why each technical choice was made (updated over time) |
| `docs/ROADMAP.md` | Ideas for later versions |
| `reference/web-app/repbook-web.html` | The current web app: the behavior to copy |
| `reference/screenshots/` | The web app in light and dark mode |
| `reference/programs/` | Your 3-day program and a template, bundled into the app |
| `reference/program.schema.json` | Machine-readable program format |
| `.claude/commands/` | Shortcuts for Claude Code, such as `/next-milestone` |
| `CHANGELOG.md` | What changed in each version |
| `LICENSE` | MIT License: anyone may use, change, share and sell it |

## Steps

### 1. Save your workout history from the web app

Open Repbook on your phone → **History** → **Back up my data** → **Copy**. Paste it into a note or email it to yourself. The Android app can import it in milestone 8.

### 2. Install the tools

- **Android Studio**, the latest stable version (Rabbit or newer).
- **Claude Code** on the same computer.

### 3. Create the empty project in Android Studio

Using the wizard gives you the newest 2026 template, with the current Gradle, Kotlin and Compose versions.

1. **File → New → New Project → Empty Activity** (the Compose one).
2. Name: `Repbook`. Package name: something you own, e.g. `com.andreas.repbook`. You can't easily change it after publishing, so pick it now.
3. Language: **Kotlin**. Minimum SDK: **API 26**. Build configuration language: **Kotlin DSL (build.gradle.kts)**.
4. Click **Finish**, let Gradle sync finish, and press **Run** once on an emulator or your phone to confirm the template works.

### 4. Add this kit to the project

Unzip this kit **into the project's root folder**, the one that contains `settings.gradle.kts`. You should now see `CLAUDE.md`, `docs/`, `reference/` and `.claude/` next to `app/`.

Android Studio may ask whether to add files to Git. Saying yes is fine; Claude Code also sets up Git and commits the template before it changes anything.

### 5. Let Claude Code build it

Open a terminal in the project folder, start `claude`, and paste:

> Read START_HERE.md, CLAUDE.md and everything in docs/. Then run /next-milestone. Keep going milestone by milestone until milestone 9 is done, running the tests after each one. Ask me only if something is truly blocked.

To continue in a later session, run `/next-milestone`. Claude Code commits after every step, so you can see each change with `git log`, or in Android Studio under **Git → Log**, and undo any step.

**Windows tip:** for Claude Code to run Gradle in the terminal, set `JAVA_HOME` to Android Studio's bundled Java. It's usually `C:\Program Files\Android\Android Studio\jbr`.

### 6. Put it on your phone

1. On the phone: **Settings → About phone → tap Build number 7 times**, then **Developer options → USB debugging: on**.
2. Plug the phone in, choose it in Android Studio's device list, and press **Run**.
3. In the app: **Settings → Import backup** and paste the text from step 1.

## Updating the app later

Ask Claude Code in plain words, e.g. "add a chart of my bench press over time". `CLAUDE.md` tells it to update the spec first, keep your saved data safe, write tests, and log the change. Useful shortcuts:

- `/new-feature <description>` adds a feature the safe way.
- `/add-program <file>` adds a built-in program.
- `/update-deps` updates libraries to the latest stable versions.
- `/check` runs every test and check.
- `/release` builds a new installable version.
