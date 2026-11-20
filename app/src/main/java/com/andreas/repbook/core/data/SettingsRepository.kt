package com.andreas.repbook.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeSetting { SYSTEM, LIGHT, DARK }

data class Settings(
    val keepScreenOn: Boolean = true,
    val theme: ThemeSetting = ThemeSetting.SYSTEM,
    /** When the rest timer ends (epoch ms), or null when no timer is shown. */
    val restTimerEndsAt: Long? = null,
    val askedForNotifications: Boolean = false,
)

/** Small preferences stored with DataStore. The rest timer lives here so it survives the app being killed. */
class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    val settings: Flow<Settings> = dataStore.data.map { prefs ->
        Settings(
            keepScreenOn = prefs[KEEP_SCREEN_ON] ?: true,
            theme = prefs[THEME]?.let { name -> ThemeSetting.entries.find { it.name == name } } ?: ThemeSetting.SYSTEM,
            restTimerEndsAt = prefs[REST_ENDS_AT],
            askedForNotifications = prefs[ASKED_NOTIFICATIONS] ?: false,
        )
    }

    suspend fun setKeepScreenOn(on: Boolean) = dataStore.edit { it[KEEP_SCREEN_ON] = on }

    suspend fun setTheme(theme: ThemeSetting) = dataStore.edit { it[THEME] = theme.name }

    suspend fun setRestTimerEndsAt(endsAt: Long?) = dataStore.edit {
        if (endsAt == null) it.remove(REST_ENDS_AT) else it[REST_ENDS_AT] = endsAt
    }

    suspend fun setAskedForNotifications() = dataStore.edit { it[ASKED_NOTIFICATIONS] = true }

    private companion object {
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val THEME = stringPreferencesKey("theme")
        val REST_ENDS_AT = longPreferencesKey("rest_timer_ends_at")
        val ASKED_NOTIFICATIONS = booleanPreferencesKey("asked_for_notifications")
    }
}
