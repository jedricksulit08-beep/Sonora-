package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.EqualizerPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sonoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonora_prefs")

class PreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.sonoraDataStore

    private object Keys {
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode_enabled")
        val EQUALIZER_PRESET = stringPreferencesKey("equalizer_preset")
        val HIGH_QUALITY_STREAM = booleanPreferencesKey("high_quality_stream")
    }

    val offlineModeFlow: Flow<Boolean> = dataStore.data.map { it[Keys.OFFLINE_MODE] ?: false }
    val equalizerPresetFlow: Flow<EqualizerPreset> = dataStore.data.map { prefs ->
        val raw = prefs[Keys.EQUALIZER_PRESET]
        EqualizerPreset.entries.firstOrNull { it.name == raw } ?: EqualizerPreset.WARM_STUDIO
    }
    val highQualityStreamFlow: Flow<Boolean> = dataStore.data.map { it[Keys.HIGH_QUALITY_STREAM] ?: true }

    suspend fun setOfflineMode(enabled: Boolean) {
        dataStore.edit { it[Keys.OFFLINE_MODE] = enabled }
    }

    suspend fun setEqualizerPreset(preset: EqualizerPreset) {
        dataStore.edit { it[Keys.EQUALIZER_PRESET] = preset.name }
    }

    suspend fun setHighQualityStream(enabled: Boolean) {
        dataStore.edit { it[Keys.HIGH_QUALITY_STREAM] = enabled }
    }
}
