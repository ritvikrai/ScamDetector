package com.scamdetector.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.scamdetector.domain.model.SensitivityLevel
import com.scamdetector.domain.model.UserPreferences
import com.scamdetector.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "scam_detector_prefs")

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : PreferencesRepository {
    
    private object Keys {
        val SERVICE_ENABLED = booleanPreferencesKey("service_enabled")
        val SENSITIVITY_LEVEL = stringPreferencesKey("sensitivity_level")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
        val CUSTOM_TRIGGER_WORDS = stringSetPreferencesKey("custom_trigger_words")
    }
    
    override val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            isServiceEnabled = prefs[Keys.SERVICE_ENABLED] ?: false,
            sensitivityLevel = prefs[Keys.SENSITIVITY_LEVEL]?.let { 
                SensitivityLevel.valueOf(it) 
            } ?: SensitivityLevel.BALANCED,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: false,
            customTriggerWords = prefs[Keys.CUSTOM_TRIGGER_WORDS]?.toList() ?: emptyList()
        )
    }
    
    override suspend fun setServiceEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SERVICE_ENABLED] = enabled
        }
    }
    
    override suspend fun setSensitivityLevel(level: SensitivityLevel) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SENSITIVITY_LEVEL] = level.name
        }
    }
    
    override suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.VIBRATION_ENABLED] = enabled
        }
    }
    
    override suspend fun setAutoStartOnBoot(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_START_ON_BOOT] = enabled
        }
    }
    
    override suspend fun addCustomTriggerWord(word: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_TRIGGER_WORDS] ?: emptySet()
            prefs[Keys.CUSTOM_TRIGGER_WORDS] = current + word.lowercase().trim()
        }
    }
    
    override suspend fun removeCustomTriggerWord(word: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_TRIGGER_WORDS] ?: emptySet()
            prefs[Keys.CUSTOM_TRIGGER_WORDS] = current - word.lowercase().trim()
        }
    }
}
