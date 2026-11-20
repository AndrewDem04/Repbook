---
description: Prepare a new release build
argument-hint: <version, e.g. 1.1.0>
---
1. Run /check. Stop if anything fails.
2. Set versionName to $ARGUMENTS and increase versionCode by 1.
3. Move the CHANGELOG lines under Unreleased into a new heading `## $ARGUMENTS (<today's date>)`.
4. Build `./gradlew assembleRelease` (or bundleRelease) using the signing setup in docs/RELEASE.md. Never commit the keystore or its passwords.
5. Commit `Release $ARGUMENTS` and tag it `v$ARGUMENTS`.
6. Tell the owner where the APK is and how to install it.
