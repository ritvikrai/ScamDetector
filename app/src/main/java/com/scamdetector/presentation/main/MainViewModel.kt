package com.scamdetector.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scamdetector.domain.model.MonitoringState
import com.scamdetector.domain.model.SensitivityLevel
import com.scamdetector.domain.model.UserPreferences
import com.scamdetector.domain.repository.PreferencesRepository
import com.scamdetector.service.AudioMonitorService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MainUiState(
    val hasAudioPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val hasOverlayPermission: Boolean = false
) {
    val hasAllPermissions: Boolean
        get() = hasAudioPermission && hasNotificationPermission && hasOverlayPermission
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val monitoringState: StateFlow<MonitoringState> = AudioMonitorService.state

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    fun updatePermissionState(
        hasAudio: Boolean,
        hasNotification: Boolean,
        hasOverlay: Boolean
    ) {
        _uiState.value = _uiState.value.copy(
            hasAudioPermission = hasAudio,
            hasNotificationPermission = hasNotification,
            hasOverlayPermission = hasOverlay
        )
    }

    fun onPermissionsResult(allGranted: Boolean) {
        if (allGranted) {
            _uiState.value = _uiState.value.copy(
                hasAudioPermission = true,
                hasNotificationPermission = true
            )
        }
    }

    fun refreshState() {
        // Force recomposition by emitting current state
        _uiState.value = _uiState.value.copy()
    }

    fun setSensitivity(level: SensitivityLevel) {
        viewModelScope.launch {
            preferencesRepository.setSensitivityLevel(level)
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setVibrationEnabled(enabled)
        }
    }

    fun setAutoStartOnBoot(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoStartOnBoot(enabled)
        }
    }
}
