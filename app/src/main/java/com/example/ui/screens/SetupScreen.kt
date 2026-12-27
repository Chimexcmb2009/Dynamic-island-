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
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenLockPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    val shortcutComponent = "${context.packageName}/com.example.overlay.LaunchIslandActivity"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Non-Root Setup",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                )
                Text(
                    text = "Permissions, keep-alive tips & Activity Launcher",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }

        // Permission checklist cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PermissionCard(
                    title = "Display Over Other Apps",
                    subtitle = "Required to pin Aura Island & iOS status bar around your front camera.",
                    icon = Icons.Rounded.Layers,
                    granted = hasOverlayPermission,
                    buttonText = if (hasOverlayPermission) "Manage" else "Allow Overlay",
                    onClick = onRequestOverlayPermission,
                    testTag = "setup_overlay_permission_button",
                )

                PermissionCard(
                    title = "Persistent Service Alerts",
                    subtitle = "Keeps Android from closing the island while the screen stays on.",
                    icon = Icons.Rounded.NotificationsActive,
                    granted = hasNotificationPermission,
                    buttonText = if (hasNotificationPermission) "Allowed" else "Allow Alerts",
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
                            Text(
                                text = "Battery Keep-Alive",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = TextPrimary,
                            )
                            Text(
                                text = "Set Battery Usage to Unrestricted in App Info.",
                                fontFamily = BodyFontFamily,
                                fontSize = 12.sp,
                                color = TextSecondary,
                            )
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

        // Activity Launcher direct shortcut card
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = AzureAccent, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Activity Launcher Shortcut",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    Text(
                        text = "Launch this exported activity directly from Activity Launcher or a shortcut tool to pin Aura Island immediately:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceElevated)
                            .border(0.5.dp, BorderHairline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = shortcutComponent,
                            fontFamily = BodyFontFamily,
                            fontSize = 11.sp,
                            color = TextPrimary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Aura Island Activity", shortcutComponent))
                                copied = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AzureAccent, contentColor = TextPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_activity_name_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (copied) "Copied" else "Copy Component", fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = onOpenLockPreview,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("setup_lock_preview_button"),
                        ) {
                            Icon(Icons.Rounded.LockClock, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lock View", color = TextPrimary, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Honest Android non-root compatibility note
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = AmberGlow,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Non-Root Android Behavior",
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Aura Island uses the standard floating overlay window so it stays Creator Program–compliant without Accessibility or Notification Listener permissions. On Android 12+, the OS hides standard overlays on top of the system lock screen and does not allow non-root apps to overwrite the built-in SystemUI status bar inside system shades. Use Lock View to preview the OLED lock-screen island and Face ID animation anytime.",
                            fontFamily = BodyFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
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
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TextPrimary,
                )
                Text(
                    text = subtitle,
                    fontFamily = BodyFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = TextSecondary,
                )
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
                Text(
                    text = buttonText,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                )
            }
        }
    }
}
