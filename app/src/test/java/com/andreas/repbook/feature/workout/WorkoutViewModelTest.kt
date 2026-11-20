package com.andreas.repbook.feature.workout

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.andreas.repbook.core.data.ProgramRepository
import com.andreas.repbook.core.data.SettingsRepository
import com.andreas.repbook.core.data.TestDatabase
import com.andreas.repbook.core.timer.RestAlarm
import com.andreas.repbook.core.timer.RestTimer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutViewModelTest {

    @get:Rule val tmp = TemporaryFolder()

    private lateinit var t: TestDatabase
    private lateinit var viewModel: WorkoutViewModel

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        t = TestDatabase()
        t.programs.syncBundled()
        t.workouts.start(t.programs.getProgram(ProgramRepository.BUNDLED_PROGRAM_ID)!!, 0)

        val settings = SettingsRepository(
            PreferenceDataStoreFactory.create(produceFile = { tmp.newFile("settings.preferences_pb") }),
        )
        val restTimer = RestTimer(settings, RestAlarm(ApplicationProvider.getApplicationContext()), now = { 0L })
        viewModel = WorkoutViewModel(t.workouts, t.programs, settings, restTimer)
    }

    @After
    fun tearDown() {
        t.close()
        Dispatchers.resetMain()
    }

    /** Waits until the state matches [condition]; the database answers asynchronously. */
    private suspend fun ReceiveTurbine<WorkoutUiState>.awaitUntil(condition: (WorkoutUiState) -> Boolean): WorkoutUiState {
        while (true) {
            val state = awaitItem()
            if (condition(state)) return state
        }
    }

    @Test
    fun `shows the day with group, alternatives and hints`() = runTest {
        viewModel.uiState.test {
            val workout = awaitUntil { it.workout != null }.workout!!
            assertEquals("Στήθος · Τρικέφαλοι · Ώμοι", workout.title)
            assertEquals(0 to 25, workout.doneSets to workout.totalSets)
            val flyes = workout.exercises[0]
            assertEquals("Ανοίγματα", flyes.title)
            assertEquals("Flyes", flyes.subtitle)
            assertEquals("Chest", flyes.group)
            assertEquals(listOf("Pec deck", "Cable crossover", "Flat DB flyes"), flyes.alternatives)
            assertEquals(10, flyes.sets[0].repsHint) // no history: low end of the target
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `ticking a set fills it, counts progress and starts the rest timer`() = runTest {
        viewModel.uiState.test {
            val flyes = awaitUntil { it.workout != null }.workout!!.exercises[0]
            viewModel.onToggleDone(flyes.sets[0], flyes)

            val state = awaitUntil { it.workout!!.doneSets == 1 && it.restEndsAt != null }
            assertEquals(10, state.workout!!.exercises[0].sets[0].reps)
            assertEquals(90_000L, state.restEndsAt) // flyes rest 90 s, clock at 0
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `finishing with nothing logged shows the message`() = runTest {
        viewModel.uiState.test {
            awaitUntil { it.workout != null }
            var finished = false
            viewModel.onFinish { finished = true }
            assertTrue(awaitUntil { it.showNothingLogged }.showNothingLogged)
            assertEquals(false, finished)
            assertNotNull(t.workouts.observeActive())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
