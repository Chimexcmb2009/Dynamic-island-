package com.example.data

enum class IslandActivityMode {
    IDLE,
    UNLOCKING,
    CHARGING,
    MUSIC,
    TIMER,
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

data class IslandSettings(
    val isOverlayEnabled: Boolean = false,
    val showIosStatusBar: Boolean = true,
    val statusBarTheme: StatusBarTheme = StatusBarTheme.OLED_BLACK,
    val anchor: CameraAnchor = CameraAnchor.CENTER,
    val pillWidthDp: Float = 122f,
    val pillHeightDp: Float = 36f,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 10f,
    val cornerRadiusDp: Float = 22f,
    val statusBarHeightDp: Float = 46f,
    val showBatteryPercent: Boolean = true,
    val use24HourClock: Boolean = false,
    val showNetworkBadge: Boolean = true,
    val animateOnUnlock: Boolean = true,
    val animateOnCharging: Boolean = true,
    val hapticFeedback: Boolean = true,
    val autoStartOnBoot: Boolean = true,
    val mirrorMusicPlayback: Boolean = true,
)

data class DeviceTelemetry(
    val batteryLevel: Int = 84,
    val isCharging: Boolean = false,
    val isWifiConnected: Boolean = true,
    val wifiBars: Int = 3,
    val isCellularConnected: Boolean = true,
    val cellularBars: Int = 4,
    val networkLabel: String = "5G",
    val clockText: String = "9:41",
    val clock24Text: String = "09:41",
    val isAudioPlaying: Boolean = false,
    val dateLabel: String = "Mon, Dec 27",
)

data class CutoutMetrics(
    val detected: Boolean = false,
    val anchor: CameraAnchor = CameraAnchor.CENTER,
    val suggestedWidthDp: Float = 122f,
    val suggestedHeightDp: Float = 36f,
    val suggestedOffsetYDp: Float = 10f,
    val suggestedOffsetXDp: Float = 0f,
)
