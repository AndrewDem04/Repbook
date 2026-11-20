package com.example.repbook.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack

/** The three tabs of the bottom bar. */
enum class Tab { Train, History, Settings }

/**
 * Where the user is: the selected tab, and one back stack per tab.
 * Screens never touch the back stacks directly; they call the functions below.
 */
class Navigator(
    private val selectedTab: MutableState<Tab>,
    private val stacks: Map<Tab, NavBackStack<NavKey>>,
) {
    var currentTab: Tab by selectedTab

    val currentStack: NavBackStack<NavKey> get() = stacks.getValue(currentTab)

    private val trainStack get() = stacks.getValue(Tab.Train)

    fun open(key: NavKey) {
        currentStack.add(key)
    }

    /** Back gesture or back link. On the first screen of another tab, back goes to Train. */
    fun back() {
        if (currentStack.size > 1) currentStack.removeAt(currentStack.lastIndex)
        else if (currentTab != Tab.Train) currentTab = Tab.Train
    }

    fun canGoBack(): Boolean = currentStack.size > 1 || currentTab != Tab.Train

    /** Tapping a tab. The Train tab opens the workout when one is in progress. */
    fun selectTab(tab: Tab, workoutInProgress: Boolean) {
        when (tab) {
            Tab.Train -> if (workoutInProgress) openWorkout() else currentTab = Tab.Train
            Tab.History -> {
                stacks.getValue(Tab.History).resetTo(HistoryKey())
                currentTab = Tab.History
            }
            Tab.Settings -> currentTab = Tab.Settings
        }
    }

    fun openWorkout() {
        currentTab = Tab.Train
        if (trainStack.lastOrNull() != WorkoutKey) {
            trainStack.remove(WorkoutKey)
            trainStack.add(WorkoutKey)
        }
    }

    /** Opens a program in the Train tab, e.g. right after it was added. */
    fun openProgram(programId: String) {
        trainStack.resetTo(ProgramsKey, ProgramKey(programId))
        currentTab = Tab.Train
    }

    /** From the workout band: go to the workout's program. */
    fun leaveWorkoutToProgram(programId: String) {
        trainStack.remove(WorkoutKey)
        if (trainStack.lastOrNull() != ProgramKey(programId)) trainStack.add(ProgramKey(programId))
    }

    /** After discarding a workout or deleting a program. */
    fun backToPrograms() {
        trainStack.resetTo(ProgramsKey)
        currentTab = Tab.Train
    }

    /** After finishing a workout: History with the "Workout saved" banner. */
    fun showSavedWorkout() {
        trainStack.remove(WorkoutKey)
        stacks.getValue(Tab.History).resetTo(HistoryKey(justSaved = true))
        currentTab = Tab.History
    }

    private fun NavBackStack<NavKey>.resetTo(vararg keys: NavKey) {
        clear()
        addAll(keys)
    }
}

/** Creates the [Navigator]; its state survives rotation and the app being killed. */
@Composable
fun rememberNavigator(): Navigator {
    val tab = rememberSaveable { mutableStateOf(Tab.Train) }
    val train = rememberNavBackStack(ProgramsKey)
    val history = rememberNavBackStack(HistoryKey())
    val settings = rememberNavBackStack(SettingsKey)
    return remember(tab, train, history, settings) {
        Navigator(tab, mapOf(Tab.Train to train, Tab.History to history, Tab.Settings to settings))
    }
}
