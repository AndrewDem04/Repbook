---
description: Add or change a feature safely
argument-hint: <what the feature should do>
---
Feature request: $ARGUMENTS

1. Read CLAUDE.md and the relevant parts of docs/.
2. If anything about the request is unclear and would change what you build, ask one short question first.
3. Update docs/PRODUCT_SPEC.md with the new behavior and a "Done when" check. Update DESIGN.md or ARCHITECTURE.md if the feature changes them.
4. If the database changes: bump the Room version, write a Migration and a migration test, commit the exported schema. Never lose existing data.
5. Implement it, following the architecture rules. Add previews for new UI.
6. Add tests for the logic and, for a user flow, a Compose UI test.
7. Run `./gradlew spotlessApply lint testDebugUnitTest assembleDebug` and fix everything.
8. Add a CHANGELOG line, and a DECISIONS entry if you added a library or pattern.
9. Commit with a clear message and summarize the change for the owner in plain words.
