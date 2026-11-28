# Product spec

Repbook helps one person follow a gym program on their phone: pick a training day, log weight and reps for each set, swap an exercise when a machine is busy, rest between sets, and see what they did last time.

Version 1 matches the web app (`reference/web-app/repbook-web.html`, screenshots in `reference/screenshots/`), plus Android basics: works offline, survives the app being killed, and imports the web app's backup.

## Glossary

| Term | Meaning |
| --- | --- |
| Program | A named plan made of training days, loaded from JSON (`docs/PROGRAM_FORMAT.md`) |
| Day | One training session in a program, e.g. "Day 1 · Chest · Triceps · Shoulders" |
| Exercise | A movement in a day with target sets, optional sets, reps, rest time and alternatives |
| Base sets | The sets the program asks for (`sets`) |
| Optional sets | Extra sets to do if there's time (`optionalSets`); shown after base sets |
| Alternative | Another exercise to use when the machine is taken |
| Workout | One logged session of a day: started, in progress, then finished or discarded |
| Extras | Lists in a program, such as Core or Stretching. Rows can be ticked off; ticks are logged in History. |

## Navigation

Bottom navigation bar with three tabs:

1. **Train**: programs → program → day → workout. Shows "Workout" instead of "Train" while a workout is in progress, and opens it.
2. **History**: finished workouts.
3. **Settings**: add a program, backup, preferences, about.

Predictive back works everywhere. The back gesture never discards a workout.

## Screens

### 1. Programs (Train tab home)

- Header: "Repbook" eyebrow, title "Your programs", subtitle "Pick a program, start a day, log your sets."
- If a workout is in progress: a **Resume** card at the top with the day name and a Resume button.
- A card per program: name, number of days, author, number of logged workouts. Its left edge uses the first day's color.
- Button: "Add a program from a JSON file" → Add program screen.
- First launch: the bundled program (`reference/programs/aesthetic-3-day.json`) is already there.

**Done when:** a fresh install shows the bundled program, and an in-progress workout shows the Resume card.

### 2. Program

- Back to Programs. Program name and description.
- Resume card if a workout is in progress.
- "Training days": one card per day with its number, title, subtitle, exercise count, base set total, and "last" date of the most recent finished workout of that day. Tapping it starts that day.
- "Extras": one card per extra → Extra screen.
- "Share": **Share program** opens the Android share sheet with the program JSON as a `.json` file, with a "Copy JSON" fallback.
- **Delete program**, for imported programs only. It asks for confirmation on the screen itself ("Delete “X”? Your logged workouts stay in History.").

**Starting a day while another workout is in progress** shows a dialog: "You already have a workout in progress", with the buttons **Discard and start Day N** and **Keep current**.

### 3. Workout

The main screen. Its layout copies `03-workout-*.png`.

- **Header band** in the day color: back link to the program, "DAY N" eyebrow, title and subtitle, a progress bar, and "X of Y sets done · started HH:MM". Progress counts **base sets only**.
- Exercises appear in program order, under a **group heading** whenever `group` changes.
- **Exercise card:**
  - Number badge (a check mark when all base sets are done; the card also gets a green outline), local name as the title, English name and note as the subtitle.
  - Right side: target "4 +1 × 10", where "+1" is in the day color and hidden when `optionalSets` is 0, and "rest 1:30".
  - "Using **X** instead" when an alternative is selected.
  - "Last time (Fri, Nov 13): 14×10 14×10 14×9 12×10", or "No previous log for this exercise yet."
  - One row per set: label ("Set 1" or "Optional"), weight field (kg, decimal keyboard, accepts "," as a decimal point), reps field (number keyboard), and a done toggle. Optional rows have dashed field borders and the label in the day color.
  - Hints: an empty field shows last time's value for the same set number as placeholder text. If there's none, the reps field shows the low end of the target ("8-10" → "8") and the weight field is blank.
  - **Ticking done on an empty field fills it from its hint**, so one tap repeats last time.
  - "⇄ Machine taken? Swap exercise" opens chips: the original plus each alternative. Picking one sets "Using X instead". "Last time" then looks up the alternative's own history.
- **Rest timer:** ticking a set as done starts a timer for that exercise's `rest`. It's a bar above the bottom navigation showing m:ss, "Rest", **+15 s** and **Skip**. At zero it turns green with "Rest over. Next set!", vibrates once, and shows a notification if the app is in the background. Unticking a set doesn't stop the timer.
- **Finish workout** saves sets that are done or have a value, and drops empty exercises. If nothing is logged, it shows "Nothing is logged yet. Tick at least one set, or discard the workout." and doesn't finish. On success it goes to History with a "Workout saved" message.
- **Discard workout** asks for inline confirmation ("Discard this workout? Nothing from it will be saved.").
- Every change is saved right away. Killing the app and reopening it returns to the same workout state.
- Option: keep the screen on during a workout (Settings, default **on**).

**Done when:** a full Day 1 can be logged with the app killed halfway through and nothing is lost; a swap changes "Last time"; the timer is correct after 2 minutes in the background.

### 4. Extra

The extra's title and subtitle, then one section per group with rows of "name — detail".

Each row has a ✓ button (the same one as a set on the Workout screen). Ticking a row logs it straight away in History:

- All rows ticked in one extra on the same calendar day form one History entry, named after the extra ("Stretching"), with the program name. Its time runs from the first tick to the last.
- Unticking removes the row from that entry; unticking the last row removes the entry.
- The next day starts with nothing ticked. Ticks don't affect a workout in progress, and don't count as workouts on the Programs list.
- Rows are matched by name (trimmed, case-insensitive), so two rows with the same name tick together.

### 5. History

- Title "History", eyebrow "Progress". "Workout saved" banner right after finishing.
- Newest first. Each card: a color bar, "Day 2 · Back · Biceps · Rear/Side Delts", "Tue, Nov 17 · program name · 72 min", and on the right the total volume (Σ weight × reps, rounded, with thousands separators) and the set count.
- Tap to expand: one row per exercise with its sets as "55×10 55×10 55×9".
- Entries from an extra (see Extra) show no volume, the number of ticked rows instead of sets, and just the row names when expanded.
- Long-press or the ⋮ menu: **Delete workout**, with inline confirmation ("Delete this workout? It will be removed from History. This can't be undone.").
- Empty state: "No workouts yet. Start a day from your program and tap Finish workout when you're done. It will show up here."

### 6. Add program (from Settings, and from the Programs button)

- **Choose a .json file** (system file picker) or **paste JSON** into a text field.
- **Load an example** fills the field with `reference/programs/template.json`.
- **Add program** validates with the same rules and messages as the web app's `validate()`. It shows up to 8 errors in a list, or "This isn't valid JSON." with the parser message. On success it opens the new program.
- Files larger than 500 KB are refused with a message.
- A short help card explains the format (copy the web app's text).

### 7. Settings

- **Add a program**
- **Back up my data**: exports `docs/BACKUP_FORMAT.md` version 2 through the share sheet or "Save to file" (system file creator), plus a Copy button.
- **Import backup**: from a file or pasted text. Accepts version 1 (the web app) and version 2. Shows "Imported X workouts and Y programs. Skipped Z already in Repbook." (Z counts workouts and programs.) A file that isn't a backup shows "This isn't a Repbook backup file."; a newer version shows "This backup is from a newer version of Repbook. Update the app and try again."
- **Keep screen on during workouts**: on/off.
- **Theme**: system / light / dark.
- **About**: version name.

## Not in version 1

Accounts, sync, charts, editing programs in the app, pounds, reminders. See `docs/ROADMAP.md`.
