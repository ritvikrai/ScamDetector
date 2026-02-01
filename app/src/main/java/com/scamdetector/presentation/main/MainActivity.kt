package com.scamdetector.presentation.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.scamdetector.presentation.alert.ScamAlertActivity
import com.scamdetector.presentation.theme.ScamDetectorTheme
import com.scamdetector.service.AudioMonitorService
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val requiredPermissions = mutableListOf(
        Manifest.permission.RECORD_AUDIO
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.all { it.value }
        viewModel.onPermissionsResult(allGranted)
        
        if (allGranted) {
            checkOverlayPermission()
        } else {
            Toast.makeText(
                this,
                "Permissions required for scam detection to work",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ScamDetectorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val uiState by viewModel.uiState.collectAsState()
                    val monitoringState by viewModel.monitoringState.collectAsState()
                    val preferences by viewModel.preferences.collectAsState()
                    
                    MainScreen(
                        uiState = uiState,
                        monitoringState = monitoringState,
                        preferences = preferences,
                        onToggleService = { toggleService() },
                        onRequestPermissions = { requestPermissions() },
                        onTestAlert = { testAlert() },
                        onSensitivityChange = { viewModel.setSensitivity(it) },
                        onVibrationToggle = { viewModel.setVibrationEnabled(it) },
                        onAutoStartToggle = { viewModel.setAutoStartOnBoot(it) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshState()
        checkAllPermissions()
    }

    private fun checkAllPermissions() {
        val audioPermission = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val notificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

        val overlayPermission = Settings.canDrawOverlays(this)

        viewModel.updatePermissionState(
            hasAudio = audioPermission,
            hasNotification = notificationPermission,
            hasOverlay = overlayPermission
        )
    }

    private fun requestPermissions() {
        permissionLauncher.launch(requiredPermissions)
    }

    private fun checkOverlayPermission() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Please enable overlay permission", Toast.LENGTH_LONG).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
    }

    private fun toggleService() {
        if (!viewModel.uiState.value.hasAllPermissions) {
            requestPermissions()
            return
        }

        val serviceIntent = Intent(this, AudioMonitorService::class.java)

        if (AudioMonitorService.isRunning) {
            stopService(serviceIntent)
            Toast.makeText(this, "Scam detection stopped", Toast.LENGTH_SHORT).show()
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
            Toast.makeText(this, "Scam detection started", Toast.LENGTH_SHORT).show()
        }
        
        viewModel.refreshState()
    }

    private fun testAlert() {
        val intent = Intent(this, ScamAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ScamAlertActivity.EXTRA_TRIGGERS, arrayOf("URGENT", "GIFT_CARD"))
            putExtra(ScamAlertActivity.EXTRA_TRANSCRIPT, 
                "This is a test of the scam detection alert system. " +
                "In a real scenario, you would see the actual detected speech here.")
            putExtra(ScamAlertActivity.EXTRA_CONFIDENCE, 1.5f)
            putExtra(ScamAlertActivity.EXTRA_RISK_LEVEL, "CRITICAL")
        }
        startActivity(intent)
    }
}
