package com.example.repbook.core.backup

import com.example.repbook.TestFiles
import com.example.repbook.core.data.ProgramRepository
import com.example.repbook.core.data.TestDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupServiceTest {

    private lateinit var t: TestDatabase
    private lateinit var backup: BackupService

    @Before
    fun setUp() = runTest {
        t = TestDatabase()
        t.programs.syncBundled()
        backup = BackupService(t.programs, t.workouts, appVersionName = "1.0.0", now = { 0L })
    }

    @After
    fun tearDown() = t.close()

    private val webBackup get() = TestFiles.resource("backups/web-v1.json")

    @Test
    fun `imports a web app backup`() = runTest {
        val result = backup.import(webBackup)
        assertEquals(ImportResult.Success(workoutsAdded = 2, programsAdded = 1, skipped = 0), result)

        val history = t.workouts.observeFinished().first() // newest first
        val day1 = history.last()
        assertEquals(ProgramRepository.BUNDLED_PROGRAM_ID, day1.programId) // "builtin" is mapped
        assertEquals(1795204000000, day1.startedAt)

        val flyes = day1.exercises[0]
        assertEquals(4, flyes.targetSets) // filled from the bundled program
        assertEquals(90, flyes.restSeconds)
        assertEquals(12.5, flyes.sets[2].weightKg) // "12,5"
        assertNull(flyes.sets[3].reps) // ""
        assertTrue(flyes.sets.all { it.done })
        assertTrue(flyes.sets[4].isOptional)

        val pecDeck = day1.exercises[1]
        assertEquals("Flyes", pecDeck.plannedName) // found through the alternatives
        assertEquals("Pec deck", pecDeck.performedName)
        assertNull(pecDeck.localName)

        val friend = history.first()
        assertEquals("pmabc123", friend.programId)
        assertEquals(friend.startedAt, friend.finishedAt) // "started" missing → "date"
        assertEquals("#ff6b4a", friend.dayColor)
        val dips = friend.exercises[1]
        assertEquals(2, dips.targetSets) // unknown exercise: number of logged sets
        assertEquals("10", dips.targetReps)
        assertEquals(90, dips.restSeconds)

        assertEquals("Friend's Push Pull", t.programs.getProgram("pmabc123")!!.name)
    }

    @Test
    fun `importing the same backup twice changes nothing`() = runTest {
        backup.import(webBackup)
        val second = backup.import(webBackup)
        assertEquals(ImportResult.Success(workoutsAdded = 0, programsAdded = 0, skipped = 3), second)
        assertEquals(2, t.workouts.observeFinished().first().size)
        assertEquals(2, t.programs.observePrograms().first().size)
    }

    @Test
    fun `a v2 export imports back into an empty app`() = runTest {
        backup.import(webBackup)
        val exported = backup.export()

        val other = TestDatabase()
        other.programs.syncBundled()
        val otherBackup = BackupService(other.programs, other.workouts, "1.0.0")
        val result = otherBackup.import(exported)
        assertEquals(ImportResult.Success(workoutsAdded = 2, programsAdded = 1, skipped = 0), result)

        val original = t.workouts.observeFinished().first().map { it.copy(id = 0, exercises = it.exercises.map { e -> e.copy(id = 0, sets = e.sets.map { s -> s.copy(id = 0) }) }) }
        val copied = other.workouts.observeFinished().first().map { it.copy(id = 0, exercises = it.exercises.map { e -> e.copy(id = 0, sets = e.sets.map { s -> s.copy(id = 0) }) }) }
        assertEquals(original, copied)

        // And importing it into the app it came from skips everything.
        assertEquals(ImportResult.Success(0, 0, 3), backup.import(exported))
        other.close()
    }

    @Test
    fun `a program with a taken id gets a new id`() = runTest {
        backup.import(webBackup)
        // Same program id, but the program itself is different.
        val changed = webBackup.replace("\"Bench Press\", \"local\": \"\", \"group\": \"Chest\", \"sets\": 4", "\"Bench Press\", \"local\": \"\", \"group\": \"Chest\", \"sets\": 5")
        val result = backup.import(changed) as ImportResult.Success
        assertEquals(1, result.programsAdded)
        assertEquals(3, t.programs.observePrograms().first().size)
    }

    @Test
    fun `wrong files are refused with a message`() = runTest {
        assertTrue(backup.import("not json") is ImportResult.NotJson)
        assertEquals(ImportResult.Invalid("This isn't a Repbook backup file."), backup.import("{\"name\": \"x\"}"))
        assertTrue(backup.import("{\"format\": \"repbook-backup\", \"version\": 9}") is ImportResult.Invalid)
    }
}
