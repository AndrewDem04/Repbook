package com.andreas.repbook.core.model

import kotlin.math.roundToInt

/** Small calculations shared by the workout and history screens. All pure, all unit tested. */
object WorkoutMath {

    /** Total volume: the sum of weight × reps over all sets. Missing values count as 0. */
    fun volumeKg(workout: Workout): Double =
        workout.exercises.sumOf { exercise ->
            exercise.sets.sumOf { set -> (set.weightKg ?: 0.0) * (set.reps ?: 0) }
        }

    fun setCount(workout: Workout): Int = workout.exercises.sumOf { it.sets.size }

    /** Duration in whole minutes, or null when it can't be known or rounds to 0. */
    fun durationMinutes(workout: Workout): Int? {
        val finishedAt = workout.finishedAt ?: return null
        val minutes = ((finishedAt - workout.startedAt) / 60_000.0).roundToInt()
        return minutes.takeIf { it > 0 }
    }

    /** Base sets that are done, out of all base sets. Optional sets never count. */
    fun progress(workout: Workout): Pair<Int, Int> {
        var done = 0
        var total = 0
        workout.exercises.forEach { exercise ->
            total += exercise.targetSets
            done += exercise.sets.count { !it.isOptional && it.done }
        }
        return done to total
    }

    /** True when every base set of the exercise is done. */
    fun isComplete(exercise: LoggedExercise): Boolean {
        val baseSets = exercise.sets.filter { !it.isOptional }
        return baseSets.isNotEmpty() && baseSets.all { it.done }
    }

    /**
     * The reps hint when there is no history: the low end of the target.
     * "8-10" → 8, "12–15" → 12, "10" → 10, "8 / leg" → null.
     */
    fun repsHintFromTarget(targetReps: String): Int? =
        targetReps.split('-', '–').first().trim().takeIf { it.all(Char::isDigit) }?.toIntOrNull()
}
