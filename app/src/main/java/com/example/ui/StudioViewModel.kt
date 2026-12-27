package com.example.ui

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.DisplayCutout
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CameraAnchor
import com.example.data.CutoutMetrics
import com.example.data.DeviceTelemetry
import com.example.data.DeviceTelemetryMonitor
import com.example.data.IslandActivityMode
import com.example.data.IslandNotificationPayload
import com.example.data.IslandPreferencesRepository
import com.example.data.IslandSettings
import com.example.overlay.CameraPositionEngine
import com.example.overlay.IslandOverlayService
import com.example.overlay.IslandStateBridge
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = IslandPreferencesRepository(appContext)
    private val windowManager = appContext.getSystemService(WindowManager::class.java)
    private val telemetryMonitor = DeviceTelemetryMonitor(
        context = appContext,
        onVolumeChangedEvent = { _, _ ->
            if (!IslandStateBridge.isServiceRunning.value && settings.value.animateOnVolume) {
                triggerTemporaryMode(IslandActivityMode.VOLUME, 2000L)
            }
        },
        onBluetoothEvent = { label ->
            if (!IslandStateBridge.isServiceRunning.value && settings.value.animateOnBluetooth && label != null) {
                IslandStateBridge.triggerBluetoothConnected(label)
                scheduleAutoCollapse(3000L)
            }
        },
    ).also { it.start() }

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
    val stopwatchSeconds: StateFlow<Int> = IslandStateBridge.stopwatchSeconds
    val isStopwatchRunning: StateFlow<Boolean> = IslandStateBridge.isStopwatchRunning
    val recordingSeconds: StateFlow<Int> = IslandStateBridge.recordingSeconds
    val bluetoothLabel: StateFlow<String> = IslandStateBridge.bluetoothLabel
    val notificationPayload: StateFlow<IslandNotificationPayload> = IslandStateBridge.notificationPayload
    val callAccepted: StateFlow<Boolean> = IslandStateBridge.callAccepted
    val isMusicPlaying: StateFlow<Boolean> = IslandStateBridge.isMusicDemoPlaying
    val cutoutMetrics: StateFlow<CutoutMetrics> = IslandStateBridge.latestCutoutMetrics

    private val _hasOverlayPermission = MutableStateFlow(Settings.canDrawOverlays(appContext))
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    private val _hasNotificationPermission = MutableStateFlow(checkNotificationPermission())
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var studioTickJob: Job? = null
    private var autoCollapseJob: Job? = null

    init {
        refreshCutoutMetrics(null)
        viewModelScope.launch {
            settings.collect { latest ->
                IslandStateBridge.updateSettings(latest)
            }
        }
        observeStudioTickDemand()
    }

    /**
     * Zero-polling ticker for in-app previews when overlay service isn't running.
     */
    private fun observeStudioTickDemand() {
        viewModelScope.launch {
            combine(
                IslandStateBridge.isServiceRunning,
                IslandStateBridge.isTimerRunning,
                IslandStateBridge.isStopwatchRunning,
                IslandStateBridge.isRecordingActive,
            ) { running, t, s, r -> !running && (t || s || r) }
                .collect { shouldTick ->
                    if (shouldTick && studioTickJob?.isActive != true) {
                        studioTickJob = viewModelScope.launch {
                            while (!IslandStateBridge.isServiceRunning.value &&
                                (IslandStateBridge.isTimerRunning.value ||
                                    IslandStateBridge.isStopwatchRunning.value ||
                                    IslandStateBridge.isRecordingActive.value)
                            ) {
                                delay(1000L)
                                IslandStateBridge.tickOneSecond()
                            }
                        }
                    } else if (!shouldTick) {
                        studioTickJob?.cancel()
                        studioTickJob = null
                    }
                }
        }
    }

    fun refreshPermissions() {
        _hasOverlayPermission.value = Settings.canDrawOverlays(appContext)
        _hasNotificationPermission.value = checkNotificationPermission()
        telemetryMonitor.refreshAllSnapshots()
        refreshCutoutMetrics(null)
    }

    fun refreshCutoutMetrics(fallbackCutout: DisplayCutout?) {
        val metrics = CameraPositionEngine.measureFromWindowManager(
            context = appContext,
            windowManager = windowManager,
            fallbackCutout = fallbackCutout,
        )
        IslandStateBridge.updateCutoutMetrics(metrics)
    }

    fun applyAutoDetectedCutout() {
        refreshCutoutMetrics(null)
        val m = IslandStateBridge.latestCutoutMetrics.value
        updateSettings {
            it.copy(
                useAutoCutoutAlignment = true,
                anchor = m.anchor,
                pillWidthDp = m.suggestedWidthDp,
                pillHeightDp = m.suggestedHeightDp,
                offsetXDp = 0f,
                offsetYDp = 0f,
            )
        }
        _statusMessage.value = if (m.detected) {
            "Aligned via ${m.confidence.label} (${m.anchor.label})."
        } else {
            "No hardware cutout exposed — centered with manual calibration ready."
        }
    }

    fun resetPosition() {
        updateSettings {
            it.copy(
                useAutoCutoutAlignment = true,
                anchor = CameraAnchor.CENTER,
                pillWidthDp = 114f,
                pillHeightDp = 32f,
                offsetXDp = 0f,
                offsetYDp = 0f,
                cornerRadiusDp = 20f,
                statusBarHeightDp = 44f,
            )
        }
        _statusMessage.value = "Camera calibration reset."
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun updateSettings(transform: (IslandSettings) -> IslandSettings) {
        viewModelScope.launch {
            prefsRepo.update(transform)
        }
    }

    fun setLauncherIconVisible(visible: Boolean) {
        try {
            val component = ComponentName(appContext.packageName, "com.example.LauncherAlias")
            val newState = if (visible) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            appContext.packageManager.setComponentEnabledSetting(
                component,
                newState,
                PackageManager.DONT_KILL_APP,
            )
            updateSettings { it.copy(launcherIconVisible = visible) }
            _statusMessage.value = if (visible) {
                "Home-screen icon enabled."
            } else {
                "Icon hidden. Use Activity Launcher to open Settings or Start Island."
            }
        } catch (_: Exception) {
            _statusMessage.value = "Unable to change launcher icon visibility on this device."
        }
    }

    fun toggleIslandService() {
        if (!Settings.canDrawOverlays(appContext)) {
            openOverlayPermissionSettings()
            return
        }
        if (IslandStateBridge.isServiceRunning.value) {
            updateSettings { it.copy(isOverlayEnabled = false) }
            IslandOverlayService.stop(appContext)
            _statusMessage.value = "Aura Island stopped."
        } else {
            updateSettings { it.copy(isOverlayEnabled = true) }
            IslandOverlayService.start(appContext)
            IslandOverlayService.triggerFaceId(appContext)
            IslandStateBridge.performCrispHaptic(appContext, settings.value.hapticFeedback)
            _statusMessage.value = "Aura Island pinned to front camera."
        }
    }

    fun restartIslandService() {
        if (!Settings.canDrawOverlays(appContext)) {
            openOverlayPermissionSettings()
            return
        }
        updateSettings { it.copy(isOverlayEnabled = true) }
        IslandOverlayService.restart(appContext)
        _statusMessage.value = "Aura Island overlay restarted."
    }

    fun openOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${appContext.packageName}"),
        ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        try {
            appContext.startActivity(intent)
        } catch (_: Exception) {
            _statusMessage.value = "Open Settings > Apps > Special access > Display over other apps."
        }
    }

    fun triggerActivityMode(mode: IslandActivityMode) {
        IslandStateBridge.performCrispHaptic(appContext, settings.value.hapticFeedback)
        autoCollapseJob?.cancel()
        when (mode) {
            IslandActivityMode.UNLOCKING -> {
                IslandStateBridge.triggerFaceIdUnlock(expandBriefly = false)
                if (IslandStateBridge.isServiceRunning.value) {
                    IslandOverlayService.triggerFaceId(appContext)
                }
                scheduleAutoCollapse(2400L)
            }
            IslandActivityMode.CHARGING -> triggerTemporaryMode(IslandActivityMode.CHARGING, 3200L)
            IslandActivityMode.BATTERY_LOW -> triggerTemporaryMode(IslandActivityMode.BATTERY_LOW, 3600L)
            IslandActivityMode.VOLUME -> {
                telemetryMonitor.refreshVolume()
                triggerTemporaryMode(IslandActivityMode.VOLUME, 2400L)
            }
            IslandActivityMode.BLUETOOTH -> {
                val realBt = telemetry.value.bluetoothConnectedName ?: "Headphones (Preview)"
                IslandStateBridge.triggerBluetoothConnected(realBt)
                scheduleAutoCollapse(3200L)
            }
            IslandActivityMode.NOTIFICATION -> {
                IslandStateBridge.triggerNotification(
                    title = "Aura Island",
                    message = "Camera cutout alignment is active (${cutoutMetrics.value.confidence.label}).",
                    sourceLabel = "Status",
                )
                scheduleAutoCollapse(3800L)
            }
            IslandActivityMode.TIMER -> {
                IslandStateBridge.setMode(IslandActivityMode.TIMER, expand = false)
                if (!IslandStateBridge.isTimerRunning.value) {
                    if (IslandStateBridge.timerSeconds.value <= 0) IslandStateBridge.resetTimer()
                    IslandStateBridge.toggleTimerRunning()
                }
            }
            IslandActivityMode.STOPWATCH -> {
                IslandStateBridge.setMode(IslandActivityMode.STOPWATCH, expand = false)
                if (!IslandStateBridge.isStopwatchRunning.value) {
                    IslandStateBridge.toggleStopwatchRunning()
                }
            }
            IslandActivityMode.CALL -> {
                IslandStateBridge.setMode(IslandActivityMode.CALL, expand = true)
            }
            IslandActivityMode.SCREEN_RECORDING -> {
                IslandStateBridge.setMode(IslandActivityMode.SCREEN_RECORDING, expand = false)
            }
            else -> {
                IslandStateBridge.setMode(mode, expand = false)
            }
        }
    }

    private fun triggerTemporaryMode(mode: IslandActivityMode, delayMs: Long) {
        IslandStateBridge.setMode(mode, expand = false)
        scheduleAutoCollapse(delayMs)
    }

    private fun scheduleAutoCollapse(delayMs: Long) {
        autoCollapseJob?.cancel()
        autoCollapseJob = viewModelScope.launch {
            delay(delayMs)
            IslandStateBridge.setMode(IslandActivityMode.IDLE, expand = false)
        }
    }

    fun toggleExpanded() {
        IslandStateBridge.performCrispHaptic(appContext, settings.value.hapticFeedback)
        IslandStateBridge.toggleExpanded()
    }

    fun toggleMusicPlaying() = IslandStateBridge.toggleMusicPlaying()
    fun toggleTimerRunning() = IslandStateBridge.toggleTimerRunning()
    fun resetTimer() = IslandStateBridge.resetTimer()
    fun toggleStopwatchRunning() = IslandStateBridge.toggleStopwatchRunning()
    fun resetStopwatch() = IslandStateBridge.resetStopwatch()
    fun acceptCall() = IslandStateBridge.acceptCall()
    fun endCall() = IslandStateBridge.endCall()
    fun stopRecording() = IslandStateBridge.stopRecording()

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
        studioTickJob?.cancel()
        autoCollapseJob?.cancel()
        super.onCleared()
    }
}
