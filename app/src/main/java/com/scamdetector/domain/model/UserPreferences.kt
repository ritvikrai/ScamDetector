package com.scamdetector.domain.model

/**
 * User preferences for the scam detector.
 */
data class UserPreferences(
    val isServiceEnabled: Boolean = false,
    val sensitivityLevel: SensitivityLevel = SensitivityLevel.BALANCED,
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val autoStartOnBoot: Boolean = false,
    val customTriggerWords: List<String> = emptyList()
)

enum class SensitivityLevel(val threshold: Float, val displayName: String) {
    LOW(1.2f, "Low - Fewer alerts"),
    BALANCED(0.8f, "Balanced"),
    HIGH(0.5f, "High - More alerts"),
    MAXIMUM(0.3f, "Maximum - Alert on any trigger")
}
