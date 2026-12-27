package com.example.overlay

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import com.example.data.CutoutMetrics
import com.example.data.IslandActivityMode
import com.example.data.IslandNotificationPayload
import com.example.data.IslandSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Shared single-source-of-truth state bridge coordinating overlay service,
 * Settings/Studio UI, Lock Companion, and exported Activity Launcher entrypoints.
 */
object IslandStateBridge {

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _activeMode = MutableStateFlow(IslandActivityMode.IDLE)
    val activeMode: StateFlow<IslandActivityMode> = _activeMode.asStateFlow()

    private val _isExpanded = MutableStateFlow(false)
    val isExpanded: StateFlow<Boolean> = _isExpanded.asStateFlow()

    private val _unlockTrigger = MutableStateFlow(0)
    val unlockTrigger: StateFlow<Int> = _unlockTrigger.asStateFlow()

    private val _isMusicDemoPlaying = MutableStateFlow(true)
    val isMusicDemoPlaying: StateFlow<Boolean> = _isMusicDemoPlaying.asStateFlow()

    private val _timerSeconds = MutableStateFlow(90)
    val timerSeconds: StateFlow<Int> = _timerSeconds.asStateFlow()

    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()

    private val _stopwatchSeconds = MutableStateFlow(0)
    val stopwatchSeconds: StateFlow<Int> = _stopwatchSeconds.asStateFlow()

    private val _isStopwatchRunning = MutableStateFlow(false)
    val isStopwatchRunning: StateFlow<Boolean> = _isStopwatchRunning.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    private val _isRecordingActive = MutableStateFlow(false)
    val isRecordingActive: StateFlow<Boolean> = _isRecordingActive.asStateFlow()

    private val _notificationPayload = MutableStateFlow(
        IslandNotificationPayload(
            title = "Aura Island",
            message = "Overlay active and aligned to camera cutout.",
            sourceLabel = "Status",
        )
    )
    val notificationPayload: StateFlow<IslandNotificationPayload> = _notificationPayload.asStateFlow()

    private val _bluetoothLabel = MutableStateFlow("Bluetooth Audio")
    val bluetoothLabel: StateFlow<String> = _bluetoothLabel.asStateFlow()

    private val _callAccepted = MutableStateFlow(false)
    val callAccepted: StateFlow<Boolean> = _callAccepted.asStateFlow()

    private val _latestSettings = MutableStateFlow(IslandSettings())
    val latestSettings: StateFlow<IslandSettings> = _latestSettings.asStateFlow()

    private val _latestCutoutMetrics = MutableStateFlow(CutoutMetrics())
    val latestCutoutMetrics: StateFlow<CutoutMetrics> = _latestCutoutMetrics.asStateFlow()

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun updateSettings(settings: IslandSettings) {
        _latestSettings.value = settings
    }

    fun updateCutoutMetrics(metrics: CutoutMetrics) {
        _latestCutoutMetrics.value = metrics
    }

    fun setMode(mode: IslandActivityMode, expand: Boolean = false) {
        _activeMode.value = mode
        _isExpanded.value = expand
        when (mode) {
            IslandActivityMode.UNLOCKING -> _unlockTrigger.update { it + 1 }
            IslandActivityMode.TIMER -> if (_timerSeconds.value <= 0) _timerSeconds.value = 90
            IslandActivityMode.CALL -> _callAccepted.value = false
            IslandActivityMode.SCREEN_RECORDING -> {
                _isRecordingActive.value = true
                _recordingSeconds.value = 0
            }
            else -> Unit
        }
    }

    fun triggerFaceIdUnlock(expandBriefly: Boolean = false) {
        _activeMode.value = IslandActivityMode.UNLOCKING
        _isExpanded.value = expandBriefly
        _unlockTrigger.update { it + 1 }
    }

    fun triggerBluetoothConnected(label: String) {
        _bluetoothLabel.value = label.ifBlank { "Bluetooth Audio" }
        _activeMode.value = IslandActivityMode.BLUETOOTH
        _isExpanded.value = false
    }

    fun triggerNotification(title: String, message: String, sourceLabel: String = "System") {
        _notificationPayload.value = IslandNotificationPayload(title, message, sourceLabel)
        _activeMode.value = IslandActivityMode.NOTIFICATION
        _isExpanded.value = true
    }

    fun toggleExpanded() {
        if (_activeMode.value == IslandActivityMode.IDLE) {
            _activeMode.value = IslandActivityMode.MUSIC
            _isExpanded.value = true
        } else {
            _isExpanded.update { !it }
        }
    }

    fun setExpanded(expanded: Boolean) {
        _isExpanded.value = expanded
    }

    fun toggleMusicPlaying() {
        _isMusicDemoPlaying.update { !it }
    }

    fun acceptCall() {
        _callAccepted.value = true
    }

    fun endCall() {
        _callAccepted.value = false
        _activeMode.value = IslandActivityMode.IDLE
        _isExpanded.value = false
    }

