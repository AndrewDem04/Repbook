---
description: Update libraries to the latest stable versions
---
1. For each entry in gradle/libs.versions.toml, find the latest **stable** version (no alpha, beta or rc). Use official sources: developer.android.com release pages, Maven Central, kotlinlang.org.
2. Update in small groups (AGP + Kotlin + KSP together; Compose BOM; AndroidX; others). After each group run `./gradlew spotlessApply lint testDebugUnitTest assembleDebug`.
3. If a group breaks the build, read its release notes and fix the code. If the fix is large, revert that group and report it.
4. Add a CHANGELOG line listing what changed, and commit.
