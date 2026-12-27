package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CameraAnchor
import com.example.data.DeviceTelemetry
import com.example.data.IslandActivityMode
import com.example.data.IslandNotificationPayload
import com.example.data.IslandSettings
import com.example.data.StatusBarMode
import com.example.overlay.IslandStateBridge
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Interactive smartphone preview showing how Aura Island behaves across
 * Island-Only, Telemetry Wings, and Full Bar modes with real live telemetry.
 */
@Composable
fun PhonePreviewStage(
    settings: IslandSettings,
    telemetry: DeviceTelemetry,
    mode: IslandActivityMode,
    expanded: Boolean,
    unlockTrigger: Int,
    timerSeconds: Int,
    isTimerRunning: Boolean,
    stopwatchSeconds: Int = 0,
    isStopwatchRunning: Boolean = false,
    recordingSeconds: Int = 0,
    bluetoothLabel: String = "Bluetooth Audio",
    notificationPayload: IslandNotificationPayload = IslandNotificationPayload("Aura Island", "Active"),
    callAccepted: Boolean = false,
    isMusicPlaying: Boolean,
    onToggleExpand: () -> Unit,
    onToggleMusicPlay: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleStopwatch: () -> Unit = {},
    onResetStopwatch: () -> Unit = {},
    onAcceptCall: () -> Unit = {},
    onEndCall: () -> Unit = {},
    onStopRecording: () -> Unit = {},
    previewHeight: Dp = 248.dp,
    showLockClock: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_aura_backdrop_1798413531235)
    } else null

    val outerShape = RoundedCornerShape(36.dp)
    val innerShape = RoundedCornerShape(30.dp)
    val (targetW, _) = IslandStateBridge.targetPillSizeDp(settings, mode, expanded)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(previewHeight)
            .clip(outerShape)
            .background(Color(0xFF0A0A0E))
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF4A4A55), BorderHairline, Color(0xFF15151A)),
                ),
                shape = outerShape,
            )
            .padding(6.dp)
            .semantics {
                contentDescription = "Interactive smartphone preview showing Dynamic Island and status bar"
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape),
        ) {
            AsyncImage(
                model = R.drawable.img_aura_backdrop_1798413531235,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.45f),
                            )
                        )
                    )
            )

            if (showLockClock && !expanded) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (telemetry.dateLabel.isNotBlank()) {
                        Text(
                            text = telemetry.dateLabel,
                            color = TextPrimary.copy(alpha = 0.80f),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                        )
                    }
                    Text(
                        text = (if (settings.use24HourClock) telemetry.clock24Text else telemetry.clockText)
                            .ifBlank { "--:--" },
                        color = TextPrimary.copy(alpha = 0.94f),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 52.sp,
                        lineHeight = 54.sp,
                        letterSpacing = (-2).sp,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap the island to expand • ${settings.statusBarMode.label}",
                        color = TextSecondary.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                    )
                }
            }

            if (settings.statusBarMode == StatusBarMode.FULL_IOS_BAR) {
                IosStatusBarRow(
                    telemetry = telemetry,
                    settings = settings,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }

            val horizontalAlign = when (settings.anchor) {
                CameraAnchor.LEFT -> Alignment.TopStart
                CameraAnchor.CENTER -> Alignment.TopCenter
                CameraAnchor.RIGHT -> Alignment.TopEnd
            }

            val edgePad = if (settings.anchor == CameraAnchor.CENTER) 0.dp else 14.dp
            val topPreviewOffset = (10f + settings.offsetYDp).coerceAtLeast(2f).dp

            Box(
                modifier = Modifier
                    .align(horizontalAlign)
                    .padding(horizontal = edgePad)
                    .offset(x = settings.offsetXDp.dp, y = topPreviewOffset),
                contentAlignment = Alignment.Center,
            ) {
                if (settings.statusBarMode == StatusBarMode.MINI_WINGS && !expanded) {
                    MiniTelemetryWings(
                        telemetry = telemetry,
                        settings = settings,
                        centerGapDp = targetW,
                    )
                }

                DynamicIslandPill(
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
                )
            }

            if (expanded) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "Tap island to collapse",
                        color = TextPrimary.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}
