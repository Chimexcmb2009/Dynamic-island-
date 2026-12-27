package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DeviceTelemetry
import com.example.data.IslandActivityMode
import com.example.data.IslandNotificationPayload
import com.example.data.IslandSettings
import com.example.overlay.IslandStateBridge
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldUnlock
import com.example.ui.theme.IndigoPulse
import com.example.ui.theme.PureOled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun DynamicIslandPill(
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
    modifier: Modifier = Modifier,
) {
    val (targetW, targetH) = IslandStateBridge.targetPillSizeDp(settings, mode, expanded)

    val targetRadius = when {
        expanded && mode == IslandActivityMode.MUSIC -> 38.dp
        expanded -> 32.dp
        else -> settings.cornerRadiusDp.dp
    }

    val animatedWidth by animateDpAsState(
        targetValue = targetW.dp,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 380f,
        ),
        label = "islandWidth",
    )
    val animatedHeight by animateDpAsState(
        targetValue = targetH.dp,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 380f,
        ),
        label = "islandHeight",
    )
    val animatedRadius by animateDpAsState(
        targetValue = targetRadius,
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "islandRadius",
    )

    val rimColor = when (mode) {
        IslandActivityMode.UNLOCKING, IslandActivityMode.CHARGING, IslandActivityMode.CALL ->
            EmeraldUnlock.copy(alpha = 0.34f)
        IslandActivityMode.BATTERY_LOW, IslandActivityMode.SCREEN_RECORDING ->
            CoralPulse.copy(alpha = 0.38f)
        IslandActivityMode.TIMER -> AmberGlow.copy(alpha = 0.30f)
        IslandActivityMode.STOPWATCH -> IndigoPulse.copy(alpha = 0.34f)
        IslandActivityMode.BLUETOOTH, IslandActivityMode.VOLUME, IslandActivityMode.MUSIC ->
            AzureAccent.copy(alpha = 0.28f)
        IslandActivityMode.NOTIFICATION -> Color.White.copy(alpha = 0.24f)
        IslandActivityMode.IDLE -> Color.White.copy(alpha = 0.14f)
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (expanded) 20.dp else 8.dp,
                shape = RoundedCornerShape(animatedRadius),
                ambientColor = Color.Black.copy(alpha = 0.72f),
                spotColor = Color.Black.copy(alpha = 0.90f),
            )
            .width(animatedWidth)
            .height(animatedHeight)
            .clip(RoundedCornerShape(animatedRadius))
            .background(PureOled)
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    listOf(rimColor, Color.White.copy(alpha = 0.05f)),
                ),
                shape = RoundedCornerShape(animatedRadius),
            )
            .testTag("dynamic_island_pill")
            .semantics { contentDescription = "Dynamic Island pill showing $mode" }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onToggleExpand,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = Triple(mode, expanded, unlockTrigger),
            transitionSpec = {
                fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(110))
            },
            label = "islandContent",
        ) { (activeMode, isExpanded, trigger) ->
            when (activeMode) {
                IslandActivityMode.IDLE -> IdleLensContent()
                IslandActivityMode.UNLOCKING -> FaceIdUnlockContent(
                    expanded = isExpanded,
                    triggerKey = trigger,
                )
                IslandActivityMode.CHARGING -> ChargingContent(
                    hasReading = telemetry.hasBatteryReading,
                    level = telemetry.batteryLevel,
                    expanded = isExpanded,
                )
                IslandActivityMode.BATTERY_LOW -> BatteryLowContent(
                    hasReading = telemetry.hasBatteryReading,
                    level = telemetry.batteryLevel,
                    expanded = isExpanded,
                )
                IslandActivityMode.MUSIC -> MusicActivityContent(
                    expanded = isExpanded,
                    isPlaying = isMusicPlaying,
                    onTogglePlay = onToggleMusicPlay,
                )
                IslandActivityMode.CALL -> CallActivityContent(
                    expanded = isExpanded,
                    accepted = callAccepted,
                    onAccept = onAcceptCall,
                    onEnd = onEndCall,
                )
                IslandActivityMode.TIMER -> TimerActivityContent(
                    expanded = isExpanded,
                    secondsRemaining = timerSeconds,
                    isRunning = isTimerRunning,
                    onToggleTimer = onToggleTimer,
                    onResetTimer = onResetTimer,
                )
                IslandActivityMode.STOPWATCH -> StopwatchActivityContent(
                    expanded = isExpanded,
                    elapsedSeconds = stopwatchSeconds,
                    isRunning = isStopwatchRunning,
                    onToggle = onToggleStopwatch,
                    onReset = onResetStopwatch,
                )
                IslandActivityMode.VOLUME -> VolumeActivityContent(
                    expanded = isExpanded,
                    percent = telemetry.volumePercent,
                    muted = telemetry.isMuted,
                )
                IslandActivityMode.BLUETOOTH -> BluetoothActivityContent(
                    expanded = isExpanded,
                    deviceName = bluetoothLabel,
                )
                IslandActivityMode.SCREEN_RECORDING -> ScreenRecordingContent(
                    expanded = isExpanded,
                    seconds = recordingSeconds,
                    onStop = onStopRecording,
                )
                IslandActivityMode.NOTIFICATION -> NotificationActivityContent(
                    expanded = isExpanded,
                    payload = notificationPayload,
                )
            }
        }
    }
}

