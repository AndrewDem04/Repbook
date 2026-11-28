package com.andreas.repbook.core.model

/**
 * One logged session of a training day. Names and targets are copied from the program
 * when the workout starts, so later program changes never alter history.
 *
 * Times are epoch milliseconds.
 */
data class Workout(
    val id: Long,
    val programId: String,
    val programName: String,
    val dayIndex: Int,
    val dayName: String,
    /** The day's subtitle, or its title when there is no subtitle (as in the web app). */
    val dayTitle: String,
    /** Hex color such as "#ff6b4a". */
    val dayColor: String,
    val isFinished: Boolean,
    val startedAt: Long,
    val finishedAt: Long?,
    val exercises: List<LoggedExercise>,
) {
    /** True for ticks on an extra (such as stretching) rather than a program day. */
    val isExtra: Boolean get() = dayIndex < 0
}

/** The [Workout.dayIndex] used for ticks on the extra at [extraIndex]. */
fun extraDayIndex(extraIndex: Int): Int = -1 - extraIndex

data class LoggedExercise(
    val id: Long,
    val position: Int,
    /** The name from the program. */
    val plannedName: String,
    /** The name actually done: [plannedName], or the alternative the user picked. */
    val performedName: String,
    /** The program's local name; null when an alternative was used. */
    val localName: String?,
    val targetSets: Int,
    val optionalSets: Int,
    val targetReps: String,
    val restSeconds: Int,
    val sets: List<LoggedSet>,
) {
    val isSwapped: Boolean get() = performedName != plannedName

    /** Title shown in history: local name if there is one, else the performed name. */
    val displayName: String get() = localName?.takeIf { it.isNotBlank() } ?: performedName
}

data class LoggedSet(
    val id: Long,
    /** 0-based position within the exercise. */
    val setIndex: Int,
    val isOptional: Boolean,
    val weightKg: Double?,
    val reps: Int?,
    val done: Boolean,
    val completedAt: Long?,
) {
    val hasValue: Boolean get() = weightKg != null || reps != null
}

/** What was done for an exercise the most recent time it was logged. */
data class LastTime(
    /** When that workout was finished, epoch ms. */
    val date: Long,
    val sets: List<LoggedSet>,
)
