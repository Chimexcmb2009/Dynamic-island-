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
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.StatusBarTheme
import com.example.ui.components.IosStatusBarRow
import com.example.ui.theme.AzureAccent
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.EmeraldUnlock
import com.example.ui.theme.PureOled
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
                    text = "Status Bar",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                )
                Text(
                    text = "iOS-style signal, Wi-Fi, battery & animations",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }

        // Live isolated status bar preview strip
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
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Bar Appearance",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusBarTheme.entries.take(2).forEach { style ->
                            ThemeOptionPill(
                                label = style.label,
                                selected = settings.statusBarTheme == style,
                                onClick = { onUpdateSettings { it.copy(statusBarTheme = style) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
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

        // Status bar display switches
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
                    ToggleSettingRow(
                        title = "Show iOS Status Bar Overlay",
                        subtitle = "Displays crisp clock, signal, Wi-Fi & battery capsule",
                        checked = settings.showIosStatusBar,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showIosStatusBar = v) } },
                        testTag = "switch_ios_status_bar",
                    )
                    RowDivider()
                    ToggleSettingRow(
                        title = "Battery % Inside Capsule",
                        subtitle = "Shows live percentage inside the rounded battery icon",
                        checked = settings.showBatteryPercent,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showBatteryPercent = v) } },
                        testTag = "switch_battery_percent",
                    )
                    RowDivider()
                    ToggleSettingRow(
                        title = "24-Hour Clock Format",
                        subtitle = "Switch between 9:41 and 21:41",
                        checked = settings.use24HourClock,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(use24HourClock = v) } },
                        testTag = "switch_24h_clock",
                    )
                    RowDivider()
                    ToggleSettingRow(
                        title = "Show 5G / LTE Badge",
                        subtitle = "Visible when connected over cellular data",
                        checked = settings.showNetworkBadge,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showNetworkBadge = v) } },
                        testTag = "switch_network_badge",
                    )
                }
            }
        }

        // Behavior & animations group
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
                    ToggleSettingRow(
                        title = "Face ID Unlock Animation",
                        subtitle = "Plays scan-to-unlock animation when device unlocks",
                        checked = settings.animateOnUnlock,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(animateOnUnlock = v) } },
                        testTag = "switch_unlock_anim",
                    )
                    RowDivider()
                    ToggleSettingRow(
                        title = "Charging Pulse Animation",
                        subtitle = "Expands with live % when a charger connects",
                        checked = settings.animateOnCharging,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(animateOnCharging = v) } },
                        testTag = "switch_charging_anim",
                    )
                    RowDivider()
                    ToggleSettingRow(
                        title = "Mirror Active Media",
                        subtitle = "Shows waveform bar automatically while audio plays",
                        checked = settings.mirrorMusicPlayback,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(mirrorMusicPlayback = v) } },
                        testTag = "switch_mirror_media",
                    )
                    RowDivider()
                    ToggleSettingRow(
                        title = "Haptic Feedback",
                        subtitle = "Subtle tactile click on expand & unlock",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hapticFeedback = v) } },
                        testTag = "switch_haptics",
                    )
                    RowDivider()
                    ToggleSettingRow(
                        title = "Keep Active After Reboot",
                        subtitle = "Automatically restarts Aura Island on boot",
                        checked = settings.autoStartOnBoot,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoStartOnBoot = v) } },
                        testTag = "switch_auto_boot",
                    )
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = TextPrimary,
            )
            Text(
                text = subtitle,
                fontFamily = BodyFontFamily,
                fontSize = 12.sp,
                color = TextSecondary,
            )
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
