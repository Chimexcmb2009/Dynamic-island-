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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CameraAnchor
import com.example.data.CutoutConfidence
import com.example.data.CutoutMetrics
import com.example.data.DeviceTelemetry
import com.example.data.IslandActivityMode
import com.example.data.IslandNotificationPayload
import com.example.data.IslandSettings
import com.example.ui.components.PhonePreviewStage
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldUnlock
import com.example.ui.theme.SurfaceCharcoal
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun PositionScreen(
    settings: IslandSettings,
    telemetry: DeviceTelemetry,
    cutoutMetrics: CutoutMetrics,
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
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onAutoDetectCutout: () -> Unit,
    onReset: () -> Unit,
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
            Column {
                Text(
                    text = "Camera Calibration",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                )
                Text(
                    text = "Adaptive DisplayCutout engine with fine manual override",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }

        // Real hardware DisplayCutout diagnostic readout
        item {
            val confidenceColor = when (cutoutMetrics.confidence) {
                CutoutConfidence.EXACT_BOUNDING_RECT -> EmeraldUnlock
                CutoutConfidence.SAFE_INSET_FALLBACK -> AmberGlow
                CutoutConfidence.MANUAL_CALIBRATION -> TextSecondary
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCharcoal,
            ) {
                Column(
                    modifier = Modifier
                        .border(0.75.dp, BorderHairline, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = cutoutMetrics.deviceModel.ifBlank { "Detected Display" },
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = TextPrimary,
                        )
                        Text(
                            text = cutoutMetrics.confidence.label,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = confidenceColor,
                        )
                    }
                    Text(
                        text = "Screen: ${cutoutMetrics.screenWidthPx}×${cutoutMetrics.screenHeightPx}px • Density: ${String.format(java.util.Locale.US, "%.2f", cutoutMetrics.density)}x • Rotation: ${cutoutMetrics.rotationDegrees}°",
                        fontFamily = BodyFontFamily,
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                    Text(
                        text = if (cutoutMetrics.detected) {
                            "Cutout Rect: [${cutoutMetrics.cutoutLeftPx}, ${cutoutMetrics.cutoutTopPx}, ${cutoutMetrics.cutoutRightPx}, ${cutoutMetrics.cutoutBottomPx}] • Center: (${cutoutMetrics.cutoutCenterXPx.roundToInt()}, ${cutoutMetrics.cutoutCenterYPx.roundToInt()})"
                        } else {
                            "Cutout Rect not exposed by firmware • Status bar inset: ${cutoutMetrics.statusBarHeightPx}px"
                        },
                        fontFamily = BodyFontFamily,
                        fontSize = 11.sp,
                        color = TextSecondary,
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
                previewHeight = 156.dp,
                showLockClock = false,
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onAutoDetectCutout,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AzureAccent,
                        contentColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("auto_detect_cutout_button"),
                ) {
                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Auto-Align Cutout",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                }

                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reset_position_button"),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset", tint = TextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", color = TextPrimary, fontSize = 13.sp)
                }
            }
        }

        // Auto-alignment & rotation controls
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCharcoal,
            ) {
                Column(
                    modifier = Modifier
                        .border(0.75.dp, BorderHairline, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Use DisplayCutout Auto-Center", fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                            Text("Locks directly to hardware bounding rect + your fine offset", fontFamily = BodyFontFamily, fontSize = 11.sp, color = TextSecondary)
                        }
                        Switch(
                            checked = settings.useAutoCutoutAlignment,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(useAutoCutoutAlignment = v) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = TextPrimary, checkedTrackColor = EmeraldUnlock),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide in Landscape", fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                            Text("Avoids interfering with fullscreen video or games", fontFamily = BodyFontFamily, fontSize = 11.sp, color = TextSecondary)
                        }
                        Switch(
                            checked = settings.hideInLandscape,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(hideInLandscape = v) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = TextPrimary, checkedTrackColor = EmeraldUnlock),
                        )
                    }

                    Text("Fallback Anchor", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceElevated)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CameraAnchor.entries.forEach { anchor ->
                            val selected = settings.anchor == anchor
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) AzureAccent else SurfaceElevated)
                                    .testTag("anchor_${anchor.name.lowercase()}")
                                    .clickable {
                                        onUpdateSettings {
                                            it.copy(
                                                useAutoCutoutAlignment = false,
                                                anchor = anchor,
                                                offsetXDp = 0f,
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = anchor.label,
                                    fontFamily = BodyFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = if (selected) TextPrimary else TextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Precision sliders
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCharcoal,
            ) {
                Column(
                    modifier = Modifier
                        .border(0.75.dp, BorderHairline, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AlignmentSliderRow(
                        label = "Fine Vertical Trim (Y)",
                        valueText = "${settings.offsetYDp.roundToInt()} dp",
                        value = settings.offsetYDp,
                        range = -24f..28f,
                        onValueChange = { v -> onUpdateSettings { it.copy(offsetYDp = v) } },
                    )
                    AlignmentSliderRow(
                        label = "Fine Horizontal Trim (X)",
                        valueText = "${settings.offsetXDp.roundToInt()} dp",
                        value = settings.offsetXDp,
                        range = -90f..90f,
                        onValueChange = { v -> onUpdateSettings { it.copy(offsetXDp = v) } },
                    )
                    AlignmentSliderRow(
                        label = "Pill Width",
                        valueText = "${settings.pillWidthDp.roundToInt()} dp",
                        value = settings.pillWidthDp,
                        range = 88f..180f,
                        onValueChange = { v -> onUpdateSettings { it.copy(pillWidthDp = v) } },
                    )
                    AlignmentSliderRow(
                        label = "Pill Height",
                        valueText = "${settings.pillHeightDp.roundToInt()} dp",
                        value = settings.pillHeightDp,
                        range = 24f..46f,
                        onValueChange = { v -> onUpdateSettings { it.copy(pillHeightDp = v) } },
                    )
                    AlignmentSliderRow(
                        label = "Corner Radius",
                        valueText = "${settings.cornerRadiusDp.roundToInt()} dp",
                        value = settings.cornerRadiusDp,
                        range = 10f..28f,
                        onValueChange = { v -> onUpdateSettings { it.copy(cornerRadiusDp = v) } },
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun AlignmentSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, fontFamily = BodyFontFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = TextPrimary)
            Text(valueText, fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = AzureAccent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = TextPrimary,
                activeTrackColor = AzureAccent,
                inactiveTrackColor = SurfaceElevated,
            ),
        )
    }
}
