package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldUnlock
import com.example.ui.theme.PureOled
import com.example.ui.theme.SurfaceCharcoal
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SetupScreen(
    hasOverlayPermission: Boolean,
    hasNotificationPermission: Boolean,
    launcherIconVisible: Boolean,
    onToggleLauncherIcon: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenLockPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var copiedKey by remember { mutableStateOf<String?>(null) }

    val startComponent = "${context.packageName}/com.example.overlay.LaunchIslandActivity"
    val stopComponent = "${context.packageName}/com.example.overlay.StopIslandActivity"
    val settingsComponent = "${context.packageName}/com.example.MainActivity"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Setup & System Guide",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                )
                Text(
                    text = "Infinix X6895 / Android 16 / XOS non-root checklist",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }

        // Permissions & Keep-Alive
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PermissionCard(
                    title = "Display Over Other Apps",
                    subtitle = "Grants TYPE_APPLICATION_OVERLAY (highest non-root overlay priority).",
                    icon = Icons.Rounded.Layers,
                    granted = hasOverlayPermission,
                    buttonText = if (hasOverlayPermission) "Manage" else "Allow",
                    onClick = onRequestOverlayPermission,
                    testTag = "setup_overlay_permission_button",
                )

                PermissionCard(
                    title = "Foreground Service Alert",
                    subtitle = "Keeps Android 16 / XOS from terminating the active island service.",
                    icon = Icons.Rounded.NotificationsActive,
                    granted = hasNotificationPermission,
                    buttonText = if (hasNotificationPermission) "Allowed" else "Allow",
                    onClick = onRequestNotificationPermission,
                    testTag = "setup_notification_permission_button",
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = SurfaceCharcoal,
                ) {
                    Row(
                        modifier = Modifier
                            .border(0.75.dp, BorderHairline, RoundedCornerShape(22.dp))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(AzureAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.BatterySaver, contentDescription = null, tint = AzureAccent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("XOS Battery Unrestricted", fontFamily = DisplayFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                            Text("In App Info → Battery, choose Unrestricted & lock in Recents.", fontFamily = BodyFontFamily, fontSize = 12.sp, color = TextSecondary)
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:${context.packageName}"),
                                ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                                context.startActivity(intent)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("setup_app_info_button"),
                        ) {
                            Text("App Info", color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Toggleable Home-Screen Launcher Icon
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCharcoal,
            ) {
                Row(
                    modifier = Modifier
                        .border(0.75.dp, BorderHairline, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = TextPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show Home-Screen Icon", fontFamily = DisplayFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                        Text("Turn off to hide from launcher while keeping Activity Launcher access.", fontFamily = BodyFontFamily, fontSize = 12.sp, color = TextSecondary)
                    }
                    Switch(
                        checked = launcherIconVisible,
                        onCheckedChange = onToggleLauncherIcon,
                        modifier = Modifier.testTag("switch_launcher_icon"),
                        colors = SwitchDefaults.colors(checkedThumbColor = TextPrimary, checkedTrackColor = EmeraldUnlock),
                    )
                }
            }
        }

        // Activity Launcher Entrypoints
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCharcoal,
            ) {
                Column(
                    modifier = Modifier
                        .border(0.75.dp, BorderHairline, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = AzureAccent, modifier = Modifier.size(20.dp))
                        Text("Activity Launcher Entrypoints", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    ComponentCopyRow(context, "Start Island", startComponent, copiedKey == "start") { copiedKey = "start" }
                    ComponentCopyRow(context, "Stop Island", stopComponent, copiedKey == "stop") { copiedKey = "stop" }
                    ComponentCopyRow(context, "Settings / Recovery", settingsComponent, copiedKey == "settings") { copiedKey = "settings" }
                    OutlinedButton(
                        onClick = onOpenLockPreview,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("setup_lock_preview_button"),
                    ) {
                        Text("Open Lock-Screen Companion View", color = TextPrimary, fontSize = 13.sp)
                    }
                }
            }
        }

        // Honest Android 16 + Infinix XOS Architectural Notes
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCharcoal,
            ) {
                Column(
                    modifier = Modifier
                        .border(0.75.dp, BorderHairline, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(20.dp))
                        Text("Android 16 & XOS Architecture Limits", fontFamily = DisplayFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                    }
                    Text(
                        text = "• Overlay Layering: TYPE_APPLICATION_OVERLAY is the highest permitted non-root window type. System UI and XOS Dynamic Bar run on privileged system layers and render above third-party overlays. To avoid conflicts, disable XOS's built-in Dynamic Bar in Settings → Special Function → Dynamic Bar if present.",
                        fontFamily = BodyFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = TextSecondary,
                    )
                    Text(
                        text = "• Status Bar: Non-root apps cannot replace Android's genuine SystemUI status bar. Island Only mode (default) keeps the native XOS status bar intact without overlapping duplicates.",
                        fontFamily = BodyFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = TextSecondary,
                    )
                    Text(
                        text = "• Lock Screen & Face Unlock: Android 16 blocks standard overlays above the secure keyguard and does not expose private face-recognition hardware events. Our Face ID transition triggers on real keyguard unlock (ACTION_USER_PRESENT), and Lock View offers a dedicated showWhenLocked companion screen.",
                        fontFamily = BodyFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = TextSecondary,
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun ComponentCopyRow(
    context: Context,
    label: String,
    component: String,
    isCopied: Boolean,
    onCopied: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceElevated)
            .border(0.5.dp, BorderHairline, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = AzureAccent)
            Text(component, fontFamily = BodyFontFamily, fontSize = 10.sp, color = TextPrimary, maxLines = 2)
        }
        OutlinedButton(
            onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText(label, component))
                onCopied()
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp),
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label component", tint = TextPrimary, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (isCopied) "Done" else "Copy", color = TextPrimary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    granted: Boolean,
    buttonText: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val accent = if (granted) EmeraldUnlock else AmberGlow
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCharcoal,
    ) {
        Row(
            modifier = Modifier
                .border(0.75.dp, BorderHairline, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (granted) Icons.Rounded.CheckCircle else icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontFamily = DisplayFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                Text(subtitle, fontFamily = BodyFontFamily, fontSize = 12.sp, lineHeight = 16.sp, color = TextSecondary)
            }
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (granted) SurfaceElevated else AmberGlow,
                    contentColor = if (granted) TextPrimary else PureOled,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag(testTag),
            ) {
                Text(buttonText, fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
        }
    }
}
