package com.example

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.LockCompanionActivity
import com.example.ui.StudioViewModel
import com.example.ui.screens.HomeStudioScreen
import com.example.ui.screens.PositionScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.StatusBarScreen
import com.example.ui.theme.AuraIslandTheme
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.AzureSoft
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.SurfaceCharcoal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack

private data class StudioTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

class MainActivity : ComponentActivity() {

    private val viewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { view, insets ->
            val androidCutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                view.rootWindowInsets?.displayCutout
            } else {
                null
            }
            viewModel.refreshCutoutMetrics(androidCutout)
            insets
        }

        setContent {
            AuraIslandTheme {
                AuraIslandStudioApp(viewModel = viewModel)
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val androidCutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.decorView.rootWindowInsets?.displayCutout
        } else {
            null
        }
        viewModel.refreshCutoutMetrics(androidCutout)
    }
}

@Composable
private fun AuraIslandStudioApp(viewModel: StudioViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val isServiceRunning by viewModel.isServiceRunning.collectAsStateWithLifecycle()
    val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
    val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()
    val cutoutMetrics by viewModel.cutoutMetrics.collectAsStateWithLifecycle()
    val activeMode by viewModel.activeMode.collectAsStateWithLifecycle()
    val isExpanded by viewModel.isExpanded.collectAsStateWithLifecycle()
    val unlockTrigger by viewModel.unlockTrigger.collectAsStateWithLifecycle()
    val timerSeconds by viewModel.timerSeconds.collectAsStateWithLifecycle()
    val isTimerRunning by viewModel.isTimerRunning.collectAsStateWithLifecycle()
    val stopwatchSeconds by viewModel.stopwatchSeconds.collectAsStateWithLifecycle()
    val isStopwatchRunning by viewModel.isStopwatchRunning.collectAsStateWithLifecycle()
    val recordingSeconds by viewModel.recordingSeconds.collectAsStateWithLifecycle()
    val bluetoothLabel by viewModel.bluetoothLabel.collectAsStateWithLifecycle()
    val notificationPayload by viewModel.notificationPayload.collectAsStateWithLifecycle()
    val callAccepted by viewModel.callAccepted.collectAsStateWithLifecycle()
    val isMusicPlaying by viewModel.isMusicPlaying.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissions()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    if (selectedTab != 0) {
        BackHandler { selectedTab = 0 }
    }

    val tabs = remember {
        listOf(
            StudioTab("Studio", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_studio"),
            StudioTab("Position", Icons.Rounded.CenterFocusStrong, Icons.Outlined.CenterFocusStrong, "nav_position"),
            StudioTab("Status Bar", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_status_bar"),
            StudioTab("Setup", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_setup"),
        )
    }

    val openLockPreview = {
        context.startActivity(Intent(context, LockCompanionActivity::class.java))
    }

    val requestNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshPermissions()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = VoidBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = SurfaceCharcoal, tonalElevation = 0.dp) {
                tabs.forEachIndexed { index, tab ->
                    val selected = selectedTab == index
                    NavigationBarItem(
                        selected = selected,
                        onClick = { selectedTab = index },
                        icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontFamily = BodyFontFamily) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AzureAccent,
                            selectedTextColor = TextPrimary,
                            indicatorColor = AzureSoft,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted,
                        ),
                        modifier = Modifier.testTag(tab.testTag),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Crossfade(targetState = selectedTab, label = "tabCrossfade") { tabIndex ->
                when (tabIndex) {
                    0 -> HomeStudioScreen(
                        settings = settings,
                        telemetry = telemetry,
                        isServiceRunning = isServiceRunning,
                        hasOverlayPermission = hasOverlayPermission,
                        mode = activeMode,
                        expanded = isExpanded,
                        unlockTrigger = unlockTrigger,
                        timerSeconds = timerSeconds,
                        isTimerRunning = isTimerRunning,
                        stopwatchSeconds = stopwatchSeconds,
                        isStopwatchRunning = isStopwatchRunning,
                        recordingSeconds = recordingSeconds,
                        bluetoothLabel = bluetoothLabel,
                        notificationPayload = notificationPayload,
                        callAccepted = callAccepted,
                        isMusicPlaying = isMusicPlaying,
                        onToggleIsland = { viewModel.toggleIslandService() },
                        onRestartIsland = { viewModel.restartIslandService() },
                        onOpenLockPreview = openLockPreview,
                        onTriggerMode = { viewModel.triggerActivityMode(it) },
                        onToggleExpand = { viewModel.toggleExpanded() },
                        onToggleMusicPlay = { viewModel.toggleMusicPlaying() },
                        onToggleTimer = { viewModel.toggleTimerRunning() },
                        onResetTimer = { viewModel.resetTimer() },
                        onToggleStopwatch = { viewModel.toggleStopwatchRunning() },
                        onResetStopwatch = { viewModel.resetStopwatch() },
                        onAcceptCall = { viewModel.acceptCall() },
                        onEndCall = { viewModel.endCall() },
                        onStopRecording = { viewModel.stopRecording() },
                    )
                    1 -> PositionScreen(
                        settings = settings,
                        telemetry = telemetry,
                        cutoutMetrics = cutoutMetrics,
                        mode = activeMode,
                        expanded = isExpanded,
                        unlockTrigger = unlockTrigger,
                        timerSeconds = timerSeconds,
                        isTimerRunning = isTimerRunning,
                        stopwatchSeconds = stopwatchSeconds,
                        isStopwatchRunning = isStopwatchRunning,
                        recordingSeconds = recordingSeconds,
                        bluetoothLabel = bluetoothLabel,
                        notificationPayload = notificationPayload,
                        callAccepted = callAccepted,
                        isMusicPlaying = isMusicPlaying,
                        onUpdateSettings = { viewModel.updateSettings(it) },
                        onAutoDetectCutout = { viewModel.applyAutoDetectedCutout() },
                        onReset = { viewModel.resetPosition() },
                        onToggleExpand = { viewModel.toggleExpanded() },
                        onToggleMusicPlay = { viewModel.toggleMusicPlaying() },
                        onToggleTimer = { viewModel.toggleTimerRunning() },
                        onResetTimer = { viewModel.resetTimer() },
                        onToggleStopwatch = { viewModel.toggleStopwatchRunning() },
                        onResetStopwatch = { viewModel.resetStopwatch() },
                        onAcceptCall = { viewModel.acceptCall() },
                        onEndCall = { viewModel.endCall() },
                        onStopRecording = { viewModel.stopRecording() },
                    )
                    2 -> StatusBarScreen(
                        settings = settings,
                        telemetry = telemetry,
                        onUpdateSettings = { viewModel.updateSettings(it) },
                    )
                    3 -> SetupScreen(
                        hasOverlayPermission = hasOverlayPermission,
                        hasNotificationPermission = hasNotificationPermission,
                        launcherIconVisible = settings.launcherIconVisible,
                        onToggleLauncherIcon = { viewModel.setLauncherIconVisible(it) },
                        onRequestOverlayPermission = { viewModel.openOverlayPermissionSettings() },
                        onRequestNotificationPermission = requestNotifications,
                        onOpenLockPreview = openLockPreview,
                    )
                }
            }
        }
    }
}