@Composable
private fun IdleLensContent() {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(listOf(Color(0xFF1A1F2C), Color(0xFF050608)))
                )
        )
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Color(0xFF0A0D16))
                .border(0.7.dp, Color(0xFF283452), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF3E78FF).copy(alpha = 0.72f), Color(0xFF071124))
                        )
                    )
            )
        }
    }
}

@Composable
private fun FaceIdUnlockContent(
    expanded: Boolean,
    triggerKey: Int,
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        delay(60)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
        )
    }

    val value = progress.value
    val isUnlocked = value >= 0.56f
    val scanLineProgress = (value / 0.56f).coerceIn(0f, 1f)
    val checkProgress = ((value - 0.56f) / 0.44f).coerceIn(0f, 1f)

    if (expanded) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            FaceIdGlyphCanvas(
                scanProgress = scanLineProgress,
                checkProgress = checkProgress,
                isUnlocked = isUnlocked,
                modifier = Modifier.size(54.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isUnlocked) "Unlocked" else "Unlocking…",
                color = if (isUnlocked) EmeraldUnlock else TextPrimary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FaceIdGlyphCanvas(
                scanProgress = scanLineProgress,
                checkProgress = checkProgress,
                isUnlocked = isUnlocked,
                modifier = Modifier.size(21.dp),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = null,
                    tint = if (isUnlocked) EmeraldUnlock else TextSecondary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (isUnlocked) "Unlocked" else "Face ID",
                    color = if (isUnlocked) EmeraldUnlock else TextPrimary,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun FaceIdGlyphCanvas(
    scanProgress: Float,
    checkProgress: Float,
    isUnlocked: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.085f
        val cornerLen = size.minDimension * 0.25f
        val pad = stroke
        val w = size.width - pad * 2
        val h = size.height - pad * 2

        if (!isUnlocked) {
            val bracketColor = EmeraldUnlock.copy(alpha = 0.85f + 0.15f * scanProgress)
            val strokeStyle = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

            drawLine(bracketColor, Offset(pad, pad + cornerLen), Offset(pad, pad), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(bracketColor, Offset(pad, pad), Offset(pad + cornerLen, pad), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(bracketColor, Offset(pad + w - cornerLen, pad), Offset(pad + w, pad), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(bracketColor, Offset(pad + w, pad), Offset(pad + w, pad + cornerLen), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(bracketColor, Offset(pad, pad + h - cornerLen), Offset(pad, pad + h), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(bracketColor, Offset(pad, pad + h), Offset(pad + cornerLen, pad + h), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(bracketColor, Offset(pad + w - cornerLen, pad + h), Offset(pad + w, pad + h), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(bracketColor, Offset(pad + w, pad + h), Offset(pad + w, pad + h - cornerLen), strokeWidth = stroke, cap = StrokeCap.Round)

            val cx = size.width / 2f
            val cy = size.height / 2f
            drawCircle(TextPrimary, radius = stroke * 0.6f, center = Offset(cx - w * 0.16f, cy - h * 0.08f))
            drawCircle(TextPrimary, radius = stroke * 0.6f, center = Offset(cx + w * 0.16f, cy - h * 0.08f))
            drawArc(
                color = TextPrimary,
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.19f, cy - h * 0.06f),
                size = Size(w * 0.38f, h * 0.28f),
                style = strokeStyle,
            )

            val scanY = pad + h * scanProgress
            drawLine(
                color = EmeraldUnlock,
                start = Offset(pad * 0.6f, scanY),
                end = Offset(size.width - pad * 0.6f, scanY),
                strokeWidth = stroke * 0.9f,
                cap = StrokeCap.Round,
            )
        } else {
            drawCircle(
                color = EmeraldUnlock,
                radius = size.minDimension * 0.44f,
                style = Stroke(width = stroke),
            )
            val checkPath = Path().apply {
                val p0x = size.width * 0.28f
                val p0y = size.height * 0.52f
                val p1x = size.width * 0.44f
                val p1y = size.height * 0.67f
                val p2x = size.width * 0.73f
                val p2y = size.height * 0.36f
                moveTo(p0x, p0y)
                if (checkProgress < 0.45f) {
                    val t = checkProgress / 0.45f
                    lineTo(p0x + (p1x - p0x) * t, p0y + (p1y - p0y) * t)
                } else {
                    val t = ((checkProgress - 0.45f) / 0.55f).coerceIn(0f, 1f)
                    lineTo(p1x, p1y)
                    lineTo(p1x + (p2x - p1x) * t, p1y + (p2y - p1y) * t)
                }
            }
            drawPath(
                path = checkPath,
                color = EmeraldUnlock,
                style = Stroke(width = stroke * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun ChargingContent(hasReading: Boolean, level: Int, expanded: Boolean) {
    val pctText = if (hasReading) "${level.coerceIn(0, 100)}%" else "—"
    if (expanded) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(EmeraldUnlock.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = EmeraldUnlock, modifier = Modifier.size(18.dp))
                    }
                    Column {
                        Text("Charging", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Live power state", color = TextSecondary, fontFamily = BodyFontFamily, fontSize = 11.sp)
                    }
                }
                Text(pctText, color = EmeraldUnlock, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { if (hasReading) level.coerceIn(0, 100) / 100f else 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = EmeraldUnlock,
                trackColor = EmeraldUnlock.copy(alpha = 0.18f),
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Charging", color = TextPrimary, fontFamily = BodyFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(pctText, color = EmeraldUnlock, fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = EmeraldUnlock, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun BatteryLowContent(hasReading: Boolean, level: Int, expanded: Boolean) {
    val pctText = if (hasReading) "${level.coerceIn(0, 100)}%" else "Low"
    if (expanded) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.BatteryAlert, contentDescription = null, tint = CoralPulse, modifier = Modifier.size(22.dp))
                    Column {
                        Text("Low Battery", color = CoralPulse, fontFamily = DisplayFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Connect charger soon", color = TextSecondary, fontFamily = BodyFontFamily, fontSize = 11.sp)
                    }
                }
                Text(pctText, color = CoralPulse, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { if (hasReading) level.coerceIn(0, 100) / 100f else 0.12f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = CoralPulse,
                trackColor = CoralPulse.copy(alpha = 0.2f),
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Low Battery", color = CoralPulse, fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(pctText, color = CoralPulse, fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                Icon(Icons.Rounded.BatteryAlert, contentDescription = null, tint = CoralPulse, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun CallActivityContent(
    expanded: Boolean,
    accepted: Boolean,
    onAccept: () -> Unit,
    onEnd: () -> Unit,
) {
    if (expanded) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (accepted) "Connected (Preview)" else "Incoming Call (Preview)",
                    color = EmeraldUnlock,
                    fontFamily = BodyFontFamily,
                    fontSize = 11.sp,
                )
                Text(
                    text = "Voice Call",
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    maxLines = 1,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(
                    onClick = onEnd,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CoralPulse),
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "Decline call", tint = Color.White)
                }
                if (!accepted) {
                    IconButton(
                        onClick = onAccept,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(EmeraldUnlock),
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Accept call", tint = Color.White)
                    }
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.Call, contentDescription = null, tint = EmeraldUnlock, modifier = Modifier.size(15.dp))
                Text(
                    text = if (accepted) "Active" else "Call",
                    color = EmeraldUnlock,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                )
            }
            AudioWaveformBars(isPlaying = true, barCount = 4, modifier = Modifier.size(width = 20.dp, height = 14.dp))
        }
    }
}

@Composable
private fun MusicActivityContent(
    expanded: Boolean,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_demo_album_1798413520436)
    } else null

    if (expanded) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    AsyncImage(
                        model = R.drawable.img_demo_album_1798413520436,
                        contentDescription = "Album artwork",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Column {
                        Text(
                            text = if (isPlaying) "Audio Playing" else "Media Paused",
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Live audio indicator",
                            color = TextSecondary,
                            fontFamily = BodyFontFamily,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                }
                AudioWaveformBars(
                    isPlaying = isPlaying,
                    barCount = 5,
                    modifier = Modifier.size(width = 28.dp, height = 20.dp),
                )
            }

            LinearProgressIndicator(
                progress = { if (isPlaying) 0.58f else 0.35f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = TextPrimary,
                trackColor = Color.White.copy(alpha = 0.22f),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onTogglePlay) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", tint = TextPrimary)
                }
                IconButton(onClick = onTogglePlay) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = TextPrimary,
                        modifier = Modifier.size(30.dp),
                    )
                }
                IconButton(onClick = onTogglePlay) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = TextPrimary)
                }
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            AsyncImage(
                model = R.drawable.img_demo_album_1798413520436,
                contentDescription = "Album artwork",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp)),
            )
            AudioWaveformBars(
                isPlaying = isPlaying,
                barCount = 4,
                modifier = Modifier.size(width = 20.dp, height = 16.dp),
            )
        }
    }
}

