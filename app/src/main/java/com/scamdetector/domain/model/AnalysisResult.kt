package com.scamdetector.domain.model

/**
 * Result of analyzing speech for scam indicators.
 */
data class AnalysisResult(
    val isScamDetected: Boolean,
    val confidence: Float,
    val riskLevel: RiskLevel,
    val detectedTriggers: List<DetectedTrigger>,
    val transcript: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class DetectedTrigger(
    val pattern: TriggerPattern,
    val matchedPhrase: String,
    val context: String
)

enum class RiskLevel(val displayName: String, val color: Long) {
    NONE("Safe", 0xFF4CAF50),
    LOW("Low Risk", 0xFFFFC107),
    MEDIUM("Medium Risk", 0xFFFF9800),
    HIGH("High Risk", 0xFFFF5722),
    CRITICAL("Critical", 0xFFD32F2F)
}
