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
        val STATUS_BAR_MODE = stringPreferencesKey("status_bar_mode")
        val STATUS_BAR_THEME = stringPreferencesKey("status_bar_theme")
        val ANCHOR = stringPreferencesKey("anchor")
        val USE_AUTO_CUTOUT = booleanPreferencesKey("use_auto_cutout")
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
        val ANIMATE_ON_BATTERY_LOW = booleanPreferencesKey("animate_on_battery_low")
        val ANIMATE_ON_VOLUME = booleanPreferencesKey("animate_on_volume")
        val ANIMATE_ON_BLUETOOTH = booleanPreferencesKey("animate_on_bluetooth")
        val MIRROR_MUSIC = booleanPreferencesKey("mirror_music")
        val HIDE_IN_LANDSCAPE = booleanPreferencesKey("hide_in_landscape")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val AUTO_START_BOOT = booleanPreferencesKey("auto_start_boot")
        val LAUNCHER_ICON_VISIBLE = booleanPreferencesKey("launcher_icon_visible")
        val XOS_COEXISTENCE = booleanPreferencesKey("xos_coexistence")
    }

    val settingsFlow: Flow<IslandSettings> = context.islandDataStore.data.map { prefs ->
        decode(prefs)
    }

    suspend fun update(transform: (IslandSettings) -> IslandSettings): IslandSettings {
        var result = IslandSettings()
        context.islandDataStore.edit { prefs ->
            val current = decode(prefs)
            val next = transform(current)
            result = next
            prefs[Keys.OVERLAY_ENABLED] = next.isOverlayEnabled
            prefs[Keys.STATUS_BAR_MODE] = next.statusBarMode.name
            prefs[Keys.STATUS_BAR_THEME] = next.statusBarTheme.name
            prefs[Keys.ANCHOR] = next.anchor.name
            prefs[Keys.USE_AUTO_CUTOUT] = next.useAutoCutoutAlignment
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
            prefs[Keys.ANIMATE_ON_BATTERY_LOW] = next.animateOnBatteryLow
            prefs[Keys.ANIMATE_ON_VOLUME] = next.animateOnVolume
            prefs[Keys.ANIMATE_ON_BLUETOOTH] = next.animateOnBluetooth
            prefs[Keys.MIRROR_MUSIC] = next.mirrorMusicPlayback
            prefs[Keys.HIDE_IN_LANDSCAPE] = next.hideInLandscape
            prefs[Keys.HAPTIC_FEEDBACK] = next.hapticFeedback
            prefs[Keys.AUTO_START_BOOT] = next.autoStartOnBoot
            prefs[Keys.LAUNCHER_ICON_VISIBLE] = next.launcherIconVisible
            prefs[Keys.XOS_COEXISTENCE] = next.xosCoexistenceMode
        }
        return result
    }

    private fun decode(prefs: Preferences): IslandSettings {
        val barModeName = prefs[Keys.STATUS_BAR_MODE] ?: StatusBarMode.ISLAND_ONLY.name
        val themeName = prefs[Keys.STATUS_BAR_THEME] ?: StatusBarTheme.OLED_BLACK.name
        val anchorName = prefs[Keys.ANCHOR] ?: CameraAnchor.CENTER.name
        return IslandSettings(
            isOverlayEnabled = prefs[Keys.OVERLAY_ENABLED] ?: false,
            statusBarMode = StatusBarMode.entries.find { it.name == barModeName }
                ?: StatusBarMode.ISLAND_ONLY,
            statusBarTheme = StatusBarTheme.entries.find { it.name == themeName }
                ?: StatusBarTheme.OLED_BLACK,
            anchor = CameraAnchor.entries.find { it.name == anchorName }
                ?: CameraAnchor.CENTER,
            useAutoCutoutAlignment = prefs[Keys.USE_AUTO_CUTOUT] ?: true,
            pillWidthDp = prefs[Keys.PILL_WIDTH] ?: 114f,
            pillHeightDp = prefs[Keys.PILL_HEIGHT] ?: 32f,
            offsetXDp = prefs[Keys.OFFSET_X] ?: 0f,
            offsetYDp = prefs[Keys.OFFSET_Y] ?: 0f,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 20f,
            statusBarHeightDp = prefs[Keys.STATUS_BAR_HEIGHT] ?: 44f,
            showBatteryPercent = prefs[Keys.SHOW_BATTERY_PERCENT] ?: true,
            use24HourClock = prefs[Keys.USE_24_HOUR] ?: false,
            showNetworkBadge = prefs[Keys.SHOW_NETWORK_BADGE] ?: true,
            animateOnUnlock = prefs[Keys.ANIMATE_ON_UNLOCK] ?: true,
            animateOnCharging = prefs[Keys.ANIMATE_ON_CHARGING] ?: true,
            animateOnBatteryLow = prefs[Keys.ANIMATE_ON_BATTERY_LOW] ?: true,
            animateOnVolume = prefs[Keys.ANIMATE_ON_VOLUME] ?: true,
            animateOnBluetooth = prefs[Keys.ANIMATE_ON_BLUETOOTH] ?: true,
            mirrorMusicPlayback = prefs[Keys.MIRROR_MUSIC] ?: true,
            hideInLandscape = prefs[Keys.HIDE_IN_LANDSCAPE] ?: false,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            autoStartOnBoot = prefs[Keys.AUTO_START_BOOT] ?: true,
            launcherIconVisible = prefs[Keys.LAUNCHER_ICON_VISIBLE] ?: true,
            xosCoexistenceMode = prefs[Keys.XOS_COEXISTENCE] ?: true,
        )
    }
}
