package com.andreas.repbook.core.designsystem

import com.andreas.repbook.core.model.Day
import com.andreas.repbook.core.model.Exercise
import com.andreas.repbook.core.model.Extra
import com.andreas.repbook.core.model.ExtraGroup
import com.andreas.repbook.core.model.ExtraItem
import com.andreas.repbook.core.model.LoggedExercise
import com.andreas.repbook.core.model.LoggedSet
import com.andreas.repbook.core.model.Program
import com.andreas.repbook.core.model.Workout

/** Sample data for @Preview functions only. */
object PreviewData {
    private const val NOV_13 = 1_763_050_000_000L

    val program = Program(
        id = "aesthetic-3-day",
        isBundled = true,
        name = "3-Day Aesthetic Split",
        author = "Andreas",
        description = "3 gym days for strength. Cardio, core and stretching on the other days.",
        days = listOf(
            Day(
                name = "Day 1", title = "Στήθος · Τρικέφαλοι · Ώμοι", subtitle = "Chest · Triceps · Shoulders", color = "#ff6b4a",
                exercises = listOf(
                    Exercise("Flyes", "Ανοίγματα", "Chest", 4, 1, "10", 90, listOf("Pec deck", "Cable crossover")),
                    Exercise("Incline DB Press", "Επικλινές με αλτήρες", "Chest", 4, 1, "10", 150),
                ),
            ),
            Day(
                name = "Day 2", title = "Πλάτη · Δικέφαλοι · Ώμοι", subtitle = "Back · Biceps · Rear/Side Delts", color = "#3d8bfd",
                exercises = listOf(Exercise("Front Pulldowns", "Εμπροσθολαίμιες - Εμπρός", "Back", 4, 1, "10", 150)),
            ),
        ),
        extras = listOf(
            Extra(
                "Core", "Pick 3–4, one from each group.",
                listOf(ExtraGroup("Upper abs", listOf(ExtraItem("Cable crunch", "3 × 12–15"), ExtraItem("Machine crunch", "3 × 12–15")))),
            ),
        ),
    )

    private fun set(index: Int, weight: Double?, reps: Int?, done: Boolean, optional: Boolean = false) =
        LoggedSet(index.toLong(), index, optional, weight, reps, done, null)

    val finishedWorkout = Workout(
        id = 1, programId = program.id, programName = program.name, dayIndex = 0, dayName = "Day 1",
        dayTitle = "Chest · Triceps · Shoulders", dayColor = "#ff6b4a", isFinished = true,
        startedAt = NOV_13, finishedAt = NOV_13 + 72 * 60_000L,
        exercises = listOf(
            LoggedExercise(
                1, 0, "Flyes", "Flyes", "Ανοίγματα", 4, 1, "10", 90,
                listOf(set(0, 14.0, 10, true), set(1, 14.0, 10, true), set(2, 14.0, 9, true), set(3, 12.0, 10, true)),
            ),
        ),
    )

    val activeWorkout = finishedWorkout.copy(id = 2, isFinished = false, finishedAt = null)
}
