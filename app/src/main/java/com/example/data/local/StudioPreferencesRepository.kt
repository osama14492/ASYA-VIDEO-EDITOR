package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ExportSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore by preferencesDataStore(name = "asya_studio_prefs")

class StudioPreferencesRepository(private val context: Context) {
    private object Keys {
        val DEFAULT_RESOLUTION = stringPreferencesKey("default_resolution")
        val DEFAULT_FPS = intPreferencesKey("default_fps")
        val USE_HEVC = booleanPreferencesKey("use_hevc")
        val SHOW_SAFE_GUIDES = booleanPreferencesKey("show_safe_guides")
        val HAS_SEEDED_STARTER = booleanPreferencesKey("has_seeded_starter")
    }

    val exportSettings: Flow<ExportSettings> = context.studioDataStore.data.map { prefs ->
        ExportSettings(
            resolutionLabel = prefs[Keys.DEFAULT_RESOLUTION] ?: "1080p",
            fps = prefs[Keys.DEFAULT_FPS] ?: 30,
            useHevc = prefs[Keys.USE_HEVC] ?: false
        )
    }

    val showSafeGuides: Flow<Boolean> = context.studioDataStore.data.map { prefs ->
        prefs[Keys.SHOW_SAFE_GUIDES] ?: true
    }

    val hasSeededStarter: Flow<Boolean> = context.studioDataStore.data.map { prefs ->
        prefs[Keys.HAS_SEEDED_STARTER] ?: false
    }

    suspend fun updateExportSettings(resolutionLabel: String, fps: Int, useHevc: Boolean) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_RESOLUTION] = resolutionLabel
            prefs[Keys.DEFAULT_FPS] = fps
            prefs[Keys.USE_HEVC] = useHevc
        }
    }

    suspend fun setShowSafeGuides(enabled: Boolean) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.SHOW_SAFE_GUIDES] = enabled
        }
    }

    suspend fun markStarterSeeded() {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEDED_STARTER] = true
        }
    }
}
