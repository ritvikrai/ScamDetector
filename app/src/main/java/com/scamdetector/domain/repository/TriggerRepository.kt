package com.scamdetector.domain.repository

import com.scamdetector.domain.model.TriggerPattern
import kotlinx.coroutines.flow.Flow

/**
 * Repository for managing scam trigger patterns.
 */
interface TriggerRepository {
    
    /**
     * Get all trigger patterns including built-in and custom.
     */
    fun getAllTriggers(): Flow<List<TriggerPattern>>
    
    /**
     * Get only the primary (high-priority) triggers.
     */
    fun getPrimaryTriggers(): List<TriggerPattern>
    
    /**
     * Add a custom trigger pattern.
     */
    suspend fun addCustomTrigger(pattern: TriggerPattern)
    
    /**
     * Remove a custom trigger pattern.
     */
    suspend fun removeCustomTrigger(patternId: String)
}
