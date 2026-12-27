package com.example.overlay

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.DisplayCutout
import com.example.data.CameraAnchor
import com.example.data.CutoutMetrics
import com.example.data.IslandActivityMode
import com.example.data.IslandSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Shared in-process bridge synchronizing live overlay state, trigger actions,
 * and UI studio previews without IPC boilerplate.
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

    private val _latestSettings = MutableStateFlow(IslandSettings())
    val latestSettings: StateFlow<IslandSettings> = _latestSettings.asStateFlow()

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun updateSettings(settings: IslandSettings) {
        _latestSettings.value = settings
    }

    fun setMode(mode: IslandActivityMode, expand: Boolean = false) {
        _activeMode.value = mode
        _isExpanded.value = expand
        if (mode == IslandActivityMode.UNLOCKING) {
            _unlockTrigger.update { it + 1 }
        }
        if (mode == IslandActivityMode.TIMER && _timerSeconds.value <= 0) {
            _timerSeconds.value = 90
        }
    }

    fun triggerFaceIdUnlock(expandBriefly: Boolean = false) {
        _activeMode.value = IslandActivityMode.UNLOCKING
        _isExpanded.value = expandBriefly
        _unlockTrigger.update { it + 1 }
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

    fun toggleTimerRunning() {
        _isTimerRunning.update { !it }
    }

    fun tickTimer() {
        _timerSeconds.update { current ->
            if (current > 0) current - 1 else 0
        }
        if (_timerSeconds.value == 0) {
            _isTimerRunning.value = false
        }
    }

    fun resetTimer(defaultSeconds: Int = 90) {
        _timerSeconds.value = defaultSeconds
        _isTimerRunning.value = false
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
                    vibrator.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            }
        } catch (_: Exception) {
        }
    }

    fun detectCutoutMetrics(
        cutout: DisplayCutout?,
        screenWidthPx: Int,
        density: Float,
    ): CutoutMetrics {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || cutout == null || density <= 0f) {
            return CutoutMetrics(detected = false)
        }
        val rects = cutout.boundingRects
        if (rects.isEmpty()) {
            return CutoutMetrics(detected = false)
        }
        val topRect = rects.minByOrNull { it.top } ?: return CutoutMetrics(detected = false)
        val centerX = topRect.exactCenterX()
        val ratio = if (screenWidthPx > 0) centerX / screenWidthPx else 0.5f
        val anchor = when {
            ratio < 0.36f -> CameraAnchor.LEFT
            ratio > 0.64f -> CameraAnchor.RIGHT
            else -> CameraAnchor.CENTER
        }
        val cutoutHeightDp = (topRect.height() / density).coerceIn(24f, 48f)
        val cutoutTopDp = (topRect.top / density).coerceIn(2f, 24f)
        val suggestedHeight = (cutoutHeightDp + 6f).coerceIn(32f, 44f)
        val suggestedWidth = ((topRect.width() / density) + 84f).coerceIn(112f, 164f)
        val offsetX = if (anchor == CameraAnchor.CENTER && screenWidthPx > 0) {
            ((centerX - screenWidthPx / 2f) / density).coerceIn(-60f, 60f)
        } else {
            0f
        }

        return CutoutMetrics(
            detected = true,
            anchor = anchor,
            suggestedWidthDp = suggestedWidth,
            suggestedHeightDp = suggestedHeight,
            suggestedOffsetYDp = (cutoutTopDp - 1f).coerceAtLeast(2f),
            suggestedOffsetXDp = offsetX,
        )
    }
}
