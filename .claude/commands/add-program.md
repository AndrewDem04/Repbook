---
description: Add a built-in program from a JSON file
argument-hint: <path to program .json>
---
Add the program at $ARGUMENTS as a bundled program.

1. Validate it with the rules in docs/PROGRAM_FORMAT.md. If it has errors, list them in plain words and stop.
2. Pick a short kebab-case id from its name. Copy it to app/src/main/assets/programs/<id>.json and add it to index.json.
3. Make sure the unit test that validates all bundled programs passes.
4. Add a CHANGELOG line and commit.
