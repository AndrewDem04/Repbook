package com.example.repbook.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.repbook.R
import com.example.repbook.core.designsystem.RepbookTheme
import com.example.repbook.feature.backup.BackupRoute
import com.example.repbook.feature.backup.ImportBackupRoute
import com.example.repbook.feature.extras.ExtraRoute
import com.example.repbook.feature.history.HistoryRoute
import com.example.repbook.feature.importprogram.AddProgramRoute
import com.example.repbook.feature.programs.ProgramRoute
import com.example.repbook.feature.programs.ProgramsRoute
import com.example.repbook.feature.settings.SettingsRoute
import com.example.repbook.feature.workout.WorkoutRoute

/** The whole app UI: the current tab's screen, with the bottom bar below it. */
@Composable
fun RepbookNavigation(workoutInProgress: Boolean, navigator: Navigator = rememberNavigator()) {
    Scaffold(
        containerColor = RepbookTheme.colors.background,
        // Screens handle the status bar themselves (the workout band draws under it).
        contentWindowInsets = WindowInsets(0),
        bottomBar = { BottomBar(navigator, workoutInProgress) },
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
        ) {
            // On the first screen of History or Settings, back returns to Train.
            BackHandler(enabled = navigator.currentStack.size == 1 && navigator.currentTab != Tab.Train) {
                navigator.back()
            }
            // Each tab gets its own NavDisplay, so its screens keep their own state.
            key(navigator.currentTab) {
                NavDisplay(
                    backStack = navigator.currentStack,
                    onBack = { navigator.back() },
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                    entryProvider = entryProvider {
                        entry<ProgramsKey> {
                            ProgramsRoute(
                                onOpenProgram = { navigator.open(ProgramKey(it)) },
                                onResume = navigator::openWorkout,
                                onAddProgram = { navigator.open(AddProgramKey) },
                            )
                        }
                        entry<ProgramKey> { key ->
                            ProgramRoute(
                                programId = key.programId,
                                onBack = navigator::back,
                                onOpenWorkout = navigator::openWorkout,
                                onOpenExtra = { navigator.open(ExtraKey(key.programId, it)) },
                                onDeleted = navigator::backToPrograms,
                            )
                        }
                        entry<ExtraKey> { key -> ExtraRoute(key.programId, key.extraIndex, onBack = navigator::back) }
                        entry<WorkoutKey> {
                            WorkoutRoute(
                                onBackToProgram = navigator::leaveWorkoutToProgram,
                                onFinished = navigator::showSavedWorkout,
                                onDiscarded = navigator::backToPrograms,
                            )
                        }
                        entry<AddProgramKey> { AddProgramRoute(onBack = navigator::back, onAdded = navigator::openProgram) }
                        entry<HistoryKey> { key -> HistoryRoute(justSaved = key.justSaved) }
                        entry<SettingsKey> {
                            SettingsRoute(
                                onAddProgram = { navigator.open(AddProgramKey) },
                                onBackup = { navigator.open(BackupKey) },
                                onImportBackup = { navigator.open(ImportBackupKey) },
                            )
                        }
                        entry<BackupKey> { BackupRoute(onBack = navigator::back) }
                        entry<ImportBackupKey> { ImportBackupRoute(onBack = navigator::back) }
                    },
                )
            }
        }
    }
}

@Composable
private fun BottomBar(navigator: Navigator, workoutInProgress: Boolean) {
    val colors = RepbookTheme.colors
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = colors.accent,
        selectedTextColor = colors.text,
        unselectedIconColor = colors.muted,
        unselectedTextColor = colors.muted,
        indicatorColor = colors.chip,
    )

    val tabs = listOf(
        Triple(Tab.Train, stringResource(if (workoutInProgress) R.string.tab_workout else R.string.tab_train), Icons.Outlined.FitnessCenter),
        Triple(Tab.History, stringResource(R.string.tab_history), Icons.Outlined.BarChart),
        Triple(Tab.Settings, stringResource(R.string.tab_settings), Icons.Outlined.Settings),
    )
    Box {
        NavigationBar(containerColor = colors.card) {
            tabs.forEach { (tab, label, icon) ->
                NavigationBarItem(
                    selected = navigator.currentTab == tab,
                    onClick = { navigator.selectTab(tab, workoutInProgress) },
                    icon = { Icon(icon, contentDescription = null) },
                    label = { Text(label, style = RepbookTheme.type.label) },
                    colors = itemColors,
                )
            }
        }
        HorizontalDivider(color = colors.line)
    }
}
