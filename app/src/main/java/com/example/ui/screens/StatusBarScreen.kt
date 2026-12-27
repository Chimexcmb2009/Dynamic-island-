package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceTelemetry
import com.example.data.IslandSettings
import com.example.data.StatusBarMode
import com.example.data.StatusBarTheme
import com.example.ui.components.IosStatusBarRow
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldUnlock
import com.example.ui.theme.SurfaceCharcoal
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StatusBarScreen(
    settings: IslandSettings,
    telemetry: DeviceTelemetry,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Status Bar & Events",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                )
                Text(
                    text = "Zero-overlap presentation modes & real triggers",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }

        // Honest 3-mode status bar presentation picker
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
                    Text(
                        text = "Overlay Presentation Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )

                    StatusBarMode.entries.forEach { barMode ->
                        val selected = settings.statusBarMode == barMode
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) AzureAccent.copy(alpha = 0.18f) else SurfaceElevated
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.75.dp,
                                    color = if (selected) AzureAccent else BorderHairline,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .testTag("status_mode_${barMode.name.lowercase()}")
                                .clickable { onUpdateSettings { it.copy(statusBarMode = barMode) } }
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = barMode.label + if (barMode == StatusBarMode.ISLAND_ONLY) " (Recommended)" else "",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (selected) TextPrimary else TextSecondary,
                            )
                            Text(
                                text = barMode.description,
                                fontFamily = BodyFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = TextSecondary,
                            )
                        }
                    }

                    if (settings.statusBarMode == StatusBarMode.FULL_IOS_BAR) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AmberGlow.copy(alpha = 0.14f))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Full Bar draws over the top edge. Non-root Android 16 cannot remove the native SystemUI bar underneath.",
                                fontFamily = BodyFontFamily,
                                fontSize = 11.sp,
                                color = AmberGlow,
                            )
                        }
                    }
                }
            }
        }

        // Isolated preview of iOS status bar icons (real readings)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = if (settings.statusBarTheme == StatusBarTheme.LIGHT_GLASS) Color(0xFFDDE2EC) else Color(0xFF1E2230),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, BorderHairline, RoundedCornerShape(22.dp))
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    IosStatusBarRow(
                        telemetry = telemetry,
                        settings = settings,
                    )
                }
            }
        }

        // Theme selector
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
                    Text(
                        text = "Bar Theme (Lock View & Full Bar)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBarTheme.entries.take(2).forEach { style ->
                            ThemeOptionPill(
                                label = style.label,
                                selected = settings.statusBarTheme == style,
                                onClick = { onUpdateSettings { it.copy(statusBarTheme = style) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBarTheme.entries.drop(2).forEach { style ->
                            ThemeOptionPill(
                                label = style.label,
                                selected = settings.statusBarTheme == style,
                                onClick = { onUpdateSettings { it.copy(statusBarTheme = style) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Event-driven triggers
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCharcoal,
            ) {
                Column(
                    modifier = Modifier
                        .border(0.75.dp, BorderHairline, RoundedCornerShape(22.dp))
                        .padding(vertical = 4.dp),
                ) {
                    ToggleSettingRow("Battery % Inside Capsule", "Uses real BatteryManager readings", settings.showBatteryPercent, { v -> onUpdateSettings { it.copy(showBatteryPercent = v) } }, "switch_battery_percent")
                    RowDivider()
                    ToggleSettingRow("24-Hour Clock", "Switch between 12h and 24h time", settings.use24HourClock, { v -> onUpdateSettings { it.copy(use24HourClock = v) } }, "switch_24h_clock")
                    RowDivider()
                    ToggleSettingRow("Face ID Unlock Animation", "Reacts to real Keyguard unlock events", settings.animateOnUnlock, { v -> onUpdateSettings { it.copy(animateOnUnlock = v) } }, "switch_unlock_anim")
                    RowDivider()
                    ToggleSettingRow("Charging Pulse", "Reacts when power connects", settings.animateOnCharging, { v -> onUpdateSettings { it.copy(animateOnCharging = v) } }, "switch_charging_anim")
                    RowDivider()
                    ToggleSettingRow("Low Battery Warning", "Alerts on ACTION_BATTERY_LOW", settings.animateOnBatteryLow, { v -> onUpdateSettings { it.copy(animateOnBatteryLow = v) } }, "switch_low_bat_anim")
                    RowDivider()
                    ToggleSettingRow("Volume Change Pill", "Reacts to hardware volume presses", settings.animateOnVolume, { v -> onUpdateSettings { it.copy(animateOnVolume = v) } }, "switch_volume_anim")
                    RowDivider()
                    ToggleSettingRow("Bluetooth Connect Pill", "Reacts to Bluetooth audio ACL events", settings.animateOnBluetooth, { v -> onUpdateSettings { it.copy(animateOnBluetooth = v) } }, "switch_bt_anim")
                    RowDivider()
                    ToggleSettingRow("Mirror Audio Playback", "Shows waveform when audio plays", settings.mirrorMusicPlayback, { v -> onUpdateSettings { it.copy(mirrorMusicPlayback = v) } }, "switch_mirror_media")
                    RowDivider()
                    ToggleSettingRow("XOS Coexistence Mode", "Prevents wide overlay collision with XOS bar", settings.xosCoexistenceMode, { v -> onUpdateSettings { it.copy(xosCoexistenceMode = v) } }, "switch_xos_coexist")
                    RowDivider()
                    ToggleSettingRow("Haptic Feedback", "Tactile click on expand & unlock", settings.hapticFeedback, { v -> onUpdateSettings { it.copy(hapticFeedback = v) } }, "switch_haptics")
                    RowDivider()
                    ToggleSettingRow("Restore After Reboot", "Uses BootReceiver when permitted", settings.autoStartOnBoot, { v -> onUpdateSettings { it.copy(autoStartOnBoot = v) } }, "switch_auto_boot")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun ThemeOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) AzureAccent else SurfaceElevated)
            .border(
                width = 0.75.dp,
                color = if (selected) AzureAccent else BorderHairline,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = if (selected) TextPrimary else TextSecondary,
        )
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontFamily = BodyFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
            Text(subtitle, fontFamily = BodyFontFamily, fontSize = 12.sp, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = EmeraldUnlock,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceElevated,
                uncheckedBorderColor = BorderHairline,
            ),
        )
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 0.5.dp,
        color = BorderHairline.copy(alpha = 0.7f),
    )
}
