package com.andreas.repbook.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/*
 * Every screen in the app, as a type-safe navigation key.
 * A key holds what the screen needs to load itself (usually an id).
 */

// Train tab
@Serializable data object ProgramsKey : NavKey

@Serializable data class ProgramKey(val programId: String) : NavKey

@Serializable data class ExtraKey(val programId: String, val extraIndex: Int) : NavKey

/** There is at most one workout in progress, so it needs no id. */
@Serializable data object WorkoutKey : NavKey

@Serializable data object AddProgramKey : NavKey

// History tab
@Serializable data class HistoryKey(val justSaved: Boolean = false) : NavKey

// Settings tab
@Serializable data object SettingsKey : NavKey

@Serializable data object BackupKey : NavKey

@Serializable data object ImportBackupKey : NavKey
