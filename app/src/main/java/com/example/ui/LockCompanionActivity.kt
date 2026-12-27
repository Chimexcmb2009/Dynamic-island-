package com.example.ui

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DeviceTelemetryMonitor
import com.example.overlay.CameraPositionEngine
import com.example.overlay.IslandStateBridge
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.IosStatusBarRow
import com.example.ui.theme.AuraIslandTheme
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldUnlock
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Full-screen OLED lock-screen-visible companion display (uses legitimate
 * showWhenLocked / turnScreenOn APIs without compromising authentication).
 */
class LockCompanionActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }

        val metrics = CameraPositionEngine.measureFromWindowManager(this, windowManager)
        IslandStateBridge.updateCutoutMetrics(metrics)

        setContent {
            AuraIslandTheme {
                val monitor = remember { DeviceTelemetryMonitor(applicationContext) }
                DisposableEffect(Unit) {
                    monitor.start()
                    onDispose { monitor.stop() }
                }

                val settings by IslandStateBridge.latestSettings.collectAsState()
                val telemetry by monitor.telemetry.collectAsState()
                val cutoutMetrics by IslandStateBridge.latestCutoutMetrics.collectAsState()
                val mode by IslandStateBridge.activeMode.collectAsState()
                val expanded by IslandStateBridge.isExpanded.collectAsState()
                val unlockTrigger by IslandStateBridge.unlockTrigger.collectAsState()
                val timerSeconds by IslandStateBridge.timerSeconds.collectAsState()
                val timerRunning by IslandStateBridge.isTimerRunning.collectAsState()
                val stopwatchSeconds by IslandStateBridge.stopwatchSeconds.collectAsState()
                val stopwatchRunning by IslandStateBridge.isStopwatchRunning.collectAsState()
                val recordingSeconds by IslandStateBridge.recordingSeconds.collectAsState()
                val bluetoothLabel by IslandStateBridge.bluetoothLabel.collectAsState()
                val notificationPayload by IslandStateBridge.notificationPayload.collectAsState()
                val callAccepted by IslandStateBridge.callAccepted.collectAsState()
                val musicPlaying by IslandStateBridge.isMusicDemoPlaying.collectAsState()

                val density = LocalDensity.current.density
                val (targetW, targetH) = IslandStateBridge.targetPillSizeDp(settings, mode, expanded)
                val resolved = CameraPositionEngine.resolveOverlayLayout(
                    metrics = cutoutMetrics,
                    settings = settings,
                    targetWidthDp = targetW,
                    targetHeightDp = targetH,
                    densityOverride = density,
                )

                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_aura_backdrop_1798413531235)
                } else null

                Box(modifier = Modifier.fillMaxSize()) {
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
                                        Color.Black.copy(alpha = 0.28f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.65f),
                                    )
                                )
                            )
                    )

                    // Single clean iOS-style status bar (native bar is hidden inside LockCompanionActivity)
                    IosStatusBarRow(
                        telemetry = telemetry,
                        settings = settings,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    // Camera-centered Dynamic Island using real DisplayCutout coordinates
                    DynamicIslandPill(
                        settings = settings,
                        telemetry = telemetry,
                        mode = mode,
                        expanded = expanded,
                        unlockTrigger = unlockTrigger,
                        timerSeconds = timerSeconds,
                        isTimerRunning = timerRunning,
                        stopwatchSeconds = stopwatchSeconds,
                        isStopwatchRunning = stopwatchRunning,
                        recordingSeconds = recordingSeconds,
                        bluetoothLabel = bluetoothLabel,
                        notificationPayload = notificationPayload,
                        callAccepted = callAccepted,
                        isMusicPlaying = musicPlaying,
                        onToggleExpand = { IslandStateBridge.toggleExpanded() },
                        onToggleMusicPlay = { IslandStateBridge.toggleMusicPlaying() },
                        onToggleTimer = { IslandStateBridge.toggleTimerRunning() },
                        onResetTimer = { IslandStateBridge.resetTimer() },
                        onToggleStopwatch = { IslandStateBridge.toggleStopwatchRunning() },
                        onResetStopwatch = { IslandStateBridge.resetStopwatch() },
                        onAcceptCall = { IslandStateBridge.acceptCall() },
                        onEndCall = { IslandStateBridge.endCall() },
                        onStopRecording = { IslandStateBridge.stopRecording() },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(resolved.windowLeftPx, resolved.windowTopPx) },
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 118.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (telemetry.dateLabel.isNotBlank()) {
                            Text(
                                text = telemetry.dateLabel,
                                color = TextPrimary.copy(alpha = 0.85f),
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 18.sp,
                            )
                        }
                        Text(
                            text = (if (settings.use24HourClock) telemetry.clock24Text else telemetry.clockText)
                                .ifBlank { "--:--" },
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 90.sp,
                            lineHeight = 94.sp,
                            letterSpacing = (-3).sp,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (telemetry.isKeyguardLocked) "Locked • Companion AOD View" else "Unlocked • Companion View",
                            color = TextSecondary.copy(alpha = 0.88f),
                            fontFamily = BodyFontFamily,
                            fontSize = 12.sp,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                IslandStateBridge.triggerFaceIdUnlock(expandBriefly = true)
                                IslandStateBridge.performCrispHaptic(
                                    this@LockCompanionActivity,
                                    settings.hapticFeedback,
                                )
                                val km = getSystemService(KeyguardManager::class.java)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km?.isKeyguardLocked == true) {
                                    km.requestDismissKeyguard(this@LockCompanionActivity, null)
                                }
                            },
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldUnlock.copy(alpha = 0.22f),
                                contentColor = EmeraldUnlock,
                            ),
                            modifier = Modifier.height(50.dp),
                        ) {
                            Icon(Icons.Rounded.Face, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "Face ID Unlock",
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        IconButton(
                            onClick = { finish() },
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f)),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close lock screen view",
                                tint = TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}
