package com.example.overlay

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import com.example.MainActivity
import com.example.data.IslandPreferencesRepository
import kotlinx.coroutines.runBlocking

/**
 * Translucent exported Activity designed for Activity Launcher tools and shortcuts.
 * Persists enabled state synchronously before starting the foreground service so
 * BootReceiver and the service always see the updated flag cleanly.
 */
class LaunchIslandActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName"),
                ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
            )
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            )
            finish()
            return
        }

        runBlocking {
            IslandPreferencesRepository(applicationContext).update {
                it.copy(isOverlayEnabled = true)
            }
        }
        IslandOverlayService.start(applicationContext)
        IslandOverlayService.triggerFaceId(applicationContext)
        finish()
    }
}
