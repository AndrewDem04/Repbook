package com.example.repbook.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.repbook.AppContainer
import com.example.repbook.RepbookApp
import com.example.repbook.core.data.SettingsRepository
import com.example.repbook.core.data.ThemeSetting
import com.example.repbook.core.data.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AppUiState(
    val theme: ThemeSetting = ThemeSetting.SYSTEM,
    val workoutInProgress: Boolean = false,
)

/** App-wide state: the theme and whether the Train tab should say "Workout". */
class AppViewModel(settings: SettingsRepository, workouts: WorkoutRepository) : ViewModel() {
    val uiState: StateFlow<AppUiState> =
        combine(settings.settings, workouts.observeActive()) { s, active ->
            AppUiState(theme = s.theme, workoutInProgress = active != null)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppUiState())
}

/**
 * Creates a ViewModel with the app's repositories. Example:
 * `val viewModel = appViewModel { ProgramsViewModel(it.programRepository, it.workoutRepository) }`
 */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline create: (AppContainer) -> VM): VM {
    val container = (LocalContext.current.applicationContext as RepbookApp).container
    return viewModel { create(container) }
}
