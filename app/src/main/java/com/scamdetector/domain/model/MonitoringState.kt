package com.scamdetector.domain.model

/**
 * Represents the current state of the monitoring service.
 */
data class MonitoringState(
    val isActive: Boolean = false,
    val isListening: Boolean = false,
    val lastTranscript: String = "",
    val detectionCount: Int = 0,
    val sessionStartTime: Long? = null,
    val error: MonitoringError? = null
)

sealed class MonitoringError {
    data object PermissionDenied : MonitoringError()
    data object SpeechRecognizerUnavailable : MonitoringError()
    data object AudioError : MonitoringError()
    data object NetworkError : MonitoringError()
    data class Unknown(val message: String) : MonitoringError()
}
