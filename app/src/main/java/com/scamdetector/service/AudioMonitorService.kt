package com.scamdetector.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.app.NotificationCompat
import com.scamdetector.domain.model.AnalysisResult
import com.scamdetector.domain.model.MonitoringError
import com.scamdetector.domain.model.MonitoringState
import com.scamdetector.domain.model.SensitivityLevel
import com.scamdetector.domain.repository.PreferencesRepository
import com.scamdetector.domain.usecase.AnalyzeSpeechUseCase
import com.scamdetector.presentation.alert.ScamAlertActivity
import com.scamdetector.presentation.main.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AudioMonitorService : Service() {

    companion object {
        private const val TAG = "AudioMonitorService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "scam_detector_service"
        private const val RESTART_DELAY_MS = 500L
        
        private val _state = MutableStateFlow(MonitoringState())
        val state: StateFlow<MonitoringState> = _state.asStateFlow()
        
        val isRunning: Boolean
            get() = _state.value.isActive
    }

    @Inject
    lateinit var analyzeSpeechUseCase: AnalyzeSpeechUseCase
    
    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var currentSensitivity = SensitivityLevel.BALANCED

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")
        createNotificationChannel()
        
        // Observe preferences
        serviceScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                currentSensitivity = prefs.sensitivityLevel
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "Service starting")
        
        startForeground(NOTIFICATION_ID, createNotification())
        
        _state.value = _state.value.copy(
            isActive = true,
            sessionStartTime = System.currentTimeMillis(),
            error = null
        )
        
        initializeSpeechRecognizer()
        startListening()

        // Save state for boot receiver
        serviceScope.launch {
            preferencesRepository.setServiceEnabled(true)
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "Service destroyed")
        
        _state.value = MonitoringState()
        stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
        
        serviceScope.launch {
            preferencesRepository.setServiceEnabled(false)
        }
        serviceScope.cancel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Scam Detection Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitors audio for potential scam indicators"
                setShowBadge(false)
                setSound(null, null)
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, AudioMonitorService::class.java).apply {
            action = "STOP"
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🛡️ Scam Protection Active")
            .setContentText("Monitoring audio for scam indicators...")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopPendingIntent)
            .build()
    }

    private fun initializeSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Log.e(TAG, "Speech recognition not available on this device")
            _state.value = _state.value.copy(
                error = MonitoringError.SpeechRecognizerUnavailable
            )
            return
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(createRecognitionListener())
        }
    }

    private fun createRecognitionListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            Log.d(TAG, "Ready for speech")
            _state.value = _state.value.copy(isListening = true)
        }

        override fun onBeginningOfSpeech() {
            Log.d(TAG, "Speech started")
        }

        override fun onRmsChanged(rmsdB: Float) {
            // Could use this for audio level visualization
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            Log.d(TAG, "Speech ended")
            _state.value = _state.value.copy(isListening = false)
        }

        override fun onError(error: Int) {
            Log.e(TAG, "Recognition error: ${getErrorMessage(error)}")
            
            val monitoringError = when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> MonitoringError.PermissionDenied
                SpeechRecognizer.ERROR_AUDIO -> MonitoringError.AudioError
                SpeechRecognizer.ERROR_NETWORK, 
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> MonitoringError.NetworkError
                else -> null // Don't set error for recoverable issues
            }
            
            if (monitoringError != null) {
                _state.value = _state.value.copy(error = monitoringError)
            }
            
            // Restart listening for recoverable errors
            if (_state.value.isActive && error !in listOf(
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
            )) {
                scheduleRestart()
            }
        }

        override fun onResults(results: Bundle?) {
            processRecognitionResults(results, isPartial = false)
            if (_state.value.isActive) {
                scheduleRestart()
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            processRecognitionResults(partialResults, isPartial = true)
        }

        override fun onEvent(eventType: Int, params: Bundle?) {
            Log.d(TAG, "Speech event: $eventType")
        }
    }

    private fun processRecognitionResults(results: Bundle?, isPartial: Boolean) {
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        
        if (!matches.isNullOrEmpty()) {
            val text = matches[0]
            Log.d(TAG, "Recognized${if (isPartial) " (partial)" else ""}: $text")
            
            _state.value = _state.value.copy(lastTranscript = text)
            
            // Analyze for scam indicators
            val result = analyzeSpeechUseCase.analyze(text, currentSensitivity)
            
            if (result.isScamDetected) {
                Log.w(TAG, "⚠️ SCAM DETECTED! Risk: ${result.riskLevel}, Confidence: ${result.confidence}")
                handleScamDetected(result)
            }
        }
    }

    private fun handleScamDetected(result: AnalysisResult) {
        _state.value = _state.value.copy(
            detectionCount = _state.value.detectionCount + 1
        )
        
        // Launch alert activity
        val intent = Intent(this, ScamAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            putExtra(ScamAlertActivity.EXTRA_TRIGGERS, 
                result.detectedTriggers.map { it.pattern.id }.toTypedArray())
            putExtra(ScamAlertActivity.EXTRA_TRANSCRIPT, result.transcript)
            putExtra(ScamAlertActivity.EXTRA_CONFIDENCE, result.confidence)
            putExtra(ScamAlertActivity.EXTRA_RISK_LEVEL, result.riskLevel.name)
        }
        startActivity(intent)
        
        // Reset analyzer state after alert
        analyzeSpeechUseCase.reset()
    }

    private fun startListening() {
        if (isListening || speechRecognizer == null) return
        
        val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 10000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
        }

        try {
            speechRecognizer?.startListening(recognizerIntent)
            isListening = true
            Log.d(TAG, "Started listening")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting speech recognition", e)
            _state.value = _state.value.copy(
                error = MonitoringError.Unknown(e.message ?: "Unknown error")
            )
        }
    }

    private fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            isListening = false
            _state.value = _state.value.copy(isListening = false)
            Log.d(TAG, "Stopped listening")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping speech recognition", e)
        }
    }

    private fun scheduleRestart() {
        android.os.Handler(mainLooper).postDelayed({
            if (_state.value.isActive) {
                isListening = false
                startListening()
            }
        }, RESTART_DELAY_MS)
    }

    private fun getErrorMessage(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
        SpeechRecognizer.ERROR_CLIENT -> "Client error"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
        SpeechRecognizer.ERROR_NETWORK -> "Network error"
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
        SpeechRecognizer.ERROR_NO_MATCH -> "No match found"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service busy"
        SpeechRecognizer.ERROR_SERVER -> "Server error"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
        else -> "Unknown error ($error)"
    }
}
