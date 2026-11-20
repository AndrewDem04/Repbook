package com.andreas.repbook

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.andreas.repbook.core.designsystem.RepbookTheme
import com.andreas.repbook.core.designsystem.isDark
import com.andreas.repbook.navigation.AppViewModel
import com.andreas.repbook.navigation.RepbookNavigation
import com.andreas.repbook.navigation.appViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appViewModel = appViewModel { AppViewModel(it.settingsRepository, it.workoutRepository) }
            val state by appViewModel.uiState.collectAsStateWithLifecycle()

            // Status bar icons follow the app's theme setting, not only the phone's.
            val dark = state.theme.isDark()
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            RepbookTheme(theme = state.theme) {
                RepbookNavigation(workoutInProgress = state.workoutInProgress)
            }
        }
    }
}
