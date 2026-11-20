# Backup format

A backup is one JSON object. The web app writes **version 1**; the Android app writes **version 2** and reads both.

## Version 1 (web app: History → Back up my data)

```json
{
  "format": "repbook-backup",
  "version": 1,
  "exportedAt": "2026-11-20T21:00:00.000Z",
  "programs": [ /* imported programs, each in program format plus "id" */ ],
  "history": [
    {
      "date": 1795208323000,          // finished at, epoch ms
      "started": 1795204000000,       // started at, epoch ms (may be missing)
      "programId": "builtin",         // "builtin" = the bundled 3-day program
      "programName": "3-Day Aesthetic Split",
      "dayIndex": 0,
      "dayName": "Day 1",
      "dayTitle": "Chest · Triceps · Shoulders",
      "color": "#ff6b4a",
      "exercises": [
        {
          "name": "Flyes",            // the name performed (an alternative if swapped)
          "local": "Ανοίγματα",       // blank if an alternative was used
          "sets": [ { "w": "14", "r": "10" }, { "w": "14", "r": "" } ]
        }
      ]
    }
  ]
}
```

Notes for importing version 1:
- `w` and `r` are **strings**, possibly empty. Parse `w` as a decimal and accept a comma (`"12,5"`). Parse `r` as an integer. An empty or unparsable value becomes `null`.
- Version 1 has no "done" flag: every saved set counts as done.
- Version 1 has no target sets, reps or rest. Fill them from the matching program day if `programId` and `dayIndex` match a known program; otherwise use the number of logged sets, `"10"` and `90`.
- `"builtin"` maps to the bundled program id `aesthetic-3-day`. Imported programs keep their `id` if it isn't taken; otherwise they get a new id and history entries are remapped.
- `started` missing → use `date`.

## Version 2 (Android)

Like version 1, with typed values and more detail:

```json
{
  "format": "repbook-backup",
  "version": 2,
  "exportedAt": "2026-12-01T18:00:00Z",
  "app": { "versionName": "1.0.0" },
  "programs": [ { "id": "…", "source": "IMPORTED", "definition": { /* program format */ } } ],
  "workouts": [
    {
      "programId": "aesthetic-3-day", "programName": "…", "dayIndex": 0,
      "dayName": "Day 1", "dayTitle": "…", "dayColor": "#FF6B4A",
      "startedAt": 1795204000000, "finishedAt": 1795208323000,
      "exercises": [
        {
          "position": 0, "plannedName": "Flyes", "performedName": "Pec deck", "localName": null,
          "targetSets": 4, "optionalSets": 1, "targetReps": "10", "restSeconds": 90,
          "sets": [ { "setIndex": 0, "isOptional": false, "weightKg": 14.0, "reps": 10, "done": true } ]
        }
      ]
    }
  ]
}
```

Only finished workouts are exported. Bundled programs are not exported, because the app already has them.

## Duplicates

Every imported workout gets `importKey = "${startedAt}-${dayIndex}"`. A workout whose key already exists is skipped, so importing the same backup twice changes nothing.
