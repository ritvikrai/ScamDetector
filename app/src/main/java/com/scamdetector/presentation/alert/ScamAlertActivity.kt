package com.scamdetector.presentation.alert

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scamdetector.domain.model.RiskLevel
import com.scamdetector.presentation.theme.ScamDetectorTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ScamAlertActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TRIGGERS = "triggers"
        const val EXTRA_TRANSCRIPT = "transcript"
        const val EXTRA_CONFIDENCE = "confidence"
        const val EXTRA_RISK_LEVEL = "risk_level"
    }

    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setupWindow()
        
        val triggers = intent.getStringArrayExtra(EXTRA_TRIGGERS)?.toList() ?: listOf("Unknown")
        val transcript = intent.getStringExtra(EXTRA_TRANSCRIPT) ?: ""
        val confidence = intent.getFloatExtra(EXTRA_CONFIDENCE, 0f)
        val riskLevel = intent.getStringExtra(EXTRA_RISK_LEVEL)?.let { 
            RiskLevel.valueOf(it) 
        } ?: RiskLevel.HIGH

        startVibration()

        setContent {
            ScamDetectorTheme {
                FullScreenScamAlert(
                    triggers = triggers,
                    transcript = transcript,
                    confidence = confidence,
                    riskLevel = riskLevel,
                    onDismiss = { dismissAlert() },
                    onEndCall = { endCallAndDismiss() }
                )
            }
        }
    }

    private fun setupWindow() {
        // Show on lock screen and turn screen on
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun startVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        // Urgent vibration pattern
        val pattern = longArrayOf(0, 500, 200, 500, 200, 500, 200, 1000, 500)
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = VibrationEffect.createWaveform(pattern, 0)
            vibrator?.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }

    private fun stopVibration() {
        vibrator?.cancel()
    }

    private fun dismissAlert() {
        stopVibration()
        finish()
    }

    private fun endCallAndDismiss() {
        stopVibration()
        // TODO: Implement call ending via TelecomManager if permissions granted
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopVibration()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Prevent accidental dismissal - require explicit action
    }
}

@Composable
fun FullScreenScamAlert(
    triggers: List<String>,
    transcript: String,
    confidence: Float,
    riskLevel: RiskLevel,
    onDismiss: () -> Unit,
    onEndCall: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "alertPulse")
    
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "iconScale"
    )

    val backgroundAlpha by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bgAlpha"
    )

    val gradientColors = listOf(
        Color(riskLevel.color).copy(alpha = backgroundAlpha),
        Color(0xFFB71C1C).copy(alpha = backgroundAlpha)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradientColors)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            // Warning Section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Pulsing Warning Icon
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .scale(scale)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Warning",
                        modifier = Modifier.size(80.dp),
                        tint = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Main Warning Text
                Text(
                    text = "⚠️ POTENTIAL SCAM",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "DETECTED",
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Risk Level Badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.3f)
                ) {
                    Text(
                        text = "Risk: ${riskLevel.displayName}",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Yellow
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Trigger Info Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Detected Triggers:",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        triggers.forEach { trigger ->
                            Surface(
                                modifier = Modifier.padding(vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Yellow.copy(alpha = 0.3f)
                            ) {
                                Text(
                                    text = trigger.uppercase().replace("_", " "),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Yellow
                                )
                            }
                        }

                        if (transcript.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = Color.White.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Recent Speech:",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "\"${transcript.takeLast(200)}\"",
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                textAlign = TextAlign.Center,
                                maxLines = 4
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Safety Tips
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.Black.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "🛡️ PROTECT YOURSELF:",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val tips = listOf(
                            "Never send money via gift cards or wire transfers",
                            "Don't share personal or financial information",
                            "Hang up and call the organization directly",
                            "Real agencies won't demand immediate payment"
                        )
                        tips.forEach { tip ->
                            Text(
                                text = "• $tip",
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                lineHeight = 20.sp,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Action Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // End Call Button
                Button(
                    onClick = onEndCall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White
                    ),
                    shape = RoundedCornerShape(30.dp)
                ) {
                    Text(
                        text = "📵 END CALL NOW",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD32F2F)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Dismiss Button
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    ),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = Brush.horizontalGradient(listOf(Color.White, Color.White))
                    ),
                    shape = RoundedCornerShape(25.dp)
                ) {
                    Text(
                        text = "I understand, dismiss alert",
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}
