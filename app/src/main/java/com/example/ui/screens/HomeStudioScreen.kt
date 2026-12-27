package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceTelemetry
import com.example.data.IslandActivityMode
import com.example.data.IslandNotificationPayload
import com.example.data.IslandSettings
import com.example.ui.components.PhonePreviewStage
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldUnlock
import com.example.ui.theme.IndigoPulse
import com.example.ui.theme.PureOled
import com.example.ui.theme.SurfaceCharcoal
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeStudioScreen(
    settings: IslandSettings,
    telemetry: DeviceTelemetry,
    isServiceRunning: Boolean,
    hasOverlayPermission: Boolean,
    mode: IslandActivityMode,
    expanded: Boolean,
    unlockTrigger: Int,
    timerSeconds: Int,
    isTimerRunning: Boolean,
    stopwatchSeconds: Int,
    isStopwatchRunning: Boolean,
    recordingSeconds: Int,
    bluetoothLabel: String,
    notificationPayload: IslandNotificationPayload,
    callAccepted: Boolean,
    isMusicPlaying: Boolean,
    onToggleIsland: () -> Unit,
    onRestartIsland: () -> Unit,
    onOpenLockPreview: () -> Unit,
    onTriggerMode: (IslandActivityMode) -> Unit,
    onToggleExpand: () -> Unit,
    onToggleMusicPlay: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onAcceptCall: () -> Unit,
    onEndCall: () -> Unit,
    onStopRecording: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Aura Island",
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${telemetry.keyguardPhase.label} • ${settings.statusBarMode.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }

                val (badgeLabel, badgeColor) = when {
                    !hasOverlayPermission -> "Overlay Off" to AmberGlow
                    isServiceRunning -> "Active" to EmeraldUnlock
                    else -> "Stopped" to TextSecondary
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(badgeColor.copy(alpha = 0.14f))
                        .border(0.75.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(badgeColor),
                    )
                    Text(
                        text = badgeLabel,
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = badgeColor,
                    )
                }
            }
        }

        item {
            PhonePreviewStage(
                settings = settings,
                telemetry = telemetry,
                mode = mode,
                expanded = expanded,
                unlockTrigger = unlockTrigger,
                timerSeconds = timerSeconds,
                isTimerRunning = isTimerRunning,
                stopwatchSeconds = stopwatchSeconds,
                isStopwatchRunning = isStopwatchRunning,
                recordingSeconds = recordingSeconds,
                bluetoothLabel = bluetoothLabel,
                notificationPayload = notificationPayload,
                callAccepted = callAccepted,
                isMusicPlaying = isMusicPlaying,
                onToggleExpand = onToggleExpand,
                onToggleMusicPlay = onToggleMusicPlay,
                onToggleTimer = onToggleTimer,
                onResetTimer = onResetTimer,
                onToggleStopwatch = onToggleStopwatch,
                onResetStopwatch = onResetStopwatch,
                onAcceptCall = onAcceptCall,
                onEndCall = onEndCall,
                onStopRecording = onStopRecording,
                previewHeight = 250.dp,
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceCharcoal,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    if (isServiceRunning) EmeraldUnlock.copy(alpha = 0.12f)
                                    else AzureAccent.copy(alpha = 0.12f),
                                    SurfaceCharcoal,
                                )
                            )
                        )
                        .border(0.75.dp, BorderHairline, RoundedCornerShape(24.dp))
                        .padding(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = when {
                                !hasOverlayPermission -> "Allow Display Over Other Apps to pin Aura Island directly over your camera hole."
                                isServiceRunning -> "Running in foreground with zero duplicate status bar overlap in Island Only mode."
                                else -> "Ready to launch in the background without keeping this screen open."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = onToggleIsland,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        !hasOverlayPermission -> AmberGlow
                                        isServiceRunning -> SurfaceElevated
                                        else -> AzureAccent
                                    },
                                    contentColor = if (!hasOverlayPermission) PureOled else TextPrimary,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("toggle_island_button"),
                            ) {
                                Icon(
                                    imageVector = when {
                                        !hasOverlayPermission -> Icons.Rounded.PlayArrow
                                        isServiceRunning -> Icons.Rounded.Pause
                                        else -> Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        !hasOverlayPermission -> "Grant Overlay"
                                        isServiceRunning -> "Stop Island"
                                        else -> "Start Island"
                                    },
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                )
                            }

                            if (isServiceRunning) {
                                IconButton(
                                    onClick = onRestartIsland,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(SurfaceElevated)
                                        .border(0.75.dp, BorderHairline, RoundedCornerShape(16.dp))
                                        .testTag("restart_island_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Restart overlay service",
                                        tint = TextPrimary,
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenLockPreview,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("open_lock_preview_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LockClock,
                                    contentDescription = "Lock screen companion",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Lock View",
                                    color = TextPrimary,
                                    fontFamily = BodyFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            }
        }

        // All 12 Dynamic Island states
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Dynamic Island States (12)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )

                val itemsList = listOf(
                    TriggerChipSpec(IslandActivityMode.UNLOCKING, "Face ID", Icons.Rounded.Face, EmeraldUnlock),
                    TriggerChipSpec(IslandActivityMode.CHARGING, "Charge", Icons.Rounded.Bolt, EmeraldUnlock),
                    TriggerChipSpec(IslandActivityMode.BATTERY_LOW, "Low Bat", Icons.Rounded.BatteryAlert, CoralPulse),
                    TriggerChipSpec(IslandActivityMode.MUSIC, "Music", Icons.Rounded.GraphicEq, AzureAccent),
                    TriggerChipSpec(IslandActivityMode.CALL, "Call", Icons.Rounded.Call, EmeraldUnlock),
                    TriggerChipSpec(IslandActivityMode.TIMER, "Timer", Icons.Rounded.Timer, AmberGlow),
                    TriggerChipSpec(IslandActivityMode.STOPWATCH, "Stopwatch", Icons.Rounded.TimerOff, IndigoPulse),
                    TriggerChipSpec(IslandActivityMode.VOLUME, "Volume", Icons.AutoMirrored.Rounded.VolumeUp, AzureAccent),
                    TriggerChipSpec(IslandActivityMode.BLUETOOTH, "Bluetooth", Icons.Rounded.BluetoothConnected, AzureAccent),
                    TriggerChipSpec(IslandActivityMode.SCREEN_RECORDING, "Recording", Icons.Rounded.FiberManualRecord, CoralPulse),
                    TriggerChipSpec(IslandActivityMode.NOTIFICATION, "Alert", Icons.Rounded.NotificationsActive, TextPrimary),
                    TriggerChipSpec(IslandActivityMode.IDLE, "Idle", Icons.Rounded.RadioButtonUnchecked, TextSecondary),
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(itemsList) { chip ->
                        val selected = mode == chip.mode
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) chip.accent.copy(alpha = 0.20f) else SurfaceCharcoal
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.75.dp,
                                    color = if (selected) chip.accent.copy(alpha = 0.65f) else BorderHairline,
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .testTag("trigger_${chip.mode.name.lowercase()}")
                                .clickable { onTriggerMode(chip.mode) }
                                .padding(horizontal = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = chip.icon,
                                contentDescription = null,
                                tint = if (selected) chip.accent else TextSecondary,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = chip.label,
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = if (selected) TextPrimary else TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Real live telemetry (zero fake numbers)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Real Device Telemetry",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TelemetryTile(
                        title = "Battery",
                        value = if (telemetry.hasBatteryReading) "${telemetry.batteryLevel}%" else "—",
                        subtitle = when {
                            !telemetry.hasBatteryReading -> "Waiting"
                            telemetry.isCharging -> "Charging"
                            telemetry.isPowerSaveMode -> "Saver"
                            else -> "Normal"
                        },
                        icon = Icons.Rounded.BatteryChargingFull,
                        accent = if (telemetry.isCharging) EmeraldUnlock else if (telemetry.isBatteryLow) CoralPulse else TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryTile(
                        title = "Wi-Fi",
                        value = if (telemetry.isWifiConnected) "${telemetry.wifiBars}/3" else "Off",
                        subtitle = when {
                            telemetry.wifiValidated -> "Online"
                            telemetry.isWifiConnected -> "Connected"
                            else -> "Disconnected"
                        },
                        icon = Icons.Rounded.Wifi,
                        accent = if (telemetry.isWifiConnected) AzureAccent else TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryTile(
                        title = "Network",
                        value = "${telemetry.cellularBars}/4",
                        subtitle = telemetry.networkLabel,
                        icon = Icons.Rounded.SignalCellularAlt,
                        accent = if (telemetry.isCellularConnected || telemetry.cellularBars > 0) TextPrimary else TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

private data class TriggerChipSpec(
    val mode: IslandActivityMode,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
)

@Composable
private fun TelemetryTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCharcoal,
    ) {
        Column(
            modifier = Modifier
                .border(0.75.dp, BorderHairline, RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = TextPrimary,
                maxLines = 1,
            )
            Text(
                text = "$title • $subtitle",
                fontFamily = BodyFontFamily,
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1,
            )
        }
    }
}
