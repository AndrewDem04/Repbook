package com.andreas.repbook

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.andreas.repbook.core.backup.BackupService
import com.andreas.repbook.core.data.ProgramRepository
import com.andreas.repbook.core.data.SettingsRepository
import com.andreas.repbook.core.data.WorkoutRepository
import com.andreas.repbook.core.database.RepbookDatabase
import com.andreas.repbook.core.timer.RestAlarm
import com.andreas.repbook.core.timer.RestTimer

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/**
 * Creates the app's long-lived objects once and hands them out.
 * This is the whole "dependency injection" of the app: plain constructors, no framework.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: RepbookDatabase = RepbookDatabase.create(appContext)

    val programRepository = ProgramRepository(
        dao = database.programDao(),
        readAsset = { path -> appContext.assets.open(path).bufferedReader().use { it.readText() } },
    )

    val workoutRepository = WorkoutRepository(database)

    val settingsRepository = SettingsRepository(appContext.settingsDataStore)

    val restTimer = RestTimer(settingsRepository, RestAlarm(appContext))

    val backupService = BackupService(
        programRepository = programRepository,
        workoutRepository = workoutRepository,
        appVersionName = BuildConfig.VERSION_NAME,
    )
}
