package com.scamdetector.presentation.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scamdetector.domain.model.MonitoringState
import com.scamdetector.domain.model.SensitivityLevel
import com.scamdetector.domain.model.UserPreferences
import com.scamdetector.service.AudioMonitorService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    uiState: MainUiState,
    monitoringState: MonitoringState,
    preferences: UserPreferences,
    onToggleService: () -> Unit,
    onRequestPermissions: () -> Unit,
    onTestAlert: () -> Unit,
    onSensitivityChange: (SensitivityLevel) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onAutoStartToggle: (Boolean) -> Unit
) {
    val isRunning = AudioMonitorService.isRunning
    val scrollState = rememberScrollState()
    
    val statusColor by animateColorAsState(
        targetValue = if (isRunning) Color(0xFF4CAF50) else Color(0xFFE53935),
        label = "statusColor"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        // App Header
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            statusColor.copy(alpha = 0.3f),
                            statusColor.copy(alpha = 0.1f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = "Shield",
                modifier = Modifier.size(60.dp),
                tint = statusColor
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Scam Call Detector",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "Real-time audio monitoring for scam protection",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Status Card
        StatusCard(isRunning = isRunning, monitoringState = monitoringState)

        Spacer(modifier = Modifier.height(20.dp))

        // Permissions Warning
        if (!uiState.hasAllPermissions) {
            PermissionsCard(
                uiState = uiState,
                onRequestPermissions = onRequestPermissions
            )
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Main Action Button
        Button(
            onClick = onToggleService,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRunning) Color(0xFFE53935) else Color(0xFF4CAF50)
            ),
            shape = RoundedCornerShape(16.dp),
            enabled = uiState.hasAllPermissions
        ) {
            Icon(
                imageVector = if (isRunning) Icons.Default.Warning else Icons.Default.Shield,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = if (isRunning) "Stop Protection" else "Start Protection",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Test Alert Button
        OutlinedButton(
            onClick = onTestAlert,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("🔔 Test Alert")
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Monitored Triggers Card
        TriggersCard()

        Spacer(modifier = Modifier.height(20.dp))

        // Settings Card
        SettingsCard(
            preferences = preferences,
            onSensitivityChange = onSensitivityChange,
            onVibrationToggle = onVibrationToggle,
            onAutoStartToggle = onAutoStartToggle
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Footer
        Text(
            text = "Audio is processed locally on your device.\nNo data is sent to external servers.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun StatusCard(isRunning: Boolean, monitoringState: MonitoringState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isRunning)
                Color(0xFF4CAF50).copy(alpha = 0.1f)
            else
                Color(0xFFE53935).copy(alpha = 0.1f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Protection Status",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isRunning) "ACTIVE" else "INACTIVE",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = if (isRunning) Color(0xFF4CAF50) else Color(0xFFE53935)
            )
            
            if (isRunning) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StatusBadge(
                        label = "Listening",
                        active = monitoringState.isListening
                    )
                    StatusBadge(
                        label = "Detections: ${monitoringState.detectionCount}",
                        active = monitoringState.detectionCount > 0,
                        color = if (monitoringState.detectionCount > 0) 
                            Color(0xFFFF9800) else Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
fun StatusBadge(label: String, active: Boolean, color: Color = Color(0xFF4CAF50)) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) color.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (active) color else Color.Gray)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                color = if (active) color else Color.Gray
            )
        }
    }
}

@Composable
fun PermissionsCard(
    uiState: MainUiState,
    onRequestPermissions: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "⚠️ Permissions Required",
                fontWeight = FontWeight.Bold,
                color = Color(0xFFE65100)
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            PermissionItem("Microphone", uiState.hasAudioPermission)
            PermissionItem("Notifications", uiState.hasNotificationPermission)
            PermissionItem("Overlay", uiState.hasOverlayPermission)
            
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRequestPermissions,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Grant Permissions")
            }
        }
    }
}

@Composable
fun PermissionItem(name: String, granted: Boolean) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (granted) Color(0xFF4CAF50) else Color(0xFFE65100),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = name,
            color = Color(0xFFE65100),
            fontSize = 14.sp
        )
    }
}

@Composable
fun TriggersCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🎯 Monitored Triggers",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            val primaryTriggers = listOf("Urgent", "Wire Transfer", "Gift Card", "Bail")
            val secondaryTriggers = listOf("IRS/Government", "Crypto", "Tech Support", "Prizes")
            
            Text(
                text = "Primary (Immediate Alert):",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                primaryTriggers.forEach { TriggerChip(it, primary = true) }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Secondary:",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                secondaryTriggers.forEach { TriggerChip(it, primary = false) }
            }
        }
    }
}

@Composable
fun TriggerChip(text: String, primary: Boolean) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (primary) Color(0xFFFFEBEE) else Color(0xFFFFF8E1)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            color = if (primary) Color(0xFFE53935) else Color(0xFFFF8F00),
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp
        )
    }
}

@Composable
fun SettingsCard(
    preferences: UserPreferences,
    onSensitivityChange: (SensitivityLevel) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onAutoStartToggle: (Boolean) -> Unit
) {
    var sensitivityExpanded by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "⚙️ Settings",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            // Sensitivity Dropdown
            Text(
                text = "Detection Sensitivity",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            
            ExposedDropdownMenuBox(
                expanded = sensitivityExpanded,
                onExpandedChange = { sensitivityExpanded = it }
            ) {
                OutlinedTextField(
                    value = preferences.sensitivityLevel.displayName,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sensitivityExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = sensitivityExpanded,
                    onDismissRequest = { sensitivityExpanded = false }
                ) {
                    SensitivityLevel.entries.forEach { level ->
                        DropdownMenuItem(
                            text = { Text(level.displayName) },
                            onClick = {
                                onSensitivityChange(level)
                                sensitivityExpanded = false
                            }
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Vibration Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Vibration on alert")
                Switch(
                    checked = preferences.vibrationEnabled,
                    onCheckedChange = onVibrationToggle
                )
            }
            
            // Auto-start Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Start on device boot")
                Switch(
                    checked = preferences.autoStartOnBoot,
                    onCheckedChange = onAutoStartToggle
                )
            }
        }
    }
}

@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        content = { content() }
    )
}
