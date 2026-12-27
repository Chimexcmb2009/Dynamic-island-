package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.islandDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aura_island_prefs"
)

class IslandPreferencesRepository(private val context: Context) {

    private object Keys {
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val SHOW_IOS_STATUS_BAR = booleanPreferencesKey("show_ios_status_bar")
        val STATUS_BAR_THEME = stringPreferencesKey("status_bar_theme")
        val ANCHOR = stringPreferencesKey("anchor")
        val PILL_WIDTH = floatPreferencesKey("pill_width_dp")
        val PILL_HEIGHT = floatPreferencesKey("pill_height_dp")
        val OFFSET_X = floatPreferencesKey("offset_x_dp")
        val OFFSET_Y = floatPreferencesKey("offset_y_dp")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius_dp")
        val STATUS_BAR_HEIGHT = floatPreferencesKey("status_bar_height_dp")
        val SHOW_BATTERY_PERCENT = booleanPreferencesKey("show_battery_percent")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour_clock")
        val SHOW_NETWORK_BADGE = booleanPreferencesKey("show_network_badge")
        val ANIMATE_ON_UNLOCK = booleanPreferencesKey("animate_on_unlock")
        val ANIMATE_ON_CHARGING = booleanPreferencesKey("animate_on_charging")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val AUTO_START_BOOT = booleanPreferencesKey("auto_start_boot")
        val MIRROR_MUSIC = booleanPreferencesKey("mirror_music")
    }

    val settingsFlow: Flow<IslandSettings> = context.islandDataStore.data.map { prefs ->
        val themeName = prefs[Keys.STATUS_BAR_THEME] ?: StatusBarTheme.OLED_BLACK.name
        val anchorName = prefs[Keys.ANCHOR] ?: CameraAnchor.CENTER.name
        IslandSettings(
            isOverlayEnabled = prefs[Keys.OVERLAY_ENABLED] ?: false,
            showIosStatusBar = prefs[Keys.SHOW_IOS_STATUS_BAR] ?: true,
            statusBarTheme = StatusBarTheme.entries.find { it.name == themeName }
                ?: StatusBarTheme.OLED_BLACK,
            anchor = CameraAnchor.entries.find { it.name == anchorName }
                ?: CameraAnchor.CENTER,
            pillWidthDp = prefs[Keys.PILL_WIDTH] ?: 122f,
            pillHeightDp = prefs[Keys.PILL_HEIGHT] ?: 36f,
            offsetXDp = prefs[Keys.OFFSET_X] ?: 0f,
            offsetYDp = prefs[Keys.OFFSET_Y] ?: 10f,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 22f,
            statusBarHeightDp = prefs[Keys.STATUS_BAR_HEIGHT] ?: 46f,
            showBatteryPercent = prefs[Keys.SHOW_BATTERY_PERCENT] ?: true,
            use24HourClock = prefs[Keys.USE_24_HOUR] ?: false,
            showNetworkBadge = prefs[Keys.SHOW_NETWORK_BADGE] ?: true,
            animateOnUnlock = prefs[Keys.ANIMATE_ON_UNLOCK] ?: true,
            animateOnCharging = prefs[Keys.ANIMATE_ON_CHARGING] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            autoStartOnBoot = prefs[Keys.AUTO_START_BOOT] ?: true,
            mirrorMusicPlayback = prefs[Keys.MIRROR_MUSIC] ?: true,
        )
    }

    suspend fun update(transform: (IslandSettings) -> IslandSettings) {
        context.islandDataStore.edit { prefs ->
            val current = IslandSettings(
                isOverlayEnabled = prefs[Keys.OVERLAY_ENABLED] ?: false,
                showIosStatusBar = prefs[Keys.SHOW_IOS_STATUS_BAR] ?: true,
                statusBarTheme = StatusBarTheme.entries.find {
                    it.name == (prefs[Keys.STATUS_BAR_THEME] ?: StatusBarTheme.OLED_BLACK.name)
                } ?: StatusBarTheme.OLED_BLACK,
                anchor = CameraAnchor.entries.find {
                    it.name == (prefs[Keys.ANCHOR] ?: CameraAnchor.CENTER.name)
                } ?: CameraAnchor.CENTER,
                pillWidthDp = prefs[Keys.PILL_WIDTH] ?: 122f,
                pillHeightDp = prefs[Keys.PILL_HEIGHT] ?: 36f,
                offsetXDp = prefs[Keys.OFFSET_X] ?: 0f,
                offsetYDp = prefs[Keys.OFFSET_Y] ?: 10f,
                cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 22f,
                statusBarHeightDp = prefs[Keys.STATUS_BAR_HEIGHT] ?: 46f,
                showBatteryPercent = prefs[Keys.SHOW_BATTERY_PERCENT] ?: true,
                use24HourClock = prefs[Keys.USE_24_HOUR] ?: false,
                showNetworkBadge = prefs[Keys.SHOW_NETWORK_BADGE] ?: true,
                animateOnUnlock = prefs[Keys.ANIMATE_ON_UNLOCK] ?: true,
                animateOnCharging = prefs[Keys.ANIMATE_ON_CHARGING] ?: true,
                hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
                autoStartOnBoot = prefs[Keys.AUTO_START_BOOT] ?: true,
                mirrorMusicPlayback = prefs[Keys.MIRROR_MUSIC] ?: true,
            )
            val next = transform(current)
            prefs[Keys.OVERLAY_ENABLED] = next.isOverlayEnabled
            prefs[Keys.SHOW_IOS_STATUS_BAR] = next.showIosStatusBar
            prefs[Keys.STATUS_BAR_THEME] = next.statusBarTheme.name
            prefs[Keys.ANCHOR] = next.anchor.name
            prefs[Keys.PILL_WIDTH] = next.pillWidthDp
            prefs[Keys.PILL_HEIGHT] = next.pillHeightDp
            prefs[Keys.OFFSET_X] = next.offsetXDp
            prefs[Keys.OFFSET_Y] = next.offsetYDp
            prefs[Keys.CORNER_RADIUS] = next.cornerRadiusDp
            prefs[Keys.STATUS_BAR_HEIGHT] = next.statusBarHeightDp
            prefs[Keys.SHOW_BATTERY_PERCENT] = next.showBatteryPercent
            prefs[Keys.USE_24_HOUR] = next.use24HourClock
            prefs[Keys.SHOW_NETWORK_BADGE] = next.showNetworkBadge
            prefs[Keys.ANIMATE_ON_UNLOCK] = next.animateOnUnlock
            prefs[Keys.ANIMATE_ON_CHARGING] = next.animateOnCharging
            prefs[Keys.HAPTIC_FEEDBACK] = next.hapticFeedback
            prefs[Keys.AUTO_START_BOOT] = next.autoStartOnBoot
            prefs[Keys.MIRROR_MUSIC] = next.mirrorMusicPlayback
        }
    }
}
