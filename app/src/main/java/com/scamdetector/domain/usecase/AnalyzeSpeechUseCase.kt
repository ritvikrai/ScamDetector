package com.scamdetector.domain.usecase

import com.scamdetector.domain.model.AnalysisResult
import com.scamdetector.domain.model.DetectedTrigger
import com.scamdetector.domain.model.RiskLevel
import com.scamdetector.domain.model.SensitivityLevel
import com.scamdetector.domain.model.TriggerCategory
import com.scamdetector.domain.model.TriggerPattern
import com.scamdetector.domain.repository.TriggerRepository
import javax.inject.Inject

/**
 * Use case for analyzing transcribed speech for scam indicators.
 * Implements semantic pattern matching with weighted scoring.
 */
class AnalyzeSpeechUseCase @Inject constructor(
    private val triggerRepository: TriggerRepository
) {
    // Accumulated context for better detection over time
    private val recentTriggers = mutableListOf<DetectedTrigger>()
    private var accumulatedConfidence = 0.0f
    private val transcriptBuffer = StringBuilder()
    
    // Compound indicators that increase risk when appearing together
    private val compoundIndicators = listOf(
        listOf("don't tell", "anyone"),
        listOf("keep", "secret"),
        listOf("don't hang up"),
        listOf("stay on the line"),
        listOf("send", "today"),
        listOf("need", "immediately"),
        listOf("pay", "gift card"),
        listOf("owe", "money"),
        listOf("account", "compromised"),
        listOf("suspicious", "activity"),
        listOf("act", "now"),
        listOf("limited", "time")
    )
    
    /**
     * Analyze the given text for scam indicators.
     *
     * @param text The transcribed speech text
     * @param sensitivity The current sensitivity setting
     * @return Analysis result with detection status and details
     */
    fun analyze(text: String, sensitivity: SensitivityLevel = SensitivityLevel.BALANCED): AnalysisResult {
        val normalizedText = text.lowercase().trim()
        val detectedTriggers = mutableListOf<DetectedTrigger>()
        var confidence = 0.0f
        
        // Add to transcript buffer for context
        transcriptBuffer.append(text).append(" ")
        if (transcriptBuffer.length > 1000) {
            transcriptBuffer.delete(0, transcriptBuffer.length - 500)
        }
        
        // Get all triggers and check against text
        val triggers = triggerRepository.getPrimaryTriggers()
        
        triggers.forEach { pattern ->
            pattern.phrases.forEach { phrase ->
                if (normalizedText.contains(phrase.lowercase())) {
                    val context = extractContext(normalizedText, phrase)
                    detectedTriggers.add(
                        DetectedTrigger(
                            pattern = pattern,
                            matchedPhrase = phrase,
                            context = context
                        )
                    )
                    confidence += pattern.weight
                }
            }
        }
        
        // Check compound indicators
        compoundIndicators.forEach { phrases ->
            if (phrases.all { normalizedText.contains(it) }) {
                confidence += 0.3f
            }
        }
        
        // Apply accumulated context
        if (detectedTriggers.isNotEmpty() || confidence > 0) {
            recentTriggers.addAll(detectedTriggers)
            accumulatedConfidence += confidence * 0.3f
        }
        
        // Decay accumulated confidence
        accumulatedConfidence *= 0.95f
        
        // Keep only recent triggers
        if (recentTriggers.size > 10) {
            recentTriggers.subList(0, recentTriggers.size - 10).clear()
        }
        
        val totalConfidence = minOf(confidence + accumulatedConfidence, 2.0f)
        
        // Determine if scam detected based on sensitivity
        val hasPrimaryTrigger = detectedTriggers.any { 
            it.pattern.category in listOf(
                TriggerCategory.URGENCY,
                TriggerCategory.FINANCIAL
            ) && it.pattern.weight >= 1.0f
        }
        
        val isScamDetected = hasPrimaryTrigger || totalConfidence >= sensitivity.threshold
        
        val riskLevel = calculateRiskLevel(totalConfidence, detectedTriggers)
        
        return AnalysisResult(
            isScamDetected = isScamDetected,
            confidence = totalConfidence,
            riskLevel = riskLevel,
            detectedTriggers = detectedTriggers.distinctBy { it.pattern.id },
            transcript = transcriptBuffer.toString()
        )
    }
    
    private fun extractContext(text: String, phrase: String): String {
        val index = text.indexOf(phrase.lowercase())
        if (index < 0) return ""
        
        val start = maxOf(0, index - 30)
        val end = minOf(text.length, index + phrase.length + 30)
        return "..." + text.substring(start, end) + "..."
    }
    
    private fun calculateRiskLevel(confidence: Float, triggers: List<DetectedTrigger>): RiskLevel {
        val hasCriticalTrigger = triggers.any { 
            it.pattern.weight >= 1.0f && 
            it.pattern.category in listOf(TriggerCategory.FINANCIAL, TriggerCategory.THREAT)
        }
        
        return when {
            confidence >= 1.5f || (hasCriticalTrigger && triggers.size >= 2) -> RiskLevel.CRITICAL
            confidence >= 1.0f || hasCriticalTrigger -> RiskLevel.HIGH
            confidence >= 0.5f -> RiskLevel.MEDIUM
            confidence > 0 -> RiskLevel.LOW
            else -> RiskLevel.NONE
        }
    }
    
    /**
     * Reset analysis state (e.g., after showing an alert).
     */
    fun reset() {
        recentTriggers.clear()
        accumulatedConfidence = 0.0f
        transcriptBuffer.clear()
    }
    
    /**
     * Get the current transcript buffer.
     */
    fun getTranscript(): String = transcriptBuffer.toString()
}
