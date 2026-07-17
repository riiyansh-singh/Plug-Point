package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "plugpoint_preferences")

class PreferencesManager(private val context: Context) {

    companion object {
        private val DARK_MODE_KEY = booleanPreferencesKey("dark_mode")
        private val BATTERY_OPTIMIZATION_EXEMPT_KEY = booleanPreferencesKey("battery_optimization_exempt")
        private val PLAYGROUND_MODE_KEY = booleanPreferencesKey("playground_mode")
        private val PLAYGROUND_CHARGING_KEY = booleanPreferencesKey("playground_charging")
        private val STREAK_COUNT_KEY = intPreferencesKey("streak_count")
        private val LAST_CHARGING_DAY_KEY = stringPreferencesKey("last_charging_day")
        private val THEME_PRESET_KEY = stringPreferencesKey("theme_preset")
    }

    val themePreset: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[THEME_PRESET_KEY] ?: "pastel_lavender"
    }

    suspend fun setThemePreset(preset: String) {
        context.dataStore.edit { preferences ->
            preferences[THEME_PRESET_KEY] = preset
        }
    }

    val isDarkMode: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[DARK_MODE_KEY] ?: true // default to dark theme as requested
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[DARK_MODE_KEY] = enabled
        }
    }

    val isBatteryOptimizationExempt: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[BATTERY_OPTIMIZATION_EXEMPT_KEY] ?: false
    }

    suspend fun setBatteryOptimizationExempt(exempt: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[BATTERY_OPTIMIZATION_EXEMPT_KEY] = exempt
        }
    }

    val isPlaygroundMode: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PLAYGROUND_MODE_KEY] ?: false
    }

    suspend fun setPlaygroundMode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PLAYGROUND_MODE_KEY] = enabled
        }
    }

    val isPlaygroundCharging: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PLAYGROUND_CHARGING_KEY] ?: false
    }

    suspend fun setPlaygroundCharging(charging: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PLAYGROUND_CHARGING_KEY] = charging
        }
    }

    val streakCount: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[STREAK_COUNT_KEY] ?: 0
    }

    suspend fun incrementStreak(currentDay: String) {
        context.dataStore.edit { preferences ->
            val lastDay = preferences[LAST_CHARGING_DAY_KEY] ?: ""
            if (lastDay != currentDay) {
                val currentStreak = preferences[STREAK_COUNT_KEY] ?: 0
                // If it was charged yesterday, increment; if missed, reset or set to 1
                // For simplicity, if it's a new day, we increment or start at 1
                preferences[STREAK_COUNT_KEY] = currentStreak + 1
                preferences[LAST_CHARGING_DAY_KEY] = currentDay
            }
        }
    }

    suspend fun resetStreak() {
        context.dataStore.edit { preferences ->
            preferences[STREAK_COUNT_KEY] = 0
            preferences[LAST_CHARGING_DAY_KEY] = ""
        }
    }
}
