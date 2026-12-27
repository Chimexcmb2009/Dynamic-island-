package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceTelemetry
import com.example.data.IslandSettings
import com.example.data.StatusBarTheme
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.EmeraldUnlock
import com.example.ui.theme.PureOled
import com.example.ui.theme.TextPrimary

/**
 * Pixel-crisp 4-bar cellular signal indicator matching iOS proportions.
 */
@Composable
fun IosSignalBars(
    level: Int,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val clamped = level.coerceIn(0, 4)
    Canvas(
        modifier = modifier
            .size(width = 18.dp, height = 11.dp)
            .semantics { contentDescription = "Cellular signal $clamped of 4 bars" },
    ) {
        val barWidth = size.width * 0.175f
        val gap = (size.width - (barWidth * 4f)) / 3f
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
        val heightFractions = floatArrayOf(0.38f, 0.58f, 0.78f, 1.0f)

        for (i in 0 until 4) {
            val h = size.height * heightFractions[i]
            val x = i * (barWidth + gap)
            val y = size.height - h
            val color = if (i < clamped) tint else tint.copy(alpha = 0.28f)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = corner,
            )
        }
    }
}

/**
 * Smooth 3-arc iOS Wi-Fi glyph with active/inactive signal fading.
 */
@Composable
fun IosWifiGlyph(
    level: Int,
    connected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val activeArcs = if (!connected) 0 else level.coerceIn(1, 3)
    Canvas(
        modifier = modifier
            .size(width = 16.dp, height = 11.5.dp)
            .semantics {
                contentDescription = if (connected) "Wi-Fi connected" else "Wi-Fi disconnected"
            },
    ) {
        val cx = size.width / 2f
        val baseY = size.height * 0.90f
        val strokeWidth = size.height * 0.145f

        drawCircle(
            color = if (activeArcs >= 1) tint else tint.copy(alpha = 0.28f),
            radius = strokeWidth * 0.72f,
            center = Offset(cx, baseY - strokeWidth * 0.45f),
        )

        val radii = floatArrayOf(size.height * 0.36f, size.height * 0.62f, size.height * 0.88f)
        val sweep = 94f
        val start = 270f - sweep / 2f

        for (idx in radii.indices) {
            val r = radii[idx]
            val active = activeArcs >= (idx + 1)
            drawArc(
                color = if (active) tint else tint.copy(alpha = 0.26f),
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(cx - r, baseY - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
    }
}

/**
 * Rounded capsule battery icon with terminal nub, dynamic fill color
 * (green charging, yellow power-save, red <=20%), and honest reading display.
 */
@Composable
fun IosBatteryCapsule(
    hasReading: Boolean,
    level: Int,
    isCharging: Boolean,
    isPowerSaveMode: Boolean,
    showPercentInside: Boolean,
    tint: Color,
    inverseTint: Color,
    modifier: Modifier = Modifier,
) {
    val pct = level.coerceIn(0, 100)
    val fillColor = when {
        !hasReading -> tint.copy(alpha = 0.35f)
        isCharging -> EmeraldUnlock
        isPowerSaveMode -> AmberGlow
        pct <= 20 -> CoralPulse
        else -> tint
    }

    Row(
        modifier = modifier.semantics {
            contentDescription = when {
                !hasReading -> "Battery reading unavailable"
                isCharging -> "Battery $pct percent, charging"
                else -> "Battery $pct percent"
            }
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(width = 25.dp, height = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = 1.dp.toPx()
                val bodyWidth = size.width - 2.6.dp.toPx()
                val radius = 3.6.dp.toPx()

                drawRoundRect(
                    color = tint.copy(alpha = 0.30f),
                    topLeft = Offset(0f, stroke * 0.5f),
                    size = Size(bodyWidth, size.height - stroke),
                    cornerRadius = CornerRadius(radius, radius),
                )

                if (hasReading) {
                    val fraction = (pct / 100f).coerceIn(0.06f, 1f)
                    if (showPercentInside) {
                        val clipWidth = (bodyWidth * fraction).coerceAtLeast(radius * 1.4f)
                        drawRoundRect(
                            color = fillColor,
                            topLeft = Offset(0f, stroke * 0.5f),
                            size = Size(clipWidth, size.height - stroke),
                            cornerRadius = CornerRadius(radius, radius),
                        )
                    } else {
                        drawRoundRect(
                            color = tint.copy(alpha = 0.45f),
                            topLeft = Offset(stroke * 0.5f, stroke * 0.5f),
                            size = Size(bodyWidth - stroke, size.height - stroke),
                            cornerRadius = CornerRadius(radius, radius),
                            style = Stroke(width = stroke),
                        )
                        val inset = stroke * 1.6f
                        val innerW = (bodyWidth - inset * 2f) * (pct / 100f)
                        drawRoundRect(
                            color = fillColor,
                            topLeft = Offset(inset, inset),
                            size = Size(innerW.coerceAtLeast(2.dp.toPx()), size.height - inset * 2f),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        )
                    }
                }

                val nubW = 1.7.dp.toPx()
                val nubH = size.height * 0.36f
                drawRoundRect(
                    color = tint.copy(alpha = 0.45f),
                    topLeft = Offset(bodyWidth + 0.9.dp.toPx(), (size.height - nubH) / 2f),
                    size = Size(nubW, nubH),
                    cornerRadius = CornerRadius(nubW / 2f, nubW / 2f),
                )
            }

            if (showPercentInside) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = if (hasReading) "$pct" else "–",
                        color = if (isCharging) Color.White else inverseTint,
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.sp,
                        lineHeight = 8.sp,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                    )
                    if (isCharging && hasReading) {
                        ChargingMiniBolt(
                            tint = Color.White,
                            modifier = Modifier
                                .padding(start = 0.5.dp)
                                .size(width = 4.5.dp, height = 7.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChargingMiniBolt(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.62f, 0f)
            lineTo(0f, size.height * 0.58f)
            lineTo(size.width * 0.48f, size.height * 0.58f)
            lineTo(size.width * 0.34f, size.height)
            lineTo(size.width, size.height * 0.42f)
            lineTo(size.width * 0.52f, size.height * 0.42f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

/**
 * Compact non-overlapping telemetry wings tucked tightly to either side of
 * the camera island without covering the full native XOS status bar.
 */
@Composable
fun MiniTelemetryWings(
    telemetry: DeviceTelemetry,
    settings: IslandSettings,
    centerGapDp: Float,
    modifier: Modifier = Modifier,
) {
    val clockLabel = if (settings.use24HourClock) telemetry.clock24Text else telemetry.clockText
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (clockLabel.isNotBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = clockLabel,
                    color = TextPrimary,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = Modifier.width((centerGapDp + 8f).dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (telemetry.isWifiConnected) {
                IosWifiGlyph(level = telemetry.wifiBars, connected = true, tint = TextPrimary)
            } else {
                IosSignalBars(level = telemetry.cellularBars, tint = TextPrimary)
            }
            IosBatteryCapsule(
                hasReading = telemetry.hasBatteryReading,
                level = telemetry.batteryLevel,
                isCharging = telemetry.isCharging,
                isPowerSaveMode = telemetry.isPowerSaveMode,
                showPercentInside = settings.showBatteryPercent,
                tint = TextPrimary,
                inverseTint = Color(0xFF0A0A0D),
            )
        }
    }
}

/**
 * Complete iOS-style status bar row used inside the Lock Companion,
 * Studio Preview, and opt-in full-bar overlay mode.
 */
@Composable
fun IosStatusBarRow(
    telemetry: DeviceTelemetry,
    settings: IslandSettings,
    modifier: Modifier = Modifier,
) {
    val isLight = settings.statusBarTheme == StatusBarTheme.LIGHT_GLASS
    val tint = if (isLight) Color(0xFF111114) else TextPrimary
    val inverseTint = if (isLight) Color(0xFFF5F5F7) else Color(0xFF0A0A0D)

    val bgModifier = when (settings.statusBarTheme) {
        StatusBarTheme.OLED_BLACK -> Modifier.background(PureOled)
        StatusBarTheme.GLASS_DARK -> Modifier.background(
            Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.80f), Color.Black.copy(alpha = 0.45f))
            )
        )
        StatusBarTheme.LIGHT_GLASS -> Modifier.background(
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.88f), Color.White.copy(alpha = 0.68f))
            )
        )
        StatusBarTheme.TRANSPARENT -> Modifier
    }

    val clockLabel = if (settings.use24HourClock) telemetry.clock24Text else telemetry.clockText

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(bgModifier)
            .height(settings.statusBarHeightDp.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = clockLabel.ifBlank { "--:--" },
            color = tint,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            letterSpacing = (-0.2).sp,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )

        Spacer(modifier = Modifier.width((settings.pillWidthDp * 0.78f).dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.5.dp),
        ) {
            IosSignalBars(
                level = telemetry.cellularBars,
                tint = tint,
            )

            if (telemetry.isWifiConnected) {
                IosWifiGlyph(
                    level = telemetry.wifiBars,
                    connected = true,
                    tint = tint,
                )
            } else if (settings.showNetworkBadge) {
                Text(
                    text = telemetry.networkLabel,
                    color = tint,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = (-0.3).sp,
                    maxLines = 1,
                )
            }

            IosBatteryCapsule(
                hasReading = telemetry.hasBatteryReading,
                level = telemetry.batteryLevel,
                isCharging = telemetry.isCharging,
                isPowerSaveMode = telemetry.isPowerSaveMode,
                showPercentInside = settings.showBatteryPercent,
                tint = tint,
                inverseTint = inverseTint,
            )
        }
    }
}
