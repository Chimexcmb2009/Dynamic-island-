package com.example.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CutoutMetrics
import com.example.data.DeviceTelemetry
import com.example.data.DeviceTelemetryMonitor
import com.example.data.IslandActivityMode
import com.example.data.IslandPreferencesRepository
import com.example.data.IslandSettings
import com.example.overlay.IslandOverlayService
import com.example.overlay.IslandStateBridge
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = IslandPreferencesRepository(appContext)
    private val telemetryMonitor = DeviceTelemetryMonitor(appContext).also { it.start() }

    val settings: StateFlow<IslandSettings> = prefsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = IslandSettings(),
    )

    val telemetry: StateFlow<DeviceTelemetry> = telemetryMonitor.telemetry
    val isServiceRunning: StateFlow<Boolean> = IslandStateBridge.isServiceRunning
    val activeMode: StateFlow<IslandActivityMode> = IslandStateBridge.activeMode
    val isExpanded: StateFlow<Boolean> = IslandStateBridge.isExpanded
    val unlockTrigger: StateFlow<Int> = IslandStateBridge.unlockTrigger
    val timerSeconds: StateFlow<Int> = IslandStateBridge.timerSeconds
    val isTimerRunning: StateFlow<Boolean> = IslandStateBridge.isTimerRunning
    val isMusicPlaying: StateFlow<Boolean> = IslandStateBridge.isMusicDemoPlaying

    private val _hasOverlayPermission = MutableStateFlow(Settings.canDrawOverlays(appContext))
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    private val _hasNotificationPermission = MutableStateFlow(checkNotificationPermission())
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    private val _cutoutMetrics = MutableStateFlow(CutoutMetrics())
    val cutoutMetrics: StateFlow<CutoutMetrics> = _cutoutMetrics.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var timerJob: Job? = null
    private var autoCollapseJob: Job? = null

    init {
        viewModelScope.launch {
            settings.collect { latest ->
                IslandStateBridge.updateSettings(latest)
            }
        }
        startStudioTimerLoop()
    }

    private fun startStudioTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                if (!IslandStateBridge.isServiceRunning.value && IslandStateBridge.isTimerRunning.value) {
                    IslandStateBridge.tickTimer()
                }
            }
        }
    }

    fun refreshPermissions() {
        _hasOverlayPermission.value = Settings.canDrawOverlays(appContext)
        _hasNotificationPermission.value = checkNotificationPermission()
        telemetryMonitor.refreshClockAndMedia()
        telemetryMonitor.refreshConnectivity()
    }

    fun updateCutoutMetrics(metrics: CutoutMetrics) {
        _cutoutMetrics.value = metrics
    }

    fun applyAutoDetectedCutout() {
        val m = _cutoutMetrics.value
        if (!m.detected) {
            _statusMessage.value = "No display cutout reported — use sliders to fine-tune."
            return
        }
        updateSettings {
            it.copy(
                anchor = m.anchor,
                pillWidthDp = m.suggestedWidthDp,
                pillHeightDp = m.suggestedHeightDp,
                offsetYDp = m.suggestedOffsetYDp,
                offsetXDp = m.suggestedOffsetXDp,
            )
        }
        _statusMessage.value = "Aligned to ${m.anchor.label.lowercase()} camera cutout."
    }

    fun resetPosition() {
        updateSettings {
            it.copy(
                anchor = com.example.data.CameraAnchor.CENTER,
                pillWidthDp = 122f,
                pillHeightDp = 36f,
                offsetXDp = 0f,
                offsetYDp = 10f,
                cornerRadiusDp = 22f,
                statusBarHeightDp = 46f,
            )
        }
        _statusMessage.value = "Position reset to default."
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun updateSettings(transform: (IslandSettings) -> IslandSettings) {
        viewModelScope.launch {
            prefsRepo.update(transform)
        }
    }

    fun toggleIslandService() {
        if (!Settings.canDrawOverlays(appContext)) {
            openOverlayPermissionSettings()
            return
        }
        val running = IslandStateBridge.isServiceRunning.value
        if (running) {
            updateSettings { it.copy(isOverlayEnabled = false) }
            IslandOverlayService.stop(appContext)
            _statusMessage.value = "Aura Island paused."
        } else {
            updateSettings { it.copy(isOverlayEnabled = true) }
            IslandOverlayService.start(appContext)
            IslandOverlayService.triggerFaceId(appContext)
            IslandStateBridge.performCrispHaptic(appContext, settings.value.hapticFeedback)
            _statusMessage.value = "Aura Island pinned to front camera."
        }
    }

    fun openOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${appContext.packageName}"),
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            appContext.startActivity(intent)
        } catch (_: Exception) {
            _statusMessage.value = "Open Settings > Apps > Special app access > Display over other apps."
        }
    }

    fun triggerActivityMode(mode: IslandActivityMode) {
        IslandStateBridge.performCrispHaptic(appContext, settings.value.hapticFeedback)
        autoCollapseJob?.cancel()
        if (mode == IslandActivityMode.UNLOCKING) {
            IslandStateBridge.triggerFaceIdUnlock(expandBriefly = false)
            if (IslandStateBridge.isServiceRunning.value) {
                IslandOverlayService.triggerFaceId(appContext)
            }
            autoCollapseJob = viewModelScope.launch {
                delay(2400L)
                if (IslandStateBridge.activeMode.value == IslandActivityMode.UNLOCKING) {
                    IslandStateBridge.setMode(IslandActivityMode.IDLE, expand = false)
                }
            }
        } else {
            val expand = mode == IslandActivityMode.MUSIC || mode == IslandActivityMode.TIMER
            IslandStateBridge.setMode(mode, expand = false)
            if (mode == IslandActivityMode.TIMER && !IslandStateBridge.isTimerRunning.value) {
                if (IslandStateBridge.timerSeconds.value <= 0) IslandStateBridge.resetTimer()
                IslandStateBridge.toggleTimerRunning()
            }
            if (mode == IslandActivityMode.CHARGING) {
                autoCollapseJob = viewModelScope.launch {
                    delay(3200L)
                    if (IslandStateBridge.activeMode.value == IslandActivityMode.CHARGING) {
                        IslandStateBridge.setMode(IslandActivityMode.IDLE, expand = false)
                    }
                }
            }
            if (expand && IslandStateBridge.isServiceRunning.value) {
                // Keep service synced naturally via IslandStateBridge
            }
        }
    }

    fun toggleExpanded() {
        IslandStateBridge.performCrispHaptic(appContext, settings.value.hapticFeedback)
        IslandStateBridge.toggleExpanded()
    }

    fun toggleMusicPlaying() {
        IslandStateBridge.toggleMusicPlaying()
    }

    fun toggleTimerRunning() {
        IslandStateBridge.toggleTimerRunning()
    }

    fun resetTimer() {
        IslandStateBridge.resetTimer()
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    override fun onCleared() {
        telemetryMonitor.stop()
        timerJob?.cancel()
        autoCollapseJob?.cancel()
        super.onCleared()
    }
}
