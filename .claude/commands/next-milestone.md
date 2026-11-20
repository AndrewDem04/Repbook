---
description: Build the next unfinished milestone from docs/BUILD_PLAN.md
---
1. Read CLAUDE.md, docs/PRODUCT_SPEC.md, docs/ARCHITECTURE.md and docs/BUILD_PLAN.md (and docs/DESIGN.md for UI milestones).
2. Find the first milestone with unticked boxes. Say which one you are doing.
3. Implement every box in it. Follow the spec exactly; when the spec is silent, copy the behavior of reference/web-app/repbook-web.html.
4. Write the tests the milestone asks for.
5. Run `./gradlew spotlessApply lint testDebugUnitTest assembleDebug`. Fix every failure. Never skip or delete a test to pass.
6. Tick the boxes in docs/BUILD_PLAN.md, add a CHANGELOG line under Unreleased, record any new library or pattern in docs/DECISIONS.md.
7. Commit following the Git and commits rules in CLAUDE.md, e.g. `feat(M5): workout screen`. Several commits inside a milestone are fine.
8. Report in 3–5 lines what was built and anything the owner should try on the phone.
