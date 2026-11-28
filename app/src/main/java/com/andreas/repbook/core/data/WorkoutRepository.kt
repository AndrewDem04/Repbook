package com.andreas.repbook.core.data

import androidx.room.withTransaction
import com.andreas.repbook.core.database.LoggedExerciseEntity
import com.andreas.repbook.core.database.LoggedSetEntity
import com.andreas.repbook.core.database.RepbookDatabase
import com.andreas.repbook.core.database.WorkoutEntity
import com.andreas.repbook.core.database.toLastTime
import com.andreas.repbook.core.database.toModel
import com.andreas.repbook.core.model.LastTime
import com.andreas.repbook.core.model.Program
import com.andreas.repbook.core.model.Workout
import com.andreas.repbook.core.model.exerciseKey
import com.andreas.repbook.core.model.extraDayIndex
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId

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

    // ---- Ticks on an extra, such as stretching ----

    /** Keys ([exerciseKey]) of the rows of an extra ticked today. */
    fun observeExtraTicks(programId: String, extraIndex: Int): Flow<Set<String>> =
        // shortcut: "today" is fixed when the screen opens, so a screen left open past midnight shows yesterday until reopened.
        dao.observeFinishedSince(programId, extraDayIndex(extraIndex), startOfToday())
            .map { session -> session?.exercises.orEmpty().map { it.exercise.performedKey }.toSet() }

    /**
     * Ticks or unticks a row of an extra. Today's ticks for one extra are one finished workout
     * in History; it is created on the first tick and deleted when the last tick is removed.
     */
    suspend fun toggleExtraItem(program: Program, extraIndex: Int, itemName: String) = db.withTransaction {
        val dayIndex = extraDayIndex(extraIndex)
        val session = dao.getFinishedSince(program.id, dayIndex, startOfToday())
        val key = exerciseKey(itemName)
        val ticked = session?.exercises?.find { it.exercise.performedKey == key }
        if (session != null && ticked != null) {
            dao.deleteExercise(ticked.exercise.id)
            if (session.exercises.size == 1) dao.delete(session.workout.id)
            return@withTransaction
        }
        val time = now()
        val workoutId = session?.workout?.id ?: dao.insertWorkout(
            WorkoutEntity(
                programId = program.id,
                programName = program.name,
                dayIndex = dayIndex,
                dayName = program.extras[extraIndex].title,
                dayTitle = "",
                dayColor = EXTRA_COLOR,
                status = WorkoutEntity.FINISHED,
                startedAt = time,
                finishedAt = time,
            ),
        )
        val exerciseId = dao.insertExercise(
            LoggedExerciseEntity(
                workoutId = workoutId,
                position = (session?.exercises?.maxOfOrNull { it.exercise.position } ?: -1) + 1,
                plannedName = itemName,
                performedName = itemName,
                performedKey = key,
                localName = null,
                targetSets = 1,
                optionalSets = 0,
                targetReps = "",
                restSeconds = 0,
            ),
        )
        dao.insertSets(listOf(LoggedSetEntity(exerciseId = exerciseId, setIndex = 0, isOptional = false, done = true, completedAt = time)))
        dao.markFinished(workoutId, time)
    }

    private fun startOfToday(): Long {
        val zone = ZoneId.systemDefault()
        return Instant.ofEpochMilli(now()).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
    }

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

    private companion object {
        /** History color bar for extras; the light theme's muted grey. */
        const val EXTRA_COLOR = "#6f6d78"
    }
}
