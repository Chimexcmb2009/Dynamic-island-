package com.example.overlay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.example.data.IslandPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restores Aura Island automatically after device reboot when the user has
 * enabled both the overlay and auto-start on boot.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!Settings.canDrawOverlays(context)) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = IslandPreferencesRepository(context.applicationContext)
                val settings = repo.settingsFlow.first()
                if (settings.isOverlayEnabled && settings.autoStartOnBoot) {
                    IslandOverlayService.start(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
