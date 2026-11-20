package com.andreas.repbook.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutMathTest {

    private fun set(index: Int, weight: Double?, reps: Int?, done: Boolean = true, optional: Boolean = false) =
        LoggedSet(id = index.toLong(), setIndex = index, isOptional = optional, weightKg = weight, reps = reps, done = done, completedAt = null)

    private fun exercise(targetSets: Int, vararg sets: LoggedSet) = LoggedExercise(
        id = 1, position = 0, plannedName = "Flyes", performedName = "Flyes", localName = null,
        targetSets = targetSets, optionalSets = 1, targetReps = "10", restSeconds = 90, sets = sets.toList(),
    )

    private fun workout(startedAt: Long, finishedAt: Long?, vararg exercises: LoggedExercise) = Workout(
        id = 1, programId = "p", programName = "P", dayIndex = 0, dayName = "Day 1", dayTitle = "",
        dayColor = "#ff6b4a", isFinished = finishedAt != null, startedAt = startedAt, finishedAt = finishedAt,
        exercises = exercises.toList(),
    )

    @Test
    fun `volume is the sum of weight times reps`() {
        val w = workout(
            0, 1,
            exercise(2, set(0, 14.0, 10), set(1, 12.5, 8)),
            exercise(1, set(0, null, 10), set(1, 20.0, null)),
        )
        assertEquals(240.0, WorkoutMath.volumeKg(w), 0.001)
        assertEquals(4, WorkoutMath.setCount(w))
    }

    @Test
    fun `duration is rounded to minutes`() {
        assertEquals(72, WorkoutMath.durationMinutes(workout(0, 72 * 60_000L + 20_000, exercise(1))))
        assertNull(WorkoutMath.durationMinutes(workout(0, 10_000, exercise(1))))
        assertNull(WorkoutMath.durationMinutes(workout(0, null, exercise(1))))
    }

    @Test
    fun `progress counts base sets only`() {
        val w = workout(
            0, null,
            exercise(2, set(0, null, null, done = true), set(1, null, null, done = false), set(2, null, null, done = true, optional = true)),
        )
        assertEquals(1 to 2, WorkoutMath.progress(w))
    }

    @Test
    fun `exercise is complete when all base sets are done`() {
        assertTrue(WorkoutMath.isComplete(exercise(1, set(0, null, null), set(1, null, null, done = false, optional = true))))
        assertFalse(WorkoutMath.isComplete(exercise(2, set(0, null, null), set(1, null, null, done = false))))
    }

    @Test
    fun `reps hint is the low end of the target`() {
        assertEquals(8, WorkoutMath.repsHintFromTarget("8-10"))
        assertEquals(12, WorkoutMath.repsHintFromTarget("12–15"))
        assertEquals(10, WorkoutMath.repsHintFromTarget("10"))
        assertNull(WorkoutMath.repsHintFromTarget("8 / leg"))
        assertNull(WorkoutMath.repsHintFromTarget("30 s"))
    }
}
