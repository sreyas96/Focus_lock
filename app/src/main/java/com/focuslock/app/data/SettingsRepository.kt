package com.focuslock.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

// Single DataStore for the whole app, stored in a file called "focuslock_settings".
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "focuslock_settings")

private val SETTINGS_KEY = stringPreferencesKey("settings_json")

class SettingsRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    // A live stream of the current settings. Reloads automatically when saved.
    val settingsFlow: Flow<FocusLockSettings> = context.dataStore.data.map { prefs ->
        val raw = prefs[SETTINGS_KEY]
        if (raw.isNullOrBlank()) {
            FocusLockSettings()
        } else {
            try {
                json.decodeFromString<FocusLockSettings>(raw)
            } catch (e: Exception) {
                FocusLockSettings() // fall back to defaults if the saved data is bad
            }
        }
    }

    // Save the whole settings object.
    suspend fun save(settings: FocusLockSettings) {
        context.dataStore.edit { prefs ->
            prefs[SETTINGS_KEY] = json.encodeToString(settings)
        }
    }
}
