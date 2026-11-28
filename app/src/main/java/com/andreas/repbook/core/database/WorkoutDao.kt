package com.andreas.repbook.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    // ---- Reading ----

    @Transaction
    @Query("SELECT * FROM workout WHERE status = 'ACTIVE' LIMIT 1")
    fun observeActive(): Flow<WorkoutWithExercises?>

    @Query("SELECT * FROM workout WHERE status = 'ACTIVE' LIMIT 1")
    suspend fun getActive(): WorkoutEntity?

    /** Finished workouts, newest first. */
    @Transaction
    @Query("SELECT * FROM workout WHERE status = 'FINISHED' ORDER BY finishedAt DESC")
    fun observeFinished(): Flow<List<WorkoutWithExercises>>

    @Transaction
    @Query("SELECT * FROM workout WHERE status = 'FINISHED' ORDER BY finishedAt")
    suspend fun getFinished(): List<WorkoutWithExercises>

    @Query("SELECT programId, COUNT(*) AS count FROM workout WHERE status = 'FINISHED' AND dayIndex >= 0 GROUP BY programId")
    fun observeCountsPerProgram(): Flow<List<ProgramWorkoutCount>>

    @Query(
        """
        SELECT dayIndex, MAX(finishedAt) AS finishedAt FROM workout
        WHERE status = 'FINISHED' AND programId = :programId AND dayIndex >= 0
        GROUP BY dayIndex
        """,
    )
    fun observeLastFinishedPerDay(programId: String): Flow<List<DayLastFinished>>

    /** The newest finished workout of a program day (or extra) that started at or after [since]. */
    @Transaction
    @Query(
        """
        SELECT * FROM workout WHERE status = 'FINISHED' AND programId = :programId
        AND dayIndex = :dayIndex AND startedAt >= :since
        ORDER BY startedAt DESC LIMIT 1
        """,
    )
    fun observeFinishedSince(programId: String, dayIndex: Int, since: Long): Flow<WorkoutWithExercises?>

    @Transaction
    @Query(
        """
        SELECT * FROM workout WHERE status = 'FINISHED' AND programId = :programId
        AND dayIndex = :dayIndex AND startedAt >= :since
        ORDER BY startedAt DESC LIMIT 1
        """,
    )
    suspend fun getFinishedSince(programId: String, dayIndex: Int, since: Long): WorkoutWithExercises?

    /** The most recent finished exercise with this key, with its sets. Used for "Last time". */
    @Transaction
    @Query(
        """
        SELECT e.*, w.finishedAt AS finishedAt FROM logged_exercise e
        JOIN workout w ON w.id = e.workoutId
        WHERE w.status = 'FINISHED' AND e.performedKey = :key
        ORDER BY w.finishedAt DESC, e.id DESC
        LIMIT 1
        """,
    )
    suspend fun getLastFinishedExercise(key: String): ExerciseWithDate?

    @Query("SELECT COUNT(*) > 0 FROM workout WHERE importKey = :importKey OR (startedAt = :startedAt AND dayIndex = :dayIndex)")
    suspend fun exists(importKey: String, startedAt: Long, dayIndex: Int): Boolean

    // ---- Writing ----

    @Insert
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Insert
    suspend fun insertExercise(exercise: LoggedExerciseEntity): Long

    @Insert
    suspend fun insertSets(sets: List<LoggedSetEntity>)

    @Query("UPDATE logged_set SET weightKg = :weightKg WHERE id = :setId")
    suspend fun updateWeight(setId: Long, weightKg: Double?)

    @Query("UPDATE logged_set SET reps = :reps WHERE id = :setId")
    suspend fun updateReps(setId: Long, reps: Int?)

    @Query("SELECT * FROM logged_set WHERE id = :setId")
    suspend fun getSet(setId: Long): LoggedSetEntity?

    @Query("UPDATE logged_set SET weightKg = :weightKg, reps = :reps, done = :done, completedAt = :completedAt WHERE id = :setId")
    suspend fun updateSet(setId: Long, weightKg: Double?, reps: Int?, done: Boolean, completedAt: Long?)

    @Query("UPDATE logged_exercise SET performedName = :performedName, performedKey = :performedKey, localName = :localName WHERE id = :exerciseId")
    suspend fun updatePerformedExercise(exerciseId: Long, performedName: String, performedKey: String, localName: String?)

    /** Counts sets in a workout that are done or have a value. */
    @Query(
        """
        SELECT COUNT(*) FROM logged_set s JOIN logged_exercise e ON e.id = s.exerciseId
        WHERE e.workoutId = :workoutId AND (s.done = 1 OR s.weightKg IS NOT NULL OR s.reps IS NOT NULL)
        """,
    )
    suspend fun countLoggedSets(workoutId: Long): Int

    @Query(
        """
        DELETE FROM logged_set WHERE done = 0 AND weightKg IS NULL AND reps IS NULL
        AND exerciseId IN (SELECT id FROM logged_exercise WHERE workoutId = :workoutId)
        """,
    )
    suspend fun deleteEmptySets(workoutId: Long)

    @Query(
        """
        DELETE FROM logged_exercise WHERE workoutId = :workoutId
        AND id NOT IN (SELECT exerciseId FROM logged_set)
        """,
    )
    suspend fun deleteExercisesWithoutSets(workoutId: Long)

    @Query("UPDATE workout SET status = 'FINISHED', finishedAt = :finishedAt WHERE id = :workoutId")
    suspend fun markFinished(workoutId: Long, finishedAt: Long)

    /** Deleting an exercise also deletes its sets (foreign key cascade). */
    @Query("DELETE FROM logged_exercise WHERE id = :exerciseId")
    suspend fun deleteExercise(exerciseId: Long)

    /** Deleting a workout also deletes its exercises and sets (foreign key cascade). */
    @Query("DELETE FROM workout WHERE id = :workoutId")
    suspend fun delete(workoutId: Long)
}
