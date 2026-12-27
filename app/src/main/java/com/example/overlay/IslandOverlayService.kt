package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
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
import com.example.data.CameraAnchor
import com.example.data.DeviceTelemetryMonitor
import com.example.data.IslandActivityMode
import com.example.data.IslandPreferencesRepository
import com.example.data.IslandSettings
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.IosStatusBarRow
import com.example.ui.theme.AuraIslandTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Persistent foreground overlay service that pins Aura Island and the optional
 * iOS-style status bar to the front camera cutout area while the screen is on.
 *
 * Uses standard SYSTEM_ALERT_WINDOW (TYPE_APPLICATION_OVERLAY) without root or
 * Creator-Program-prohibited Accessibility / Notification Listener APIs.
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
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var telemetryMonitor: DeviceTelemetryMonitor? = null
    private lateinit var prefsRepository: IslandPreferencesRepository
    private var autoDismissJob: Job? = null
    private var timerJob: Job? = null
    private val isScreenInteractive = MutableStateFlow(true)

    private val systemEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val settings = IslandStateBridge.latestSettings.value
            when (intent?.action) {
                Intent.ACTION_USER_PRESENT -> {
                    isScreenInteractive.value = true
                    telemetryMonitor?.refreshClockAndMedia()
                    telemetryMonitor?.refreshConnectivity()
                    if (settings.animateOnUnlock) {
                        IslandStateBridge.triggerFaceIdUnlock(expandBriefly = false)
                        IslandStateBridge.performCrispHaptic(this@IslandOverlayService, settings.hapticFeedback)
                        scheduleCollapseToIdle(2300L)
                    }
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    if (settings.animateOnCharging) {
                        IslandStateBridge.setMode(IslandActivityMode.CHARGING, expand = false)
                        IslandStateBridge.performCrispHaptic(this@IslandOverlayService, settings.hapticFeedback)
                        scheduleCollapseToIdle(3200L)
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    isScreenInteractive.value = true
                    telemetryMonitor?.refreshClockAndMedia()
                    ensureOverlayAttached()
                }
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive.value = false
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
        telemetryMonitor = DeviceTelemetryMonitor(this).also { it.start() }

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(this, systemEventReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        IslandStateBridge.setServiceRunning(true)

        observePreferencesAndState()
        startTimerLoop()
        ensureOverlayAttached()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    prefsRepository.update { it.copy(isOverlayEnabled = false) }
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            ACTION_TRIGGER_UNLOCK -> {
                IslandStateBridge.triggerFaceIdUnlock(expandBriefly = false)
                IslandStateBridge.performCrispHaptic(
                    this,
                    IslandStateBridge.latestSettings.value.hapticFeedback,
                )
                scheduleCollapseToIdle(2300L)
            }
            ACTION_TRIGGER_MODE -> {
                val modeName = intent.getStringExtra(EXTRA_MODE)
                val expand = intent.getBooleanExtra(EXTRA_EXPAND, false)
                val mode = IslandActivityMode.entries.find { it.name == modeName }
                    ?: IslandActivityMode.IDLE
                IslandStateBridge.setMode(mode, expand)
                if (mode == IslandActivityMode.UNLOCKING) {
                    scheduleCollapseToIdle(2300L)
                } else if (mode == IslandActivityMode.CHARGING) {
                    scheduleCollapseToIdle(3200L)
                }
            }
            else -> {
                ensureOverlayAttached()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        IslandStateBridge.setServiceRunning(false)
        autoDismissJob?.cancel()
        timerJob?.cancel()
        removeOverlayView()
        telemetryMonitor?.stop()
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
                updateOverlayLayoutParams(settings)
            }
        }
        serviceScope.launch {
            // Keep overlay height dynamically sized only when expanded so touches below pass through
            IslandStateBridge.isExpanded.collect {
                updateOverlayLayoutParams(IslandStateBridge.latestSettings.value)
            }
        }
        serviceScope.launch {
            // Mirror active media playback cleanly into the Dynamic Island when idle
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

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (true) {
                delay(1000L)
                if (IslandStateBridge.isTimerRunning.value) {
                    IslandStateBridge.tickTimer()
                }
            }
        }
    }

    private fun scheduleCollapseToIdle(delayMs: Long) {
        autoDismissJob?.cancel()
        autoDismissJob = serviceScope.launch {
            delay(delayMs)
            IslandStateBridge.setMode(IslandActivityMode.IDLE, expand = false)
        }
    }

    private fun ensureOverlayAttached() {
        if (overlayView != null) return
        if (!Settings.canDrawOverlays(this)) return

        val density = resources.displayMetrics.density
        val settings = IslandStateBridge.latestSettings.value
        val overlayHeightPx = computeOverlayHeightPx(settings, IslandStateBridge.isExpanded.value, density)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayHeightPx,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@IslandOverlayService)
            setViewTreeViewModelStoreOwner(this@IslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@IslandOverlayService)

            setContent {
                AuraIslandTheme {
                    val liveSettings by IslandStateBridge.latestSettings.collectAsState()
                    val telemetry by (telemetryMonitor?.telemetry ?: return@AuraIslandTheme).collectAsState()
                    val mode by IslandStateBridge.activeMode.collectAsState()
                    val expanded by IslandStateBridge.isExpanded.collectAsState()
                    val unlockTrigger by IslandStateBridge.unlockTrigger.collectAsState()
                    val timerSeconds by IslandStateBridge.timerSeconds.collectAsState()
                    val timerRunning by IslandStateBridge.isTimerRunning.collectAsState()
                    val musicPlaying by IslandStateBridge.isMusicDemoPlaying.collectAsState()
                    val interactive by isScreenInteractive.collectAsState()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(),
                    ) {
                        if (liveSettings.showIosStatusBar && interactive) {
                            IosStatusBarRow(
                                telemetry = telemetry,
                                settings = liveSettings,
                                modifier = Modifier.align(Alignment.TopCenter),
                            )
                        }

                        val align = when (liveSettings.anchor) {
                            CameraAnchor.LEFT -> Alignment.TopStart
                            CameraAnchor.CENTER -> Alignment.TopCenter
                            CameraAnchor.RIGHT -> Alignment.TopEnd
                        }
                        val sidePad = if (liveSettings.anchor == CameraAnchor.CENTER) 0.dp else 14.dp

                        DynamicIslandPill(
                            settings = liveSettings,
                            telemetry = telemetry,
                            mode = mode,
                            expanded = expanded,
                            unlockTrigger = unlockTrigger,
                            timerSeconds = timerSeconds,
                            isTimerRunning = timerRunning,
                            isMusicPlaying = musicPlaying || telemetry.isAudioPlaying,
                            onToggleExpand = {
                                IslandStateBridge.performCrispHaptic(
                                    this@IslandOverlayService,
                                    liveSettings.hapticFeedback,
                                )
                                IslandStateBridge.toggleExpanded()
                            },
                            onToggleMusicPlay = { IslandStateBridge.toggleMusicPlaying() },
                            onToggleTimer = { IslandStateBridge.toggleTimerRunning() },
                            onResetTimer = { IslandStateBridge.resetTimer() },
                            modifier = Modifier
                                .align(align)
                                .padding(horizontal = sidePad)
                                .offset(x = liveSettings.offsetXDp.dp, y = liveSettings.offsetYDp.dp),
                        )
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

    private fun updateOverlayLayoutParams(settings: IslandSettings) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val density = resources.displayMetrics.density
        val newHeight = computeOverlayHeightPx(settings, IslandStateBridge.isExpanded.value, density)
        if (params.height != newHeight) {
            params.height = newHeight
            try {
                windowManager?.updateViewLayout(view, params)
            } catch (_: Exception) {
            }
        }
    }

    private fun computeOverlayHeightPx(
        settings: IslandSettings,
        expanded: Boolean,
        density: Float,
    ): Int {
        val contentDp = if (expanded) {
            190f
        } else {
            maxOf(settings.statusBarHeightDp, settings.pillHeightDp + settings.offsetYDp + 10f)
        }
        return (contentDp * density).toInt().coerceAtLeast(48)
    }

    private fun removeOverlayView() {
        val view = overlayView ?: return
        try {
            windowManager?.removeView(view)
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
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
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
        const val ACTION_STOP = "com.example.action.STOP_ISLAND"
        const val ACTION_TRIGGER_UNLOCK = "com.example.action.TRIGGER_UNLOCK"
        const val ACTION_TRIGGER_MODE = "com.example.action.TRIGGER_MODE"
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_EXPAND = "extra_expand"

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, IslandOverlayService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, IslandOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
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