    fun toggleTimerRunning() {
        _isTimerRunning.update { !it }
    }

    fun tickOneSecond() {
        if (_isTimerRunning.value) {
            _timerSeconds.update { if (it > 0) it - 1 else 0 }
            if (_timerSeconds.value == 0) _isTimerRunning.value = false
        }
        if (_isStopwatchRunning.value) {
            _stopwatchSeconds.update { it + 1 }
        }
        if (_isRecordingActive.value) {
            _recordingSeconds.update { it + 1 }
        }
    }

    fun resetTimer(defaultSeconds: Int = 90) {
        _timerSeconds.value = defaultSeconds
        _isTimerRunning.value = false
    }

    fun toggleStopwatchRunning() {
        _isStopwatchRunning.update { !it }
    }

    fun resetStopwatch() {
        _stopwatchSeconds.value = 0
        _isStopwatchRunning.value = false
    }

    fun stopRecording() {
        _isRecordingActive.value = false
        _recordingSeconds.value = 0
        if (_activeMode.value == IslandActivityMode.SCREEN_RECORDING) {
            _activeMode.value = IslandActivityMode.IDLE
            _isExpanded.value = false
        }
    }

    fun hasOverlayPermission(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun performCrispHaptic(context: Context, enabled: Boolean) {
        if (!enabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(16L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            }
        } catch (_: Exception) {
        }
    }

    /**
     * Single shared source for target pill width/height across Compose and WindowManager.
     */
    fun targetPillSizeDp(
        settings: IslandSettings,
        mode: IslandActivityMode,
        expanded: Boolean,
    ): Pair<Float, Float> {
        val baseW = settings.pillWidthDp
        val baseH = settings.pillHeightDp
        val width = when {
            expanded && mode == IslandActivityMode.MUSIC -> 332f
            expanded && mode == IslandActivityMode.CALL -> 326f
            expanded && mode == IslandActivityMode.NOTIFICATION -> 328f
            expanded && mode == IslandActivityMode.TIMER -> 308f
            expanded && mode == IslandActivityMode.STOPWATCH -> 308f
            expanded && mode == IslandActivityMode.CHARGING -> 284f
            expanded && mode == IslandActivityMode.BATTERY_LOW -> 296f
            expanded && mode == IslandActivityMode.VOLUME -> 284f
            expanded && mode == IslandActivityMode.BLUETOOTH -> 296f
            expanded && mode == IslandActivityMode.SCREEN_RECORDING -> 292f
            expanded && mode == IslandActivityMode.UNLOCKING -> 208f
            mode == IslandActivityMode.UNLOCKING -> (baseW + 66f).coerceAtLeast(180f)
            mode == IslandActivityMode.CHARGING -> (baseW + 86f).coerceAtLeast(204f)
            mode == IslandActivityMode.BATTERY_LOW -> (baseW + 96f).coerceAtLeast(214f)
            mode == IslandActivityMode.MUSIC -> (baseW + 84f).coerceAtLeast(198f)
            mode == IslandActivityMode.CALL -> (baseW + 96f).coerceAtLeast(214f)
            mode == IslandActivityMode.TIMER -> (baseW + 78f).coerceAtLeast(192f)
            mode == IslandActivityMode.STOPWATCH -> (baseW + 80f).coerceAtLeast(194f)
            mode == IslandActivityMode.VOLUME -> (baseW + 82f).coerceAtLeast(198f)
            mode == IslandActivityMode.BLUETOOTH -> (baseW + 96f).coerceAtLeast(212f)
            mode == IslandActivityMode.SCREEN_RECORDING -> (baseW + 78f).coerceAtLeast(194f)
            mode == IslandActivityMode.NOTIFICATION -> (baseW + 106f).coerceAtLeast(224f)
            else -> baseW
        }

        val height = when {
            expanded && mode == IslandActivityMode.MUSIC -> 156f
            expanded && mode == IslandActivityMode.CALL -> 92f
            expanded && mode == IslandActivityMode.NOTIFICATION -> 92f
            expanded && mode == IslandActivityMode.TIMER -> 86f
            expanded && mode == IslandActivityMode.STOPWATCH -> 86f
            expanded && mode == IslandActivityMode.CHARGING -> 78f
            expanded && mode == IslandActivityMode.BATTERY_LOW -> 78f
            expanded && mode == IslandActivityMode.VOLUME -> 74f
            expanded && mode == IslandActivityMode.BLUETOOTH -> 78f
            expanded && mode == IslandActivityMode.SCREEN_RECORDING -> 76f
            expanded && mode == IslandActivityMode.UNLOCKING -> 114f
            mode == IslandActivityMode.UNLOCKING -> (baseH + 10f).coerceAtLeast(42f)
            mode == IslandActivityMode.IDLE -> baseH
            else -> (baseH + 4f).coerceAtLeast(36f)
        }
        return width to height
    }
}
