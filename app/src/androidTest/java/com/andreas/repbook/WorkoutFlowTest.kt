package com.andreas.repbook

import android.os.Build
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end check of the main flow on a real device or emulator:
 * start Day 1 → log 2 sets → swap exercise 2 → finish → it shows in History.
 *
 * Run with: ./gradlew connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class WorkoutFlowTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        // Start without a workout in progress.
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as RepbookApp
        runBlocking { app.container.workoutRepository.discard() }
    }

    @Test
    fun bundledProgramIsShown() {
        compose.waitUntil(5_000) { compose.onAllNodesWithText("3-Day Aesthetic Split").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Your programs").assertExists()
    }

    @Test
    fun logTwoSetsSwapAndFinish() {
        compose.waitUntil(5_000) { compose.onAllNodesWithText("3-Day Aesthetic Split").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("3-Day Aesthetic Split").performClick()
        compose.onNodeWithText("Στήθος · Τρικέφαλοι · Ώμοι").performClick()

        // Tick set 1 and set 2 of the first exercise (tick-to-fill uses the hints).
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Ανοίγματα").fetchSemanticsNodes().isNotEmpty() }
        doneToggle("Set 1").performClick()
        allowNotificationsIfAsked()
        compose.waitUntil(5_000) { compose.onAllNodes(hasContentDescription("Set 1,", substring = true) and hasContentDescription(", done", substring = true) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        doneToggle("Set 2").performClick()

        // Swap exercise 2 to an alternative.
        val list = compose.onNode(hasScrollToIndexAction()) // the workout list, not the text fields
        list.performScrollToNode(hasTestTag("swap-2"))
        compose.onNodeWithTag("swap-2").performClick()
        compose.onNodeWithText("Incline machine press").performClick()
        // The swap is saved to the database first, then shown.
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Using Incline machine press instead").fetchSemanticsNodes().isNotEmpty() }

        // Finish and land on History.
        list.performScrollToNode(hasText("Finish workout"))
        compose.onNodeWithText("Finish workout").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Workout saved.", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText("Day 1 · Chest · Triceps · Shoulders").onFirst().assertExists()
    }

    /**
     * The first rest timer asks for notification permission (Android 13+). Tap "Allow" on the
     * system dialog if it shows up. Tapping it like a user works on every phone; granting the
     * permission from the test is refused on some (OnePlus, Oppo, Xiaomi).
     */
    private fun allowNotificationsIfAsked() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val allowButton = By.res(Pattern.compile(".*:id/permission_allow_button"))
        device.wait(Until.findObject(allowButton), 5_000)?.click()
    }

    /** The done toggle of the first exercise's set with this label ("Set 1"). */
    private fun doneToggle(label: String) =
        compose.onAllNodes(hasContentDescription("$label,", substring = true) and hasClickAction()).onFirst()
}