@Composable
private fun AudioWaveformBars(
    isPlaying: Boolean,
    barCount: Int,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "waveform")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )

    val colors = listOf(AzureAccent, IndigoPulse, Color(0xFFBF5AF2), Color(0xFF64D2FF), AzureAccent)

    Canvas(modifier = modifier) {
        val gap = 2.dp.toPx()
        val barW = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val amplitude = if (isPlaying) {
                0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin(phase + i * 0.9f))
            } else {
                0.22f
            }
            val h = (size.height * amplitude).coerceAtLeast(3.dp.toPx())
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = colors[i % colors.size],
                topLeft = Offset(i * (barW + gap), y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

@Composable
private fun TimerActivityContent(
    expanded: Boolean,
    secondsRemaining: Int,
    isRunning: Boolean,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
) {
    val formatted = String.format(Locale.US, "%d:%02d", secondsRemaining / 60, secondsRemaining % 60)

    if (expanded) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onToggleTimer,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(AmberGlow.copy(alpha = 0.22f)),
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isRunning) "Pause timer" else "Resume timer",
                        tint = AmberGlow,
                    )
                }
                IconButton(
                    onClick = onResetTimer,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", tint = TextPrimary)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Timer", color = AmberGlow, fontFamily = BodyFontFamily, fontSize = 11.sp)
                Text(formatted, color = AmberGlow, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, maxLines = 1)
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(Icons.Rounded.Timer, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(16.dp))
            Text(formatted, color = AmberGlow, fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
        }
    }
}

