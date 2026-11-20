package com.example.repbook.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The app's database.
 *
 * Rules (they protect the user's training history):
 * - Never use fallbackToDestructiveMigration.
 * - Every schema change bumps [version], adds a Migration to [migrations] with a test,
 *   and commits the exported schema in app/schemas/.
 */
@Database(
    entities = [
        ProgramEntity::class,
        WorkoutEntity::class,
        LoggedExerciseEntity::class,
        LoggedSetEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class RepbookDatabase : RoomDatabase() {
    abstract fun programDao(): ProgramDao
    abstract fun workoutDao(): WorkoutDao

    companion object {
        /** Add new migrations here, e.g. MIGRATION_1_2. */
        private val migrations = arrayOf<androidx.room.migration.Migration>()

        fun create(context: Context): RepbookDatabase =
            Room.databaseBuilder(context, RepbookDatabase::class.java, "repbook.db")
                .addMigrations(*migrations)
                .build()
    }
}
