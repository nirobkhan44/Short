package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EditorSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "techno_clip_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val EXPORT_QUALITY = intPreferencesKey("export_quality")
        val EXPORT_FPS = intPreferencesKey("export_fps")
        val OUTRO_DURATION = floatPreferencesKey("outro_duration")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val settingsFlow: Flow<EditorSettings> = context.settingsDataStore.data.map { prefs ->
        EditorSettings(
            exportQuality = prefs[Keys.EXPORT_QUALITY] ?: 1080,
            exportFps = prefs[Keys.EXPORT_FPS] ?: 30,
            outroDuration = prefs[Keys.OUTRO_DURATION] ?: 3.0f,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
        )
    }

    suspend fun saveSettings(settings: EditorSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.EXPORT_QUALITY] = settings.exportQuality
            prefs[Keys.EXPORT_FPS] = settings.exportFps
            prefs[Keys.OUTRO_DURATION] = settings.outroDuration
            prefs[Keys.DARK_THEME] = settings.darkTheme
        }
    }
}