@Composable
private fun StopwatchActivityContent(
    expanded: Boolean,
    elapsedSeconds: Int,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit,
) {
    val formatted = String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)

    if (expanded) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(IndigoPulse.copy(alpha = 0.28f)),
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isRunning) "Pause stopwatch" else "Start stopwatch",
                        tint = AzureAccent,
                    )
                }
                IconButton(
                    onClick = onReset,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset stopwatch", tint = TextPrimary)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Stopwatch", color = AzureAccent, fontFamily = BodyFontFamily, fontSize = 11.sp)
                Text(formatted, color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, maxLines = 1)
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(Icons.Rounded.TimerOff, contentDescription = null, tint = AzureAccent, modifier = Modifier.size(16.dp))
            Text(formatted, color = TextPrimary, fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
        }
    }
}

@Composable
private fun VolumeActivityContent(
    expanded: Boolean,
    percent: Int,
    muted: Boolean,
) {
    val icon = if (muted || percent == 0) Icons.AutoMirrored.Rounded.VolumeMute else Icons.AutoMirrored.Rounded.VolumeUp
    val tint = if (muted || percent == 0) CoralPulse else AzureAccent
    if (expanded) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    Text(if (muted) "Muted" else "Media Volume", color = TextPrimary, fontFamily = DisplayFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                Text("$percent%", color = tint, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { percent.coerceIn(0, 100) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = tint,
                trackColor = Color.White.copy(alpha = 0.18f),
            )
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            LinearProgressIndicator(
                progress = { percent.coerceIn(0, 100) / 100f },
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = tint,
                trackColor = Color.White.copy(alpha = 0.2f),
            )
            Text("$percent%", color = TextPrimary, fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
        }
    }
}

@Composable
private fun BluetoothActivityContent(
    expanded: Boolean,
    deviceName: String,
) {
    if (expanded) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(AzureAccent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.BluetoothConnected, contentDescription = null, tint = AzureAccent, modifier = Modifier.size(21.dp))
            }
            Column {
                Text("Connected", color = AzureAccent, fontFamily = BodyFontFamily, fontSize = 11.sp)
                Text(
                    text = deviceName,
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(Icons.Rounded.BluetoothConnected, contentDescription = null, tint = AzureAccent, modifier = Modifier.size(16.dp))
            Text(
                text = deviceName,
                color = TextPrimary,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ScreenRecordingContent(
    expanded: Boolean,
    seconds: Int,
    onStop: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "recPulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "recAlpha",
    )
    val formatted = String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)

    if (expanded) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.Rounded.FiberManualRecord,
                    contentDescription = null,
                    tint = CoralPulse,
                    modifier = Modifier
                        .size(18.dp)
                        .alpha(pulseAlpha),
                )
                Column {
                    Text("Recording Indicator", color = TextSecondary, fontFamily = BodyFontFamily, fontSize = 11.sp)
                    Text(formatted, color = CoralPulse, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
            }
            IconButton(
                onClick = onStop,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(CoralPulse.copy(alpha = 0.2f)),
            ) {
                Icon(Icons.Rounded.Stop, contentDescription = "Stop recording indicator", tint = CoralPulse)
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = Icons.Rounded.FiberManualRecord,
                contentDescription = null,
                tint = CoralPulse,
                modifier = Modifier
                    .size(14.dp)
                    .alpha(pulseAlpha),
            )
            Text(formatted, color = CoralPulse, fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun NotificationActivityContent(
    expanded: Boolean,
    payload: IslandNotificationPayload,
) {
    if (expanded) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(AzureAccent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = AzureAccent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = payload.title,
                    color = TextPrimary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = payload.message,
                    color = TextSecondary,
                    fontFamily = BodyFontFamily,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = AzureAccent, modifier = Modifier.size(15.dp))
            Text(
                text = payload.title,
                color = TextPrimary,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
