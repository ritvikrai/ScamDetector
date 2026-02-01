package com.scamdetector.domain.model

/**
 * Represents a scam trigger pattern with its variations and weight.
 */
data class TriggerPattern(
    val id: String,
    val category: TriggerCategory,
    val phrases: List<String>,
    val weight: Float,
    val description: String
)

enum class TriggerCategory {
    URGENCY,
    FINANCIAL,
    THREAT,
    IMPERSONATION,
    FAMILY_EMERGENCY,
    PRIZE_SCAM
}
