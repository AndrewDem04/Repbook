package com.example.repbook.core.data

import androidx.room.withTransaction
import com.example.repbook.core.database.LoggedExerciseEntity
import com.example.repbook.core.database.LoggedSetEntity
import com.example.repbook.core.database.RepbookDatabase
import com.example.repbook.core.database.WorkoutEntity
import com.example.repbook.core.database.toLastTime
import com.example.repbook.core.database.toModel
import com.example.repbook.core.model.LastTime
import com.example.repbook.core.model.Program
import com.example.repbook.core.model.Workout
import com.example.repbook.core.model.exerciseKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Workouts: the one in progress and the finished history.
 *
 * Every change is written to the database straight away, so nothing is lost if the
 * app is killed. There is at most one ACTIVE workout; [start] makes sure of that.
 */
class WorkoutRepository(
    private val db: RepbookDatabase,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val dao = db.workoutDao()

    fun observeActive(): Flow<Workout?> = dao.observeActive().map { it?.toModel() }

    /** Finished workouts, newest first. */
    fun observeFinished(): Flow<List<Workout>> = dao.observeFinished().map { list -> list.map { it.toModel() } }

    /** Number of finished workouts per program id. */
    fun observeWorkoutCounts(): Flow<Map<String, Int>> =
        dao.observeCountsPerProgram().map { rows -> rows.associate { it.programId to it.count } }

    /** When each day of a program was last finished: day index → epoch ms. */
    fun observeLastFinishedPerDay(programId: String): Flow<Map<Int, Long>> =
        dao.observeLastFinishedPerDay(programId).map { rows -> rows.associate { it.dayIndex to it.finishedAt } }

    /**
     * What was done the last time an exercise with this name was logged in a finished workout.
     * The name is matched trimmed and case-insensitive.
     */
    suspend fun lastTime(exerciseName: String): LastTime? =
        dao.getLastFinishedExercise(exerciseKey(exerciseName))?.toLastTime()

    /**
     * Starts a workout for a day. Creates a row for every exercise and every set (base and
     * optional), all empty. Any other workout in progress is discarded first.
     */
    suspend fun start(program: Program, dayIndex: Int): Long = db.withTransaction {
        dao.getActive()?.let { dao.delete(it.id) }
        val day = program.days[dayIndex]
        val workoutId = dao.insertWorkout(
            WorkoutEntity(
                programId = program.id,
                programName = program.name,
                dayIndex = dayIndex,
                dayName = day.name,
                dayTitle = day.subtitle.ifEmpty { day.title },
                dayColor = day.color,
                status = WorkoutEntity.ACTIVE,
                startedAt = now(),
            ),
        )
        day.exercises.forEachIndexed { position, exercise ->
            val exerciseId = dao.insertExercise(
                LoggedExerciseEntity(
                    workoutId = workoutId,
                    position = position,
                    plannedName = exercise.name,
                    performedName = exercise.name,
                    performedKey = exerciseKey(exercise.name),
                    localName = exercise.local.ifEmpty { null },
                    targetSets = exercise.sets,
                    optionalSets = exercise.optionalSets,
                    targetReps = exercise.reps,
                    restSeconds = exercise.rest,
                ),
            )
            dao.insertSets(
                List(exercise.sets + exercise.optionalSets) { index ->
                    LoggedSetEntity(exerciseId = exerciseId, setIndex = index, isOptional = index >= exercise.sets)
                },
            )
        }
        workoutId
    }

    suspend fun updateWeight(setId: Long, weightKg: Double?) = dao.updateWeight(setId, weightKg)

    suspend fun updateReps(setId: Long, reps: Int?) = dao.updateReps(setId, reps)

    /**
     * Ticks or unticks a set. When ticking, empty values are filled from the hints,
     * so one tap repeats last time's numbers.
     */
    suspend fun toggleDone(setId: Long, weightHint: Double?, repsHint: Int?) = db.withTransaction {
        val set = dao.getSet(setId) ?: return@withTransaction
        if (set.done) {
            dao.updateSet(setId, set.weightKg, set.reps, done = false, completedAt = null)
        } else {
            dao.updateSet(
                setId,
                weightKg = set.weightKg ?: weightHint,
                reps = set.reps ?: repsHint,
                done = true,
                completedAt = now(),
            )
        }
    }

    /**
     * Picks which exercise is actually done: [chosenName] is an alternative, or null to go
     * back to the planned exercise.
     */
    suspend fun chooseExercise(exerciseId: Long, plannedName: String, plannedLocalName: String?, chosenName: String?) {
        val performedName = chosenName ?: plannedName
        dao.updatePerformedExercise(
            exerciseId = exerciseId,
            performedName = performedName,
            performedKey = exerciseKey(performedName),
            localName = if (chosenName == null) plannedLocalName?.ifEmpty { null } else null,
        )
    }

    enum class FinishResult { FINISHED, NOTHING_LOGGED, NO_ACTIVE_WORKOUT }

    /**
     * Finishes the workout in progress. Keeps sets that are done or have a value, and drops
     * exercises with nothing left. If nothing at all is logged, the workout stays as it is.
     */
    suspend fun finish(): FinishResult = db.withTransaction {
        val active = dao.getActive() ?: return@withTransaction FinishResult.NO_ACTIVE_WORKOUT
        if (dao.countLoggedSets(active.id) == 0) return@withTransaction FinishResult.NOTHING_LOGGED
        dao.deleteEmptySets(active.id)
        dao.deleteExercisesWithoutSets(active.id)
        dao.markFinished(active.id, now())
        FinishResult.FINISHED
    }

    /** Throws away the workout in progress. */
    suspend fun discard() {
        dao.getActive()?.let { dao.delete(it.id) }
    }

    suspend fun delete(workoutId: Long) = dao.delete(workoutId)

    // ---- Used by backup ----

    suspend fun getFinished(): List<Workout> = dao.getFinished().map { it.toModel() }

    /**
     * Adds a finished workout from a backup. Returns false (and adds nothing) when the
     * same workout is already here, so importing the same backup twice changes nothing.
     */
    suspend fun importFinished(workout: Workout): Boolean = db.withTransaction {
        val importKey = "${workout.startedAt}-${workout.dayIndex}"
        if (dao.exists(importKey, workout.startedAt, workout.dayIndex)) return@withTransaction false
        val workoutId = dao.insertWorkout(
            WorkoutEntity(
                programId = workout.programId,
                programName = workout.programName,
                dayIndex = workout.dayIndex,
                dayName = workout.dayName,
                dayTitle = workout.dayTitle,
                dayColor = workout.dayColor,
                status = WorkoutEntity.FINISHED,
                startedAt = workout.startedAt,
                finishedAt = workout.finishedAt ?: workout.startedAt,
                importKey = importKey,
            ),
        )
        workout.exercises.forEach { exercise ->
            val exerciseId = dao.insertExercise(
                LoggedExerciseEntity(
                    workoutId = workoutId,
                    position = exercise.position,
                    plannedName = exercise.plannedName,
                    performedName = exercise.performedName,
                    performedKey = exerciseKey(exercise.performedName),
                    localName = exercise.localName,
                    targetSets = exercise.targetSets,
                    optionalSets = exercise.optionalSets,
                    targetReps = exercise.targetReps,
                    restSeconds = exercise.restSeconds,
                ),
            )
            dao.insertSets(
                exercise.sets.map { set ->
                    LoggedSetEntity(
                        exerciseId = exerciseId,
                        setIndex = set.setIndex,
                        isOptional = set.isOptional,
                        weightKg = set.weightKg,
                        reps = set.reps,
                        done = set.done,
                        completedAt = set.completedAt,
                    )
                },
            )
        }
        true
    }
}
