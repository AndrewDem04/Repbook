# Releasing Repbook

## One-time: create a signing key

Android only installs updates that are signed with the same key as the first install. **If you lose the key, you can't update the app on your phone without uninstalling it (and losing its data).** Back it up.

1. In Android Studio: **Build → Generate Signed App Bundle or APK → APK → Create new…**
2. Save the keystore **outside** the project folder, e.g. `~/keys/repbook.jks`. Pick strong passwords.
3. Create `keystore.properties` in the project root (next to `settings.gradle.kts`):

   ```properties
   storeFile=/home/you/keys/repbook.jks
   storePassword=…
   keyAlias=repbook
   keyPassword=…
   ```

4. Back up the `.jks` file and the passwords somewhere safe (a password manager is ideal).

`keystore.properties`, `*.jks` and `*.keystore` are in `.gitignore`. Never commit them.

## Each release

Run `/release X.Y.Z` in Claude Code, or by hand:

1. `./gradlew lint testDebugUnitTest assembleDebug` must pass.
2. Raise `versionCode` by 1 and set `versionName` in `app/build.gradle.kts`.
3. Move the CHANGELOG lines under **Unreleased** to a new version heading.
4. `./gradlew assembleRelease`. The signed APK is `app/build/outputs/apk/release/app-release.apk`. (Without `keystore.properties` it is `app-release-unsigned.apk`, which can't be installed.)
5. Commit `Release X.Y.Z` and tag it `vX.Y.Z`.

## Install on your phone

- With a cable: phone in developer mode with USB debugging, then `adb install -r app/build/outputs/apk/release/app-release.apk`. Or just press **Run** in Android Studio (debug build).
- Without a cable: copy the APK to the phone and open it; allow "install unknown apps" for your file manager when asked.

Your workouts are kept when you install a newer version signed with the same key.

**Debug and release builds are signed with different keys.** If the phone has the debug build (from pressing Run), uninstall it before installing a release APK, or the other way round. Make a backup first: **Settings → Back up my data**.
