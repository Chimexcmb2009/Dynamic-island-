package com.example.data

enum class IslandActivityMode {
    IDLE,
    UNLOCKING,
    CHARGING,
    BATTERY_LOW,
    MUSIC,
    CALL,
    TIMER,
    STOPWATCH,
    VOLUME,
    BLUETOOTH,
    SCREEN_RECORDING,
    NOTIFICATION,
}

enum class StatusBarMode(val label: String, val description: String) {
    ISLAND_ONLY(
        "Island Only",
        "Pure camera-pinned pill. Keeps native XOS status bar visible with zero duplication.",
    ),
    MINI_WINGS(
        "Telemetry Wings",
        "Compact live indicators beside the pill without painting over the full status bar.",
    ),
    FULL_IOS_BAR(
        "Full Bar (Opt-In)",
        "Draws a full-width top bar. Note: non-root Android cannot hide native SystemUI underneath.",
    ),
}

enum class StatusBarTheme(val label: String) {
    OLED_BLACK("OLED Black"),
    GLASS_DARK("Dark Glass"),
    TRANSPARENT("Clear"),
    LIGHT_GLASS("Light Glass"),
}

enum class CameraAnchor(val label: String) {
    CENTER("Center"),
    LEFT("Left"),
    RIGHT("Right"),
}

enum class CutoutConfidence(val label: String) {
    EXACT_BOUNDING_RECT("Exact DisplayCutout"),
    SAFE_INSET_FALLBACK("Safe Inset Fallback"),
    MANUAL_CALIBRATION("Manual Calibration"),
}

enum class KeyguardPhase(val label: String) {
    INTERACTIVE_UNLOCKED("Unlocked"),
    LOCKED_SCREEN_ON("Locked (Screen On)"),
    SCREEN_OFF("Screen Off"),
}

data class IslandSettings(
    val isOverlayEnabled: Boolean = false,
    val statusBarMode: StatusBarMode = StatusBarMode.ISLAND_ONLY,
    val statusBarTheme: StatusBarTheme = StatusBarTheme.OLED_BLACK,
    val anchor: CameraAnchor = CameraAnchor.CENTER,
    val useAutoCutoutAlignment: Boolean = true,
    val pillWidthDp: Float = 114f,
    val pillHeightDp: Float = 32f,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
    val cornerRadiusDp: Float = 20f,
    val statusBarHeightDp: Float = 44f,
    val showBatteryPercent: Boolean = true,
    val use24HourClock: Boolean = false,
    val showNetworkBadge: Boolean = true,
    val animateOnUnlock: Boolean = true,
    val animateOnCharging: Boolean = true,
    val animateOnBatteryLow: Boolean = true,
    val animateOnVolume: Boolean = true,
    val animateOnBluetooth: Boolean = true,
    val mirrorMusicPlayback: Boolean = true,
    val hideInLandscape: Boolean = false,
    val hapticFeedback: Boolean = true,
    val autoStartOnBoot: Boolean = true,
    val launcherIconVisible: Boolean = true,
    val xosCoexistenceMode: Boolean = true,
) {
    val drawsFullStatusBar: Boolean
        get() = statusBarMode == StatusBarMode.FULL_IOS_BAR
}

data class DeviceTelemetry(
    val hasBatteryReading: Boolean = false,
    val batteryLevel: Int = 0,
    val isCharging: Boolean = false,
    val isBatteryLow: Boolean = false,
    val isWifiConnected: Boolean = false,
    val wifiValidated: Boolean = false,
    val wifiBars: Int = 0,
    val isCellularConnected: Boolean = false,
    val cellularBars: Int = 0,
    val networkLabel: String = "Offline",
    val clockText: String = "",
    val clock24Text: String = "",
    val dateLabel: String = "",
    val isAudioPlaying: Boolean = false,
    val volumePercent: Int = 0,
    val isMuted: Boolean = false,
    val bluetoothConnectedName: String? = null,
    val isPowerSaveMode: Boolean = false,
    val isInteractive: Boolean = true,
    val isKeyguardLocked: Boolean = false,
) {
    val keyguardPhase: KeyguardPhase
        get() = when {
            !isInteractive -> KeyguardPhase.SCREEN_OFF
            isKeyguardLocked -> KeyguardPhase.LOCKED_SCREEN_ON
            else -> KeyguardPhase.INTERACTIVE_UNLOCKED
        }
}

data class CutoutMetrics(
    val detected: Boolean = false,
    val confidence: CutoutConfidence = CutoutConfidence.MANUAL_CALIBRATION,
    val anchor: CameraAnchor = CameraAnchor.CENTER,
    val screenWidthPx: Int = 0,
    val screenHeightPx: Int = 0,
    val density: Float = 1f,
    val rotationDegrees: Int = 0,
    val statusBarHeightPx: Int = 0,
    val safeInsetTopPx: Int = 0,
    val cutoutLeftPx: Int = 0,
    val cutoutTopPx: Int = 0,
    val cutoutRightPx: Int = 0,
    val cutoutBottomPx: Int = 0,
    val suggestedWidthDp: Float = 114f,
    val suggestedHeightDp: Float = 32f,
    val suggestedOffsetYDp: Float = 10f,
    val suggestedOffsetXDp: Float = 0f,
    val deviceModel: String = "",
) {
    val cutoutWidthPx: Int get() = (cutoutRightPx - cutoutLeftPx).coerceAtLeast(0)
    val cutoutHeightPx: Int get() = (cutoutBottomPx - cutoutTopPx).coerceAtLeast(0)
    val cutoutCenterXPx: Float get() = if (detected) (cutoutLeftPx + cutoutRightPx) / 2f else screenWidthPx / 2f
    val cutoutCenterYPx: Float get() = if (detected) (cutoutTopPx + cutoutBottomPx) / 2f else safeInsetTopPx.coerceAtLeast(statusBarHeightPx) / 2f
}

data class ResolvedIslandLayout(
    val windowLeftPx: Int,
    val windowTopPx: Int,
    val pillCenterXPx: Float,
    val pillCenterYPx: Float,
    val pillWidthPx: Int,
    val pillHeightPx: Int,
    val confidence: CutoutConfidence,
)

data class IslandNotificationPayload(
    val title: String,
    val message: String,
    val sourceLabel: String = "System",
)
