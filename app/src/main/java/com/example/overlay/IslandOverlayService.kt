package com.example.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.DeviceTelemetryMonitor
import com.example.data.IslandActivityMode
import com.example.data.IslandPreferencesRepository
import com.example.data.IslandSettings
import com.example.data.StatusBarMode
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.IosStatusBarRow
import com.example.ui.components.MiniTelemetryWings
import com.example.ui.theme.AuraIslandTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Hardened, single-instance foreground overlay service optimized for Android 16 / XOS.
 *
 * Key architecture guarantees:
 * - Reads real DisplayCutout bounding rect directly from WindowManager.currentWindowMetrics
 * - Recomputes coordinates immediately on rotation, resolution, or display-scale changes
 * - In ISLAND_ONLY mode, window tightly hugs the pill so XOS status bar icons stay untouched
 * - Uses highest legitimate non-root overlay type (TYPE_APPLICATION_OVERLAY)
 * - Runs zero idle polling loops (tick job starts strictly while timer/stopwatch/recording runs)
 * - Cleans up all listeners, receivers, and ViewTree owners in onDestroy()
 */
class IslandOverlayService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var displayManager: DisplayManager? = null
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var telemetryMonitor: DeviceTelemetryMonitor? = null
    private lateinit var prefsRepository: IslandPreferencesRepository

    private var autoDismissJob: Job? = null
    private var activeTickJob: Job? = null
    private val isScreenInteractive = MutableStateFlow(true)
    private var wasLockedWhenScreenTurnedOn = false

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            remeasureCutoutAndReposition()
        }
    }

    private val systemEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val settings = IslandStateBridge.latestSettings.value
            when (intent?.action) {
                Intent.ACTION_USER_PRESENT -> {
                    isScreenInteractive.value = true
                    telemetryMonitor?.refreshAllSnapshots()
                    ensureOverlayAttached()
                    remeasureCutoutAndReposition()
                    if (settings.animateOnUnlock && (wasLockedWhenScreenTurnedOn || true)) {
                        wasLockedWhenScreenTurnedOn = false
                        IslandStateBridge.triggerFaceIdUnlock(expandBriefly = false)
                        IslandStateBridge.performCrispHaptic(this@IslandOverlayService, settings.hapticFeedback)
                        scheduleCollapseToIdle(2300L)
                    }
                }
                Intent.ACTION_USER_UNLOCKED -> {
                    telemetryMonitor?.refreshPowerAndKeyguard()
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    telemetryMonitor?.refreshAllSnapshots()
                    if (settings.animateOnCharging) {
                        IslandStateBridge.setMode(IslandActivityMode.CHARGING, expand = false)
                        IslandStateBridge.performCrispHaptic(this@IslandOverlayService, settings.hapticFeedback)
                        scheduleCollapseToIdle(3200L)
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    isScreenInteractive.value = true
                    telemetryMonitor?.refreshPowerAndKeyguard()
                    wasLockedWhenScreenTurnedOn = telemetryMonitor?.telemetry?.value?.isKeyguardLocked == true
                    ensureOverlayAttached()
                    remeasureCutoutAndReposition()
                }
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive.value = false
                    telemetryMonitor?.refreshPowerAndKeyguard()
                    wasLockedWhenScreenTurnedOn = true
                    IslandStateBridge.setExpanded(false)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        prefsRepository = IslandPreferencesRepository(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        displayManager = getSystemService(DisplayManager::class.java)

        telemetryMonitor = DeviceTelemetryMonitor(
            context = this,
            onBatteryLowEvent = {
                val s = IslandStateBridge.latestSettings.value
                if (s.animateOnBatteryLow) {
                    IslandStateBridge.setMode(IslandActivityMode.BATTERY_LOW, expand = false)
                    scheduleCollapseToIdle(4000L)
                }
            },
            onVolumeChangedEvent = { _, _ ->
                val s = IslandStateBridge.latestSettings.value
                if (s.animateOnVolume && isScreenInteractive.value) {
                    IslandStateBridge.setMode(IslandActivityMode.VOLUME, expand = false)
                    scheduleCollapseToIdle(2200L)
                }
            },
            onBluetoothEvent = { label ->
                val s = IslandStateBridge.latestSettings.value
                if (s.animateOnBluetooth && label != null) {
                    IslandStateBridge.triggerBluetoothConnected(label)
                    IslandStateBridge.performCrispHaptic(this@IslandOverlayService, s.hapticFeedback)
                    scheduleCollapseToIdle(3200L)
                }
            },
        ).also { it.start() }

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_USER_UNLOCKED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(this, systemEventReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        displayManager?.registerDisplayListener(displayListener, null)

        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        IslandStateBridge.setServiceRunning(true)

        remeasureCutoutAndReposition()
        observePreferencesAndState()
        observeTickDemand()
        ensureOverlayAttached()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    prefsRepository.update { it.copy(isOverlayEnabled = false) }
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            ACTION_TRIGGER_UNLOCK -> {
                IslandStateBridge.triggerFaceIdUnlock(expandBriefly = false)
                IslandStateBridge.performCrispHaptic(this, IslandStateBridge.latestSettings.value.hapticFeedback)
                scheduleCollapseToIdle(2300L)
            }
            ACTION_RESTART -> {
                removeOverlayView()
                remeasureCutoutAndReposition()
                ensureOverlayAttached()
            }
            else -> {
                ensureOverlayAttached()
                remeasureCutoutAndReposition()
            }
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        remeasureCutoutAndReposition()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        IslandStateBridge.setServiceRunning(false)
        autoDismissJob?.cancel()
        activeTickJob?.cancel()
        removeOverlayView()
        telemetryMonitor?.stop()
        try {
            displayManager?.unregisterDisplayListener(displayListener)
        } catch (_: Exception) {
        }
        try {
            unregisterReceiver(systemEventReceiver)
        } catch (_: Exception) {
        }
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun observePreferencesAndState() {
        serviceScope.launch {
            prefsRepository.settingsFlow.collect { settings ->
                IslandStateBridge.updateSettings(settings)
                repositionOverlay(settings)
            }
        }
        serviceScope.launch {
            combine(
                IslandStateBridge.activeMode,
                IslandStateBridge.isExpanded,
            ) { mode, expanded -> mode to expanded }
                .collect {
                    repositionOverlay(IslandStateBridge.latestSettings.value)
                }
        }
        serviceScope.launch {
            telemetryMonitor?.telemetry?.collect { tele ->
                val settings = IslandStateBridge.latestSettings.value
                if (settings.mirrorMusicPlayback &&
                    tele.isAudioPlaying &&
                    IslandStateBridge.activeMode.value == IslandActivityMode.IDLE
                ) {
                    IslandStateBridge.setMode(IslandActivityMode.MUSIC, expand = false)
                }
            }
        }
    }

    /**
     * Event-driven ticker: zero CPU wakeups while idle. Only ticks when Timer,
     * Stopwatch, or Screen Recording indicator is actively running.
     */
    private fun observeTickDemand() {
        serviceScope.launch {
            combine(
                IslandStateBridge.isTimerRunning,
                IslandStateBridge.isStopwatchRunning,
                IslandStateBridge.isRecordingActive,
            ) { t, s, r -> t || s || r }
                .collect { needsTick ->
                    if (needsTick && activeTickJob?.isActive != true) {
                        activeTickJob = serviceScope.launch {
                            while (IslandStateBridge.isTimerRunning.value ||
                                IslandStateBridge.isStopwatchRunning.value ||
                                IslandStateBridge.isRecordingActive.value
                            ) {
                                delay(1000L)
                                IslandStateBridge.tickOneSecond()
                            }
                        }
                    } else if (!needsTick) {
                        activeTickJob?.cancel()
                        activeTickJob = null
                    }
                }
        }
    }

    private fun scheduleCollapseToIdle(delayMs: Long) {
        autoDismissJob?.cancel()
        autoDismissJob = serviceScope.launch {
            delay(delayMs)
            val mode = IslandStateBridge.activeMode.value
            if (mode == IslandActivityMode.UNLOCKING ||
                mode == IslandActivityMode.CHARGING ||
                mode == IslandActivityMode.BATTERY_LOW ||
                mode == IslandActivityMode.VOLUME ||
                mode == IslandActivityMode.BLUETOOTH ||
                mode == IslandActivityMode.NOTIFICATION
            ) {
                IslandStateBridge.setMode(IslandActivityMode.IDLE, expand = false)
            }
        }
    }

    private fun remeasureCutoutAndReposition() {
        val metrics = CameraPositionEngine.measureFromWindowManager(this, windowManager)
        IslandStateBridge.updateCutoutMetrics(metrics)
        repositionOverlay(IslandStateBridge.latestSettings.value)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensureOverlayAttached() {
        val existing = overlayView
        if (existing != null && existing.isAttachedToWindow) return
        if (existing != null) removeOverlayView()
        if (!Settings.canDrawOverlays(this)) return

        val settings = IslandStateBridge.latestSettings.value
        val params = buildWindowParams(settings)

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@IslandOverlayService)
            setViewTreeViewModelStoreOwner(this@IslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@IslandOverlayService)

            // Collapse cleanly if user taps outside while expanded
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_OUTSIDE && IslandStateBridge.isExpanded.value) {
                    IslandStateBridge.setExpanded(false)
                }
                false
            }

            setContent {
                AuraIslandTheme {
                    val liveSettings by IslandStateBridge.latestSettings.collectAsState()
                    val telemetry by (telemetryMonitor?.telemetry ?: return@AuraIslandTheme).collectAsState()
                    val mode by IslandStateBridge.activeMode.collectAsState()
                    val expanded by IslandStateBridge.isExpanded.collectAsState()
                    val unlockTrigger by IslandStateBridge.unlockTrigger.collectAsState()
                    val timerSeconds by IslandStateBridge.timerSeconds.collectAsState()
                    val timerRunning by IslandStateBridge.isTimerRunning.collectAsState()
                    val stopwatchSeconds by IslandStateBridge.stopwatchSeconds.collectAsState()
                    val stopwatchRunning by IslandStateBridge.isStopwatchRunning.collectAsState()
                    val recordingSeconds by IslandStateBridge.recordingSeconds.collectAsState()
                    val bluetoothLabel by IslandStateBridge.bluetoothLabel.collectAsState()
                    val notificationPayload by IslandStateBridge.notificationPayload.collectAsState()
                    val callAccepted by IslandStateBridge.callAccepted.collectAsState()
                    val musicPlaying by IslandStateBridge.isMusicDemoPlaying.collectAsState()
                    val interactive by isScreenInteractive.collectAsState()
                    val metrics by IslandStateBridge.latestCutoutMetrics.collectAsState()

                    val isLandscape = metrics.rotationDegrees == 90 || metrics.rotationDegrees == 270
                    if (!interactive || (liveSettings.hideInLandscape && isLandscape)) {
                        return@AuraIslandTheme
                    }

                    val (targetW, _) = IslandStateBridge.targetPillSizeDp(liveSettings, mode, expanded)

                    when (liveSettings.statusBarMode) {
                        StatusBarMode.FULL_IOS_BAR -> {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                IosStatusBarRow(
                                    telemetry = telemetry,
                                    settings = liveSettings,
                                    modifier = Modifier.align(Alignment.TopCenter),
                                )
                                DynamicIslandPill(
                                    settings = liveSettings,
                                    telemetry = telemetry,
                                    mode = mode,
                                    expanded = expanded,
                                    unlockTrigger = unlockTrigger,
                                    timerSeconds = timerSeconds,
                                    isTimerRunning = timerRunning,
                                    stopwatchSeconds = stopwatchSeconds,
                                    isStopwatchRunning = stopwatchRunning,
                                    recordingSeconds = recordingSeconds,
                                    bluetoothLabel = bluetoothLabel,
                                    notificationPayload = notificationPayload,
                                    callAccepted = callAccepted,
                                    isMusicPlaying = musicPlaying || telemetry.isAudioPlaying,
                                    onToggleExpand = { handlePillTap(liveSettings) },
                                    onToggleMusicPlay = { IslandStateBridge.toggleMusicPlaying() },
                                    onToggleTimer = { IslandStateBridge.toggleTimerRunning() },
                                    onResetTimer = { IslandStateBridge.resetTimer() },
                                    onToggleStopwatch = { IslandStateBridge.toggleStopwatchRunning() },
                                    onResetStopwatch = { IslandStateBridge.resetStopwatch() },
                                    onAcceptCall = { IslandStateBridge.acceptCall() },
                                    onEndCall = { IslandStateBridge.endCall() },
                                    onStopRecording = { IslandStateBridge.stopRecording() },
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .offset(
                                            x = liveSettings.offsetXDp.dp,
                                            y = liveSettings.offsetYDp.dp,
                                        ),
                                )
                            }
                        }

                        StatusBarMode.MINI_WINGS -> {
                            Box(
                                modifier = Modifier.wrapContentSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!expanded) {
                                    MiniTelemetryWings(
                                        telemetry = telemetry,
                                        settings = liveSettings,
                                        centerGapDp = targetW,
                                    )
                                }
                                DynamicIslandPill(
                                    settings = liveSettings,
                                    telemetry = telemetry,
                                    mode = mode,
                                    expanded = expanded,
                                    unlockTrigger = unlockTrigger,
                                    timerSeconds = timerSeconds,
                                    isTimerRunning = timerRunning,
                                    stopwatchSeconds = stopwatchSeconds,
                                    isStopwatchRunning = stopwatchRunning,
                                    recordingSeconds = recordingSeconds,
                                    bluetoothLabel = bluetoothLabel,
                                    notificationPayload = notificationPayload,
                                    callAccepted = callAccepted,
                                    isMusicPlaying = musicPlaying || telemetry.isAudioPlaying,
                                    onToggleExpand = { handlePillTap(liveSettings) },
                                    onToggleMusicPlay = { IslandStateBridge.toggleMusicPlaying() },
                                    onToggleTimer = { IslandStateBridge.toggleTimerRunning() },
                                    onResetTimer = { IslandStateBridge.resetTimer() },
                                    onToggleStopwatch = { IslandStateBridge.toggleStopwatchRunning() },
                                    onResetStopwatch = { IslandStateBridge.resetStopwatch() },
                                    onAcceptCall = { IslandStateBridge.acceptCall() },
                                    onEndCall = { IslandStateBridge.endCall() },
                                    onStopRecording = { IslandStateBridge.stopRecording() },
                                )
                            }
                        }

                        StatusBarMode.ISLAND_ONLY -> {
                            DynamicIslandPill(
                                settings = liveSettings,
                                telemetry = telemetry,
                                mode = mode,
                                expanded = expanded,
                                unlockTrigger = unlockTrigger,
                                timerSeconds = timerSeconds,
                                isTimerRunning = timerRunning,
                                stopwatchSeconds = stopwatchSeconds,
                                isStopwatchRunning = stopwatchRunning,
                                recordingSeconds = recordingSeconds,
                                bluetoothLabel = bluetoothLabel,
                                notificationPayload = notificationPayload,
                                callAccepted = callAccepted,
                                isMusicPlaying = musicPlaying || telemetry.isAudioPlaying,
                                onToggleExpand = { handlePillTap(liveSettings) },
                                onToggleMusicPlay = { IslandStateBridge.toggleMusicPlaying() },
                                onToggleTimer = { IslandStateBridge.toggleTimerRunning() },
                                onResetTimer = { IslandStateBridge.resetTimer() },
                                onToggleStopwatch = { IslandStateBridge.toggleStopwatchRunning() },
                                onResetStopwatch = { IslandStateBridge.resetStopwatch() },
                                onAcceptCall = { IslandStateBridge.acceptCall() },
                                onEndCall = { IslandStateBridge.endCall() },
                                onStopRecording = { IslandStateBridge.stopRecording() },
                            )
                        }
                    }
                }
            }
        }

        try {
            windowManager?.addView(view, params)
            overlayView = view
            layoutParams = params
        } catch (_: Exception) {
            overlayView = null
            layoutParams = null
        }
    }

    private fun handlePillTap(settings: IslandSettings) {
        IslandStateBridge.performCrispHaptic(this, settings.hapticFeedback)
        IslandStateBridge.toggleExpanded()
    }

    private fun buildWindowParams(settings: IslandSettings): WindowManager.LayoutParams {
        val metrics = IslandStateBridge.latestCutoutMetrics.value
        val mode = IslandStateBridge.activeMode.value
        val expanded = IslandStateBridge.isExpanded.value
        val (targetW, targetH) = IslandStateBridge.targetPillSizeDp(settings, mode, expanded)
        val density = metrics.density.coerceAtLeast(resources.displayMetrics.density)

        val extraWingW = if (settings.statusBarMode == StatusBarMode.MINI_WINGS && !expanded) 136f else 0f
        val windowWidthDp = targetW + extraWingW + 12f
        val windowHeightDp = targetH + 12f

        val resolved = CameraPositionEngine.resolveOverlayLayout(
            metrics = metrics,
            settings = settings,
            targetWidthDp = windowWidthDp,
            targetHeightDp = windowHeightDp,
        )

        val isFullBar = settings.statusBarMode == StatusBarMode.FULL_IOS_BAR
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            if (expanded) WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH else 0

        return WindowManager.LayoutParams(
            if (isFullBar) WindowManager.LayoutParams.MATCH_PARENT else resolved.pillWidthPx,
            if (isFullBar) (maxOf(settings.statusBarHeightDp, targetH + 14f) * density).roundToInt() else resolved.pillHeightPx,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = if (isFullBar) Gravity.TOP or Gravity.CENTER_HORIZONTAL else Gravity.TOP or Gravity.START
            x = if (isFullBar) 0 else resolved.windowLeftPx
            y = if (isFullBar) 0 else resolved.windowTopPx
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun repositionOverlay(settings: IslandSettings) {
        val view = overlayView ?: return
        if (!view.isAttachedToWindow) return
        val next = buildWindowParams(settings)
        val current = layoutParams
        if (current == null ||
            current.x != next.x ||
            current.y != next.y ||
            current.width != next.width ||
            current.height != next.height ||
            current.gravity != next.gravity ||
            current.flags != next.flags
        ) {
            try {
                windowManager?.updateViewLayout(view, next)
                layoutParams = next
            } catch (_: Exception) {
            }
        }
    }

    private fun removeOverlayView() {
        val view = overlayView ?: return
        try {
            if (view.isAttachedToWindow) {
                windowManager?.removeViewImmediate(view)
            }
        } catch (_: Exception) {
        }
        overlayView = null
        layoutParams = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.island_service_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.island_service_channel_desc)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val unlockIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, IslandOverlayService::class.java).apply { action = ACTION_TRIGGER_UNLOCK },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, IslandOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.island_service_title))
            .setContentText(getString(R.string.island_service_text))
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.island_service_action_unlock), unlockIntent)
            .addAction(0, getString(R.string.island_service_action_stop), stopIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "aura_island_overlay_channel"
        const val NOTIFICATION_ID = 1041
        const val ACTION_START = "com.example.action.START_ISLAND"
        const val ACTION_RESTART = "com.example.action.RESTART_ISLAND"
        const val ACTION_STOP = "com.example.action.STOP_ISLAND"
        const val ACTION_TRIGGER_UNLOCK = "com.example.action.TRIGGER_UNLOCK"

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, IslandOverlayService::class.java).apply { action = ACTION_START }
            ContextCompat.startForegroundService(context, intent)
        }

        fun restart(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, IslandOverlayService::class.java).apply { action = ACTION_RESTART }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, IslandOverlayService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }

        fun triggerFaceId(context: Context) {
            IslandStateBridge.triggerFaceIdUnlock(expandBriefly = false)
            if (IslandStateBridge.isServiceRunning.value) {
                val intent = Intent(context, IslandOverlayService::class.java).apply {
                    action = ACTION_TRIGGER_UNLOCK
                }
                context.startService(intent)
            }
        }
    }
}
