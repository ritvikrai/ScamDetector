package com.scamdetector.domain.repository

import com.scamdetector.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

/**
 * Repository for user preferences.
 */
interface PreferencesRepository {
    
    /**
     * Observe user preferences changes.
     */
    val preferences: Flow<UserPreferences>
    
    /**
     * Update service enabled state.
     */
    suspend fun setServiceEnabled(enabled: Boolean)
    
    /**
     * Update sensitivity level.
     */
    suspend fun setSensitivityLevel(level: com.scamdetector.domain.model.SensitivityLevel)
    
    /**
     * Update vibration setting.
     */
    suspend fun setVibrationEnabled(enabled: Boolean)
    
    /**
     * Update auto-start on boot setting.
     */
    suspend fun setAutoStartOnBoot(enabled: Boolean)
    
    /**
     * Add custom trigger word.
     */
    suspend fun addCustomTriggerWord(word: String)
    
    /**
     * Remove custom trigger word.
     */
    suspend fun removeCustomTriggerWord(word: String)
}
