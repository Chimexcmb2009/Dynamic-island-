package com.example.ui

import android.os.Bundle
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CameraAnchor
import com.example.data.DeviceTelemetryMonitor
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
 * Full-screen OLED lock-screen-visible companion display showing Aura Island,
 * the iOS-style status bar, and Face ID unlock animation.
 */
class LockCompanionActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }

        setContent {
            AuraIslandTheme {
                val monitor = remember { DeviceTelemetryMonitor(applicationContext) }
                DisposableEffect(Unit) {
                    monitor.start()
                    onDispose { monitor.stop() }
                }

                val settings by IslandStateBridge.latestSettings.collectAsState()
                val telemetry by monitor.telemetry.collectAsState()
                val mode by IslandStateBridge.activeMode.collectAsState()
                val expanded by IslandStateBridge.isExpanded.collectAsState()
                val unlockTrigger by IslandStateBridge.unlockTrigger.collectAsState()
                val timerSeconds by IslandStateBridge.timerSeconds.collectAsState()
                val timerRunning by IslandStateBridge.isTimerRunning.collectAsState()
                val musicPlaying by IslandStateBridge.isMusicDemoPlaying.collectAsState()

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

                    // Top iOS status bar strip
                    IosStatusBarRow(
                        telemetry = telemetry,
                        settings = settings,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    // Dynamic Island pinned to cutout position
                    val align = when (settings.anchor) {
                        CameraAnchor.LEFT -> Alignment.TopStart
                        CameraAnchor.CENTER -> Alignment.TopCenter
                        CameraAnchor.RIGHT -> Alignment.TopEnd
                    }
                    val sidePad = if (settings.anchor == CameraAnchor.CENTER) 0.dp else 14.dp
                    DynamicIslandPill(
                        settings = settings,
                        telemetry = telemetry,
                        mode = mode,
                        expanded = expanded,
                        unlockTrigger = unlockTrigger,
                        timerSeconds = timerSeconds,
                        isTimerRunning = timerRunning,
                        isMusicPlaying = musicPlaying,
                        onToggleExpand = { IslandStateBridge.toggleExpanded() },
                        onToggleMusicPlay = { IslandStateBridge.toggleMusicPlaying() },
                        onToggleTimer = { IslandStateBridge.toggleTimerRunning() },
                        onResetTimer = { IslandStateBridge.resetTimer() },
                        modifier = Modifier
                            .align(align)
                            .padding(horizontal = sidePad)
                            .offset(x = settings.offsetXDp.dp, y = settings.offsetYDp.dp),
                    )

                    // Centerpiece lock-screen clock
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 112.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = telemetry.dateLabel,
                            color = TextPrimary.copy(alpha = 0.85f),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp,
                        )
                        Text(
                            text = if (settings.use24HourClock) telemetry.clock24Text else telemetry.clockText,
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 92.sp,
                            lineHeight = 96.sp,
                            letterSpacing = (-3).sp,
                        )
                    }

                    // Bottom lock-screen action bar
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
                                IslandStateBridge.performCrispHaptic(this@LockCompanionActivity, settings.hapticFeedback)
                            },
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldUnlock.copy(alpha = 0.22f),
                                contentColor = EmeraldUnlock,
                            ),
                            modifier = Modifier.height(50.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Face,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "Trigger Face ID",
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
                                contentDescription = "Close lock screen preview",
                                tint = TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}
