package com.andreas.repbook.core.data

import app.cash.turbine.test
import com.andreas.repbook.core.model.Program
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutRepositoryTest {

    private lateinit var t: TestDatabase
    private lateinit var program: Program

    @Before
    fun setUp() = runTest {
        t = TestDatabase()
        t.programs.syncBundled()
        program = t.programs.getProgram(ProgramRepository.BUNDLED_PROGRAM_ID)!!
    }

    @After
    fun tearDown() = t.close()

    private suspend fun active() = t.workouts.observeActive().first()!!

    @Test
    fun `bundled program is added on first sync and not duplicated`() = runTest {
        t.programs.syncBundled()
        val all = t.programs.observePrograms().first()
        assertEquals(1, all.size)
        assertTrue(all[0].isBundled)
        assertEquals("3-Day Aesthetic Split", all[0].name)
    }

    @Test
    fun `starting a day creates every exercise and set, all empty`() = runTest {
        t.workouts.start(program, 0)
        val workout = active()
        assertEquals(program.days[0].exercises.size, workout.exercises.size)
        val flyes = workout.exercises[0]
        assertEquals("Flyes", flyes.plannedName)
        assertEquals("Ανοίγματα", flyes.localName)
        assertEquals(5, flyes.sets.size) // 4 base + 1 optional
        assertTrue(flyes.sets[4].isOptional)
        assertTrue(flyes.sets.none { it.done || it.hasValue })
    }

    @Test
    fun `only one workout can be active`() = runTest {
        t.workouts.start(program, 0)
        t.workouts.start(program, 1)
        assertEquals(1, active().dayIndex)
        assertEquals(1, t.db.query("SELECT * FROM workout", null).use { it.count })
    }

    @Test
    fun `ticking an empty set fills it from the hints`() = runTest {
        t.workouts.start(program, 0)
        val set = active().exercises[0].sets[0]
        t.workouts.toggleDone(set.id, weightHint = 14.0, repsHint = 10)
        val after = active().exercises[0].sets[0]
        assertTrue(after.done)
        assertEquals(14.0, after.weightKg)
        assertEquals(10, after.reps)

        // Unticking keeps the values.
        t.workouts.toggleDone(set.id, weightHint = 99.0, repsHint = 99)
        val unticked = active().exercises[0].sets[0]
        assertFalse(unticked.done)
        assertEquals(14.0, unticked.weightKg)
    }

    @Test
    fun `ticking keeps values the user typed`() = runTest {
        t.workouts.start(program, 0)
        val set = active().exercises[0].sets[0]
        t.workouts.updateWeight(set.id, 16.0)
        t.workouts.toggleDone(set.id, weightHint = 14.0, repsHint = 10)
        val after = active().exercises[0].sets[0]
        assertEquals(16.0, after.weightKg)
        assertEquals(10, after.reps)
    }

    @Test
    fun `finishing with nothing logged keeps the workout`() = runTest {
        t.workouts.start(program, 0)
        assertEquals(WorkoutRepository.FinishResult.NOTHING_LOGGED, t.workouts.finish())
        assertNotNull(t.workouts.observeActive().first())
    }

    @Test
    fun `finishing keeps done sets and sets with a value, and drops empty exercises`() = runTest {
        t.workouts.start(program, 0)
        val exercises = active().exercises
        t.workouts.toggleDone(exercises[0].sets[0].id, 14.0, 10) // done
        t.workouts.updateReps(exercises[0].sets[1].id, 8) // value but not done
        t.workouts.updateWeight(exercises[1].sets[0].id, 20.0)
        t.workouts.updateWeight(exercises[1].sets[0].id, null) // typed, then cleared

        t.clock += 60 * 60_000
        assertEquals(WorkoutRepository.FinishResult.FINISHED, t.workouts.finish())

        assertNull(t.workouts.observeActive().first())
        val finished = t.workouts.observeFinished().first().single()
        assertEquals(1, finished.exercises.size)
        assertEquals(listOf(0, 1), finished.exercises[0].sets.map { it.setIndex })
        assertEquals(t.clock, finished.finishedAt)
    }

    @Test
    fun `last time follows the swapped exercise`() = runTest {
        // Workout 1: Flyes done as Pec deck.
        t.workouts.start(program, 0)
        var flyes = active().exercises[0]
        t.workouts.chooseExercise(flyes.id, "Flyes", "Ανοίγματα", "Pec deck")
        t.workouts.toggleDone(flyes.sets[0].id, 40.0, 12)
        t.workouts.finish()

        // Workout 2: plain Flyes.
        t.clock += 1000
        t.workouts.start(program, 0)
        flyes = active().exercises[0]
        t.workouts.toggleDone(flyes.sets[0].id, 14.0, 10)
        t.workouts.finish()

        assertEquals(40.0, t.workouts.lastTime("  PEC DECK ")!!.sets[0].weightKg)
        assertEquals(14.0, t.workouts.lastTime("Flyes")!!.sets[0].weightKg)
        assertNull(t.workouts.lastTime("Cable crossover"))

        val history = t.workouts.observeFinished().first()
        val swapped = history.last().exercises[0]
        assertEquals("Pec deck", swapped.performedName)
        assertNull(swapped.localName) // blank when an alternative was used
    }

    @Test
    fun `swapping back restores the planned exercise`() = runTest {
        t.workouts.start(program, 0)
        val flyes = active().exercises[0]
        t.workouts.chooseExercise(flyes.id, "Flyes", "Ανοίγματα", "Pec deck")
        t.workouts.chooseExercise(flyes.id, "Flyes", "Ανοίγματα", null)
        val after = active().exercises[0]
        assertEquals("Flyes", after.performedName)
        assertEquals("Ανοίγματα", after.localName)
        assertFalse(after.isSwapped)
    }

    @Test
    fun `history is newest first and delete removes a workout`() = runTest {
        repeat(2) { day ->
            t.clock += 1000
            t.workouts.start(program, day)
            t.workouts.toggleDone(active().exercises[0].sets[0].id, 10.0, 10)
            t.workouts.finish()
        }
        t.workouts.observeFinished().test {
            val list = awaitItem()
            assertEquals(listOf(1, 0), list.map { it.dayIndex })
            t.workouts.delete(list[0].id)
            assertEquals(listOf(0), awaitItem().map { it.dayIndex })
        }
    }

    @Test
    fun `last finished date per day and counts per program`() = runTest {
        t.workouts.start(program, 2)
        t.workouts.toggleDone(active().exercises[0].sets[0].id, 100.0, 10)
        t.workouts.finish()
        assertEquals(mapOf(2 to t.clock), t.workouts.observeLastFinishedPerDay(program.id).first())
        assertEquals(mapOf(program.id to 1), t.workouts.observeWorkoutCounts().first())
    }

    @Test
    fun `discard removes the workout in progress`() = runTest {
        t.workouts.start(program, 0)
        t.workouts.discard()
        assertNull(t.workouts.observeActive().first())
        assertTrue(t.workouts.observeFinished().first().isEmpty())
    }

    @Test
    fun `ticks on an extra are one history entry per day`() = runTest {
        val stretching = program.extras.indexOfFirst { it.title == "Stretching" }
        t.workouts.toggleExtraItem(program, stretching, "Pigeon stretch")
        t.clock += 60_000
        t.workouts.toggleExtraItem(program, stretching, "Butterfly stretch")
        assertEquals(setOf("pigeon stretch", "butterfly stretch"), t.workouts.observeExtraTicks(program.id, stretching).first())

        val entry = t.workouts.observeFinished().first().single()
        assertTrue(entry.isExtra)
        assertEquals("Stretching", entry.dayName)
        assertEquals(listOf("Pigeon stretch", "Butterfly stretch"), entry.exercises.map { it.performedName })
        assertEquals(t.clock, entry.finishedAt)
        // Extras are not workouts of a day and don't count as workouts.
        assertTrue(t.workouts.observeWorkoutCounts().first().isEmpty())
        assertTrue(t.workouts.observeLastFinishedPerDay(program.id).first().isEmpty())

        // Unticking removes the row, and the last one removes the entry.
        t.workouts.toggleExtraItem(program, stretching, "pigeon stretch ")
        assertEquals(setOf("butterfly stretch"), t.workouts.observeExtraTicks(program.id, stretching).first())
        t.workouts.toggleExtraItem(program, stretching, "Butterfly stretch")
        assertTrue(t.workouts.observeFinished().first().isEmpty())
    }

    @Test
    fun `ticks on an extra start fresh the next day and keep yesterday`() = runTest {
        t.workouts.toggleExtraItem(program, 0, "Plank")
        t.clock += 24 * 60 * 60_000L
        assertTrue(t.workouts.observeExtraTicks(program.id, 0).first().isEmpty())
        t.workouts.toggleExtraItem(program, 0, "Plank")
        assertEquals(2, t.workouts.observeFinished().first().size)
    }
}
