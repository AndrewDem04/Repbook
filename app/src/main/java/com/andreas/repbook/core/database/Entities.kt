package com.andreas.repbook.core.database

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/*
 * Database tables. See docs/ARCHITECTURE.md for what every column means.
 * Changing anything here needs a new database version, a Migration and a migration test.
 */

@Entity(tableName = "program")
data class ProgramEntity(
    @PrimaryKey val id: String,
    /** "BUNDLED" or "IMPORTED". */
    val source: String,
    val name: String,
    /** The validated program, as JSON. */
    val definitionJson: String,
    /** Hash of the bundled file, so a changed file is re-seeded. Null for imported programs. */
    val bundledHash: String?,
    val createdAt: Long,
) {
    companion object {
        const val BUNDLED = "BUNDLED"
        const val IMPORTED = "IMPORTED"
    }
}

@Entity(
    tableName = "workout",
    indices = [Index(value = ["importKey"], unique = true), Index("status")],
)
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Not a foreign key: history outlives deleted programs. */
    val programId: String,
    val programName: String,
    val dayIndex: Int,
    val dayName: String,
    val dayTitle: String,
    /** Hex color such as "#ff6b4a". */
    val dayColor: String,
    /** "ACTIVE" or "FINISHED". */
    val status: String,
    val startedAt: Long,
    val finishedAt: Long? = null,
    /** "${startedAt}-${dayIndex}" for imported workouts, so imports can skip duplicates. */
    val importKey: String? = null,
) {
    companion object {
        const val ACTIVE = "ACTIVE"
        const val FINISHED = "FINISHED"
    }
}

@Entity(
    tableName = "logged_exercise",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutId"), Index("performedKey")],
)
data class LoggedExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val position: Int,
    val plannedName: String,
    val performedName: String,
    /** performedName trimmed and lowercase, used to find "last time". */
    val performedKey: String,
    val localName: String?,
    val targetSets: Int,
    val optionalSets: Int,
    val targetReps: String,
    val restSeconds: Int,
)

@Entity(
    tableName = "logged_set",
    foreignKeys = [
        ForeignKey(
            entity = LoggedExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("exerciseId")],
)
data class LoggedSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    val setIndex: Int,
    val isOptional: Boolean,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val done: Boolean = false,
    val completedAt: Long? = null,
)

/** An exercise row with its sets. */
data class ExerciseWithSets(
    @Embedded val exercise: LoggedExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "exerciseId")
    val sets: List<LoggedSetEntity>,
)

/** A workout row with its exercises and their sets. */
data class WorkoutWithExercises(
    @Embedded val workout: WorkoutEntity,
    @Relation(entity = LoggedExerciseEntity::class, parentColumn = "id", entityColumn = "workoutId")
    val exercises: List<ExerciseWithSets>,
)

/** An exercise from a finished workout, with the date that workout was finished. */
data class ExerciseWithDate(
    @Embedded val exercise: LoggedExerciseEntity,
    @ColumnInfo(name = "finishedAt") val finishedAt: Long,
    @Relation(parentColumn = "id", entityColumn = "exerciseId")
    val sets: List<LoggedSetEntity>,
)

/** Result row for "how many workouts per program". */
data class ProgramWorkoutCount(val programId: String, val count: Int)

/** Result row for "when was each day last done". */
data class DayLastFinished(val dayIndex: Int, val finishedAt: Long)
