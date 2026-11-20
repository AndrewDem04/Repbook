package com.andreas.repbook.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.andreas.repbook.TestFiles
import com.andreas.repbook.core.database.RepbookDatabase

/** An in-memory database plus repositories, for tests. [clock] is the "current time" in ms. */
class TestDatabase {
    var clock = 1_000_000L

    val db: RepbookDatabase = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        RepbookDatabase::class.java,
    ).allowMainThreadQueries().build()

    val programs = ProgramRepository(db.programDao(), readAsset = TestFiles::asset, now = { clock })
    val workouts = WorkoutRepository(db, now = { clock })

    fun close() = db.close()
}
