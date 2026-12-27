package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.caffeineDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "caffeine_preferences"
)

data class CaffeineSettings(
    val autoOffOnScreenOff: Boolean = true,
    val autoOffOnLowBattery: Boolean = true,
    val dimDisplayMode: Boolean = false,
    /**
     * Optional safety auto-off timeout in minutes.
     * 0 = Indefinite (keeps screen awake until toggled off again).
     */
    val timeoutMinutes: Int = 0,
)

class CaffeinePreferencesRepository(context: Context) {

    private val dataStore = context.applicationContext.caffeineDataStore

    val settingsFlow: Flow<CaffeineSettings> = dataStore.data.map { prefs ->
        CaffeineSettings(
            autoOffOnScreenOff = prefs[KEY_AUTO_OFF_SCREEN_OFF] ?: true,
            autoOffOnLowBattery = prefs[KEY_AUTO_OFF_LOW_BATTERY] ?: true,
            dimDisplayMode = prefs[KEY_DIM_DISPLAY_MODE] ?: false,
            timeoutMinutes = prefs[KEY_TIMEOUT_MINUTES] ?: 0,
        )
    }

    suspend fun getCurrentSettings(): CaffeineSettings = settingsFlow.first()

    suspend fun setAutoOffOnScreenOff(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_AUTO_OFF_SCREEN_OFF] = enabled }
    }

    suspend fun setAutoOffOnLowBattery(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_AUTO_OFF_LOW_BATTERY] = enabled }
    }

    suspend fun setDimDisplayMode(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_DIM_DISPLAY_MODE] = enabled }
    }

    suspend fun setTimeoutMinutes(minutes: Int) {
        dataStore.edit { prefs -> prefs[KEY_TIMEOUT_MINUTES] = minutes.coerceAtLeast(0) }
    }

    companion object {
        private val KEY_AUTO_OFF_SCREEN_OFF = booleanPreferencesKey("auto_off_on_screen_off")
        private val KEY_AUTO_OFF_LOW_BATTERY = booleanPreferencesKey("auto_off_on_low_battery")
        private val KEY_DIM_DISPLAY_MODE = booleanPreferencesKey("dim_display_mode")
        private val KEY_TIMEOUT_MINUTES = intPreferencesKey("timeout_minutes")
    }
}
