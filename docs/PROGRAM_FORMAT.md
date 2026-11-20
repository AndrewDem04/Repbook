# Program file format

A program is one JSON object. Only the fields marked **required** must be there; everything else has a default.

## Program

| Field | Type | Required | Description |
| --- | --- | --- | --- |
| `name` | text | **yes** | Program name shown in the list |
| `author` | text | no | Who made it |
| `description` | text | no | One line about the program |
| `days` | list of days | **yes** | At least one training day |
| `extras` | list of extras | no | Reference lists such as core or stretching |

## Day

| Field | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `name` | text | no | `Day 1`, `Day 2`… | Short label |
| `title` | text | no | | Main heading, e.g. `"Push"` or `"Στήθος · Τρικέφαλοι"` |
| `subtitle` | text | no | | Second line, e.g. `"Chest · Triceps"` |
| `color` | hex color | no | from a built-in palette | Day color, e.g. `"#3d8bfd"` |
| `exercises` | list | **yes** | | At least one exercise |

## Exercise

| Field | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `name` | text | **yes** | | Exercise name. History is matched on this name. |
| `local` | text | no | | Name in your own language, shown as the main title |
| `group` | text | no | | Muscle group heading, e.g. `"Chest"` |
| `sets` | whole number 1–20 | no | `3` | Working sets |
| `optionalSets` | whole number 0–5 | no | `0` | Extra sets to do if you have time |
| `reps` | text or number | no | `"10"` | Target reps, e.g. `10`, `"8-10"`, `"8 / leg"`, `"30 s"` |
| `rest` | seconds | no | `90` | Rest timer length (max 600) |
| `alternatives` | list of text | no | `[]` | Swaps for when the machine is taken (max 8) |
| `note` | text | no | | Short note, e.g. `"Optional exercise"` |

## Extra

| Field | Type | Description |
| --- | --- | --- |
| `title` | text | Heading, e.g. `"Core"` |
| `subtitle` | text | One line of instructions |
| `groups` | list | Each group has a `name` and `items`; each item is `["Exercise", "detail"]` |

## Full example

See [`programs/template.json`](../programs/template.json) and [`programs/aesthetic-3-day.json`](../programs/aesthetic-3-day.json).
