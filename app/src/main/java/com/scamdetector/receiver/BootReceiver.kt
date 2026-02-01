package com.scamdetector.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.scamdetector.domain.repository.PreferencesRepository
import com.scamdetector.service.AudioMonitorService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootReceiver"
    }

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        
        Log.d(TAG, "Boot completed - checking service state")
        
        val pendingResult = goAsync()
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = preferencesRepository.preferences.first()
                
                if (prefs.autoStartOnBoot && prefs.isServiceEnabled) {
                    Log.d(TAG, "Auto-starting scam detection service")
                    startService(context)
                } else {
                    Log.d(TAG, "Auto-start disabled or service was not running")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error checking preferences", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun startService(context: Context) {
        val serviceIntent = Intent(context, AudioMonitorService::class.java)
        
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
            Log.d(TAG, "Service started successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start service", e)
        }
    }
}
