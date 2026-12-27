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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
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
import com.example.data.IslandSettings
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldUnlock
import com.example.ui.theme.IndigoPulse
import com.example.ui.theme.PureOled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun DynamicIslandPill(
    settings: IslandSettings,
    telemetry: DeviceTelemetry,
    mode: IslandActivityMode,
    expanded: Boolean,
    unlockTrigger: Int,
    timerSeconds: Int,
    isTimerRunning: Boolean,
    isMusicPlaying: Boolean,
    onToggleExpand: () -> Unit,
    onToggleMusicPlay: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetWidth = when {
        expanded && mode == IslandActivityMode.MUSIC -> 332.dp
        expanded && mode == IslandActivityMode.TIMER -> 312.dp
        expanded && mode == IslandActivityMode.CHARGING -> 288.dp
        expanded && mode == IslandActivityMode.UNLOCKING -> 212.dp
        mode == IslandActivityMode.UNLOCKING -> 178.dp
        mode == IslandActivityMode.MUSIC -> (settings.pillWidthDp + 84f).coerceAtLeast(196f).dp
        mode == IslandActivityMode.TIMER -> (settings.pillWidthDp + 76f).coerceAtLeast(188f).dp
        mode == IslandActivityMode.CHARGING -> (settings.pillWidthDp + 86f).coerceAtLeast(204f).dp
        else -> settings.pillWidthDp.dp
    }

    val targetHeight = when {
        expanded && mode == IslandActivityMode.MUSIC -> 156.dp
        expanded && mode == IslandActivityMode.TIMER -> 88.dp
        expanded && mode == IslandActivityMode.CHARGING -> 78.dp
        expanded && mode == IslandActivityMode.UNLOCKING -> 116.dp
        mode == IslandActivityMode.UNLOCKING -> (settings.pillHeightDp + 10f).coerceAtLeast(44f).dp
        mode == IslandActivityMode.IDLE -> settings.pillHeightDp.dp
        else -> (settings.pillHeightDp + 2f).coerceAtLeast(36f).dp
    }

    val targetRadius = when {
        expanded && mode == IslandActivityMode.MUSIC -> 38.dp
        expanded -> 32.dp
        else -> settings.cornerRadiusDp.dp
    }

    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "islandWidth",
    )
    val animatedHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow,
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
        IslandActivityMode.UNLOCKING -> EmeraldUnlock.copy(alpha = 0.36f)
        IslandActivityMode.CHARGING -> EmeraldUnlock.copy(alpha = 0.28f)
        IslandActivityMode.TIMER -> AmberGlow.copy(alpha = 0.26f)
        IslandActivityMode.MUSIC -> AzureAccent.copy(alpha = 0.20f)
        IslandActivityMode.IDLE -> Color.White.copy(alpha = 0.14f)
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (expanded) 22.dp else 10.dp,
                shape = RoundedCornerShape(animatedRadius),
                ambientColor = Color.Black.copy(alpha = 0.7f),
                spotColor = Color.Black.copy(alpha = 0.9f),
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
                fadeIn(tween(190, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(120))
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
                    level = telemetry.batteryLevel,
                    expanded = isExpanded,
                )
                IslandActivityMode.MUSIC -> MusicActivityContent(
                    expanded = isExpanded,
                    isPlaying = isMusicPlaying,
                    onTogglePlay = onToggleMusicPlay,
                )
                IslandActivityMode.TIMER -> TimerActivityContent(
                    expanded = isExpanded,
                    secondsRemaining = timerSeconds,
                    isRunning = isTimerRunning,
                    onToggleTimer = onToggleTimer,
                    onResetTimer = onResetTimer,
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
        // Subtle IR / proximity sensor pill sheen on left
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF1A1F2C), Color(0xFF050608)),
                    )
                )
        )
        // Front camera sapphire lens ring on right
        Box(
            modifier = Modifier
                .size(13.dp)
                .clip(CircleShape)
                .background(Color(0xFF0B0E18))
                .border(0.7.dp, Color(0xFF283452), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF3E78FF).copy(alpha = 0.72f), Color(0xFF071124)),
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
    // 0f -> 0.55f: Face ID scan brackets & sweep line
    // 0.55f -> 1f: Morph to unlocked emerald padlock + crisp checkmark stroke
    val progress = remember { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        delay(80)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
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
                modifier = Modifier.size(56.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isUnlocked) "Face ID Unlocked" else "Scanning Face ID…",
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
                modifier = Modifier.size(22.dp),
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
            val bracketColor = Color(0xFF30D158).copy(alpha = 0.85f + 0.15f * scanProgress)
            val strokeStyle = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)

            // Four corner brackets
            drawLine(bracketColor, Offset(pad, pad + cornerLen), Offset(pad, pad), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(bracketColor, Offset(pad, pad), Offset(pad + cornerLen, pad), strokeWidth = stroke, cap = StrokeCap.Round)

            drawLine(bracketColor, Offset(pad + w - cornerLen, pad), Offset(pad + w, pad), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(bracketColor, Offset(pad + w, pad), Offset(pad + w, pad + cornerLen), strokeWidth = stroke, cap = StrokeCap.Round)

            drawLine(bracketColor, Offset(pad, pad + h - cornerLen), Offset(pad, pad + h), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(bracketColor, Offset(pad, pad + h), Offset(pad + cornerLen, pad + h), strokeWidth = stroke, cap = StrokeCap.Round)

            drawLine(bracketColor, Offset(pad + w - cornerLen, pad + h), Offset(pad + w, pad + h), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(bracketColor, Offset(pad + w, pad + h), Offset(pad + w, pad + h - cornerLen), strokeWidth = stroke, cap = StrokeCap.Round)

            // Minimal face smile & eyes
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

            // Scanning emerald laser line sweeping down
            val scanY = pad + h * scanProgress
            drawLine(
                color = EmeraldUnlock,
                startAngleHack = null,
                start = Offset(pad * 0.6f, scanY),
                end = Offset(size.width - pad * 0.6f, scanY),
                strokeWidth = stroke * 0.9f,
            )
        } else {
            // Crisp emerald circle + animated checkmark stroke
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLine(
    color: Color,
    startAngleHack: Unit?,
    start: Offset,
    end: Offset,
    strokeWidth: Float,
) {
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
    )
}

@Composable
private fun ChargingContent(
    level: Int,
    expanded: Boolean,
) {
    val pct = level.coerceIn(0, 100)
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
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = EmeraldUnlock,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Charging",
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = "Live device battery",
                            color = TextSecondary,
                            fontFamily = BodyFontFamily,
                            fontSize = 11.sp,
                        )
                    }
                }
                Text(
                    text = "$pct%",
                    color = EmeraldUnlock,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { pct / 100f },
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
            Text(
                text = "Charging",
                color = TextPrimary,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                maxLines = 1,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "$pct%",
                    color = EmeraldUnlock,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = EmeraldUnlock,
                    modifier = Modifier.size(15.dp),
                )
            }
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
                            text = "Midnight Prism",
                            color = TextPrimary,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Neon Horizon • Spatial Audio",
                            color = TextSecondary,
                            fontFamily = BodyFontFamily,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                AudioWaveformBars(
                    isPlaying = isPlaying,
                    barCount = 5,
                    modifier = Modifier.size(width = 28.dp, height = 20.dp),
                )
            }

            Column {
                LinearProgressIndicator(
                    progress = { if (isPlaying) 0.62f else 0.44f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = TextPrimary,
                    trackColor = Color.White.copy(alpha = 0.22f),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("1:48", color = TextSecondary, fontFamily = BodyFontFamily, fontSize = 10.sp)
                    Text("-1:12", color = TextSecondary, fontFamily = BodyFontFamily, fontSize = 10.sp)
                }
            }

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
    val mins = secondsRemaining / 60
    val secs = secondsRemaining % 60
    val formatted = String.format(java.util.Locale.US, "%d:%02d", mins, secs)

    if (expanded) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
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
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset timer",
                        tint = TextPrimary,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Timer",
                    color = AmberGlow,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                )
                Text(
                    text = formatted,
                    color = AmberGlow,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    maxLines = 1,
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
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = AmberGlow,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = formatted,
                color = AmberGlow,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
            )
        }
    }
}
